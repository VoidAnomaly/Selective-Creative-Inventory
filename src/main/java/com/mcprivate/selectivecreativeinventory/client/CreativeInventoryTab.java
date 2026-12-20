package com.mcprivate.selectivecreativeinventory.client;

import com.mcprivate.selectivecreativeinventory.SelectiveCreativeInventory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ScreenEvent;

public final class CreativeInventoryTab extends Button {
    private static final ResourceLocation ICON = ResourceLocation.fromNamespaceAndPath(
            SelectiveCreativeInventory.MOD_ID, "creative_inventory");
    private static final ResourceLocation NORMAL = ResourceLocation.withDefaultNamespace(
            "container/creative_inventory/tab_top_unselected_2");
    private static final ResourceLocation HIGHLIGHTED = ResourceLocation.withDefaultNamespace(
            "container/creative_inventory/tab_top_selected_2");

    private final boolean open;
    private final Tooltip actionTooltip = Tooltip.create(getMessage());
    private final Tooltip carryingTooltip = Tooltip.create(Component.translatable("gui.selective_creative_inventory.put_item_down"));

    public CreativeInventoryTab(InventoryScreen screen, boolean open, Runnable toggle) {
        super(0, 0, 26, 22, Component.translatable(open
                ? "gui.selective_creative_inventory.close_creative"
                : "gui.selective_creative_inventory.creative_inventory"), button -> {
            if (canOpen(screen.getMinecraft()) && screen.getMenu().getCarried().isEmpty()) {
                toggle.run();
            }
        }, DEFAULT_NARRATION);
        this.open = open;
        update(screen);
    }

    static void updateBeforeRender(ScreenEvent.Render.Pre event) {
        if (event.getScreen() instanceof InventoryScreen screen) {
            for (var child : screen.children()) {
                if (child instanceof CreativeInventoryTab tab) {
                    tab.update(screen);
                    break;
                }
            }
        }
    }

    public static boolean canOpen(Minecraft minecraft) {
        return SelectiveCreativeInventoryClient.survivalInventoryFirst()
                && SelectiveCreativeInventory.hasCreativeInventory(minecraft.player)
                && !minecraft.gameMode.hasInfiniteItems();
    }

    private void update(InventoryScreen screen) {
        visible = canOpen(Minecraft.getInstance())
                && !(screen.width < 379 && screen.getRecipeBookComponent().isVisible());
        if (!visible) {
            return;
        }

        setTooltip(screen.getMenu().getCarried().isEmpty() ? actionTooltip : carryingTooltip);
        // The recipe book moves the inventory without rebuilding it. Other tabs can be registered in any order.
        setPosition(screen.getGuiLeft() + 2, screen.getGuiTop() - height);
        int previousX;
        do {
            previousX = getX();
            for (var child : screen.children()) {
                if (child != this && child instanceof AbstractWidget widget && widget.visible
                        && widget.getX() < getRight() && widget.getRight() > getX()
                        && widget.getY() < getBottom() && widget.getBottom() > getY()) {
                    setX(widget.getRight() + 1);
                }
            }
        } while (getX() > previousX && getRight() <= screen.width);
        if (getRight() > screen.width) {
            setX(screen.getGuiLeft() - width - 1);
        }
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean highlighted = open || isHoveredOrFocused();
        graphics.blitSprite(highlighted ? HIGHLIGHTED : NORMAL, 26, 32, 0, highlighted ? 0 : 2,
                getX(), getY(), width, height);
        graphics.blitSprite(ICON, getX() + 5, getY() + 4, 16, 16);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // Wait for release so the layout doesn't move underneath a click in progress.
        return isValidClickButton(button) && clicked(mouseX, mouseY);
    }

    static void onMouseRelease(ScreenEvent.MouseButtonReleased.Pre event) {
        if (event.getButton() == 0 && event.getScreen() instanceof InventoryScreen screen
                && screen.isDragging() && screen.getFocused() instanceof CreativeInventoryTab tab) {
            event.setCanceled(true);
            screen.setDragging(false);
            if (tab.isMouseOver(event.getMouseX(), event.getMouseY())) {
                tab.playDownSound(Minecraft.getInstance().getSoundManager());
                tab.onPress();
            }
        }
    }
}
