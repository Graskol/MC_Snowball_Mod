package com.snowballarena.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.snowballarena.item.ChargeSnowballItem;
import com.snowballarena.registry.ModDimensions;
import com.snowballarena.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.ArrayList;
import java.util.List;

/**
 * Arena HUD overlay:
 * - Minimalist top-right 2-line match status pill during countdown/combat (alive players & remaining map %).
 * - XP-bar-style colored shrinking duration bars with item icons during active combat.
 * - Centered giant pixel-art victory showcase when a match concludes.
 */
public class ArenaHudOverlay implements IGuiOverlay {
    public static final ArenaHudOverlay INSTANCE = new ArenaHudOverlay();

    private record DurationBarEntry(ItemStack icon, int ticksLeft, int maxTicks,
                                    int darkColor, int lightColor, String labelText) {
    }

    private static ItemStack iconExplosive;
    private static ItemStack iconCharge;
    private static ItemStack iconElytra;

    private static final List<DurationBarEntry> cachedBars = new ArrayList<>(4);
    private static int cachedBarsVersion = -1;

    private ArenaHudOverlay() {
    }

    private static void ensureIcons() {
        if (iconExplosive == null) {
            iconExplosive = new ItemStack(ModItems.EXPLOSIVE_SNOWBALL_BUFF.get());
            iconCharge = new ItemStack(ModItems.CHARGE_SNOWBALL.get());
            iconElytra = new ItemStack(ModItems.ARENA_ELYTRA.get());
        }
    }

    public static boolean hasAnyActiveDurationBar() {
        return ClientArenaState.getPhaseOrdinal() == 2 && !collectActiveBars().isEmpty();
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics gg, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) {
            return;
        }
        ResourceKey<Level> dim = mc.level.dimension();
        if (!dim.equals(ModDimensions.ARENA) && !dim.equals(ModDimensions.ARENA_SNOW)) {
            return;
        }

        Font font = mc.font;
        int phase = ClientArenaState.getPhaseOrdinal();

        if (phase == 1 || phase == 2) {
            renderMinimalTopRightStats(gg, font, screenWidth);
        }

        if (phase == 2 && !mc.player.isSpectator()) {
            renderPowerUpDurationBars(gg, font, screenWidth, screenHeight);
            renderCrosshairChargeGauge(gg, font, screenWidth, screenHeight);
        }

