package com.hfstudio.minopp.entity;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.gui.BotEditorOpen;
import com.hfstudio.minopp.item.HandItem;
import com.hfstudio.minopp.item.HandItem.RenderBinding;
import com.hfstudio.minopp.entity.BotBrain.Action;
import com.hfstudio.minopp.entity.BotPose.Position;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.GameRules;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.Entity;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import com.hfstudio.minopp.block.TableBlock;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import com.hfstudio.minopp.util.Chat;
import net.minecraft.util.EnumHand;

public class TableBot extends EntityLiving {
    private static final DataParameter<String> SKIN = EntityDataManager.createKey(TableBot.class, DataSerializers.STRING);
    private static final DataParameter<Boolean> NO_PUSH = EntityDataManager.createKey(TableBot.class, DataSerializers.BOOLEAN);

    private static final DataParameter<Boolean> ACTIVE = EntityDataManager.createKey(TableBot.class, DataSerializers.BOOLEAN);
    private final BotBrain brain = new BotBrain();
    private long lastTableSearch;

    public TableBot(World world) {
        super(world);
        setSize(0.6F, 1.8F);
        setNoAI(true);
        enablePersistence();
        getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(SKIN, "");
        dataManager.register(NO_PUSH, false);
        dataManager.register(ACTIVE, false);
    }

    public String getSkin() {
        return dataManager.get(SKIN);
    }

    public void setSkin(String skin) {
        dataManager.set(SKIN, skin);
    }

    public boolean getNoPush() {
        return dataManager.get(NO_PUSH);
    }

    public void setNoPush(boolean noPush) {
        dataManager.set(NO_PUSH, noPush);
    }

    public boolean getActive() {
        return dataManager.get(ACTIVE);
    }

    public void setActive(boolean active) {
        dataManager.set(ACTIVE, active);
        var config = getEntityData().getCompoundTag("minoppBot");
        config.setBoolean("Active", active);
        getEntityData().setTag("minoppBot", config);
    }

    public void applySettings() {
        var config = getEntityData().getCompoundTag("minoppBot");
        setSkin(config.getString("Skin"));
        if (config.hasKey("Name")) setCustomNameTag(config.getString("Name"));
        setNoPush(config.getBoolean("NoPush"));
        dataManager.set(ACTIVE, config.hasKey("Active") ? config.getBoolean("Active") : getEntityData().hasKey("table"));
        brain.strategy().useConfigNbt(config);
        setNoGravity(false);
    }

    @Override
    public boolean canBePushed() {
        return !getNoPush() && super.canBePushed();
    }

    @Override
    public void applyEntityCollision(Entity other) {
        if (!getNoPush()) super.applyEntityCollision(other);
    }

    @Override
    protected boolean processInteract(EntityPlayer player, EnumHand hand) {
        if (!getActive() && !player.isSneaking()) {
            if (!world.isRemote) setActive(true);
            return true;
        }
        if (player.isSneaking() && !world.isRemote && mayConfigure(player)) {
            if (player instanceof EntityPlayerMP server)
                Mino.NETWORK.sendTo(new BotEditorOpen(getEntityId(), settings()), server);
            return true;
        }
        return world.isRemote && player.isSneaking();
    }

    public boolean mayConfigure(EntityPlayer player) {
        return player.canUseCommand(2, "") && isEntityAlive() && player.world == world && player.getDistanceSq(this) <= 256;
    }

    public NBTTagCompound settings() {
        NBTTagCompound config = brain.strategy().toConfigNbt();
        config.setBoolean("Active", getActive());
        config.setBoolean("NoPush", getNoPush());
        config.setString("Skin", getSkin());
        config.setString("Name", hasCustomName() ? getCustomNameTag() : "");
        return config;
    }

    public void updateSettings(NBTTagCompound draft) {
        NBTTagCompound config = new NBTTagCompound();
        for (String key : new String[]{"Active", "NoPush", "NoWin", "NoPlayerDraw", "StartGame"})
            config.setBoolean(key, draft.getBoolean(key));
        for (String key : new String[]{"Name", "Skin"}) {
            String value = draft.getString(key);
            config.setString(key, value.substring(0, Math.min(64, value.length())));
        }
        float chance = draft.getFloat("ForgetChance");
        config.setFloat("ForgetChance", Float.isFinite(chance) ? Math.max(0, Math.min(1, chance)) : .2f);
        config.setByte("NoDelay", (byte) Math.max(0, Math.min(2, draft.getByte("NoDelay"))));
        getEntityData().setTag("minoppBot", config);
        applySettings();
    }

    public void configure(EntityPlayerMP player, NBTTagCompound config, boolean remove) {
        if (!mayConfigure(player)) return;
        if (getEntityData().hasKey("table")) {
            BlockPos pos = BlockPos.fromLong(getEntityData().getLong("table"));
            if (world.isBlockLoaded(pos)) {
                var table = TableBlock.get(world, pos);
                if (table != null && table.hasBot(getUniqueID())) {
                    table.configureBot(player, getUniqueID(), config, remove);
                    return;
                }
            } else if (remove) {
                player.sendMessage(Chat.translatable("game.minopp.play.bot_table_unavailable"));
                return;
            }
        }
        if (remove) setDead();
        else updateSettings(config);
    }

