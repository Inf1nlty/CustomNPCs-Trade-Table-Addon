package com.inf1nlty.customnpcstradetable.client;

import com.inf1nlty.customnpcstradetable.menu.TradeTableMenu;
import com.inf1nlty.customnpcstradetable.trade.TradeOffer;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;
import java.util.List;

public class TradeTableScreen extends AbstractContainerScreen<TradeTableMenu> {

    private static final ResourceLocation VILLAGER_TEXTURE = ResourceLocation.withDefaultNamespace("textures/gui/container/villager2.png");
    private static final int TEXTURE_WIDTH = 512;
    private static final int TEXTURE_HEIGHT = 256;
    private static final int SELL_ITEM_1_X = 5;
    private static final int SELL_ITEM_2_X = 35;
    private static final int BUY_ITEM_X = 68;
    private static final int OFFER_BUTTONS = 7;
    private static final int OFFER_BUTTON_X = 5;
    private static final int OFFER_BUTTON_Y = 18;
    private static final int OFFER_ITEM_Y = 19;
    private static final int OFFER_BUTTON_WIDTH = 88;
    private static final int OFFER_BUTTON_HEIGHT = 20;
    private static final int SCROLL_BAR_X = 94;
    private static final int SCROLL_BAR_Y = 18;
    private static final int SCROLL_BAR_HEIGHT = 139;
    private static final int SCROLLER_HEIGHT = 27;

    private int scrollOff;
    private boolean draggingScroller;
    private final TradeOfferButton[] offerButtons = new TradeOfferButton[OFFER_BUTTONS];

    public TradeTableScreen(TradeTableMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 276;
        inventoryLabelX = 107;
    }

    @Override
    protected void init() {
        super.init();
        int buttonY = topPos + 16 + 2;
        for (int index = 0; index < OFFER_BUTTONS; index++) {
            int buttonIndex = index;
            offerButtons[index] = addRenderableWidget(new TradeOfferButton(leftPos + OFFER_BUTTON_X, buttonY, index,
                    button -> selectOffer(buttonIndex + scrollOff)));
            buttonY += OFFER_BUTTON_HEIGHT;
        }
    }

