package com.snowballarena.client;

import com.snowballarena.game.PowerUpType;
import com.snowballarena.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Double-page illustrated Power-Up Handbook accessible in the Lobby.
 * Lists every power-up's item icon and exact numeric gameplay parameters concisely.
 */
public class ArenaHandbookScreen extends Screen {
    private record Entry(Item item, String title, String spec) {
    }

    private static final int ITEMS_PER_SPREAD = 4;

    private final List<Entry> entries;
    private int spreadIndex = 0;
    private Button prevButton;
    private Button nextButton;

    public ArenaHandbookScreen() {
        super(Component.literal("道具图鉴手册"));
        this.entries = List.of(
                new Entry(PowerUpType.FIREWORK.getItem(), PowerUpType.FIREWORK.getDisplayName(),
                        "次数: 隐藏 3~6 次 | 推力: 1.1s (升速 1.25 / 平推 0.72) | 冷却: 0.6s"),
                new Entry(PowerUpType.GIANT_TNT.getItem(), PowerUpType.GIANT_TNT.getDisplayName(),
                        "再右键提前引爆 | 半径: 4~12 格 (1~3×) | 自炸推力: 横 1.4~2.6× / 竖 1.5~2.8×"),
                new Entry(PowerUpType.ENDER_PEARL.getItem(), PowerUpType.ENDER_PEARL.getDisplayName(),
                        "数量: 2~5 颗 | 无伤瞬移并在落点生成 5×5×5 末地石 | 冷却: 0.75s"),
                new Entry(PowerUpType.SKY_TOTEM.getItem(), PowerUpType.SKY_TOTEM.getDisplayName(),
                        "上限: 1 个(末格被动) | 首次跌落虚空消耗并传回 +64 格高空"),
                new Entry(PowerUpType.EXPLOSIVE_SNOWBALL.getItem(), PowerUpType.EXPLOSIVE_SNOWBALL.getDisplayName(),
                        "持续: 15s | 雪球命中轰碎 3×3×3 范围方块"),
                new Entry(PowerUpType.SKY_LADDER.getItem(), PowerUpType.SKY_LADDER.getDisplayName(),
                        "尺度: 7×7 螺旋 36 级(3 圈) | 从脚底方格盘旋升起，2 格宽免跳楼梯 + 2 层随机底衬"),
                new Entry(PowerUpType.CHARGE_VOLLEY.getItem(), PowerUpType.CHARGE_VOLLEY.getDisplayName(),
                        "持续: 20s | 可点按连射或长按蓄力 ≤2s | 按 5^(t+1) 喷射 5~125 发且散射角 +5°"),
                new Entry(PowerUpType.ARENA_ELYTRA.getItem(), PowerUpType.ARENA_ELYTRA.getDisplayName(),
                        "持续: 20s | 穿戴不可破坏鞘翼，空中按住空格滑翔，到期自动回收")
        );
    }

    @Override
    protected void init() {
        int bookW = Math.min(400, this.width - 20);
        int bookH = Math.min(238, this.height - 20);
        int left = (this.width - bookW) / 2;
        int top = (this.height - bookH) / 2;
        int btnY = top + bookH - 25;

        this.prevButton = this.addRenderableWidget(Button.builder(Component.literal("◀ 上一页"), b -> {
            if (spreadIndex > 0) {
                spreadIndex--;
                updateButtons();
            }
        }).bounds(left + 14, btnY, 58, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal("关闭"), b -> this.onClose())
                .bounds(left + bookW / 2 - 24, btnY, 48, 18).build());

        this.nextButton = this.addRenderableWidget(Button.builder(Component.literal("下一页 ▶"), b -> {
            if (spreadIndex < getTotalSpreads() - 1) {
                spreadIndex++;
                updateButtons();
            }
        }).bounds(left + bookW - 72, btnY, 58, 18).build());

        updateButtons();
    }