        if (phase == 3 && !ClientArenaState.getVictoryWinnerName().isEmpty()) {
            renderCenterVictoryShowcase(gg, font, screenWidth, screenHeight, partialTick);
        }
    }

    private static void renderMinimalTopRightStats(GuiGraphics gg, Font font, int screenWidth) {
        String aliveLine = "§7存活 §a§l" + ClientArenaState.getAlivePlayers() + "§7/" + ClientArenaState.getTotalPlayers();
        String islandLine = "§7空岛 §b§l" + ClientArenaState.getRemainingBlocksPercent() + "%";
        int w = Math.max(font.width(aliveLine), font.width(islandLine)) + 10;
        int h = 26;
        float scale = 0.85F;

        PoseStack pose = gg.pose();
        pose.pushPose();
        pose.translate(screenWidth - 6.0F - w * scale, 6.0F, 0.0F);
        pose.scale(scale, scale, 1.0F);
        gg.fill(0, 0, w, h, 0x88101622);
        drawBorder(gg, 0, 0, w, h, 0xAA45B8FF);
        gg.drawString(font, aliveLine, 5, 4, 0xFFFFFF, true);
        gg.drawString(font, islandLine, 5, 14, 0xFFFFFF, true);
        pose.popPose();
    }

    private static List<DurationBarEntry> collectActiveBars() {
        int ver = ClientArenaState.getClientStateVersion();
        if (cachedBarsVersion == ver) {
            return cachedBars;
        }
        cachedBarsVersion = ver;
        cachedBars.clear();
        ensureIcons();

        int expTicks = ClientArenaState.getExplosiveRemainingTicks();
        if (expTicks > 0) {
            cachedBars.add(new DurationBarEntry(
                    iconExplosive,
                    expTicks, ClientArenaState.getExplosiveMaxTicks(),
                    0xFFD96500, 0xFFFFD23F,
                    String.format("%.1fs", expTicks / 20.0)
            ));
        }

        int chargeVolleyTicks = ClientArenaState.getChargeVolleyRemainingTicks();
        if (chargeVolleyTicks > 0) {
            cachedBars.add(new DurationBarEntry(
                    iconCharge,
                    chargeVolleyTicks, ClientArenaState.getChargeVolleyMaxTicks(),
                    0xFF007FA3, 0xFF5EE8FF,
                    String.format("蓄力 %.1fs", chargeVolleyTicks / 20.0)
            ));
        }

        int elytraTicks = ClientArenaState.getElytraRemainingTicks();
        if (elytraTicks > 0) {
            cachedBars.add(new DurationBarEntry(
                    iconElytra,
                    elytraTicks, ClientArenaState.getElytraMaxTicks(),
                    0xFFB52B91, 0xFFFF88E8,
                    String.format("%.1fs", elytraTicks / 20.0)
            ));
        }

        return cachedBars;
    }

    private static void renderPowerUpDurationBars(GuiGraphics gg, Font font, int screenWidth, int screenHeight) {
        List<DurationBarEntry> bars = collectActiveBars();
        if (bars.isEmpty()) {
            return;
        }

        int barW = 182;
        int barH = 5;
        int barX = screenWidth / 2 - barW / 2;

        for (int i = 0; i < bars.size(); i++) {
            DurationBarEntry entry = bars.get(i);
            int barY = (i == 0) ? (screenHeight - 29) : (screenHeight - 50 - (i - 1) * 16);

            double ratio = Math.max(0.0, Math.min(1.0, entry.ticksLeft() / (double) Math.max(1, entry.maxTicks())));
            int fillW = (int) Math.round(barW * ratio);

            gg.fill(barX - 1, barY - 1, barX + barW + 1, barY + barH + 1, 0xD80A0D14);
            gg.fill(barX, barY, barX + barW, barY + barH, 0xAA1F242D);

            if (fillW > 0) {
                gg.fill(barX, barY, barX + fillW, barY + barH, entry.darkColor());
                gg.fill(barX, barY, barX + fillW, barY + 2, entry.lightColor());
            }

            for (int seg = 1; seg < 10; seg++) {
                int sx = barX + (barW * seg) / 10;
                gg.fill(sx, barY, sx + 1, barY + barH, 0x55000000);
            }

            int iconX = barX - 20;
            int iconY = barY - 5;
            gg.fill(iconX - 1, iconY - 1, iconX + 17, iconY + 17, 0x88101622);
            gg.renderItem(entry.icon(), iconX, iconY);

            gg.drawString(font, entry.labelText(), barX + barW + 5, barY - 1, entry.lightColor(), true);
        }
    }

    private static void renderCrosshairChargeGauge(GuiGraphics gg, Font font, int screenWidth, int screenHeight) {
        if (!ClientForgeEvents.isChargingSnowball() || !ClientArenaState.isChargeVolleyActive()) {
            return;
        }
        int chargeTicks = ClientForgeEvents.getSnowballChargeTicks();
        float progress = ChargeSnowballItem.getChargeProgress(chargeTicks);
        int pellets = ChargeSnowballItem.calculateChargedPelletCount(chargeTicks);

        int cx = screenWidth / 2;
        int barW = 56;
        int barH = 5;
        int bx = cx - barW / 2;
        int by = screenHeight / 2 + 13;

        gg.fill(bx - 1, by - 1, bx + barW + 1, by + barH + 1, 0xD80A0D14);
        gg.fill(bx, by, bx + barW, by + barH, 0xAA1F242D);

        int fillW = (int) Math.round(barW * progress);
        boolean full = progress >= 0.99F;
        int darkColor = full ? 0xFFD98200 : 0xFF0088B8;
        int lightColor = full ? 0xFFFFE45C : 0xFF66EEFF;
        if (fillW > 0) {
            gg.fill(bx, by, bx + fillW, by + barH, darkColor);
            gg.fill(bx, by, bx + fillW, by + 2, lightColor);
        }

        String label = full ? ("§e§l❄ " + pellets + "发 MAX") : ("§b❄ " + pellets + "发");
        gg.drawString(font, label, cx - font.width(label) / 2, by + 7, lightColor, true);
    }

    private static void renderCenterVictoryShowcase(GuiGraphics gg, Font font, int screenWidth, int screenHeight, float partialTick) {
        String winnerRaw = ClientArenaState.getVictoryWinnerName();
        String winnerBold = "§l" + winnerRaw;
        String header = "§6§l★ 最终胜者 · CHAMPION ★";

        int elapsed = Math.max(0, 120 - ClientArenaState.getVictoryTicksLeft());
        float pop = Math.min(1.0F, (elapsed + partialTick) / 8.0F);
        float ease = 0.72F + 0.28F * pop;

        int baseIdW = Math.max(1, font.width(winnerBold));
        float targetIdScale = Math.max(2.0F, Math.min((screenWidth * 0.60F) / baseIdW, (screenHeight * 0.25F) / 9.0F));
        float idScale = targetIdScale * ease;

        float headerScale = Math.max(1.15F, Math.min(1.6F, screenWidth / 380.0F)) * ease;

        int headerH = (int) Math.ceil(9 * headerScale);
        int idH = (int) Math.ceil(9 * idScale);

        int padY = 14;
        int gap1 = 10;
        int totalH = padY * 2 + headerH + gap1 + idH;
        int boxW = Math.max((int) (screenWidth * 0.64F), (int) (baseIdW * idScale) + 32);
        boxW = Math.min(screenWidth - 16, boxW);

        int cx = screenWidth / 2;
        int cy = screenHeight / 2;
        int bx = cx - boxW / 2;
        int by = cy - totalH / 2;

        gg.fill(bx, by, bx + boxW, by + totalH, 0xCC181004);
        drawBorder(gg, bx, by, boxW, totalH, 0xFFFFD147);
        drawBorder(gg, bx + 2, by + 2, boxW - 4, totalH - 4, 0xAAFF9900);

        int yCursor = by + padY;
        drawScaledCenteredString(gg, font, header, cx, yCursor, headerScale, 0xFFFFD147, 0xFF5A3200);
        yCursor += headerH + gap1;

        drawScaledCenteredString(gg, font, winnerBold, cx, yCursor, idScale, 0xFFFFE855, 0xFF5C2E00);
    }

    private static void drawScaledCenteredString(GuiGraphics gg, Font font, String text,
                                                 int centerX, int topY, float scale,
                                                 int fgColor, int shadowColor) {
        PoseStack pose = gg.pose();
        pose.pushPose();
        pose.translate(centerX, topY, 0.0F);
        pose.scale(scale, scale, 1.0F);
        int w = font.width(text);
        int x = -w / 2;
        gg.drawString(font, text, x + 1, 1, shadowColor, false);
        gg.drawString(font, text, x, 0, fgColor, false);
        pose.popPose();
    }

    private static void drawBorder(GuiGraphics gg, int x, int y, int w, int h, int color) {
        gg.fill(x, y, x + w, y + 1, color);
        gg.fill(x, y + h - 1, x + w, y + h, color);
        gg.fill(x, y, x + 1, y + h, color);
        gg.fill(x + w - 1, y, x + w, y + h, color);
    }
}