    @Override
    public void render(@Nonnull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderOffers(graphics, mouseX, mouseY);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(@Nonnull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.enableBlend();
        graphics.blit(VILLAGER_TEXTURE, leftPos, topPos, 0, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_WIDTH, TEXTURE_HEIGHT);
    }

    @Override
    protected void renderLabels(@Nonnull GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 49 + imageWidth / 2 - font.width(title) / 2, titleLabelY, 0x404040, false);
        Component tradesLabel = Component.translatable("merchant.trades");
        graphics.drawString(font, tradesLabel, 5 - font.width(tradesLabel) / 2 + 48, 6, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        draggingScroller = false;
        if (canScroll(menu.blockEntity().visibleOffers().size())
                && mouseX > leftPos + SCROLL_BAR_X && mouseX < leftPos + SCROLL_BAR_X + 6
                && mouseY > topPos + SCROLL_BAR_Y && mouseY <= topPos + SCROLL_BAR_Y + SCROLL_BAR_HEIGHT + 1) {
            draggingScroller = true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        int offers = menu.blockEntity().visibleOffers().size();
        if (canScroll(offers)) {
            scrollOff = Mth.clamp((int) (scrollOff - scrollY), 0, offers - OFFER_BUTTONS);
        }

        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        int offers = menu.blockEntity().visibleOffers().size();
        if (draggingScroller) {
            int top = topPos + SCROLL_BAR_Y;
            int bottom = top + SCROLL_BAR_HEIGHT;
            int maxScroll = offers - OFFER_BUTTONS;
            float progress = ((float) mouseY - (float) top - 13.5F) / ((float) (bottom - top) - 27.0F);
            progress = progress * (float) maxScroll + 0.5F;
            scrollOff = Mth.clamp((int) progress, 0, maxScroll);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    private void renderOffers(GuiGraphics graphics, int mouseX, int mouseY) {
        List<TradeOffer> offers = menu.blockEntity().visibleOffers();
        if (offers.isEmpty()) {
            return;
        }

        scrollOff = Mth.clamp(scrollOff, 0, maxScroll(offers.size()));
        renderScroller(graphics, offers.size());

        int posX = (width - imageWidth) / 2;
        int posY = (height - imageHeight) / 2;
        int itemY = posY + 16 + 1;
        int itemX = posX + 5 + SELL_ITEM_1_X;
        int offerIndex = 0;
        for (TradeOffer offer : offers) {
            if (canScroll(offers.size()) && (offerIndex < scrollOff || offerIndex >= OFFER_BUTTONS + scrollOff)) {
                offerIndex++;
                continue;
            }

            int rowItemY = itemY + 2;
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 100.0F);
            renderOfferItem(graphics, offer.costOne(), itemX, rowItemY);
            renderOfferItem(graphics, offer.costTwo(), posX + 5 + SELL_ITEM_2_X, rowItemY);
            renderButtonArrow(graphics, posX, rowItemY);
            renderOfferItem(graphics, offer.result(), posX + 5 + BUY_ITEM_X, rowItemY);
            graphics.pose().popPose();
            itemY += OFFER_BUTTON_HEIGHT;
            offerIndex++;
        }

        for (TradeOfferButton button : offerButtons) {
            if (button != null) {
                button.visible = button.index < offers.size();
                if (button.isHoveredOrFocused()) {
                    button.renderToolTip(graphics, mouseX, mouseY);
                }
            }
        }

        RenderSystem.enableDepthTest();
    }

    private void renderScroller(GuiGraphics graphics, int offers) {
        int scrollSteps = offers + 1 - OFFER_BUTTONS;
        if (scrollSteps > 1) {
            int heightDelta = SCROLL_BAR_HEIGHT - (SCROLLER_HEIGHT + (scrollSteps - 1) * SCROLL_BAR_HEIGHT / scrollSteps);
            int step = 1 + heightDelta / scrollSteps + SCROLL_BAR_HEIGHT / scrollSteps;
            int offset = Math.min(113, scrollOff * step);
            if (scrollOff == scrollSteps - 1) {
                offset = 113;
            }
            graphics.blit(VILLAGER_TEXTURE, leftPos + SCROLL_BAR_X, topPos + SCROLL_BAR_Y + offset, 0, 0.0F, 199.0F, 6, SCROLLER_HEIGHT, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        } else {
            graphics.blit(VILLAGER_TEXTURE, leftPos + SCROLL_BAR_X, topPos + SCROLL_BAR_Y, 0, 6.0F, 199.0F, 6, SCROLLER_HEIGHT, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        }
    }

    private void renderStackTooltip(GuiGraphics graphics, ItemStack stack, int mouseX, int mouseY) {
        if (!stack.isEmpty()) {
            graphics.renderTooltip(font, stack, mouseX, mouseY);
        }
    }

    private boolean canScroll(int offers) {
        return offers > OFFER_BUTTONS;
    }

    private int maxScroll(int offers) {
        return Math.max(0, offers - OFFER_BUTTONS);
    }

    private void renderOfferItem(GuiGraphics graphics, ItemStack stack, int x, int y) {
        if (!stack.isEmpty()) {
            graphics.renderFakeItem(stack, x, y);
            graphics.renderItemDecorations(font, stack, x, y);
        }
    }

    private void renderButtonArrow(GuiGraphics graphics, int posX, int posY) {
        RenderSystem.enableBlend();
        graphics.blit(VILLAGER_TEXTURE, posX + 5 + SELL_ITEM_2_X + 20, posY + 3, 0, 15.0F, 171.0F, 10, 9, TEXTURE_WIDTH, TEXTURE_HEIGHT);
    }

    private void selectOffer(int offerIndex) {
        if (offerIndex >= 0 && offerIndex < menu.blockEntity().visibleOffers().size()) {
            Minecraft client = minecraft;
            if (client != null && client.gameMode != null) {
                client.gameMode.handleInventoryButtonClick(menu.containerId, 100 + offerIndex);
            }
        }
    }

    private class TradeOfferButton extends Button {
        private final int index;

        private TradeOfferButton(int x, int y, int index, OnPress onPress) {
            super(x, y, OFFER_BUTTON_WIDTH, OFFER_BUTTON_HEIGHT, CommonComponents.EMPTY, onPress, DEFAULT_NARRATION);
            this.index = index;
            this.visible = false;
        }

        private void renderToolTip(GuiGraphics graphics, int mouseX, int mouseY) {
            if (!isHovered) {
                return;
            }

            int offerIndex = index + scrollOff;
            List<TradeOffer> offers = menu.blockEntity().visibleOffers();
            if (offerIndex >= offers.size()) {
                return;
            }

            TradeOffer offer = offers.get(offerIndex);
            if (mouseX < getX() + 20) {
                renderStackTooltip(graphics, offer.costOne(), mouseX, mouseY);
            } else if (mouseX < getX() + 50 && mouseX > getX() + 30) {
                renderStackTooltip(graphics, offer.costTwo(), mouseX, mouseY);
            } else if (mouseX > getX() + 65) {
                renderStackTooltip(graphics, offer.result(), mouseX, mouseY);
            }
        }
    }
}
