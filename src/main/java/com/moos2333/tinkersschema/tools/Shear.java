package com.moos2333.tinkersschema.tools;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.IShearable;
import slimeknights.tconstruct.library.utils.ToolHelper;

import java.util.List;
import java.util.Random;

public final class Shear {

    public boolean apply(ItemStack stack, EntityPlayer player, EntityLivingBase target, EnumHand hand) {
        if (player == null || !(target instanceof IShearable) || ToolHelper.isBroken(stack)) return false;
        World world = player.getEntityWorld();
        if (world == null) return false;

        IShearable shearable = (IShearable) target;
        BlockPos pos = target.getPosition();
        if (!shearable.isShearable(stack, world, pos)) return false;

        if (!world.isRemote) {
            int fortune = EnchantmentHelper.getEnchantmentLevel(Enchantments.FORTUNE, stack);
            List<ItemStack> drops = shearable.onSheared(stack, world, pos, fortune);
            if (drops == null) return true;
            Random random = world.rand;
            for (ItemStack drop : drops) {
                if (drop == null || drop.isEmpty()) continue;
                EntityItem entity = target.entityDropItem(drop, 1f);
                if (entity == null) continue;
                entity.motionY += random.nextFloat() * 0.05f;
                entity.motionX += (random.nextFloat() - random.nextFloat()) * 0.1f;
                entity.motionZ += (random.nextFloat() - random.nextFloat()) * 0.1f;
            }
            ToolHelper.damageTool(stack, 1, player);
        }
        player.swingArm(hand);
        player.spawnSweepParticles();
        return true;
    }
}
