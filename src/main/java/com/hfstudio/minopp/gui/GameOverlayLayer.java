package com.hfstudio.minopp.gui;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.MinoClient;
import com.hfstudio.minopp.block.BlockEntityMinoTable;
import com.hfstudio.minopp.block.BlockMinoTable;
import com.hfstudio.minopp.config.ClientConfig;
import com.hfstudio.minopp.game.ActionMessage;
import com.hfstudio.minopp.game.Card;
import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.GameRules;
import com.hfstudio.minopp.game.PendingDecision;
import com.hfstudio.minopp.game.Teams;
import com.hfstudio.minopp.gui.ui.UiDraw;
import com.hfstudio.minopp.item.ItemHandCards;
import com.hfstudio.minopp.render.BlockEntityMinoTableRenderer;
import com.hfstudio.minopp.render.CardRenderer;
import com.hfstudio.minopp.render.Dice;
import com.hfstudio.minopp.render.TableFx;
import com.hfstudio.minopp.render.ThemeManager;
import com.hfstudio.minopp.render.TurnIndicator;
import com.hfstudio.minopp.util.BlockPos;
import com.hfstudio.minopp.util.Chat;
import com.hfstudio.minopp.util.Mth;
import com.hfstudio.minopp.util.Pair;
import com.hfstudio.minopp.util.PlayerIdentity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import it.unimi.dsi.fastutil.ints.Int2BooleanMap;
import it.unimi.dsi.fastutil.ints.Int2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2FloatMap;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2LongMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;

@SideOnly(Side.CLIENT)
public class GameOverlayLayer {

    private double zoomAnimationProgress = 0;
    private double zoomAnimationTarget = 0;
    private final Int2FloatMap handCardCurrentXOff = new Int2FloatOpenHashMap();
    private final IntSet uidScratch = new IntOpenHashSet();

    // Each sync replaces the game object and invalidates cached playability.
    private CardGame playableFor;
    private final Int2BooleanMap playableCache = new Int2BooleanOpenHashMap();

    private boolean playable(CardGame game, CardPlayer player, Card card) {
        if (game != playableFor) {
            playableCache.clear();
            playableFor = game;
        }
        if (!playableCache.containsKey(card.uid)) {
            boolean ownTurn = !game.awaitingCutIn && !game.isTurnTransitioning()
                && game.currentPlayer()
                    .equals(player);
            boolean allowed = game.decisions.isEmpty()
                && (ownTurn ? game.canPlay(player, card) : game.whyCannotPlay(player, card, false) == null);
            playableCache.put(card.uid, allowed);
        }
        return playableCache.get(card.uid);
    }

    private void keepOnly(IntSet keys, List<Card> hand) {
        if (keys.isEmpty()) return;
        uidScratch.clear();
        for (Card c : hand) uidScratch.add(c.uid);
        keys.retainAll(uidScratch);
    }

    public void render(float partialTicks) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityClientPlayerMP player = mc.thePlayer;
        World level = mc.theWorld;
        if (player == null || level == null) return;
        BlockPos handCardGamePos = ItemHandCards.getHandCardGamePos(player);
        BlockPos hitResultGamePos = BlockMinoTable.Client.getCursorPickedGame();
        BlockPos gamePos = (handCardGamePos != null) ? handCardGamePos : hitResultGamePos;
        BlockEntityMinoTable tableEntity = gamePos == null ? null : ItemHandCards.getTable(level, gamePos);
        if (tableEntity == null) {
            TurnDeadMan.setOutsideGame();
            MinoClient.handCardOverlayActive = false;
            handCardCurrentXOff.clear();
            return;
        }

