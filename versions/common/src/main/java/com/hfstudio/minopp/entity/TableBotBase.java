package com.hfstudio.minopp.entity;

import com.hfstudio.minopp.platform.PlatformEntityData;
import com.hfstudio.minopp.block.TableEntity;
import com.hfstudio.minopp.block.TableBlock;
import com.hfstudio.minopp.config.PlatformConfig;
import com.hfstudio.minopp.gui.BotEditorOpen;
import com.hfstudio.minopp.gui.SettingsNetwork;
import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.item.HandBinding;
import com.hfstudio.minopp.item.HandBinding.RenderBinding;
import com.hfstudio.minopp.entity.BotBrain.Action;
import com.hfstudio.minopp.entity.BotPose.Position;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.GameRules;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;

public abstract class TableBotBase extends Mob {
    protected static final EntityDataAccessor<String> SKIN = SynchedEntityData.defineId(TableBotBase.class, EntityDataSerializers.STRING);
    protected static final EntityDataAccessor<Boolean> NO_PUSH = SynchedEntityData.defineId(TableBotBase.class, EntityDataSerializers.BOOLEAN);
    protected static final EntityDataAccessor<Boolean> ACTIVE = SynchedEntityData.defineId(TableBotBase.class, EntityDataSerializers.BOOLEAN);
    private final BotBrain brain = new BotBrain();
    private long lastTableSearch;

    protected TableBotBase(EntityType<? extends TableBotBase> type, Level level) {
        super(type, level);
        setNoAi(true);
        setPersistenceRequired();
    }

    public String getSkin() {
        return entityData.get(SKIN);
    }

    public void setSkin(String skin) {
        entityData.set(SKIN, skin);
    }

    public boolean getNoPush() {
        return entityData.get(NO_PUSH);
    }

    public void setNoPush(boolean noPush) {
        entityData.set(NO_PUSH, noPush);
    }

    public boolean getActive() {
        return entityData.get(ACTIVE);
    }

    public void setActive(boolean active) {
        entityData.set(ACTIVE, active);
        GameData data = new GameData(PlatformEntityData.get(this));
        GameData config = data.compound("minoppBot");
        config.putBoolean("Active", active);
        data.put("minoppBot", config);
    }

    public void applySettings() {
        GameData config = new GameData(PlatformEntityData.get(this)).compound("minoppBot");
        setSkin(config.getString("Skin"));
        if (config.contains("Name")) {
            String name = config.getString("Name");
            setCustomName(name.isEmpty() ? null : Component.literal(name));
        }
        setNoPush(config.getBoolean("NoPush"));
        entityData.set(ACTIVE, config.contains("Active") ? config.getBoolean("Active") : new GameData(PlatformEntityData.get(this)).contains("table"));
        brain.strategy().useConfigNbt(config);
        setNoGravity(false);
    }

    @Override
    public boolean isPushable() {
        return !getNoPush() && super.isPushable();
    }