    private int getTotalSpreads() {
        return Math.max(1, (entries.size() + ITEMS_PER_SPREAD - 1) / ITEMS_PER_SPREAD);
    }

    private void updateButtons() {
        if (prevButton != null) {
            prevButton.active = spreadIndex > 0;
        }
        if (nextButton != null) {
            nextButton.active = spreadIndex < getTotalSpreads() - 1;
        }
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(gg, mouseX, mouseY, partialTick);

        int bookW = Math.min(400, this.width - 20);
        int bookH = Math.min(238, this.height - 20);
        int left = (this.width - bookW) / 2;
        int top = (this.height - bookH) / 2;

        // Hardcover frame + two-page parchment interior
        gg.fill(left - 3, top - 3, left + bookW + 3, top + bookH + 3, 0xFF1F2B44);
        gg.fill(left - 1, top - 1, left + bookW + 1, top + bookH + 1, 0xFFCFA34A);
        gg.fill(left, top, left + bookW, top + bookH, 0xFFF4EBD1);

        int midX = left + bookW / 2;
        // Book spine crease & divider
        gg.fill(midX - 3, top + 2, midX + 3, top + bookH - 2, 0xFFE2D3AC);
        gg.fill(midX, top + 2, midX + 1, top + bookH - 2, 0xFFB8A276);

        // Header bar with handbook icon & page number
        gg.renderItem(new ItemStack(ModItems.ARENA_HANDBOOK.get()), left + 10, top + 6);
        gg.drawString(this.font, "§1§l空岛雪球 · 道具图鉴与数值表", left + 30, top + 10, 0x222222, false);
        String pageStr = "第 " + (spreadIndex + 1) + " / " + getTotalSpreads() + " 页";
        gg.drawString(this.font, pageStr, left + bookW - this.font.width(pageStr) - 12, top + 10, 0x554422, false);
        gg.fill(left + 10, top + 25, midX - 10, top + 26, 0xFFBCA87E);
        gg.fill(midX + 10, top + 25, left + bookW - 10, top + 26, 0xFFBCA87E);

        // Render 2 spacious cards on left page, 2 cards on right page
        int startIdx = spreadIndex * ITEMS_PER_SPREAD;
        int colW = (bookW / 2) - 20;
        int rowH = (bookH - 64) / 2;

        for (int i = 0; i < ITEMS_PER_SPREAD; i++) {
            int idx = startIdx + i;
            if (idx >= entries.size()) {
                break;
            }
            Entry e = entries.get(idx);
            boolean rightPage = i >= 2;
            int row = i % 2;
            int cardX = rightPage ? (midX + 10) : (left + 10);
            int cardY = top + 31 + row * rowH;

            // Spacious parchment card box
            gg.fill(cardX, cardY, cardX + colW, cardY + rowH - 8, 0xFFEDE0BD);
            gg.fill(cardX, cardY, cardX + colW, cardY + 1, 0xFFD2C094);

            // 24x24 framed icon slot
            int slotX = cardX + 6;
            int slotY = cardY + 6;
            gg.fill(slotX, slotY, slotX + 24, slotY + 24, 0xFF8B734B);
            gg.fill(slotX + 1, slotY + 1, slotX + 23, slotY + 23, 0xFF3A3124);
            gg.renderItem(new ItemStack(e.item()), slotX + 4, slotY + 4);

            int textX = slotX + 30;
            int textW = Math.max(48, colW - 42);
            gg.drawString(this.font, e.title(), textX, cardY + 6, 0xFFFFFF, true);

            List<FormattedCharSequence> wrapped = this.font.split(FormattedText.of(e.spec()), textW);
            int specY = cardY + 19;
            for (int l = 0; l < Math.min(4, wrapped.size()); l++) {
                gg.drawString(this.font, wrapped.get(l), textX, specY + l * 11, 0x2F261A, false);
            }
        }

        super.render(gg, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
