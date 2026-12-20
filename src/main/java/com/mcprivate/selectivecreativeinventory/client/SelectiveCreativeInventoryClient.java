package com.mcprivate.selectivecreativeinventory.client;

import com.mcprivate.selectivecreativeinventory.SelectiveCreativeInventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = SelectiveCreativeInventory.MOD_ID, dist = Dist.CLIENT)
public final class SelectiveCreativeInventoryClient {
    private static ModConfigSpec.BooleanValue survivalInventoryFirst;

    public SelectiveCreativeInventoryClient(ModContainer container) {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        survivalInventoryFirst = builder
                .comment("Open survival first and use the top tab to show creative alongside it when /sci access is enabled.")
                .define("survivalInventoryFirst", true);
        container.registerConfig(ModConfig.Type.CLIENT, builder.build());
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);

        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, CreativeInventoryTab::updateBeforeRender);
        NeoForge.EVENT_BUS.addListener(CreativeInventoryTab::onMouseRelease);
    }

    public static boolean survivalInventoryFirst() {
        return survivalInventoryFirst.get();
    }
}
