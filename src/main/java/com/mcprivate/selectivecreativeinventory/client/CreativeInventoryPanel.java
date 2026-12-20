package com.mcprivate.selectivecreativeinventory.client;

import com.mcprivate.selectivecreativeinventory.CreativeCursorPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.CreativeInventoryListener;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** The vanilla creative browser embedded to the left of an active survival menu. */
public final class CreativeInventoryPanel extends CreativeModeInventoryScreen {
    public static final int HOTBAR_HEIGHT = 22; // One 18px slot row plus the 4px gap.
    private static final int HOTBAR_Y = 112;
    private static final int GAP = 8;
    private final CreativeInventoryListener listener;
    private int x;
    private float y;
    private float scale;
    private int pressedButton = -1;

    public CreativeInventoryPanel(LocalPlayer player) {
        super(player, player.connection.enabledFeatures(), Minecraft.getInstance().options.operatorItemsTab().get());
        // The standalone creative constructor installs its picker as the active container.
        // Survival clicks, crafting results and recipe placement must still use the real menu.
        player.containerMenu = player.inventoryMenu;
        imageHeight -= HOTBAR_HEIGHT;
        listener = new CreativeInventoryListener(Minecraft.getInstance());
    }

    public int layout(Minecraft client, int width, int height, int survivalWidth) {
        int panelWidth = Math.clamp(width - survivalWidth - GAP, 1, imageWidth);
        scale = (float) panelWidth / imageWidth;
        x = (width - survivalWidth - GAP - panelWidth) / 2;
        y = height * (1 - scale) / 2;
        pressedButton = -1;
        // Give the nested screen its own width, leaving status effects to the survival screen.
        if (minecraft == null) {
            init(client, imageWidth, height);
        } else {
            resize(client, imageWidth, height);
        }
        return x + panelWidth + GAP;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        super.render(graphics, (int) localX(mouseX), (int) localY(mouseY), partialTick);
        graphics.pose().popPose();
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBg(graphics, partialTick, mouseX, mouseY);
    }

    // Both the item picker and its inventory tab put the hotbar at the same Y.
    // Keep the slots in the menu for number-key swaps, but exclude them from drawing and hit testing.
    @Override
    protected void renderSlot(GuiGraphics graphics, Slot slot) {
        if (slot.y != HOTBAR_Y) {
            super.renderSlot(graphics, slot);
        }
    }

    @Override
    protected boolean isHovering(int x, int y, int width, int height, double mouseX, double mouseY) {
        return y != HOTBAR_Y && super.isHovering(x, y, width, height, mouseX, mouseY);
    }

    private double localX(double mouseX) {
        return (mouseX - x) / scale;
    }

    private double localY(double mouseY) {
        return (mouseY - y) / scale;
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        // Include the category tabs and NeoForge's page buttons.
        return localX(mouseX) >= 0 && localX(mouseX) < imageWidth
                && localY(mouseY) >= topPos - 50 && localY(mouseY) < topPos + imageHeight + 32;
    }

    public boolean wantsKey(int key, int scanCode) {
        // Search must keep receiving keystrokes even when the pointer moves over a survival slot.
        return hoveredSlot != null || minecraft.options.keyChat.matches(key, scanCode)
                || children().stream().anyMatch(child -> child instanceof EditBox box && box.isFocused());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!isMouseOver(mouseX, mouseY)) {
            return false;
        }
        pressedButton = button;
        super.mouseClicked(localX(mouseX), localY(mouseY), button);
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        return pressedButton == button
                && super.mouseDragged(localX(mouseX), localY(mouseY), button, dx / scale, dy / scale);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double dx, double dy) {
        return isMouseOver(mouseX, mouseY) && super.mouseScrolled(localX(mouseX), localY(mouseY), dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (pressedButton != button) {
            return false;
        }
        pressedButton = -1;
        super.mouseReleased(localX(mouseX), localY(mouseY), button);
        return true;
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        // Only the host screen handles dropping a stack outside the two panels.
        return false;
    }

    @Override
    protected void slotClicked(Slot slot, int slotId, int button, ClickType type) {
        if (!CreativeInventoryTab.canOpen(minecraft)) {
            return;
        }
        InventoryMenu inventory = minecraft.player.inventoryMenu;
        ItemStack before = inventory.getCarried().copy();
        // Flush survival changes before listening so they are never sent as creative slot edits.
        inventory.broadcastChanges();
        inventory.addSlotListener(listener);
        try {
            super.slotClicked(slot, slotId, button, type);
        } finally {
            inventory.removeSlotListener(listener);
        }
        if (!ItemStack.matches(before, inventory.getCarried())) {
            PacketDistributor.sendToServer(new CreativeCursorPayload(inventory.getCarried().copy()));
        }
    }
}
