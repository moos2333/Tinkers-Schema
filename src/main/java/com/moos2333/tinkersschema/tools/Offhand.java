package com.moos2333.tinkersschema.tools;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.item.EntityPainting;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.SPacketAnimation;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import slimeknights.tconstruct.library.tools.ToolCore;
import slimeknights.tconstruct.library.utils.EntityUtil;
import slimeknights.tconstruct.library.utils.ToolHelper;

public final class Offhand {

    private static final float REACH = 3.0f;
    private static final float KNOCKBACK = 0.1f;
    private static final int OFFHAND_ANIMATION = 3;

    private final float damageMultiplier;
    private final float cooldownMultiplier;

    Offhand(float damageMultiplier, float cooldownMultiplier) {
        this.damageMultiplier = damageMultiplier;
        this.cooldownMultiplier = cooldownMultiplier;
    }

    public ActionResult<ItemStack> apply(ItemStack stack, EntityPlayer player, World world, EnumHand hand) {
        if (hand != EnumHand.OFF_HAND) return null;
        if (ToolHelper.isBroken(stack)) return new ActionResult<>(EnumActionResult.FAIL, stack);
        if (world.isRemote) return new ActionResult<>(EnumActionResult.SUCCESS, stack);
        if (player.getCooldownTracker().hasCooldown(stack.getItem())) {
            return new ActionResult<>(EnumActionResult.PASS, stack);
        }

        Vec3d eye = player.getPositionEyes(1f);
        Vec3d look = player.getLook(1f);
        Vec3d end = eye.add(look.scale(REACH));
        RayTraceResult blockHit = world.rayTraceBlocks(eye, end, false, true, false);
        double blockDist = blockHit != null && blockHit.typeOfHit == RayTraceResult.Type.BLOCK
                ? eye.distanceTo(blockHit.hitVec) : REACH;

        RayTraceResult hit = EntityUtil.raytraceEntity(player, eye, look, REACH, true);
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.ENTITY) {
            return new ActionResult<>(EnumActionResult.PASS, stack);
        }
        Entity target = hit.entityHit;
        if (target == player || !(target instanceof EntityLivingBase)
                || eye.distanceTo(hit.hitVec) >= blockDist || !(stack.getItem() instanceof ToolCore)) {
            return new ActionResult<>(EnumActionResult.PASS, stack);
        }
        if (target instanceof EntityBoat || target instanceof EntityItemFrame
                || target instanceof EntityPainting || target instanceof EntityArmorStand) {
            return new ActionResult<>(EnumActionResult.PASS, stack);
        }

        player.getCooldownTracker().setCooldown(stack.getItem(), cooldownTicks(stack));
        Combat.strike(stack, player, (EntityLivingBase) target,
                ToolHelper.getActualAttack(stack) * damageMultiplier, KNOCKBACK, true);

        player.swingArm(EnumHand.OFF_HAND);
        if (player instanceof EntityPlayerMP) {
            ((EntityPlayerMP) player).connection.sendPacket(new SPacketAnimation(player, OFFHAND_ANIMATION));
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    private int cooldownTicks(ItemStack stack) {
        float speed = ToolHelper.getActualAttackSpeed(stack);
        if (speed <= 0f) return 20;
        return Math.max(5, (int) Math.ceil(20.0d / speed * cooldownMultiplier));
    }
}
