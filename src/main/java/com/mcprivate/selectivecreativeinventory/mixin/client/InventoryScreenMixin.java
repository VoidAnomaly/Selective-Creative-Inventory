package com.mcprivate.selectivecreativeinventory.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mcprivate.selectivecreativeinventory.SelectiveCreativeInventory;
import com.mcprivate.selectivecreativeinventory.client.CreativeInventoryPanel;
import com.mcprivate.selectivecreativeinventory.client.CreativeInventoryTab;
import com.mcprivate.selectivecreativeinventory.client.SelectiveCreativeInventoryClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InventoryScreen.class)
abstract class InventoryScreenMixin extends EffectRenderingInventoryScreen<InventoryMenu> {
    @Unique private CreativeInventoryPanel sci$panel;

    private InventoryScreenMixin(InventoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Shadow public abstract RecipeBookComponent getRecipeBookComponent();

    @WrapOperation(
            method = {"init", "containerTick"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;hasInfiniteItems()Z"
            )
    )
    private boolean selectiveCreativeInventory$openCreativeInventory(
            MultiPlayerGameMode gameMode,
            Operation<Boolean> original
    ) {
        return original.call(gameMode)
                || (!SelectiveCreativeInventoryClient.survivalInventoryFirst()
                        && SelectiveCreativeInventory.hasCreativeInventory(Minecraft.getInstance().player));
    }

    @Unique
    private void sci$togglePanel() {
        if (sci$panel == null) {
            if (getRecipeBookComponent().isVisible()) {
                getRecipeBookComponent().toggleVisibility();
            }
            sci$panel = new CreativeInventoryPanel(minecraft.player);
        } else {
            sci$panel.removed();
            sci$panel = null;
        }
        // Re-anchor the recipe button and other mods' widgets without closing the crafting menu.
        rebuildWidgets();
    }

    @ModifyExpressionValue(method = "init", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/recipebook/RecipeBookComponent;updateScreenPosition(II)I"))
    private int sci$positionInventory(int left) {
        return sci$panel == null ? left : sci$panel.layout(minecraft, width, height, imageWidth);
    }

    @WrapOperation(method = "renderEntityInInventoryFollowsAngle", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;enableScissor(IIII)V"))
    private static void sci$clipPlayerPreview(GuiGraphics graphics, int left, int top, int right, int bottom,
                                              Operation<Void> original) {
        // The creative inventory tab draws its player in panel coordinates, but the clip uses screen coordinates.
        if (Minecraft.getInstance().screen instanceof InventoryScreenMixin screen && screen.sci$panel != null) {
            var pose = graphics.pose().last().pose();
            left = Math.round(left * pose.m00() + pose.m30());
            right = Math.round(right * pose.m00() + pose.m30());
            top = Math.round(top * pose.m11() + pose.m31());
            bottom = Math.round(bottom * pose.m11() + pose.m31());
        }
        original.call(graphics, left, top, right, bottom);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void sci$addCreativeTab(CallbackInfo ci) {
        if (minecraft.screen != this || !SelectiveCreativeInventoryClient.survivalInventoryFirst()) {
            return;
        }
        if (sci$panel != null) {
            addRenderableOnly(sci$panel);
        }
        addRenderableWidget(new CreativeInventoryTab((InventoryScreen) (Object) this, sci$panel != null, this::sci$togglePanel));
    }

    @Inject(method = "containerTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/recipebook/RecipeBookComponent;tick()V"))
    private void sci$tickPanel(CallbackInfo ci) {
        if (sci$panel == null || minecraft.screen != this) {
            return;
        }
        if (getRecipeBookComponent().isVisible()) {
            // An unlock for an item just picked can carry the old closed setting.
            // Preserve the book button click before vanilla reads that setting on tick.
            minecraft.player.getRecipeBook().setOpen(menu.getRecipeBookType(), true);
            sci$togglePanel();
        } else if (!CreativeInventoryTab.canOpen(minecraft)) {
            sci$togglePanel();
        } else {
            sci$panel.containerTick();
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void sci$clickPanel(double x, double y, int button, CallbackInfoReturnable<Boolean> cir) {
        if (sci$panel != null && sci$panel.mouseClicked(x, y, button)) {
            setFocused(null);
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void sci$releasePanel(double x, double y, int button, CallbackInfoReturnable<Boolean> cir) {
        if (sci$panel != null && sci$panel.mouseReleased(x, y, button)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true)
    private void sci$includePanel(double x, double y, int left, int top, int button, CallbackInfoReturnable<Boolean> cir) {
        if (sci$panel != null && sci$panel.isMouseOver(x, y)) {
            cir.setReturnValue(false);
        }
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return (sci$panel != null && sci$panel.mouseDragged(x, y, button, dx, dy))
                || super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        return (sci$panel != null && sci$panel.mouseScrolled(x, y, dx, dy))
                || super.mouseScrolled(x, y, dx, dy);
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void sci$keyPressed(int key, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (sci$panel != null && sci$panel.wantsKey(key, scanCode)
                && sci$panel.keyPressed(key, scanCode, modifiers)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
    private void sci$search(char character, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (sci$panel != null && sci$panel.charTyped(character, modifiers)) {
            cir.setReturnValue(true);
        }
    }
}