    @Override
    public boolean isEntityInvulnerable(DamageSource source) {
        return source != DamageSource.OUT_OF_WORLD;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return source == DamageSource.OUT_OF_WORLD && super.attackEntityFrom(source, amount);
    }

    @Override
    public void onUpdate() {
        supportSeat();
        super.onUpdate();
        if (world.isRemote) return;
        if (ticksExisted == 1 || ticksExisted % 20 == 0) applySettings();
        if (!getEntityData().hasKey("table")) {
            if (!getActive()) {
                heal(10);
                return;
            }
            if (brain.strategy().aiNoDelay < 2 && world.getTotalWorldTime() - lastTableSearch < 10) return;
            lastTableSearch = world.getTotalWorldTime();
            if (!findTable()) {
                setActive(false);
                return;
            }
        }
        BlockPos pos = BlockPos.fromLong(getEntityData().getLong("table"));
        if (!world.isBlockLoaded(pos)) return;
        var table = TableBlock.get(world, pos);
        if (table == null || !table.hasBot(getUniqueID())) {
            setDead();
            return;
        }
        if (world.getTotalWorldTime() % 20 == 0 && BotPose.needsRecall(posX - pos.getX(), posY - pos.getY(), posZ - pos.getZ())) {
            var seat = table.occupied().stream().filter(value -> value.uuid.equals(getUniqueID())).findFirst().orElseThrow();
            Position spot = BotPose.seat(seat.seat, table.config.getInt(GameRules.MAX_PLAYERS));
            dismountRidingEntity();
            motionX = motionY = motionZ = 0;
            setPositionAndUpdate(pos.getX() + spot.x(), pos.getY(), pos.getZ() + spot.z());
        }
        CardPlayer member = table.game() == null ? null : table.game().deAmputate(getUniqueID());
        boolean playing = member != null && !member.eliminated;
        RenderBinding expected = playing ? new RenderBinding(dimension, pos, table.game().id, getUniqueID()) : null;
        if (playing && !expected.equals(HandItem.renderBinding(getHeldItemMainhand())))
            setItemStackToSlot(EntityEquipmentSlot.MAINHAND, HandItem.bindForRender(table, getUniqueID()));
        else if (!playing && !getHeldItemMainhand().isEmpty())
            setItemStackToSlot(EntityEquipmentSlot.MAINHAND, ItemStack.EMPTY);
        if (!getActive()) {
            heal(10);
            return;
        }
        Action action = brain.update(table.game(), getUniqueID(), world.getTotalWorldTime(), onGround, world.rand::nextInt);
        if (action == Action.WAIT) return;
        lookAtTable(pos);
        if (table.game() != null) heal(10);
        if (action == Action.PLAY)
            table.handle(brain.strategy().playAtGame(table.game(), member, world.getMinecraftServer()), null);
        else if (action == Action.START) table.startBot(getUniqueID());
        else if (action == Action.JUMP) jump();
    }

    public void seatAt(BlockPos table, int seat, int capacity) {
        Position spot = BotPose.seat(seat, capacity);
        setPosition(table.getX() + spot.x(), table.getY(), table.getZ() + spot.z());
        getEntityData().setLong("table", table.toLong());
        setActive(true);
        setNoGravity(false);
        lookAtTable(table);
    }

    private boolean findTable() {
        BlockPos origin = getPosition();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos part = origin.add(dx, dy, dz);
                    if (!world.isBlockLoaded(part)) continue;
                    var state = world.getBlockState(part);
                    if (!(state.getBlock() instanceof TableBlock)) continue;
                    BlockPos tablePos = state.getValue(TableBlock.PART).origin(part);
                    if (!world.isBlockLoaded(tablePos)) continue;
                    var table = TableBlock.get(world, tablePos);
                    if (table == null || !table.enrollBot(this)) continue;
                    getEntityData().setLong("table", tablePos.toLong());
                    lookAtTable(tablePos);
                    return true;
                }
            }
        }
        return false;
    }

    private void lookAtTable(BlockPos pos) {
        var look = BotPose.look(posX - pos.getX(), posY + getEyeHeight() - pos.getY(), posZ - pos.getZ());
        rotationYaw = rotationYawHead = renderYawOffset = look.yaw();
        rotationPitch = look.pitch();
    }

    private void supportSeat() {
        if (world.isRemote || !getActive() || !getEntityData().hasKey("table")) return;
        BlockPos pos = BlockPos.fromLong(getEntityData().getLong("table"));
        if (BotPose.suspend(posX - pos.getX(), posY - pos.getY(), posZ - pos.getZ())
                && world.isAirBlock(new BlockPos(posX, posY - .05, posZ))) {
            if (motionY < 0) motionY = 0;
            if (posY < pos.getY()) setPosition(posX, pos.getY(), posZ);
            fallDistance = 0;
            onGround = true;
        }
    }
}
