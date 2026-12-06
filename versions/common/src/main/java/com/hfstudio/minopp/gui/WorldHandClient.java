package com.hfstudio.minopp.gui;

import java.util.UUID;

import com.hfstudio.minopp.block.TableBlock;
import com.hfstudio.minopp.block.TableEntity;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.PendingDecision;
import com.hfstudio.minopp.item.HandBinding;
import com.hfstudio.minopp.render.TablePileState;
import com.hfstudio.minopp.render.TableWorldView;
import com.hfstudio.minopp.render.HandFanVisibility;
import com.hfstudio.minopp.gui.WorldHandControls.Context;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

public class WorldHandClient {
    private static final WorldHandControls CONTROLS = new WorldHandControls(
            request -> SettingsNetwork.send(new TableWorldAction(request)),
            PlatformFeedback::notice, ControlBindings::display, () -> PlatformAudio.ui("minecraft:ui.button.click", 1.9f, .25f));
    private static UUID decision;

    private WorldHandClient() {
    }

    public static Context context() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return null;
        TableEntity table = HandBinding.displayTable(mc.player);
        if (table == null || !table.clientView().contains("revision")) return null;
        CardGame game = table.game();
        CardPlayer me = game == null ? null : game.deAmputate(mc.player.getUUID());
        if (me == null || me.eliminated) return null;
        UUID aimed = mc.hitResult instanceof EntityHitResult hit ? hit.getEntity().getUUID() : null;
        boolean overTable = false, sameTable = false;
        if (mc.hitResult instanceof BlockHitResult hit) {
            var state = mc.level.getBlockState(hit.getBlockPos());
            overTable = state.getBlock() instanceof TableBlock;
            sameTable = overTable && state.getValue(TableBlock.PART).origin(hit.getBlockPos()).equals(table.getBlockPos());
        }
        return new Context(table.getBlockPos().asLong(), table.clientView().getLong("revision"), game, me, aimed,
                overTable, sameTable, sameTable && TablePileState.pointed(table), table.lastPlayedBy());
    }

    public static boolean action(HandAction action, boolean repeat, boolean shift) {
        return CONTROLS.action(context(), action, repeat, shift, ControlBindings.shoutHeld(), ControlBindings.held(HandAction.FLEX_MODIFIER));
    }

    public static boolean rightClick() {
        return CONTROLS.rightClick(context());
    }

    public static boolean use() {
        return CONTROLS.use(context(), ControlBindings.shoutHeld(), ControlBindings.held(HandAction.FLEX_MODIFIER));
    }

    public static boolean scroll(double amount) {
        return CONTROLS.scroll(context(), amount);
    }

    public static void decisionOpened(UUID id) {
        decision = id;
    }

    public static void frame(float partialTicks) {
        TableObservation observation = TableObservation.capture();
        if (observation.table() == null) {
            TurnAttention.LOCAL.outsideGame();
            HandSession.LOCAL.layout().resetStackAnimation();
            return;
        }
        CardGame game = observation.table().game();
        Minecraft mc = Minecraft.getInstance();
        TurnAttention.LOCAL.frame(game, mc.player.getUUID(), observation.showStatus(), partialTicks);
    }

    public static void tick(boolean active) {
        TableEffectClient.tick();
        TableWorldView.tick();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            decision = null;
            HandSession.LOCAL.clear();
            HandFanVisibility.LOCAL.clear();
            TurnAttention.LOCAL.clear();
            return;
        }
        if (!active) return;
        Context context = context();
        PendingDecision pending = context == null ? null : context.game().decisionFor(context.me().uuid);
        if (pending == null || System.currentTimeMillis() >= pending.deadline) {
            decision = null;
            return;
        }
        if (!pending.id.equals(decision)) {
            decision = pending.id;
            CONTROLS.openDecision(context, pending.id);
        }
    }
}
