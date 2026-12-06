package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.preview.PreviewClient;

import com.hfstudio.minopp.block.BlockEntityMinoTable;
import com.hfstudio.minopp.config.Prefs;
import com.hfstudio.minopp.Mino;
import net.minecraft.nbt.NBTTagCompound;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.render.TableWorldView;
import com.hfstudio.minopp.render.TablePileState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderSpecificHandEvent;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.gameevent.TickEvent.ClientTickEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent.Phase;
import net.minecraftforge.fml.common.gameevent.TickEvent.RenderTickEvent;

@Mod.EventBusSubscriber(modid = "minopp", value = Side.CLIENT)
public class TableHud {
    private static final TableHud INSTANCE = new TableHud(new PlatformSettingsCanvas());

    @SubscribeEvent
    public static void beginFrame(RenderTickEvent event) {
        if (event.phase == Phase.START) {
            ColorPickerInput.beginWorldFrame();
            TablePileInput.beginWorldFrame();
            RevealedWorldTargets.LOCAL.beginFrame();
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent event) {
        if (event.phase == Phase.END) {
            CardThemes.INSTANCE.tick();
            PreviewClient.tick();
            WorldHandClient.tick(Minecraft.getMinecraft().currentScreen == null);
            if (Minecraft.getMinecraft().world == null) INSTANCE.clear();
        }
    }

    @SubscribeEvent
    public static void render(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        WorldHandClient.frame(event.getPartialTicks());
        HudScreen screen = mc.currentScreen == null ? HudScreen.WORLD
                : mc.currentScreen instanceof TableScreen panel && panel.drawsGameHud() ? HudScreen.GAME_PANEL : HudScreen.OTHER;
        INSTANCE.draw(!mc.gameSettings.hideGUI, screen);
    }

    @SubscribeEvent
    public static void fov(FOVUpdateEvent event) {
        event.setNewfov(event.getNewfov() * TurnAttention.LOCAL.fov());
    }

    @SubscribeEvent
    public static void hotbar(RenderGameOverlayEvent.Pre event) {
        if (event.getType() == RenderGameOverlayEvent.ElementType.HOTBAR && Prefs.get("classicInteraction").value() == 0
                && Minecraft.getMinecraft().currentScreen instanceof TableScreen screen && screen.isHandPanel())
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void hand(RenderSpecificHandEvent event) {
        if (event.getItemStack().getItem() == Mino.HAND) event.setCanceled(true);
    }

    private final SettingsCanvas canvas;
    private final IdleTablePanel idle;
    private final StatusPanel status;
    private final NoticePanel notices;
    private final RevealedTargets targets;
    private final HandHud hand;
    private final TurnAlarm alarm;
    private final CursorHintPanel cursor;
    private BlockEntityMinoTable watched;
    private boolean requested;
    private long nextRequest;

    public TableHud(SettingsCanvas canvas) {
        this.canvas = canvas;
        idle = new IdleTablePanel(canvas, I18n::format);
        status = new StatusPanel(canvas);
        notices = new NoticePanel(canvas);
        targets = new RevealedTargets(canvas, I18n::format);
        hand = new HandHud(canvas, I18n::format, HandSession.LOCAL);
        alarm = new TurnAlarm(canvas, I18n::format);
        cursor = new CursorHintPanel(canvas, I18n::format);
    }

    public void clear() {
        RevealedWorldTargets.LOCAL.clear();
        hand.clear();
        watched = null;
        requested = false;
        nextRequest = 0;
    }

    public void draw(boolean visible) {
        draw(visible, HudScreen.WORLD);
    }

    public void draw(boolean visible, HudScreen screen) {
        Minecraft mc = Minecraft.getMinecraft();
        TableObservation observation = TableObservation.capture();
        BlockEntityMinoTable table = visible ? observation.table() : null;
        if (table != watched) {
            watched = table;
            requested = false;
            nextRequest = 0;
        }
        if (table == null) {
            hand.hide();
            if (mc.world == null) hand.clear();
            return;
        }
        long now = System.currentTimeMillis();
        NBTTagCompound snapshot = table.clientView();
        if ((!snapshot.hasKey("revision") || !requested) && now >= nextRequest) {
            Mino.NETWORK.sendToServer(new TableWatch(table.getPos()));
            nextRequest = now + 1000;
            requested = true;
        }
        CardGame game = table.game();
        if (game == null) {
            hand.clear();
            NBTTagCompound view = table.idleView();
            if (!view.getBoolean("activeGame")) {
                String message = view.getString("state");
                idle.draw(message.isEmpty() ? I18n.format("game.minopp.play.no_game") : PlatformText.display(message),
                        view.getInteger("occupied"), view.getInteger("seatCount"), view.getInteger("deck"), table.summary(),
                        Prefs.get("hudX").value(), Prefs.get("hudY").value());
            }
            return;
        }
        ScaledResolution resolution = new ScaledResolution(mc);
        HandSession.LOCAL.turn().bind(TableWorldView.motion(table), table::tableCards);
        int screenWidth = resolution.getScaledWidth();
        if (observation.holding() && screen != HudScreen.GAME_PANEL)
            hand.drawCards(game, game.deAmputate(mc.player.getUniqueID()), table.getPos().toLong(), CardThemes.INSTANCE.selected().id(),
                    screenWidth, resolution.getScaledHeight());
        else hand.hide();
        int revealHeight = observation.holding() && screen == HudScreen.WORLD ? targets.height(game, mc.player.getUniqueID(), screenWidth) : 0;
        if (screen != HudScreen.GAME_PANEL && Prefs.get("showGameInfo").value() != 0 && observation.showStatus()) {
            float scale = Math.max(.5f, Prefs.get("hudScale").value() / 100f);
            int x = Math.round(Prefs.get("hudX").value() / scale);
            int y = Math.round(Prefs.get("hudY").value() / scale);
            if (revealHeight > 0) y = Math.max(y, Math.round((revealHeight + 12) / scale));
            canvas.push();
            canvas.scale(scale, scale, 1);
            CardPlayer me = game.deAmputate(mc.player.getUniqueID());
            int width = Math.max(120, (int) (screenWidth / scale) / 2 - x - 8);
            int bottom = Math.round((resolution.getScaledHeight() - 40) / scale);
            int used = status.draw(GameStatusText.lines(game, me, false, PlatformText.display(snapshot.getString("state")), revealHeight > 0),
                    x, y, width, bottom - y, false);
            notices.draw(table.notices(), x, y + used, width, bottom);
            canvas.pop();
            cursor.draw(game, me, observation.pointed(), observation.pointed() && TablePileState.pointed(table), ControlBindings.shoutHeld(),
                    ControlBindings.held(HandAction.FLEX_MODIFIER), screenWidth, resolution.getScaledHeight());
            alarm.draw(screenWidth, resolution.getScaledHeight());
        }
        if (observation.holding() && screen == HudScreen.WORLD)
            hand.drawTurn(game, mc.player.getUniqueID(), screenWidth, resolution.getScaledHeight());
        if (observation.holding() && screen == HudScreen.WORLD)
            targets.draw(game, mc.player.getUniqueID(), screenWidth, 8, -1, -1);
    }
}
