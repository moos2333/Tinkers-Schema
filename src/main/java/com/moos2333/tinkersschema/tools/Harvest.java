package com.moos2333.tinkersschema.tools;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockNetherWart;
import net.minecraft.block.BlockReed;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.common.eventhandler.Event;
import slimeknights.tconstruct.library.events.TinkerToolEvent;
import slimeknights.tconstruct.library.utils.ToolHelper;

public final class Harvest {

    private final int radius;

    Harvest(int radius) {
        this.radius = radius;
    }

    public EnumActionResult apply(ItemStack stack, EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                  EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (ToolHelper.isBroken(stack)) return EnumActionResult.FAIL;
        if (!canHarvestCrop(world.getBlockState(pos))) return EnumActionResult.PASS;

        int fortune = ToolHelper.getFortuneLevel(stack);
        if (!harvestCrop(stack, player, world, pos, fortune)) return EnumActionResult.PASS;

        if (radius > 0) {
            for (BlockPos extra : ToolHelper.calcAOEBlocks(stack, world, player, pos, radius, radius, radius)) {
                if (ToolHelper.isBroken(stack)) break;
                if (!extra.equals(pos)) harvestCrop(stack, player, world, extra, fortune);
            }
        }

        return EnumActionResult.SUCCESS;
    }

    private boolean canHarvestCrop(IBlockState state) {
        Block block = state.getBlock();
        if (block instanceof BlockReed) return true;
        if (block instanceof BlockCrops && ((BlockCrops) block).isMaxAge(state)) return true;
        return block instanceof BlockNetherWart && ((Integer) state.getValue(BlockNetherWart.AGE)) == 3;
    }

    private boolean harvestCrop(ItemStack stack, EntityPlayer player, World world, BlockPos pos, int fortune) {
        IBlockState state = world.getBlockState(pos);
        boolean crop = canHarvestCrop(state);

        TinkerToolEvent.OnScytheHarvest event = TinkerToolEvent.OnScytheHarvest.fireEvent(
                stack, player, world, pos, state, crop);
        if (event.isCanceled()) return false;
        if (event.getResult() == Event.Result.DENY) return true;
        if (event.getResult() == Event.Result.ALLOW) crop = true;
        if (!crop) return false;

        if (!world.isRemote) {
            NonNullList<ItemStack> drops = NonNullList.create();
            state.getBlock().getDrops(drops, world, pos, state, fortune);
            float chance = ForgeEventFactory.fireBlockHarvesting(drops, world, pos, state, fortune, 1f, false, player);

            IPlantable seed = null;
            int seedIndex = -1;
            for (int i = 0; i < drops.size(); i++) {
                ItemStack drop = drops.get(i);
                if (!drop.isEmpty() && drop.getItem() instanceof IPlantable) {
                    seed = (IPlantable) drop.getItem();
                    seedIndex = i;
                    break;
                }
            }

            boolean replanted = false;
            if (seed != null) {
                BlockPos below = pos.down();
                IBlockState soil = world.getBlockState(below);
                if (soil.getBlock().canSustainPlant(soil, world, below, EnumFacing.UP, seed)) {
                    IBlockState plant = seed.getPlant(world, pos);
                    if (plant != null && !plant.equals(state)) {
                        world.setBlockState(pos, plant);
                        ItemStack seedDrop = drops.get(seedIndex);
                        seedDrop.shrink(1);
                        if (seedDrop.isEmpty()) drops.remove(seedIndex);
                        ToolHelper.damageTool(stack, 1, player);
                    }
                    replanted = true;
                }
            }

            if (!replanted) {
                world.setBlockToAir(pos);
                ToolHelper.damageTool(stack, 1, player);
            }
            for (ItemStack drop : drops) {
                if (world.rand.nextFloat() <= chance) Block.spawnAsEntity(world, pos, drop);
            }
        }
        return true;
    }
}
