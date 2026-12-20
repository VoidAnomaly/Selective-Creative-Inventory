package com.mcprivate.selectivecreativeinventory;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Creative picks change the cursor locally. Survival clicks need the same stack on the server. */
public record CreativeCursorPayload(ItemStack stack) implements CustomPacketPayload {
    private static final Type<CreativeCursorPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SelectiveCreativeInventory.MOD_ID, "creative_cursor"));

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE,
                ItemStack.validatedStreamCodec(ItemStack.OPTIONAL_STREAM_CODEC)
                        .map(CreativeCursorPayload::new, CreativeCursorPayload::stack),
                CreativeCursorPayload::handle);
    }

    private void handle(IPayloadContext context) {
        Player player = context.player();
        if (player.containerMenu != player.inventoryMenu || !SelectiveCreativeInventory.hasCreativeInventory(player)
                || !stack.isItemEnabled(player.level().enabledFeatures()) || stack.getCount() > stack.getMaxStackSize()) {
            player.containerMenu.sendAllDataToRemote();
            return;
        }

        player.inventoryMenu.setCarried(stack);
        // The client already has this stack and may have sent its next click.
        player.inventoryMenu.setRemoteCarried(stack);
    }

    @Override
    public Type<CreativeCursorPayload> type() {
        return TYPE;
    }
}
