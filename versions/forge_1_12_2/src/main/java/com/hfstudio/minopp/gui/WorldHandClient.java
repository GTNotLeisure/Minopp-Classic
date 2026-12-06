package com.hfstudio.minopp.gui;

import java.util.UUID;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.block.BlockEntityMinoTable;
import com.hfstudio.minopp.block.TableBlock;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.PendingDecision;
import com.hfstudio.minopp.item.HandItem;
import com.hfstudio.minopp.render.TablePileState;
import com.hfstudio.minopp.render.TableWorldView;
import com.hfstudio.minopp.render.HandFanVisibility;
import com.hfstudio.minopp.gui.WorldHandControls.Context;
import com.hfstudio.minopp.util.Chat;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.RayTraceResult;

public class WorldHandClient {
    private static final WorldHandControls CONTROLS = new WorldHandControls(
            request -> Mino.NETWORK.sendToServer(new TableWorldAction(request)),
            (key, args) -> Minecraft.getMinecraft().player.sendStatusMessage(Chat.translatable(key, args), true), ControlBindings::display,
            () -> PlatformAudio.ui("minecraft:ui.button.click", 1.9f, .25f));
    private static UUID decision;

    private WorldHandClient() {
    }

    public static Context context() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null) return null;
        BlockEntityMinoTable table = HandItem.displayTable(mc.player);
        if (table == null || !table.clientView().hasKey("revision")) return null;
        CardGame game = table.game();
        CardPlayer me = game == null ? null : game.deAmputate(mc.player.getUniqueID());
        if (me == null || me.eliminated) return null;
        RayTraceResult hit = mc.objectMouseOver;
        UUID aimed = hit != null && hit.entityHit != null ? hit.entityHit.getUniqueID() : null;
        boolean overTable = hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK && mc.world.getBlockState(hit.getBlockPos()).getBlock() instanceof TableBlock;
        boolean sameTable = overTable && TableBlock.get(mc.world, hit.getBlockPos()) == table;
        return new Context(table.getPos().toLong(), table.clientView().getLong("revision"), game, me, aimed,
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
        Minecraft mc = Minecraft.getMinecraft();
        TurnAttention.LOCAL.frame(game, mc.player.getUniqueID(), observation.showStatus(), partialTicks);
    }

    public static void tick(boolean active) {
        TableEffectClient.tick();
        TableWorldView.tick();
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null) {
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
