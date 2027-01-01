package com.moos2333.tinkersschema.tools;

import com.moos2333.tinkersschema.Tags;
import com.moos2333.tinkersschema.TinkersSchema;
import com.moos2333.tinkersschema.config.LocalizedText;
import com.moos2333.tinkersschema.config.PartConfig;
import com.moos2333.tinkersschema.config.PartConfigLoader;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.tools.Pattern;
import slimeknights.tconstruct.library.tools.ToolCore;
import slimeknights.tconstruct.library.tinkering.PartMaterialType;
import slimeknights.tconstruct.tools.TinkerTools;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class PartRegister {

    private static final List<DynamicPart> PARTS = new ArrayList<>();

    private PartRegister() {
    }

    static void registerParts(RegistryEvent.Register<net.minecraft.item.Item> event) {
        List<PartConfig> configs = PartConfigLoader.getConfigs();
        if (configs.isEmpty()) {
            PartConfigLoader.clear();
            return;
        }
        for (PartConfig config : configs) {
            try {
                ResourceLocation location = new ResourceLocation(Tags.MOD_ID, config.getId());
                if (event.getRegistry().containsKey(location)) {
                    TinkersSchema.LOGGER.warn("Skipped part '{}': item id is already registered", config.getId());
                    continue;
                }
                DynamicPart part = new DynamicPart(config.getCostValue(), LocalizedText.of(config.getName()));
                part.setRegistryName(location);
                part.setCreativeTab(TinkerRegistry.tabParts);
                event.getRegistry().register(part);
                TinkerRegistry.registerToolPart(part);
                PARTS.add(part);
            } catch (Exception e) {
                TinkersSchema.LOGGER.error("Failed to register part '{}'", config.getId(), e);
            }
        }
        PartConfigLoader.clear();
    }

    static void registerStencils() {
        if (PARTS.isEmpty() || TinkerTools.pattern == null) return;
        for (DynamicPart part : PARTS) {
            if (!isUsedByAnyTool(part)) continue;
            ItemStack stack = new ItemStack(TinkerTools.pattern);
            Pattern.setTagForPart(stack, part);
            TinkerRegistry.registerStencilTableCrafting(stack);
        }
    }

    private static boolean isUsedByAnyTool(DynamicPart part) {
        for (ToolCore tool : TinkerRegistry.getTools()) {
            for (PartMaterialType type : tool.getRequiredComponents()) {
                if (type.getPossibleParts().contains(part)) return true;
            }
        }
        return false;
    }

    static List<DynamicPart> getParts() {
        return Collections.unmodifiableList(PARTS);
    }
}