        // Draw game information above the hand.
        boolean handActive = renderHandCards(partialTicks);
        if (tableEntity.game == null) {
            renderGameInactive(tableEntity);
            TurnDeadMan.setOutsideGame();
            zoomAnimationProgress = zoomAnimationTarget = 0;
        } else {
            TurnDeadMan.tick(tableEntity.game, partialTicks);
            if (handCardGamePos == null || hitResultGamePos == null
                || Objects.equals(handCardGamePos, hitResultGamePos)) {
                renderGameActive(tableEntity);
            } else {
                zoomAnimationTarget = 0;
            }
        }
        performZoomAnimation(partialTicks);
        if (tableEntity.game != null && handCardGamePos != null
            && (mc.currentScreen == null || mc.currentScreen instanceof HandScreen)) {
            ScaledResolution res = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
            TurnIndicator.drawHud(
                tableEntity,
                res.getScaledWidth() / 2,
                Math.max(28, rowExtent == null ? res.getScaledHeight() - 72 : Math.round(rowExtent[2]) - 28),
                res.getScaledWidth() - 32);
        }
        if (!mc.gameSettings.hideGUI && mc.currentScreen == null
            && tableEntity.game != null
            && handCardGamePos != null
            && handCardGamePos.equals(tableEntity.getBlockPos())) {
            ScaledResolution res = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
            RevealedHandTargets.drawHud(tableEntity, res.getScaledWidth(), res.getScaledHeight(), 8, -1, -1);
        }
        MinoClient.handCardOverlayActive = handActive;
    }

    private void renderGameInactive(BlockEntityMinoTable tableEntity) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.hideGUI) return;
        int x = ClientConfig.display.guiXPosition, y = ClientConfig.display.guiYPosition;
        FontRenderer font = mc.fontRenderer;
        for (String part : tableEntity.state.message()
            .getFormattedText()
            .split("\n")) {
            drawStringWithBackdrop(font, part, x, y, 0xFFFFFFFF);
            y += font.FONT_HEIGHT;
        }
        y += font.FONT_HEIGHT;
        drawStringWithBackdrop(
            font,
            Chat.translatable("gui.minopp.play.start_hint")
                .getFormattedText(),
            x,
            y,
            0xFF00DD55);
        y += font.FONT_HEIGHT;
        drawStringWithBackdrop(
            font,
            Chat.translatable(
                "gui.minopp.play.seat_info",
                tableEntity.getPlayersList()
                    .size(),
                tableEntity.seatCount(),
                tableEntity.config.effectiveDeckSize())
                .getFormattedText(),
            x,
            y,
            0xFFAAAAAA);
        if (!tableEntity.settlement.isEmpty()) {
            y += font.FONT_HEIGHT + 6;
            drawStringWithBackdrop(
                font,
                Chat.translatable("gui.minopp.settle.title")
                    .getFormattedText(),
                x,
                y,
                0xFFFFD040);
            y += font.FONT_HEIGHT + 2;
            int rank = 1;
            for (BlockEntityMinoTable.Settlement s : tableEntity.settlement) {
                String line;
                if (s.winner()) {
                    line = "\u00a76\u2605 \u00a7f"
                        + Chat.translatable("gui.minopp.settle.winner", s.name(), CardGame.formatPoints(s.gained()))
                            .getFormattedText();
                    if (tableEntity.settleTarget > 0) line += "\u00a77" + Chat
                        .translatable(
                            "gui.minopp.settle.total",
                            CardGame.formatPoints(s.total()),
                            tableEntity.settleTarget)
                        .getFormattedText();
                } else {
                    line = "\u00a77" + (++rank)
                        + ". \u00a7f"
                        + Chat
                            .translatable(
                                "gui.minopp.settle.loser",
                                s.name(),
                                s.cards(),
                                CardGame.formatPoints(s.points()))
                            .getFormattedText();
                }
                drawStringWithBackdrop(font, line, x, y, 0xFFFFFFFF);
                y += font.FONT_HEIGHT;
            }
            if (!tableEntity.matchWinner.isEmpty()) {
                drawStringWithBackdrop(
                    font,
                    Chat.translatable("gui.minopp.settle.match", tableEntity.matchWinner)
                        .getFormattedText(),
                    x,
                    y + 2,
                    0xFFFFD040);
            }
        }
    }

    private void renderGameActive(BlockEntityMinoTable tableEntity) {
        Minecraft mc = Minecraft.getMinecraft();
        CardPlayer cardPlayer = ItemHandCards.getCardPlayer(mc.thePlayer);
        CardGame game = tableEntity.game;
        CardPlayer currentPlayer = game.currentPlayer();
        CardPlayer me = game.deAmputate(cardPlayer);
        if (currentPlayer.equals(cardPlayer) && !game.awaitingCutIn && !game.isTurnTransitioning()) {
            if (game.currentPlayerPhase == CardGame.PlayerActionPhase.DISCARD_HAND) {
                zoomAnimationTarget = 1;
            } else {
                if (zoomAnimationTarget < 1.01) {
                    zoomAnimationTarget = 1.5;
                } else if (zoomAnimationProgress >= 1.5) {
                    zoomAnimationTarget = 1.05;
                }
            }
        } else {
            zoomAnimationTarget = 0;
        }

        if (mc.gameSettings.hideGUI || !ClientConfig.display.enableGameHistoryGUI
            || mc.currentScreen instanceof PlayChoiceScreen
            || mc.currentScreen instanceof DecisionScreen
            || mc.currentScreen instanceof CardDecisionScreen
            || mc.currentScreen instanceof HandOverviewScreen) return;

        FontRenderer font = mc.fontRenderer;
        int lh = font.FONT_HEIGHT;
        ScaledResolution res = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        float hs = Math.max(0.5f, ClientConfig.display.guiScale / 100f);
        GL11.glPushMatrix();
        GL11.glScalef(hs, hs, 1);
        int x = Math.round(ClientConfig.display.guiXPosition / hs),
            y = Math.round(ClientConfig.display.guiYPosition / hs);
        int revealBottom = mc.currentScreen instanceof HandScreen screen ? screen.revealHudBottom()
            : mc.currentScreen == null ? RevealedHandTargets.hudHeight(tableEntity, res.getScaledWidth()) : 0;
        if (revealBottom > 0) y = Math.max(y, Math.round((revealBottom + 12) / hs));
        int wrapAt = Math.max(120, (int) (res.getScaledWidth() / hs) / 2 - x - 8);
        refreshInfo(tableEntity, game, cardPlayer, currentPlayer, me, font, wrapAt);
        int infoBottom = Math.round(
            (mc.currentScreen instanceof HandScreen screen ? screen.controlsTop() : res.getScaledHeight() - 40) / hs);
        for (int i = 0; i < wrappedLines.size(); i++) {
            if (y + lh > infoBottom) break;
            String text = wrappedLines.get(i);
            if (text != null) {
                int color = wrappedColors.get(i);
                drawStringWithBackdrop(
                    font,
                    text,
                    x,
                    y,
                    color == PULSE ? UiDraw.lerpColor(0xFFFFFFFF, 0xFFFFE15A, slowPulse()) : color);
            }
            y += lh;
        }
        for (ListIterator<Pair<ActionMessage, Long>> it = tableEntity.clientMessageList
            .listIterator(tableEntity.clientMessageList.size()); it.hasPrevious();) {
            if (y + lh > infoBottom) break;
            Pair<ActionMessage, Long> entry = it.previous();
            long currentTime = System.currentTimeMillis();
            if (entry.getSecond() - 200 < currentTime) {
                it.remove();
            } else {
                int color = entry.getFirst()
                    .type()
                    .isEphemeral() ? 0x00FF0000 : 0x00AAAAAA;
                int alpha = Mth.clamp((int) (0xFF * (entry.getSecond() - currentTime) / 1000), 0x05, 0xFF);
                for (String part : wrapMessage(font, entry.getFirst(), wrapAt)) {
                    if (y + lh > infoBottom) break;
                    drawStringWithBackdrop(font, part, x, y, alpha << 24 | color);
                    y += lh;
                }
            }
        }
        GL11.glPopMatrix();

        renderCursor(tableEntity, game, cardPlayer, me, currentPlayer, mc, font, lh, res);
    }

    private void refreshInfo(BlockEntityMinoTable tableEntity, CardGame game, CardPlayer cardPlayer,
        CardPlayer currentPlayer, CardPlayer me, FontRenderer font, int wrapAt) {
        refreshInfo(tableEntity, game, cardPlayer, currentPlayer, me, font, wrapAt, false);
    }

    private void refreshInfo(BlockEntityMinoTable tableEntity, CardGame game, CardPlayer cardPlayer,
        CardPlayer currentPlayer, CardPlayer me, FontRenderer font, int wrapAt, boolean compact) {
        PendingDecision decision = game.decisionFor(cardPlayer.uuid);
        int seconds = decision == null ? game.turnSecondsRemaining()
            : (int) Math.max(0, (decision.deadline - System.currentTimeMillis() + 999) / 1000);
        if (infoGame != game || infoState != tableEntity.state
            || wrapAt != infoWrap
            || seconds != infoSeconds
            || compact != infoCompact) {
            infoGame = game;
            infoState = tableEntity.state;
            infoWrap = wrapAt;
            infoSeconds = seconds;
            infoCompact = compact;
            infoLines.clear();
            infoColors.clear();
            buildInfo(tableEntity, game, cardPlayer, currentPlayer, me, font);
            wrappedLines.clear();
            wrappedColors.clear();
            for (int i = 0; i < infoLines.size(); i++) {
                String text = infoLines.get(i);
                if (text == null) {
                    wrappedLines.add(null);
                    wrappedColors.add(0);
                    continue;
                }
                for (String part : font.listFormattedStringToWidth(text, wrapAt)) {
                    wrappedLines.add(part);
                    wrappedColors.add(infoColors.get(i));
                }
            }
        }
    }

    public void renderStatus(BlockEntityMinoTable table, UUID playerId, int x, int y, int width, int height) {
        renderStatus(table, playerId, x, y, width, height, false);
    }

    public int renderFixedStatus(BlockEntityMinoTable table, UUID playerId, int x, int y, int width, int maxHeight) {
        return renderStatus(table, playerId, x, y, width, maxHeight, true);
    }

    private int renderStatus(BlockEntityMinoTable table, UUID playerId, int x, int y, int width, int height,
        boolean compact) {
        if (table == null || table.game == null || width <= 0 || height <= 0) return 0;
        Minecraft mc = Minecraft.getMinecraft();
        CardGame game = table.game;
        CardPlayer me = game.deAmputate(playerId);
        if (me == null) return 0;
        float scale = compact ? 0.9f : 1f;
        refreshInfo(table, game, me, game.currentPlayer(), me, mc.fontRenderer, (int) (width / scale), compact);
        int fullHeight = wrappedLines.size() * mc.fontRenderer.FONT_HEIGHT;
        if (compact && fullHeight > 0) scale = Math.min(scale, height / (float) fullHeight);
        UiDraw.scissor(x - 2, y, width + 4, height);
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0);
        GL11.glScalef(scale, scale, 1);
        int lineY = 0;
        for (int i = 0; i < wrappedLines.size() && (lineY + mc.fontRenderer.FONT_HEIGHT) * scale <= height; i++) {
            String text = wrappedLines.get(i);
            if (text != null) {
                int color = wrappedColors.get(i);
                drawStringWithBackdrop(
                    mc.fontRenderer,
                    text,
                    0,
                    lineY,
                    color == PULSE ? UiDraw.lerpColor(0xFFFFFFFF, 0xFFFFE15A, slowPulse()) : color);
            }
            lineY += mc.fontRenderer.FONT_HEIGHT;
        }
        GL11.glPopMatrix();
        UiDraw.endScissor();
        return Math.min(height, (int) Math.ceil(fullHeight * scale));
    }

    private void renderCursor(BlockEntityMinoTable tableEntity, CardGame game, CardPlayer cardPlayer, CardPlayer me,
        CardPlayer currentPlayer, Minecraft mc, FontRenderer font, int lh, ScaledResolution res) {
        int width = res.getScaledWidth();
        int height = res.getScaledHeight();
        MovingObjectPosition hit = mc.objectMouseOver;
        if (hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
            && mc.theWorld.getBlock(hit.blockX, hit.blockY, hit.blockZ) == Mino.BLOCK_MINO_TABLE
            && currentPlayer.equals(cardPlayer)
            && !(mc.currentScreen instanceof PlayChoiceScreen)
            && !HandScreen.isOpen()) {
            boolean classic = ClientConfig.display.classicInteraction;
            boolean isPass = classic && BlockMinoTable.Client.isCursorHittingPile();
            String cursorMessage = switch (game.currentPlayerPhase) {
                case DISCARD_HAND -> isPass ? Chat.translatable("gui.minopp.play.cursor.pass_draw")
                    .getFormattedText()
                    : Chat.translatable("gui.minopp.play.cursor.play")
                        .getFormattedText();
                case DISCARD_DRAWN, CHAIN, BRING, SPEED, FAST -> isPass
                    ? Chat.translatable("gui.minopp.play.cursor.pass")
                        .getFormattedText()
                    : Chat.translatable("gui.minopp.play.cursor.play")
                        .getFormattedText();
            };
            if (!classic) cursorMessage = Chat.translatable("gui.minopp.play.cursor.open_hand")
                .getFormattedText();
            String shoutMessage = Chat.translatable("gui.minopp.play.cursor.shout")
                .getFormattedText();
            String flexMessage = Chat.translatable("gui.minopp.play.cursor.flex")
                .getFormattedText();
            boolean isShouting = classic && !isPass && me != null && me.hand.size() == 2
                && BlockMinoTable.Client.isShoutModifierHeld();
            boolean isFlexing = classic && !isPass
                && BlockMinoTable.Client.isFlexModifierHeld()
                && me != null
                && me.powerOn
                && tableEntity.config.getBool(GameRules.FLEX_POWER);
            int lines = 1 + (isShouting ? 1 : 0) + (isFlexing ? 1 : 0);
            int msgWidth = Math.max(
                font.getStringWidth(cursorMessage),
                Math.max(
                    isShouting ? font.getStringWidth(shoutMessage) : 0,
                    isFlexing ? font.getStringWidth(flexMessage) : 0));
            int msgHeight = lh * lines;
            UiDraw.roundFrame(
                width / 2 + 8,
                height / 2 - msgHeight / 2 - 3,
                width / 2 + msgWidth + 17,
                height / 2 + msgHeight / 2 + 3,
                3,
                1,
                isPass ? 0xC0FFC21E : 0x60FFFFFF,
                isPass ? 0xC0402A08 : 0xA0101010,
                isPass ? 0xC0281A04 : 0xA0000000);
            int ty = height / 2 - msgHeight / 2;
            GuiDraw.drawString(font, cursorMessage, width / 2 + 12, ty, isPass ? 0xFFFFE15A : 0xFFFFFFDD);
            if (isShouting) GuiDraw.drawString(font, shoutMessage, width / 2 + 12, ty += lh, 0xFFFFFFDD);
            if (isFlexing) GuiDraw.drawString(font, flexMessage, width / 2 + 12, ty + lh, 0xFFFFD040);
        }

        if (TurnDeadMan.isAlarmActive()) {
            if (mc.currentScreen instanceof PlayChoiceScreen || HandScreen.isOpen()) return;
            String deadManMessage = Chat.translatable("gui.minopp.play.cursor.dead_man")
                .getFormattedText();
            int msgWidth = font.getStringWidth(deadManMessage);
            float p = slowPulse();
            int glow = (int) (60 + 120 * p) << 24 | 0xFFC21E;
            GL11.glPushMatrix();
            GL11.glTranslatef((float) (width / 2), (float) (height / 2 + 14), 0);
            UiDraw.roundRect(-msgWidth / 2 - 9, -3, msgWidth / 2 + 9, lh + 5, 7, glow);
            UiDraw
                .roundFrame(-msgWidth / 2 - 7, -1, msgWidth / 2 + 7, lh + 3, 6, 1, 0xFFFFC21E, 0xE0402A08, 0xE0281A04);
            GuiDraw.drawString(font, deadManMessage, -msgWidth / 2, 1, 0xFFFFF2C0);
            GL11.glPopMatrix();
        }
    }

    private static final int PULSE = 0x01000000;
    private Object infoGame, infoState;
    private final List<String> infoLines = new ArrayList<>();
    private final List<Integer> infoColors = new ArrayList<>();

    private int infoWrap;
    private int infoSeconds = -1;
    private boolean infoCompact;
    private final List<String> wrappedLines = new ArrayList<>();
    private final List<Integer> wrappedColors = new ArrayList<>();
    private final Map<ActionMessage, List<String>> wrappedMessages = new WeakHashMap<>();
    private int messageWrap;

    private List<String> wrapMessage(FontRenderer font, ActionMessage message, int wrapAt) {
        if (wrapAt != messageWrap) {
            wrappedMessages.clear();
            messageWrap = wrapAt;
        }
        return wrappedMessages.computeIfAbsent(message, m -> {
            List<String> out = new ArrayList<>(font.listFormattedStringToWidth(m.formattedText(), wrapAt));
            return out;
        });
    }

    /**
     * Width of a hand card on screen, scaled by the personal hand size.
     */
    public static int cardWidth(int screenWidth) {
        return Math.round(Mth.clamp(screenWidth / 9, 40, 60) * Math.max(0.7f, ClientConfig.display.handScale / 100f));
    }

    /**
     * Draws the held hand above a choice screen, with hit coordinates relative to its content area.
     */
    public void renderHandPreview(int left, int width, int height) {
        Minecraft mc = Minecraft.getMinecraft();
        HandScreen.Context context = HandScreen.Context.resolve(mc);
        cardRectCount = 0;
        if (context == null) return;
        GL11.glPushMatrix();
        GL11.glTranslatef(left, 0, 0);
        renderHandRow(
            mc.fontRenderer,
            context.game,
            context.me,
            context.hand,
            ItemHandCards.getClientHandIndex(mc.thePlayer),
            false,
            context.game.players.indexOf(context.me),
            ThemeManager.INSTANCE.selected(),
            width,
            height,
            true);
        GL11.glPopMatrix();
    }

    private void line(String text, int color) {
        infoLines.add(text);
        infoColors.add(color);
    }

    private void spacer() {
        infoLines.add(null);
        infoColors.add(0);
    }

    private void buildInfo(BlockEntityMinoTable tableEntity, CardGame game, CardPlayer cardPlayer,
        CardPlayer currentPlayer, CardPlayer me, FontRenderer font) {
        line(
            Chat.translatable("gui.minopp.play.game_active")
                .getFormattedText(),
            0xFF7090FF);
        if (game.debug) {
            line(
                Chat.translatable(game.debugHold ? "gui.minopp.debug.hold_on" : "gui.minopp.debug.hold_off")
                    .getFormattedText(),
                0xFFFF60FF);
        }
        if (infoSeconds >= 0) {
            line(
                Chat.translatable(
                    game.decisionFor(cardPlayer.uuid) == null ? "gui.minopp.play.turn_time"
                        : "gui.minopp.decision.time",
                    infoSeconds)
                    .getFormattedText(),
                infoSeconds <= 5 ? 0xFFFF7050 : 0xFFFFE070);
        }
        if (me != null && me.eliminated) {
            line(
                Chat.translatable("gui.minopp.play.eliminated")
                    .getFormattedText(),
                0xFFFF5555);
        } else if (game.isTurnTransitioning()) {
            line(
                Chat.translatable("gui.minopp.play.turn_handoff", currentPlayer.name)
                    .getFormattedText(),
                0xFFFFD85A);
        } else if (currentPlayer.equals(cardPlayer)) {
            String key = game.pendingDraw > 0 ? "gui.minopp.play.must_answer"
                : "gui.minopp.play." + game.currentPlayerPhase.name()
                    .toLowerCase();
            line(
                Chat.translatable(key, game.pendingDraw)
                    .getFormattedText(),
                PULSE);
        } else {
            line(
                Chat.translatable("gui.minopp.play.turn_other", currentPlayer.name)
                    .getFormattedText(),
                0xFFAAAAAA);
        }

        IChatComponent auxInfo = Chat
            .translatable("gui.minopp.play.direction." + (game.isAntiClockwise ? "ccw" : "cw"));
        if (game.pendingDraw > 0) {
            auxInfo = auxInfo.appendText(", ")
                .appendSibling(Chat.translatable("gui.minopp.play.draw_accumulate", game.pendingDraw));
        }
        if (game.darkSide) auxInfo.appendText(", ")
            .appendSibling(Chat.translatable("gui.minopp.play.dark_side"));
        line(auxInfo.getFormattedText(), 0xFFAAAAAA);
        if (me != null && tableEntity.config.getBool(GameRules.FLEX_POWER)) {
            line(
                Chat.translatable(me.powerOn ? "gui.minopp.play.power_on" : "gui.minopp.play.power_off")
                    .getFormattedText(),
                me.powerOn ? 0xFF55FF55 : 0xFFFF5555);
        }
        if (game.danceOwner != null) {
            CardPlayer owner = game.deAmputate(game.danceOwner);
            line(
                Chat.translatable("gui.minopp.play.dance_active", owner == null ? "?" : owner.name)
                    .getFormattedText(),
                0xFFFF88FF);
        }
        if (game.balloonHolder != null) {
            CardPlayer holder = game.deAmputate(game.balloonHolder);
            boolean own = me != null && me.uuid.equals(game.balloonHolder);
            line(
                (own ? Chat.translatable("gui.minopp.play.balloon_self")
                    : Chat.translatable("gui.minopp.play.balloon_holder", holder == null ? "?" : holder.name))
                    .getFormattedText(),
                0xFFFF6666);
        }
        if (me != null && game.links.containsKey(me.uuid)) {
            CardPlayer partner = game.deAmputate(game.links.get(me.uuid));
            line(
                Chat.translatable("gui.minopp.play.linked_with", partner == null ? "?" : partner.name)
                    .getFormattedText(),
                0xFF88CCFF);
        }
        if (!game.decisions.isEmpty()) {
            line(
                Chat.translatable("game.minopp.play.waiting_decision")
                    .getFormattedText(),
                0xFFFFAA00);
        }
        if (!infoCompact && me != null && RevealedHandsScreen.available(game, me.uuid)) line(
            Chat.translatable(
                "gui.minopp.reveal.hint",
                GameSettings.getKeyDisplayString(MinoClient.KEY_HAND.getKeyCode()))
                .getFormattedText(),
            0xFF88CCFF);
        if (!infoCompact && me != null) line(
            Chat.translatable(
                "gui.minopp.hand.overview_hint",
                GameSettings.getKeyDisplayString(MinoClient.KEY_HAND.getKeyCode()))
                .getFormattedText(),
            0xFF88CCFF);
        if (!infoCompact) spacer();

        CardFace top = game.topFace();
        IChatComponent topCardInfo = Chat.translatable(
            "gui.minopp.play.top_card",
            top.getDisplayName()
                .getFormattedText());
        if (top.isWild() || game.currentColor != top.color) {
            topCardInfo.appendText(", ")
                .appendSibling(
                    Chat.translatable(
                        "gui.minopp.play.top_card_wild_color",
                        Chat.translatable(game.currentColor.langKey())));
        }
        line(topCardInfo.getFormattedText(), 0xFFFFFFDD);

        StringBuilder counts = new StringBuilder();
        for (CardPlayer p : game.players) {
            if (counts.length() > 0) counts.append("  ");
            boolean cur = p.equals(currentPlayer);
            counts
                .append(
                    cur ? EnumChatFormatting.YELLOW
                        : (p.eliminated ? EnumChatFormatting.DARK_GRAY : EnumChatFormatting.GRAY))
                .append(p.name.length() > 8 ? p.name.substring(0, 8) : p.name)
                .append(':')
                .append(
                    p.eliminated ? "x"
                        : game.hiddenCounts.contains(p.uuid) && !p.equals(cardPlayer) ? "?"
                            : String.valueOf(p.hand.size()));
            if (p.team >= 0) counts.append(Teams.format(p.team))
                .append('[')
                .append(p.team + 1)
                .append(']');
        }
        for (String line : font.listFormattedStringToWidth(counts.toString(), 260)) {
            line(line, 0xFFAAAAAA);
        }
        if (infoCompact) return;
        spacer();

        for (String part : tableEntity.state.message()
            .getFormattedText()
            .split("\n")) {
            line(part, 0xFFFFFFFF);
        }
    }

    private static void drawStringWithBackdrop(FontRenderer font, String text, int x, int y, int color) {
        UiDraw.drawStringWithBackdrop(font, text, x, y, color);
    }

    private boolean renderHandCards(float partialTicks) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen instanceof PlayChoiceScreen || mc.currentScreen instanceof DecisionScreen
            || mc.currentScreen instanceof CardDecisionScreen
            || mc.currentScreen instanceof HandOverviewScreen) {
            cardRectCount = 0;
            return false;
        }
        cardRectCount = 0;
        if (mc.gameSettings.hideGUI) return false;

        FontRenderer font = mc.fontRenderer;
        EntityClientPlayerMP player = mc.thePlayer;
        BlockPos gamePos = ItemHandCards.getHandCardGamePos(player);
        if (gamePos == null) return false;
        BlockEntityMinoTable tableEntity = ItemHandCards.getTable(mc.theWorld, gamePos);
        if (tableEntity == null || tableEntity.game == null) return false;
        CardGame game = tableEntity.game;

        CardPlayer realPlayer = game.deAmputate(PlayerIdentity.of(player));
        if (realPlayer == null || realPlayer.hand.isEmpty()) return false;

        int myPlayerIndex = game.players.indexOf(realPlayer);
        boolean isMyTurn = myPlayerIndex == game.currentPlayerIndex && !game.awaitingCutIn
            && !game.isTurnTransitioning();
        final int CARD_V_SPACING = realPlayer.hand.size() > 20 ? 12 : 20;
        final int CARD_WIDTH = (int) (100.0 * Mth.lerp(zoomAnimationProgress, 0.93, 1.0));
        final int CARD_HEIGHT = (int) (CARD_WIDTH * 8.9 / 5.6);
        String theme = ThemeManager.INSTANCE.selected();

        List<Card> hand = HandScreen.visibleHand(game, realPlayer);
        int clientHandIndex = Mth.clamp(ItemHandCards.getClientHandIndex(player), 0, hand.size() - 1);
        keepOnly(handCardCurrentXOff.keySet(), hand);

        ScaledResolution res = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        int width = res.getScaledWidth();
        int height = res.getScaledHeight();
        cardRectCount = 0;
        if (!ClientConfig.display.classicInteraction) {
            renderHandRow(
                font,
                game,
                realPlayer,
                hand,
                clientHandIndex,
                isMyTurn,
                myPlayerIndex,
                theme,
                width,
                height,
                false);
            drawDebugDraws(game, realPlayer, theme, width, height);
            drawCallouts(font, game, realPlayer, width, height);
            drawTray(font, game, realPlayer, tableEntity.config.getBool(GameRules.COINS), width, height);
            return true;
        }
        rowExtent = null;
        int[] shownIdx = window(hand.size(), clientHandIndex, 24, false);
        List<Card> shown = stackHand;
        shown.clear();
        int shownSel = 0;
        for (int k = 0; k < shownIdx.length; k++) {
            shown.add(hand.get(shownIdx[k]));
            if (shownIdx[k] == clientHandIndex) shownSel = k;
        }
        lastPage = shownIdx.length;
        int handSize = shown.size();
        int selectedCardYRaw = height - ((CARD_HEIGHT / 2) + CARD_V_SPACING * (handSize - shownSel));
        int cardDrawOffset = selectedCardYRaw < 20 ? 20 - selectedCardYRaw : 0;
        Random cardRandom = new Random(handSize);
        GL11.glEnable(GL11.GL_BLEND);
        if (stackXs.length < handSize) {
            stackXs = new int[handSize];
            stackYs = new int[handSize];
        }
        int[] xs = stackXs, ys = stackYs;
        for (int i = 0; i < handSize; i++) {
            Card card = shown.get(i);
            int targetXOff = (i == shownSel ? -30 : 0) + cardRandom.nextInt(7) - 3;
            float currentXOff = handCardCurrentXOff.getOrDefault(card.uid, CARD_WIDTH + 10);
            xs[i] = width - 10 - CARD_WIDTH + (int) currentXOff;
            handCardCurrentXOff.put(card.uid, (float) Mth.lerp(8 * 0.05 * partialTicks, currentXOff, targetXOff));
            ys[i] = height - ((CARD_HEIGHT / 2) + CARD_V_SPACING * (handSize - i)) + cardDrawOffset;
        }
        addRect(shownIdx[shownSel], xs[shownSel], ys[shownSel], CARD_WIDTH, CARD_HEIGHT);
        for (int i = handSize - 1; i >= 0; i--) {
            if (i != shownSel) addRect(shownIdx[i], xs[i], ys[i], CARD_WIDTH, CARD_HEIGHT);
        }
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < handSize; i++) {
                boolean selected = i == shownSel;
                if (pass == 0 ? selected : !selected) continue;
                Card card = shown.get(i);
                CardFace face = game.face(card);
                int x = xs[i], y = ys[i];
                if (selected && isMyTurn) {
                    String cardName = face.getDisplayName()
                        .getFormattedText();
                    GuiDraw.drawString(font, cardName, x - font.getStringWidth(cardName) - 10, y + 10, 0xFFFFFFDD);
                }
                if (selected) {
                    UiDraw.roundRect(
                        x + 3,
                        y + 3,
                        x + CARD_WIDTH + 3,
                        y + CARD_HEIGHT + 3,
                        Math.max(1, CARD_WIDTH * 3 / 32),
                        0x60000000);
                }
                if (isMyTurn && playable(game, realPlayer, card)) {
                    int rim = 0xA0 + (int) (0x5F * slowPulse());
                    UiDraw.roundRect(
                        x - 2,
                        y - 2,
                        x + CARD_WIDTH + 2,
                        y + CARD_HEIGHT + 2,
                        Math.max(1, CARD_WIDTH * 3 / 32) + 2,
                        (rim << 24) | 0xFFD43A);
                }
                CardRenderer.drawFace2D(face, theme, x, y, CARD_WIDTH, CARD_HEIGHT);
                if (!selected) {
                    int mini = Math.max(8, CARD_V_SPACING - 4);
                    CardRenderer.drawCornerSymbol(face, theme, x + 3, y + 2, mini);
                }

                boolean playable = isMyTurn && playable(game, realPlayer, card);
                float shadowAlpha = !isMyTurn ? 0.5f : (playable ? 0f : 0.3f);
                if (shadowAlpha > 0) {
                    int corner = Math.max(1, CARD_WIDTH * 3 / 32);
                    UiDraw.roundRect(
                        x,
                        y,
                        x + CARD_WIDTH,
                        y + CARD_HEIGHT,
                        corner,
                        0x222222 | ((int) (0xFF * shadowAlpha) << 24));
                }
                if (game.awaitingCutIn && game.currentPlayerIndex != myPlayerIndex
                    && playable(game, realPlayer, card)) {
                    float pulse = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 300.0));
                    int highlightAlpha = (int) (0x90 * pulse);
                    UiDraw.roundRect(
                        x - 2,
                        y - 2,
                        x + CARD_WIDTH + 2,
                        y + CARD_HEIGHT + 2,
                        Math.max(1, CARD_WIDTH * 3 / 32) + 2,
                        (highlightAlpha << 24) | 0xFFD700);
                }
            }
        }
        drawDebugDraws(game, realPlayer, theme, width, height);
        drawCallouts(font, game, realPlayer, width, height);
        drawTray(font, game, realPlayer, tableEntity.config.getBool(GameRules.COINS), width, height);
        GL11.glDisable(GL11.GL_BLEND);
        return true;
    }

    /**
     * Card hit areas of the last frame, topmost first: {index, centerX, centerY, angle (rad), w, h}.
     */
    private static final List<float[]> cardRects = new ArrayList<>();
    private static int cardRectCount;
    private final List<Card> rowHand = new ArrayList<>(), stackHand = new ArrayList<>(), freshCards = new ArrayList<>();
    private float[] rowXs = new float[0], rowYs = new float[0], rowAngles = new float[0];
    private boolean[] rowPlayable = new boolean[0];
    private int[] rowWindow = new int[0], stackWindow = new int[0];
    private int[] stackXs = new int[0], stackYs = new int[0];
    private UUID rowPlayer;
    private float rowRaise = 0;
    private final Int2FloatMap rowLift = new Int2FloatOpenHashMap();
    private final Int2ObjectMap<float[]> rowLast = new Int2ObjectOpenHashMap<>();
    private final Int2LongMap rowEnter = new Int2LongOpenHashMap();
    private final List<Object[]> flyers = new ArrayList<>();
    private Object rowGame;
    private static final int FLY_MS = 380, DRAW_MS = 1000;
    private static final FloatBuffer SHEAR = BufferUtils.createFloatBuffer(16);
    private long lastRowNanos = System.nanoTime();

    private static void addRect(int index, float x, float y, float w, float h) {
        addCardRect(index, x + w / 2, y + h / 2, 0, w, h);
    }

    private static void addCardRect(int index, float x, float y, float angle, float width, float height) {
        if (cardRectCount == cardRects.size()) cardRects.add(new float[6]);
        float[] rect = cardRects.get(cardRectCount++);
        rect[0] = index;
        rect[1] = x;
        rect[2] = y;
        rect[3] = angle;
        rect[4] = width;
        rect[5] = height;
    }

    public void clearHand() {
        rowGame = null;
        rowPlayer = null;
        playableFor = null;
        playableCache.clear();
        rowKnown.clear();
        rowLast.clear();
        rowEnter.clear();
        rowLift.clear();
        rowHand.clear();
        stackHand.clear();
        freshCards.clear();
        handCardCurrentXOff.clear();
        flyers.clear();
        ghosts.clear();
        callouts.clear();
        rowExtent = null;
        cardRectCount = 0;
    }

    public static int hitTest(int mouseX, int mouseY) {
        for (int i = 0; i < cardRectCount; i++) {
            float[] r = cardRects.get(i);
            double dx = mouseX - r[1], dy = mouseY - r[2];
            double cos = Math.cos(-r[3]), sin = Math.sin(-r[3]);
            double lx = dx * cos - dy * sin, ly = dx * sin + dy * cos;
            if (Math.abs(lx) <= r[4] / 2 && Math.abs(ly) <= r[5] / 2) return (int) r[0];
        }
        return -1;
    }

    private static int lastPage = 15;
    private static float[] rowExtent;

    /**
     * {left, right, top} of the fanned hand last frame, or null when the hand is not laid out as a fan.
     */
    public static float[] rowExtent() {
        return rowExtent;
    }

    private final IntSet rowKnown = new IntOpenHashSet();
    private final List<Object[]> ghosts = new ArrayList<>();
    private Object ghostGame;
    private int ghostSeq;

    /**
     * How many cards the hand shows at once; paging keys jump by this much.
     */
    public static int pageSize() {
        return Math.max(1, lastPage);
    }

    private int rowStart, stackStart;

    /**
     * Turns the carousel itself by one card, so the wheel spins the hand instead of walking the selection.
     */
    public static void turnCarousel(int dir) {
        INSTANCE.rowStart += dir;
        INSTANCE.stackStart += dir;
    }

    // a carousel window of the hand that wraps around both ends; it only turns when the selection leaves it (keys,
    // wheel, paging), so pointing at a visible card never moves the cards under the cursor
    private int[] window(int total, int selected, int fit, boolean row) {
        int count = Math.min(total, fit);
        int[] out = row ? rowWindow : stackWindow;
        if (out.length != count) {
            out = new int[count];
            if (row) rowWindow = out;
            else stackWindow = out;
        }
        if (total <= fit) {
            for (int i = 0; i < total; i++) out[i] = i;
            return out;
        }
        int start = Math.floorMod(row ? rowStart : stackStart, total);
        int d = Math.floorMod(selected - start, total);
        if (d >= fit) {
            int ahead = d - (fit - 1), behind = total - d;
            start = ahead <= behind ? Math.floorMod(selected - fit + 1, total) : selected;
        }
        if (row) rowStart = start;
        else stackStart = start;
        for (int i = 0; i < fit; i++) out[i] = Math.floorMod(start + i, total);
        return out;
    }

    private Object callGame;
    private int callTop, callHand, callMove, callDebug;
    private final List<Object[]> callouts = new ArrayList<>();
    private static final ResourceLocation SKIP_SIGN = Mino.id("textures/fx/skip.png");

    private static final ResourceLocation COIN_MERCY = Mino.id("textures/fx/coin_mercy.png"),
        COIN_NO_MERCY = Mino.id("textures/fx/coin_no_mercy.png");
    private static int[] coinRect;
    private Object coinGame;
    private boolean coinSide, coinSpent;
    private int coinUseSeqSeen;
    private long coinFlipAt, coinUseAt;

    /**
     * {x, y, size} of the coin last frame, or null when there is none.
     */
    public static int[] coinRect() {
        return coinRect;
    }

    // the bottom right corner holds the coin and the last die rolled, side by side; both shrink when they share it
    private void drawTray(FontRenderer font, CardGame game, CardPlayer me, boolean coins, int width, int height) {
        boolean dice = diceVisible(game);
        boolean coin = coins && me != null;
        int size = dice && coin ? 24 : 30;
        drawCoin(font, game, me, coins, width, height, size);
        if (dice) drawDiceBadge(font, coin ? width - size - 10 - 8 : width, height, size);
    }

    private Long diceGame;
    private int diceSeqSeen = -1, diceSides, diceResult;
    private long diceAt;

    private static final long DICE_LANDS_MS = 1800, DICE_SHOWN_MS = 6000;

    private boolean diceVisible(CardGame game) {
        long now = System.currentTimeMillis();
        if (!Objects.equals(diceGame, game.id)) {
            diceGame = game.id;
            diceSeqSeen = game.diceSeq;
            diceAt = 0;
        }
        if (game.diceSeq != diceSeqSeen) {
            diceSeqSeen = game.diceSeq;
            diceAt = now;
            diceSides = game.diceSides;
            diceResult = game.diceResult;
        }
        // waits for the die on the table to land, so the corner never gives the roll away
        return diceAt > 0 && now - diceAt > DICE_LANDS_MS && now - diceAt < DICE_LANDS_MS + DICE_SHOWN_MS;
    }

    private void drawDiceBadge(FontRenderer font, int right, int height, int size) {
        long age = System.currentTimeMillis() - diceAt - DICE_LANDS_MS;
        float in = Math.min(1f, age / 250f), out = Math.min(1f, (DICE_SHOWN_MS - age) / 500f);
        float scale = (1 + 0.25f * (float) Math.sin(Math.min(1f, in) * Math.PI)) * Math.max(0f, out);
        int x = right - size - 10, y = height - size - 26;
        float cx = x + size / 2f, cy = y + size / 2f;
        if (scale > 0.02f) Dice.drawBadge(diceSides, diceResult, cx, cy, size * scale, 1f);
        if (scale > 0.05f) {
            String label = "D" + diceSides;
            drawStringWithBackdrop(font, label, (int) cx - font.getStringWidth(label) / 2, y + size + 3, 0xFFE8E8E8);
        }
    }

    private void drawCoin(FontRenderer font, CardGame game, CardPlayer me, boolean enabled, int width, int height,
        int size) {
        coinRect = null;
        if (!enabled || me == null) return;
        long now = System.currentTimeMillis();
        if (!Objects.equals(coinGame, game.id)) {
            coinGame = game.id;
            coinSide = me.coinNoMercy;
            coinSpent = me.coinUsed;
            coinUseSeqSeen = me.coinUseSeq;
        }
        if (me.coinNoMercy != coinSide) {
            coinSide = me.coinNoMercy;
            coinFlipAt = now;
        }
        if (me.coinUsed && (!coinSpent || coinUseSeqSeen != me.coinUseSeq)) coinUseAt = now;
        coinSpent = me.coinUsed;
        coinUseSeqSeen = me.coinUseSeq;
        boolean spent = me.coinUsed && !game.isDebugger(me);
        int x = width - size - 10, y = height - size - 26;
        coinRect = new int[] { x, y, size };
        float flipT = Math.min(1f, (now - coinFlipAt) / 350f), useT = Math.min(1f, (now - coinUseAt) / 900f);
        float sx = flipT < 1 ? (float) Math.abs(Math.cos(flipT * Math.PI)) : 1;
        float scale = 1;
        if (useT < 1) {
            sx = (float) Math.abs(Math.cos(useT * Math.PI * 6));
            scale = 1 + 0.45f * (float) Math.sin(useT * Math.PI);
        }
        float cx = x + size / 2f, cy = y + size / 2f;
        GL11.glEnable(GL11.GL_BLEND);
        if (me.coinArmed) {
            int a = 0x80 + (int) (0x7F * slowPulse());
            UiDraw.ring(cx, cy, size / 2f + 1, size / 2f + 4, (a << 24) | 0xFF3020);
        }
        if (useT < 1) {
            float r = size / 2f + useT * 26;
            UiDraw.ring(cx, cy, r - 2, r, ((int) ((1 - useT) * 220) << 24) | 0xFFE070);
        }
        GL11.glPushMatrix();
        GL11.glTranslatef(cx, cy, 0);
        GL11.glScalef(scale * Math.max(0.06f, sx), scale, 1);
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(me.coinNoMercy ? COIN_NO_MERCY : COIN_MERCY);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        if (spent && useT >= 1) GL11.glColor4f(0.45f, 0.45f, 0.45f, 0.8f);
        else GL11.glColor4f(1, 1, 1, 1);
        GuiDraw.blitBound(-size / 2f, -size / 2f, size, size, 0, 0, 1, 1, 1, 1);
        GL11.glPopMatrix();
        GL11.glColor4f(1, 1, 1, 1);
        String label = Chat
            .translatable(
                spent ? "gui.minopp.coin.spent_label"
                    : me.coinNoMercy ? "gui.minopp.coin.no_mercy" : "gui.minopp.coin.mercy")
            .getFormattedText();
        int lw = font.getStringWidth(label);
        drawStringWithBackdrop(
            font,
            label,
            Math.min(width - lw - 4, (int) cx - lw / 2),
            y + size + 3,
            spent ? 0xFF909090 : me.coinNoMercy ? 0xFFFF6050 : 0xFFFFD860);
    }

    private void drawCallouts(FontRenderer font, CardGame game, CardPlayer me, int width, int height) {
        long now = System.currentTimeMillis();
        int top = game.topCard == null ? -1 : game.topCard.uid;
        int size = me.hand.size();
        if (!Objects.equals(callGame, game.id)) {
            callGame = game.id;
            callTop = top;
            callHand = size;
            callMove = game.handMoveCounter;
            callDebug = game.debugDrawSeq;
        }
        if (top != callTop && game.topCard != null && (game.debug || !me.uuid.equals(game.topCard.owner))) {
            CardFace face = game.topFace();
            if ((TableFx.isSkip(face.type().id) || face.type().matchKey.equals("skip")) && TableFx.skippedSeats(game)
                .contains(me.seat)) {
                callouts.add(new Object[] { null, now });
            }
        }
        int gained = game.handMoveCounter == callMove ? size - callHand : 0;
        if (game.isDebugger(me)) gained = game.debugDrawSeq - callDebug;
        if (gained > 0) callouts.add(new Object[] { "+" + gained, now });
        callTop = top;
        callHand = size;
        callMove = game.handMoveCounter;
        callDebug = game.debugDrawSeq;

        callouts.removeIf(c -> now - (Long) c[1] > 1200);
        float cx = width / 2f, cy = height - Math.min(70, height * 0.2f);
        for (Object[] c : callouts) {
            float t = (now - (Long) c[1]) / 1200f;
            float u = Math.min(1f, t / 0.22f), c1 = 1.70158f * 1.5f, v = u - 1;
            float pop = 1 + (c1 + 1) * v * v * v + c1 * v * v;
            float alpha = t < 0.75f ? 1f : Math.max(0f, 1f - (t - 0.75f) / 0.25f);
            GL11.glPushMatrix();
            GL11.glTranslatef(cx, cy - t * 14, 0);
            GL11.glScalef(pop, pop, 1);
            if (c[0] == null) {
                GL11.glRotatef((float) Math.sin(t * Math.PI * 8) * 10 * (1 - t), 0, 0, 1);
                GL11.glEnable(GL11.GL_BLEND);
                Minecraft.getMinecraft()
                    .getTextureManager()
                    .bindTexture(SKIP_SIGN);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
                GL11.glColor4f(1, 1, 1, alpha);
                GuiDraw.blitBound(-40, -40, 80, 80, 0, 0, 1, 1, 1, 1);
            } else {
                String text = (String) c[0];
                GL11.glScalef(4, 4, 1);
                int w = font.getStringWidth(text);
                int a = Math.max(8, (int) (alpha * 255)) << 24;
                font.drawString(text, -w / 2 + 1, -4 + 1, a | 0x2A1000);
                font.drawString(text, -w / 2, -4, a | 0xFFFFFF);
            }
            GL11.glPopMatrix();
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    private void drawDebugDraws(CardGame game, CardPlayer me, String theme, int width, int height) {
        long now = System.currentTimeMillis();
        if (!Objects.equals(ghostGame, game.id)) {
            ghostGame = game.id;
            ghostSeq = game.debugDrawSeq;
        }
        if (game.debug && game.isDebugger(me) && game.debugDrawSeq != ghostSeq) {
            int fresh = Math.min(game.debugDrawn.size(), Math.max(0, game.debugDrawSeq - ghostSeq));
            for (int k = 0; k < fresh; k++) {
                Card c = game.debugDrawn.get(game.debugDrawn.size() - fresh + k);
                ghosts.add(new Object[] { game.face(c), now + k * 120L, k - (fresh - 1) / 2f, c });
            }
        }
        ghostSeq = game.debugDrawSeq;
        ghosts.removeIf(g -> now - (Long) g[1] > DRAW_MS);
        int cw = cardWidth(width), ch = Math.round(cw * 8.9f / 5.6f);
        GL11.glEnable(GL11.GL_BLEND);
        for (Object[] g : ghosts) {
            float u = (now - (Long) g[1]) / (float) DRAW_MS;
            drawDrawnCard(
                game,
                (CardFace) g[0],
                (Card) g[3],
                theme,
                width * 0.5f + (Float) g[2] * cw * 0.7f,
                height - ch * 0.75f,
                (Float) g[2] * 0.1f,
                cw,
                ch,
                u,
                width,
                height,
                true);
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    private void renderHandRow(FontRenderer font, CardGame game, CardPlayer me, List<Card> fullHand, int selectedFull,
        boolean isMyTurn, int myPlayerIndex, String theme, int width, int height, boolean preview) {
        if (!Objects.equals(rowGame, game.id) || !Objects.equals(rowPlayer, me.uuid)) {
            clearHand();
            rowGame = game.id;
            rowPlayer = me.uuid;
            for (Card card : fullHand) rowKnown.add(card.uid);
        }
        int cwFit = cardWidth(width);
        int rowFit = Math.max(cwFit, Math.min(width - (preview ? 24 : 150), (int) (width * (preview ? 0.9 : 0.62))));
        int fit = Math.max(3, (int) ((rowFit - cwFit) / (cwFit * 0.34f)) + 1);
        int[] shownIdx = window(fullHand.size(), selectedFull, fit, true);
        lastPage = shownIdx.length;
        List<Card> hand = rowHand;
        hand.clear();
        int selectedIndex = -1;
        for (int k = 0; k < shownIdx.length; k++) {
            hand.add(fullHand.get(shownIdx[k]));
            if (shownIdx[k] == selectedFull) selectedIndex = k;
        }
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastRowNanos) / 1e9f);
        lastRowNanos = now;
        float ease = 1 - (float) Math.exp(-dt * 14);
        boolean interactive = !preview && HandScreen.isOpen();
        if (preview) rowRaise = 0;
        rowRaise += ((interactive ? 1 : 0) - rowRaise) * ease;
        keepOnly(rowLift.keySet(), hand);

        int n = hand.size();
        int cw = cardWidth(width);
        int ch = Math.round(cw * 8.9f / 5.6f);
        int corner = Math.max(1, cw * 3 / 32);
        int maxRow = rowFit;
        float step = n <= 1 ? 0 : Math.min(cw * 0.62f, (maxRow - cw) / (float) (n - 1));
        float radius = ch * 4.2f;
        float anglePer = n <= 1 ? 0 : Math.min(step / radius, (float) Math.toRadians(40) / (n - 1));
        float yRest = height + ch * 0.12f;
        float yUp = height - ch * 0.5f - 8;
        float cy = yRest + (yUp - yRest) * rowRaise;
        float px = width / 2f, py = cy + radius;

        if (rowXs.length < n) {
            int capacity = Math.max(n, rowXs.length * 2 + 8);
            rowXs = Arrays.copyOf(rowXs, capacity);
            rowYs = Arrays.copyOf(rowYs, capacity);
            rowAngles = Arrays.copyOf(rowAngles, capacity);
            rowPlayable = Arrays.copyOf(rowPlayable, capacity);
        }
        float[] cxs = rowXs, cys = rowYs, angs = rowAngles;
        boolean[] playables = rowPlayable;
        for (int i = 0; i < n; i++) {
            Card card = hand.get(i);
            playables[i] = isMyTurn && playable(game, me, card);
            float target = i == selectedIndex ? (interactive ? 26 : 10) : (playables[i] ? 5 : 0);
            float lift = rowLift.get(card.uid);
            lift += (target - lift) * ease;
            rowLift.put(card.uid, lift);
            float ang = (i - (n - 1) / 2f) * anglePer;
            float r = radius + lift;
            angs[i] = ang;
            cxs[i] = px + (float) Math.sin(ang) * r;
            cys[i] = py - (float) Math.cos(ang) * r;
        }

        long nowMs = System.currentTimeMillis();
        boolean handChanged = rowKnown.size() != fullHand.size();
        if (!handChanged) for (Card card : fullHand) {
            if (!rowKnown.contains(card.uid)) {
                handChanged = true;
                break;
            }
        }
        if (handChanged) {
            uidScratch.clear();
            freshCards.clear();
            for (Card card : fullHand) {
                uidScratch.add(card.uid);
                if (!rowKnown.contains(card.uid)) freshCards.add(card);
            }
            for (Int2ObjectMap.Entry<float[]> entry : Int2ObjectMaps.fastIterable(rowLast)) {
                int uid = entry.getIntKey();
                if (!uidScratch.contains(uid) && game.topCard != null && game.topCard.uid == uid) {
                    flyers.add(
                        new Object[] { game.face(game.topCard), theme, entry.getValue()
                            .clone(), nowMs });
                }
            }
            // Animate small draws individually; show swapped hands immediately.
            if (freshCards.size() <= 8 && !game.isDebugger(me)) {
                for (int k = 0; k < freshCards.size(); k++) rowEnter.put(freshCards.get(k).uid, nowMs + 140L * k);
            }
            rowKnown.retainAll(uidScratch);
            rowKnown.addAll(uidScratch);
        }
        keepOnly(rowLast.keySet(), hand);
        for (int i = 0; i < n; i++) {
            float[] position = rowLast.computeIfAbsent(hand.get(i).uid, key -> new float[5]);
            position[0] = cxs[i];
            position[1] = cys[i];
            position[2] = angs[i];
            position[3] = cw;
            position[4] = ch;
        }
        rowEnter.values()
            .removeIf((long time) -> nowMs - time > DRAW_MS);

        GL11.glEnable(GL11.GL_BLEND);
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < n; i++) {
                boolean selected = i == selectedIndex;
                if (pass == 0 ? selected : !selected) continue;
                Card card = hand.get(i);
                if (rowEnter.containsKey(card.uid)) continue;
                CardFace face = game.face(card);
                boolean playable = playables[i];
                GL11.glPushMatrix();
                GL11.glTranslatef(cxs[i], cys[i], 0);
                GL11.glRotatef((float) Math.toDegrees(angs[i]), 0, 0, 1);
                if (selected) {
                    float pop = 1f + 0.12f * Math.max(0f, Math.min(1f, rowLift.get(card.uid) / 26f));
                    GL11.glScalef(pop, pop, 1);
                }
                GL11.glTranslatef(-cw / 2f, -ch / 2f, 0);
                if (selected) UiDraw.roundRect(2, 3, cw + 2, ch + 3, corner, 0x60000000);
                if (game.awaitingCutIn && game.currentPlayerIndex != myPlayerIndex && playable(game, me, card)) {
                    int glow = 0x60 + (int) (0x9F * slowPulse());
                    UiDraw.roundRect(-3, -3, cw + 3, ch + 3, corner + 3, (glow << 24) | 0xFFD700);
                }
                if (playable) {
                    int rim = 0xA0 + (int) (0x5F * slowPulse());
                    UiDraw.roundRect(-2, -2, cw + 2, ch + 2, corner + 2, (rim << 24) | 0xFFD43A);
                }
                CardRenderer.drawFace2D(face, theme, 0, 0, cw, ch);
                float shade = !isMyTurn ? 0.35f : (playable ? 0f : 0.45f);
                if (selected && interactive) shade *= 0.5f;
                if (shade > 0) UiDraw.roundRect(0, 0, cw, ch, corner, 0x222222 | ((int) (0xFF * shade) << 24));
                GL11.glPopMatrix();
            }
        }

        drawFlyers(width, height, nowMs);
        for (int i = 0; i < n; i++) {
            int uid = hand.get(i).uid;
            if (!rowEnter.containsKey(uid)) continue;
            long enter = rowEnter.get(uid);
            drawDrawnCard(
                game,
                game.face(hand.get(i)),
                hand.get(i),
                theme,
                cxs[i],
                cys[i],
                angs[i],
                cw,
                ch,
                (nowMs - enter) / (float) DRAW_MS,
                width,
                height,
                false);
        }

        if (selectedIndex >= 0 && selectedIndex < n && interactive) {
            String name = game.face(hand.get(selectedIndex))
                .getDisplayName()
                .getFormattedText();
            float a = angs[selectedIndex];
            int nw = font.getStringWidth(name);
            int nx = Math.round(cxs[selectedIndex] + (float) Math.sin(a) * (ch / 2f + 8));
            int ny = Math.round(cys[selectedIndex] - (float) Math.cos(a) * (ch / 2f + 8)) - 6;
            nx = Mth.clamp(nx, nw / 2 + 6, width - nw / 2 - 6);
            UiDraw.roundRect(nx - nw / 2 - 4, ny - 2, nx + nw / 2 + 4, ny + 10, 3, 0xA0000000);
            font.drawStringWithShadow(name, nx - nw / 2, ny, 0xFFFFFFFF);
        }
        GL11.glDisable(GL11.GL_BLEND);

        float left = Float.MAX_VALUE, right = -Float.MAX_VALUE, top = Float.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            left = Math.min(left, cxs[i] - cw / 2f);
            right = Math.max(right, cxs[i] + cw / 2f);
            top = Math.min(top, cys[i] - ch / 2f);
        }
        rowExtent = n == 0 ? null : new float[] { left, right, top };

        if (selectedIndex >= 0 && selectedIndex < n) {
            addCardRect(shownIdx[selectedIndex], cxs[selectedIndex], cys[selectedIndex], angs[selectedIndex], cw, ch);
        }
        for (int i = n - 1; i >= 0; i--) {
            if (i != selectedIndex) addCardRect(shownIdx[i], cxs[i], cys[i], angs[i], cw, ch);
        }
    }

    private void drawDrawnCard(CardGame game, CardFace face, Card card, String theme, float sx, float sy, float sang,
        float cw, float ch, float u, int width, int height, boolean dissolve) {
        if (u < 0 || u >= 1) return;
        float[] from = BlockEntityMinoTableRenderer.deckOnScreen();
        float fx = from == null ? width * 0.5f : from[0], fy = from == null ? height * 0.25f : from[1];
        float mx = width * 0.5f, my = height * 0.42f;
        float x, y, scale, ang, fade = 1;
        if (u < 0.45f) {
            float k = easeOutCubic(u / 0.45f);
            x = fx + (mx - fx) * k;
            y = fy + (my - fy) * k - (float) Math.sin(k * Math.PI) * 30;
            scale = 0.4f + 0.75f * k;
            ang = (1 - k) * -0.9f;
        } else if (u < 0.6f) {
            x = mx;
            y = my;
            scale = 1.15f;
            ang = 0;
        } else {
            float k = (u - 0.6f) / 0.4f;
            k = k < 0.5f ? 4 * k * k * k : 1 - (float) Math.pow(-2 * k + 2, 3) / 2;
            x = mx + (sx - mx) * k;
            y = my + (sy - my) * k;
            scale = 1.15f - 0.15f * k;
            ang = sang * k;
            if (dissolve) {
                scale *= 1 - k;
                fade = 1 - k;
            }
        }
        float flip = Math.min(1f, u / 0.5f);
        float turn = (float) Math.abs(Math.cos(flip * Math.PI));
        float bend = (float) Math.sin(flip * Math.PI) * 0.35f;
        if (scale <= 0.02f) return;
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0);
        GL11.glRotatef((float) Math.toDegrees(ang), 0, 0, 1);
        GL11.glScalef(scale * Math.max(0.05f, turn), scale, 1);
        SHEAR.clear();
        for (int i = 0; i < 16; i++) SHEAR.put(i == 1 ? bend : i % 5 == 0 ? 1 : 0);
        SHEAR.flip();
        GL11.glMultMatrix(SHEAR);
        GL11.glTranslatef(-cw / 2f, -ch / 2f, 0);
        if (flip >= 0.5f) CardRenderer.drawFace2D(face, theme, 0, 0, cw, ch);
        else if (card != null) CardRenderer.drawCardBack2D(card, game.darkSide, theme, 0, 0, cw, ch);
        else CardRenderer.drawBack2D(theme, game.darkSide, 0, 0, cw, ch);
        if (fade < 1) {
            int a = (int) ((1 - fade) * 200);
            UiDraw.roundRect(0, 0, (int) cw, (int) ch, Math.max(1, (int) cw * 3 / 32), (a << 24) | 0xFFFFFF);
        }
        GL11.glPopMatrix();
    }

    private void drawFlyers(int width, int height, long nowMs) {
        flyers.removeIf(f -> nowMs - (Long) f[3] > FLY_MS + 220);
        float tx = width * 0.5f, ty = height * 0.36f;
        for (Object[] f : flyers) {
            float[] from = (float[]) f[2];
            float raw = (nowMs - (Long) f[3]) / (float) FLY_MS;
            float k = easeOutCubic(Math.min(1f, raw));
            float x = from[0] + (tx - from[0]) * k,
                y = from[1] + (ty - from[1]) * k - (float) Math.sin(k * Math.PI) * 24;
            float scale = 1f - 0.25f * k;
            float alpha = raw < 0.7f ? 1f : Math.max(0f, 1f - (raw - 0.7f) / 0.5f);
            float cw = from[3], ch = from[4];
            if (alpha > 0.01f) {
                GL11.glPushMatrix();
                GL11.glTranslatef(x, y, 0);
                GL11.glRotatef((float) Math.toDegrees(from[2] * (1 - k)) + k * 8, 0, 0, 1);
                GL11.glScalef(scale, scale, 1);
                GL11.glTranslatef(-cw / 2f, -ch / 2f, 0);
                GL11.glColor4f(1, 1, 1, alpha);
                CardRenderer.drawFace2D((CardFace) f[0], (String) f[1], 0, 0, cw, ch);
                GL11.glPopMatrix();
            }
            if (raw > 0.6f) {
                float rk = Math.min(1f, (raw - 0.6f) / 0.6f);
                float r = 20 + rk * 46;
                int a = (int) ((1 - rk) * 200);
                UiDraw.ring(tx, ty, r - 3, r, (a << 24) | 0xFFE070);
            }
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    private static float easeOutCubic(float t) {
        float u = 1 - Math.max(0f, Math.min(1f, t));
        return 1 - u * u * u;
    }

    private void performZoomAnimation(float partialTicks) {
        if (Math.abs(zoomAnimationTarget - zoomAnimationProgress) < 0.01) {
            zoomAnimationProgress = zoomAnimationTarget;
        } else {
            zoomAnimationProgress += (zoomAnimationTarget - zoomAnimationProgress) * 8 * 0.05 * partialTicks;
        }
        MinoClient.globalFovModifier = Mth.lerp(Mth.clamp(zoomAnimationProgress, 0, 1), 1.0, 0.97);
    }

    private static float slowPulse() {
        return (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 1600.0 * Math.PI * 2));
    }

    public static final GameOverlayLayer INSTANCE = new GameOverlayLayer();
}
