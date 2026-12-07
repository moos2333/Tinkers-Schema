package com.moos2333.tinkersschema.tools;

import com.moos2333.tinkersschema.config.ToolConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class Abilities {

    private final Sweep sweep;
    private final Till till;
    private final Till path;

    private Abilities(Sweep sweep, Till till, Till path) {
        this.sweep = sweep;
        this.till = till;
        this.path = path;
    }

    public static Abilities from(ToolConfig config) {
        ToolConfig.AbilitiesConfig source = config.getAbilities();
        if (source == null) return null;

        Sweep sweep = source.getSweep() != null
                ? new Sweep(source.getSweep().getRadius(), source.getSweep().getDamageMultiplier()) : null;
        Till till = source.getTill() != null ? Till.till(source.getTill().getRadius()) : null;
        Till path = source.getPath() != null ? Till.path(source.getPath().getRadius()) : null;

        return sweep == null && till == null && path == null ? null : new Abilities(sweep, till, path);
    }

    public void dealDamage(ItemStack stack, EntityLivingBase attacker, Entity target, float damage) {
        if (sweep != null) {
            sweep.apply(stack, attacker, target, damage);
        }
    }

    public EnumActionResult onItemUse(ItemStack stack, EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        EnumActionResult result = EnumActionResult.PASS;
        if (till != null) {
            result = till.apply(stack, player, world, pos, hand, facing, hitX, hitY, hitZ);
        }
        if (path != null && result != EnumActionResult.SUCCESS) {
            result = path.apply(stack, player, world, pos, hand, facing, hitX, hitY, hitZ);
        }
        return result;
    }
}
