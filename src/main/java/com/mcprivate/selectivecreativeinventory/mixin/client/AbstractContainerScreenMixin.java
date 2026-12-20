package com.mcprivate.selectivecreativeinventory.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mcprivate.selectivecreativeinventory.SelectiveCreativeInventory;
import com.mcprivate.selectivecreativeinventory.client.CreativeInventoryPanel;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenMixin {
    @ModifyExpressionValue(
            method = "render",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;getCarried()Lnet/minecraft/world/item/ItemStack;")
    )
    private ItemStack selectiveCreativeInventory$renderCursorOnce(ItemStack carried) {
        return (Object) this instanceof CreativeInventoryPanel ? ItemStack.EMPTY : carried;
    }

    @WrapOperation(
            method = "mouseClicked",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;hasInfiniteMaterials()Z"
            ),
            // NeoForge 21.1.197 removes this gate; later 21.1.x builds retain it.
            require = 0
    )
    private boolean selectiveCreativeInventory$allowMiddleClickClone(
            LocalPlayer player,
            Operation<Boolean> original
    ) {
        return original.call(player) || SelectiveCreativeInventory.hasCreativeInventory(player);
    }
}