    @Override
    public void push(Entity other) {
        if (!getNoPush()) super.push(other);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!getActive() && !player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer) setActive(true);
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown() && player instanceof ServerPlayer server && mayConfigure(server)) {
            SettingsNetwork.send(server, new BotEditorOpen(getId(), settings().tag()));
            return InteractionResult.SUCCESS;
        }
        return level().isClientSide() && player.isShiftKeyDown() ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    public boolean mayConfigure(ServerPlayer player) {
        return PlatformConfig.operator(player) && isAlive() && player.level() == level() && player.distanceToSqr(this) <= 256;
    }

    public GameData settings() {
        GameData config = brain.strategy().toConfigNbt();
        config.putBoolean("Active", getActive());
        config.putBoolean("NoPush", getNoPush());
        config.putString("Skin", getSkin());
        config.putString("Name", hasCustomName() ? getCustomName().getString() : "");
        return config;
    }

    public void updateSettings(GameData draft) {
        GameData config = new GameData();
        for (String key : new String[]{"Active", "NoPush", "NoWin", "NoPlayerDraw", "StartGame"})
            config.putBoolean(key, draft.getBoolean(key));
        for (String key : new String[]{"Name", "Skin"}) {
            String value = draft.getString(key);
            config.putString(key, value.substring(0, Math.min(64, value.length())));
        }
        float chance = draft.getFloat("ForgetChance");
        config.putFloat("ForgetChance", Float.isFinite(chance) ? Math.max(0, Math.min(1, chance)) : .2f);
        config.putByte("NoDelay", (byte) Math.max(0, Math.min(2, draft.getByte("NoDelay"))));
        new GameData(PlatformEntityData.get(this)).put("minoppBot", config);
        applySettings();
    }

    public void configure(ServerPlayer player, GameData config, boolean remove) {
        if (!mayConfigure(player)) return;
        GameData data = new GameData(PlatformEntityData.get(this));
        if (data.contains("table")) {
            BlockPos pos = BlockPos.of(data.getLong("table"));
            if (level().hasChunkAt(pos)) {
                if (level().getBlockEntity(pos) instanceof TableEntity table && table.lobby().isBot(getUUID())) {
                    table.configureBot(player, getUUID(), config, remove);
                    return;
                }
            } else if (remove) {
                player.sendSystemMessage(Component.translatable("game.minopp.play.bot_table_unavailable"));
                return;
            }
        }
        if (remove) discard();
        else updateSettings(config);
    }

    protected void seatAt(BlockPos table, int seat, int capacity, String name) {
        Position spot = BotPose.seat(seat, capacity);
        setPos(table.getX() + spot.x(), table.getY(), table.getZ() + spot.z());
        lookAtTable(table);
        setCustomName(Component.literal(name));
        setNoGravity(false);
        PlatformEntityData.get(this).putLong("table", table.asLong());
        setActive(true);
    }

    @Override
    public boolean isInvulnerable() {
        return true;
    }

    @Override
    public void tick() {
        supportSeat();
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (tickCount == 1 || tickCount % 20 == 0) applySettings();
        GameData data = new GameData(PlatformEntityData.get(this));
        if (!data.contains("table")) {
            if (!getActive()) {
                heal(10);
                return;
            }
            if (brain.strategy().aiNoDelay < 2 && level.getGameTime() - lastTableSearch < 10) return;
            lastTableSearch = level.getGameTime();
            if (!findTable()) {
                setActive(false);
                return;
            }
        }
        BlockPos pos = BlockPos.of(data.getLong("table"));
        if (!level.hasChunkAt(pos)) return;
        if (!(level.getBlockEntity(pos) instanceof TableEntity table) || !table.lobby().isBot(getUUID())) {
            discard();
            return;
        }
        if (level.getGameTime() % 20 == 0 && BotPose.needsRecall(getX() - pos.getX(), getY() - pos.getY(), getZ() - pos.getZ())) {
            var seat = table.lobby().occupied().stream().filter(value -> value.player().equals(getUUID())).findFirst().orElseThrow();
            Position spot = BotPose.seat(seat.index(), table.config.getInt(GameRules.MAX_PLAYERS));
            stopRiding();
            setDeltaMovement(Vec3.ZERO);
            setPos(pos.getX() + spot.x(), pos.getY(), pos.getZ() + spot.z());
        }
        CardPlayer member = table.game() == null ? null : table.game().deAmputate(getUUID());
        boolean playing = member != null && !member.eliminated;
        RenderBinding expected = playing ? new RenderBinding(GlobalPos.of(level.dimension(), pos), table.game().id, getUUID()) : null;
        if (playing && !expected.equals(HandBinding.renderBinding(getMainHandItem())))
            setItemSlot(EquipmentSlot.MAINHAND, HandBinding.bindForRender(table, getUUID()));
        else if (!playing && !getMainHandItem().isEmpty()) setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        if (!getActive()) {
            heal(10);
            return;
        }
        Action action = brain.update(table.game(), getUUID(), level.getGameTime(), onGround(), level.getRandom()::nextInt);
        if (action == Action.WAIT) return;
        lookAtTable(pos);
        if (table.game() != null) heal(10);
        if (action == Action.PLAY)
            table.handle(brain.strategy().playAtGame(table.game(), member, level.getServer()), null);
        else if (action == Action.START) table.startBot(getUUID());
        else if (action == Action.JUMP) jumpFromGround();
    }

    private boolean findTable() {
        BlockPos origin = blockPosition();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos part = origin.offset(dx, dy, dz);
                    if (!level().hasChunkAt(part)) continue;
                    var state = level().getBlockState(part);
                    if (!(state.getBlock() instanceof TableBlock)) continue;
                    BlockPos tablePos = state.getValue(TableBlock.PART).origin(part);
                    if (!level().hasChunkAt(tablePos) || !(level().getBlockEntity(tablePos) instanceof TableEntity table))
                        continue;
                    if (!table.enrollBot(this)) continue;
                    PlatformEntityData.get(this).putLong("table", tablePos.asLong());
                    lookAtTable(tablePos);
                    return true;
                }
            }
        }
        return false;
    }

    private void lookAtTable(BlockPos pos) {
        var look = BotPose.look(getX() - pos.getX(), getY() + getEyeHeight() - pos.getY(), getZ() - pos.getZ());
        setYRot(look.yaw());
        setYHeadRot(look.yaw());
        setYBodyRot(look.yaw());
        setXRot(look.pitch());
    }

    private void supportSeat() {
        GameData data = new GameData(PlatformEntityData.get(this));
        if (level().isClientSide() || !getActive() || !data.contains("table")) return;
        BlockPos pos = BlockPos.of(data.getLong("table"));
        if (BotPose.suspend(getX() - pos.getX(), getY() - pos.getY(), getZ() - pos.getZ())
                && level().isEmptyBlock(BlockPos.containing(getX(), getY() - .05, getZ()))) {
            Vec3 movement = getDeltaMovement();
            if (movement.y < 0) setDeltaMovement(movement.x, 0, movement.z);
            if (getY() < pos.getY()) setPos(getX(), pos.getY(), getZ());
            fallDistance = 0;
            setOnGround(true);
        }
    }
}
