package com.moos2333.tinkersschema.common;

import net.minecraft.block.material.Material;
import net.minecraftforge.fluids.Fluid;
import slimeknights.tconstruct.smeltery.block.BlockTinkerFluid;

public final class DynamicFluidBlock extends BlockTinkerFluid {

    private final Fluid fluid;

    public DynamicFluidBlock(Fluid fluid, boolean molten) {
        super(fluid, molten ? Material.LAVA : Material.WATER);
        this.fluid = fluid;
    }

    @Override
    public String getLocalizedName() {
        return fluid.getLocalizedName(null);
    }
}
