package com.moos2333.tinkersschema.tools;

import com.moos2333.tinkersschema.config.LocalizedText;
import net.minecraft.item.ItemStack;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.tools.ToolPart;

final class DynamicPart extends ToolPart {

    private final LocalizedText name;

    DynamicPart(int cost, LocalizedText name) {
        super(cost);
        this.name = name;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        if (name == null) return super.getItemStackDisplayName(stack);
        Material material = getMaterial(stack);
        if (material == null || material == Material.UNKNOWN) return name.get();
        return material.getLocalizedItemName(name.get());
    }
}
