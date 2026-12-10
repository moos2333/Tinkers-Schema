package com.moos2333.tinkersschema.tools;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import slimeknights.tconstruct.library.tools.ToolCore;
import slimeknights.tconstruct.library.traits.ITrait;
import slimeknights.tconstruct.library.utils.EntityUtil;
import slimeknights.tconstruct.library.utils.ToolHelper;
import slimeknights.tconstruct.library.utils.TinkerUtil;

import java.util.List;

public final class RightClick {

    private static final int LUNGE = 0;
    private static final int SLAM = 1;
    private static final int BOOST = 2;

    private final int kind;
    private final int chargeTime;
    private final int minCharge;
    private final float power;
    private final int cooldown;
    private final float range;

    RightClick(int kind, int chargeTime, int minCharge, float power, int cooldown, float range) {
        this.kind = kind;
        this.chargeTime = chargeTime;
        this.minCharge = minCharge;
        this.power = power;
        this.cooldown = cooldown;
        this.range = range;
    }

    public ActionResult<ItemStack> onItemRightClick(ItemStack stack, EntityPlayer player, World world, EnumHand hand) {
        if (ToolHelper.isBroken(stack)) {
            return new ActionResult<>(EnumActionResult.FAIL, stack);
        }
        player.setActiveHand(hand);
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    public EnumAction getItemUseAction() {
        return EnumAction.BOW;
    }

    public int getMaxItemUseDuration() {
        return chargeTime;
    }

    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityLivingBase entity, int remaining) {
        int charged = chargeTime - remaining;
        if (charged < minCharge) return;
        float ratio = Math.min(1f, (float) charged / (float) chargeTime);
        switch (kind) {
            case SLAM:
                slam(stack, world, entity, ratio);
                break;
            case BOOST:
                boost(world, entity, ratio);
                break;
            default:
                lunge(stack, world, entity, ratio, charged);
        }
    }

    private void lunge(ItemStack stack, World world, EntityLivingBase entity, float ratio, int charged) {
        if (entity instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) entity;
            player.addExhaustion(0.2f * ratio);
            applyCooldown(stack, player);
        }
        entity.setSprinting(true);
        entity.motionY += Math.min(0.2d + 0.02d * charged, 0.56d);
        float speed = Math.min(0.05f * charged * power, 0.925f);
        float yaw = entity.rotationYaw / 180f * (float) Math.PI;
        float pitch = entity.rotationPitch / 180f * (float) Math.PI;
        entity.motionX = -Math.sin(yaw) * Math.cos(pitch) * speed;
        entity.motionZ = Math.cos(yaw) * Math.cos(pitch) * speed;
    }

    private void slam(ItemStack stack, World world, EntityLivingBase entity, float ratio) {
        if (world.isRemote) return;
        Vec3d eye = new Vec3d(entity.posX, entity.posY + entity.getEyeHeight(), entity.posZ);
        Vec3d look = entity.getLook(1f);
        RayTraceResult hit = EntityUtil.raytraceEntity(entity, eye, look, range, true);
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.ENTITY) return;

        Entity target = hit.entityHit;
        if (target == entity || !(target instanceof EntityLivingBase) || !(stack.getItem() instanceof ToolCore)) return;
        EntityLivingBase victim = (EntityLivingBase) target;
        ToolCore tool = (ToolCore) stack.getItem();

        float base = ToolHelper.getActualAttack(stack) * power * ratio;
        float damage = base;
        List<ITrait> traits = TinkerUtil.getTraitsOrdered(stack);
        boolean critical = false;
        for (ITrait trait : traits) {
            if (trait.isCriticalHit(stack, entity, victim)) critical = true;
        }
        for (ITrait trait : traits) {
            damage = trait.damage(stack, entity, victim, base, damage, critical);
        }
        if (critical) damage *= 1.5f;
        damage = ToolHelper.calcCutoffDamage(damage, tool.damageCutoff());

        float knock = tool.knockback();
        float sprint = entity.isSprinting() ? 1f : 0f;
        float yaw = entity.rotationYaw / 180f * (float) Math.PI;
        for (ITrait trait : traits) {
            knock = trait.knockBack(stack, entity, victim, damage, sprint, knock, critical);
        }

        float healthBefore = victim.getHealth();
        DamageSource source = entity instanceof EntityPlayer
                ? DamageSource.causePlayerDamage((EntityPlayer) entity)
                : DamageSource.causeMobDamage(entity);
        if (!victim.attackEntityFrom(source, damage)) return;
        victim.knockBack(entity, knock, -Math.sin(yaw), Math.cos(yaw));

        float dealt = healthBefore - victim.getHealth();
        for (ITrait trait : traits) {
            trait.onHit(stack, entity, victim, dealt, critical);
        }
        for (ITrait trait : traits) {
            trait.afterHit(stack, entity, victim, dealt, critical, true);
        }

        if (entity instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) entity;
            player.addExhaustion(0.2f * ratio);
            applyCooldown(stack, player);
            ToolHelper.damageTool(stack, 1, player);
        }
    }

    private void boost(World world, EntityLivingBase entity, float ratio) {
        if (!(entity instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) entity;
        if (!player.onGround) return;
        Vec3d look = player.getLook(1f).normalize();
        float speed = Math.min(6f * power * ratio, 12f);
        player.motionX = -look.x * speed;
        player.motionY = 0.2d + speed * 0.1d;
        player.motionZ = -look.z * speed;
        applyCooldown(player.getHeldItem(EnumHand.MAIN_HAND), player);
    }

    private void applyCooldown(ItemStack stack, EntityPlayer player) {
        if (cooldown > 0) {
            player.getCooldownTracker().setCooldown(stack.getItem(), cooldown);
        }
    }
}
