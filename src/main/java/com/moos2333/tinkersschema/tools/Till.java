package com.moos2333.tinkersschema.tools;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import slimeknights.tconstruct.library.events.TinkerToolEvent;
import slimeknights.tconstruct.library.utils.ToolHelper;

public final class Till {

    private final Item delegate;
    private final int radius;
    private final boolean path;

    private Till(Item delegate, int radius, boolean path) {
        this.delegate = delegate;
        this.radius = radius;
        this.path = path;
    }

    static Till till(int radius) {
        return new Till(Items.IRON_HOE, radius, false);
    }

    static Till path(int radius) {
        return new Till(Items.IRON_SHOVEL, radius, true);
    }

    public EnumActionResult apply(ItemStack stack, EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                  EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (ToolHelper.isBroken(stack)) return EnumActionResult.FAIL;
        if (!isTarget(world.getBlockState(pos))) return EnumActionResult.PASS;
        EnumActionResult result = use(stack, player, world, pos, hand, facing, hitX, hitY, hitZ);
        if (result != EnumActionResult.SUCCESS) return result;

        if (radius > 0) {
            for (BlockPos extra : ToolHelper.calcAOEBlocks(stack, world, player, pos, radius, radius, radius)) {
                if (ToolHelper.isBroken(stack)) break;
                if (!isTarget(world.getBlockState(extra))) continue;
                use(stack, player, world, extra, hand, facing, hitX, hitY, hitZ);
            }
        }

        if (!world.isRemote) {
            ToolHelper.damageTool(stack, 1, player);
            if (path) {
                TinkerToolEvent.OnShovelMakePath.fireEvent(stack, player, world, pos);
            } else {
                TinkerToolEvent.OnMattockHoe.fireEvent(stack, player, world, pos);
            }
        }
        return EnumActionResult.SUCCESS;
    }

    private boolean isTarget(IBlockState state) {
        Block block = state.getBlock();
        return path ? block == Blocks.GRASS || block == Blocks.GRASS_PATH
                : block == Blocks.GRASS || block == Blocks.GRASS_PATH || block == Blocks.DIRT;
    }

    private EnumActionResult use(ItemStack stack, EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                 EnumFacing facing, float hitX, float hitY, float hitZ) {
        int damage = stack.getItemDamage();
        EnumActionResult result = delegate.onItemUse(player, world, pos, hand, facing, hitX, hitY, hitZ);
        stack.setItemDamage(damage);
        return result;
    }
}
