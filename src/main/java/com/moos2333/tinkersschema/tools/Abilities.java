package com.moos2333.tinkersschema.tools;

import com.moos2333.tinkersschema.config.ToolConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class Abilities {

    private final Sweep sweep;
    private final Till till;
    private final Till path;
    private final RightClick rightClick;
    private final Shear shear;

    private Abilities(Sweep sweep, Till till, Till path, RightClick rightClick, Shear shear) {
        this.sweep = sweep;
        this.till = till;
        this.path = path;
        this.rightClick = rightClick;
        this.shear = shear;
    }

    public static Abilities from(ToolConfig config) {
        ToolConfig.AbilitiesConfig source = config.getAbilities();
        if (source == null) return null;

        Sweep sweep = source.getSweep() != null
                ? new Sweep(source.getSweep().getRadius(), source.getSweep().getDamageMultiplier()) : null;
        Till till = source.getTill() != null ? Till.till(source.getTill().getRadius()) : null;
        Till path = source.getPath() != null ? Till.path(source.getPath().getRadius()) : null;
        RightClick rightClick = resolveRightClick(source.getRightClick());
        Shear shear = source.getShear() != null ? new Shear() : null;

        return sweep == null && till == null && path == null && rightClick == null && shear == null
                ? null : new Abilities(sweep, till, path, rightClick, shear);
    }

    private static RightClick resolveRightClick(ToolConfig.RightClickConfig source) {
        if (source == null || source.getType() == null) return null;
        int kind;
        switch (source.getType().toLowerCase(java.util.Locale.ROOT)) {
            case "lunge": kind = 0; break;
            case "slam":  kind = 1; break;
            case "boost": kind = 2; break;
            default: return null;
        }
        return new RightClick(kind, source.getChargeTime(), source.getMinCharge(), source.getPower(),
                source.getCooldown(), source.getRange());
    }

    public void dealDamage(ItemStack stack, EntityLivingBase attacker, Entity target, float damage, boolean hit) {
        if (hit && sweep != null) {
            sweep.apply(stack, attacker, target, damage);
        }
    }

    public EnumActionResult onItemUse(ItemStack stack, EntityPlayer player, World world, BlockPos pos, EnumHand hand,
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

    public ActionResult<ItemStack> onItemRightClick(ItemStack stack, EntityPlayer player, World world, EnumHand hand) {
        return rightClick.onItemRightClick(stack, player, world, hand);
    }

    public EnumAction getItemUseAction() {
        return rightClick.getItemUseAction();
    }

    public int getMaxItemUseDuration() {
        return rightClick.getMaxItemUseDuration();
    }

    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityLivingBase entity, int remaining) {
        rightClick.onPlayerStoppedUsing(stack, world, entity, remaining);
    }

    public boolean hasRightClick() {
        return rightClick != null;
    }

    public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer player, EntityLivingBase target, EnumHand hand) {
        return shear != null && shear.apply(stack, player, target, hand);
    }
}
