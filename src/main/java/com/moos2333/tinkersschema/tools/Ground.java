package com.moos2333.tinkersschema.tools;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class Ground {

    static final String TILL = "till";
    static final String PATH = "path";
    static final String BOTH = "both";

    private final Till till;
    private final Till path;

    private Ground(Till till, Till path) {
        this.till = till;
        this.path = path;
    }

    static Ground of(String mode, int radius) {
        String key = mode != null ? mode.trim() : "";
        if (PATH.equalsIgnoreCase(key)) return new Ground(null, Till.path(radius));
        if (TILL.equalsIgnoreCase(key)) return new Ground(Till.till(radius), null);
        return new Ground(Till.till(radius), Till.path(radius));
    }

    static Ground of(Till till, Till path) {
        return new Ground(till, path);
    }

    public EnumActionResult apply(ItemStack stack, EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                  EnumFacing facing, float hitX, float hitY, float hitZ) {
        EnumActionResult result = EnumActionResult.PASS;
        if (path != null) {
            result = path.apply(stack, player, world, pos, hand, facing, hitX, hitY, hitZ);
        }
        if (till != null && result != EnumActionResult.SUCCESS) {
            result = till.apply(stack, player, world, pos, hand, facing, hitX, hitY, hitZ);
        }
        return result;
    }
}
