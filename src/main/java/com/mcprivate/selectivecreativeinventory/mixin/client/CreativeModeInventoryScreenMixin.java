package com.mcprivate.selectivecreativeinventory.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mcprivate.selectivecreativeinventory.SelectiveCreativeInventory;
import com.mcprivate.selectivecreativeinventory.client.CreativeInventoryPanel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(CreativeModeInventoryScreen.class)
abstract class CreativeModeInventoryScreenMixin {
    @WrapOperation(
            method = "renderBg",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V")
    )
    private void selectiveCreativeInventory$drawBackground(
            GuiGraphics graphics, ResourceLocation texture, int x, int y, int u, int v, int width, int height,
            Operation<Void> original
    ) {
        if (!((Object) this instanceof CreativeInventoryPanel)) {
            original.call(graphics, texture, x, y, u, v, width, height);
            return;
        }

        // Keep the tab's own texture. Join the grid to the bottom border, skipping the hotbar.
        int gridBottom = height - 7;
        int sourceBottom = v + gridBottom + CreativeInventoryPanel.HOTBAR_HEIGHT;
        original.call(graphics, texture, x, y, u, v, width, gridBottom);
        graphics.blit(texture, x, y + gridBottom, u, sourceBottom, width, 7);
        // The rightmost column contains either the end of the scrollbar or the trash button.
        graphics.blit(texture, x + 172, y + gridBottom - 18, u + 172, sourceBottom - 18, 18, 18);
    }

    @ModifyExpressionValue(
            method = {"renderBg", "insideScrollbar", "mouseDragged"},
            at = @At(value = "CONSTANT", args = "intValue=112")
    )
    private int selectiveCreativeInventory$scrollbarHeight(int height) {
        return (Object) this instanceof CreativeInventoryPanel ? height - CreativeInventoryPanel.HOTBAR_HEIGHT : height;
    }

    @ModifyArg(
            method = "selectTab",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;<init>(Lnet/minecraft/world/Container;III)V"),
            index = 3
    )
    private int selectiveCreativeInventory$trashSlotY(int y) {
        return (Object) this instanceof CreativeInventoryPanel ? y - CreativeInventoryPanel.HOTBAR_HEIGHT : y;
    }

    @WrapWithCondition(
            method = "init",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/InventoryMenu;addSlotListener(Lnet/minecraft/world/inventory/ContainerListener;)V")
    )
    private boolean selectiveCreativeInventory$listenOnlyOnStandaloneScreen(InventoryMenu menu, ContainerListener listener) {
        return !((Object) this instanceof CreativeInventoryPanel);
    }

    @WrapOperation(
            method = {"init", "containerTick"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;hasInfiniteItems()Z"
            )
    )
    private boolean selectiveCreativeInventory$keepCreativeInventoryOpen(
            MultiPlayerGameMode gameMode,
            Operation<Boolean> original
    ) {
        return original.call(gameMode)
                || SelectiveCreativeInventory.hasCreativeInventory(Minecraft.getInstance().player);
    }
}
