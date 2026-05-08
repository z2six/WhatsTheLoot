package net.z2six.whatstheloot.client;

import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.z2six.whatstheloot.network.LootPreviewEntry;
import net.z2six.whatstheloot.network.LootResponsePayload;

public final class WtlLootScreen extends Screen {
    @Nullable
    private final Screen previousScreen;
    private final LootResponsePayload payload;
    @Nullable
    private LootEntryList lootEntryList;

    public WtlLootScreen(@Nullable Screen previousScreen, LootResponsePayload payload) {
        super(Component.literal("WhatsTheLoot"));
        this.previousScreen = previousScreen;
        this.payload = payload;
    }

    @Override
    protected void init() {
        int top = this.payload.note().isEmpty() ? 58 : 68;
        int bottom = this.height - 34;
        this.lootEntryList = this.addRenderableWidget(new LootEntryList(this.minecraft, this.width, bottom - top, top));
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
                .bounds(this.width / 2 - 50, this.height - 26, 100, 20)
                .build());
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(this.previousScreen);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        guiGraphics.drawCenteredString(this.font, Component.translatable(this.payload.blockDescriptionId()), this.width / 2, 14, 0xFFFFFF);
        guiGraphics.drawCenteredString(
                this.font,
                Component.literal("Loot table: " + this.payload.details()),
                this.width / 2,
                28,
                0x9FD5FF);
        guiGraphics.drawCenteredString(
                this.font,
                Component.literal("Estimated from " + this.payload.sampleCount() + " simulated openings at " + this.payload.blockPos().toShortString()),
                this.width / 2,
                40,
                0xA0A0A0);
        if (!this.payload.note().isEmpty()) {
            guiGraphics.drawCenteredString(this.font, Component.literal(this.payload.note()), this.width / 2, 50, 0xFFCC66);
        }

        if (this.lootEntryList != null) {
            int headerY = this.lootEntryList.getY() - 11;
            int left = this.lootEntryList.getRowLeft() + 24;
            int right = this.lootEntryList.getRowRight() - 4;
            guiGraphics.drawString(this.font, "Item", left, headerY, 0xFFE9A8, false);
            drawRightAligned(guiGraphics, "Chance", right, headerY, 0xFFE9A8);

            if (this.payload.entries().isEmpty()) {
                guiGraphics.drawCenteredString(this.font, "No items were produced in the simulation.", this.width / 2, this.height / 2, 0xD0D0D0);
            }
        }
    }

    private void drawRightAligned(GuiGraphics guiGraphics, String text, int right, int y, int color) {
        guiGraphics.drawString(this.font, text, right - this.font.width(text), y, color, false);
    }

    private final class LootEntryList extends ObjectSelectionList<LootEntryRow> {
        private final int rowWidth;

        private LootEntryList(Minecraft minecraft, int width, int height, int y) {
            super(minecraft, width, height, y, 28);
            this.rowWidth = width - 48;
            for (LootPreviewEntry entry : WtlLootScreen.this.payload.entries()) {
                this.addEntry(new LootEntryRow(entry));
            }
        }

        @Override
        public int getRowWidth() {
            return this.rowWidth;
        }

        @Override
        protected int getScrollbarPosition() {
            return this.width - 10;
        }
    }

    private final class LootEntryRow extends ObjectSelectionList.Entry<LootEntryRow> {
        private final LootPreviewEntry entry;
        private final ItemStack itemStack;
        private final String displayName;
        private final String chanceText;
        private final String averageCountText;

        private LootEntryRow(LootPreviewEntry entry) {
            this.entry = entry;
            ResourceLocation itemId = ResourceLocation.parse(entry.itemId());
            this.itemStack = BuiltInRegistries.ITEM.containsKey(itemId)
                    ? new ItemStack(BuiltInRegistries.ITEM.get(itemId))
                    : new ItemStack(Items.BARRIER);
            this.displayName = this.itemStack.isEmpty() ? entry.itemId() : this.itemStack.getHoverName().getString();
            this.chanceText = String.format(Locale.ROOT, "%.2f%%", entry.chancePercent());
            this.averageCountText = String.format(Locale.ROOT, "Avg when found: %.2f", entry.averageCountWhenFound());
        }

        @Override
        public Component getNarration() {
            return Component.literal(this.displayName + ", " + this.chanceText);
        }

        @Override
        public void render(
                GuiGraphics guiGraphics,
                int index,
                int top,
                int left,
                int entryWidth,
                int entryHeight,
                int mouseX,
                int mouseY,
                boolean hovered,
                float partialTick) {
            guiGraphics.renderItem(this.itemStack, left + 2, top + 5);
            guiGraphics.drawString(WtlLootScreen.this.font, this.displayName, left + 24, top + 4, 0xFFFFFF, false);
            guiGraphics.drawString(WtlLootScreen.this.font, this.averageCountText, left + 24, top + 15, 0x9A9A9A, false);

            int right = left + entryWidth - 4;
            guiGraphics.drawString(WtlLootScreen.this.font, this.chanceText, right - WtlLootScreen.this.font.width(this.chanceText), top + 4, 0x9FFFB0, false);
            guiGraphics.drawString(
                    WtlLootScreen.this.font,
                    this.entry.itemId(),
                    right - WtlLootScreen.this.font.width(this.entry.itemId()),
                    top + 15,
                    0x7FA6C7,
                    false);

            if (hovered) {
                guiGraphics.renderTooltip(WtlLootScreen.this.font, this.itemStack, mouseX, mouseY);
            }
        }

        @Override
        public void renderBack(
                GuiGraphics guiGraphics,
                int index,
                int top,
                int left,
                int entryWidth,
                int entryHeight,
                int mouseX,
                int mouseY,
                boolean hovered,
                float partialTick) {
            if (hovered) {
                guiGraphics.fill(left, top, left + entryWidth, top + entryHeight, 0x22304050);
            }
        }
    }
}
