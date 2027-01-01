package com.moos2333.tinkersschema.config;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.FluidStack;
import slimeknights.tconstruct.library.fluid.FluidColored;
import slimeknights.tconstruct.library.fluid.FluidMolten;

public final class DynamicFluid extends FluidColored {

    private final LocalizedText name;

    public DynamicFluid(String id, int color, String type, LocalizedText display) {
        super(id, color, still(type), flowing(type));
        this.name = display;
    }

    @Override
    public String getLocalizedName(FluidStack stack) {
        return name != null ? name.get() : super.getLocalizedName(stack);
    }

    private static ResourceLocation still(String type) {
        if ("liquid".equals(type)) return FluidColored.ICON_LiquidStill;
        if ("stone".equals(type)) return FluidColored.ICON_StoneStill;
        return FluidMolten.ICON_MetalStill;
    }

    private static ResourceLocation flowing(String type) {
        if ("liquid".equals(type)) return FluidColored.ICON_LiquidFlowing;
        if ("stone".equals(type)) return FluidColored.ICON_StoneFlowing;
        return FluidMolten.ICON_MetalFlowing;
    }
}
