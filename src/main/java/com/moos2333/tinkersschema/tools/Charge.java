package com.moos2333.tinkersschema.tools;

import com.moos2333.tinkersschema.traits.PotionEffects;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import slimeknights.tconstruct.library.tools.ToolCore;
import slimeknights.tconstruct.library.utils.EntityUtil;
import slimeknights.tconstruct.library.utils.ToolHelper;

public final class Charge {

    static final int LUNGE = 0;
    static final int SLAM = 1;
    static final int BOOST = 2;
    static final int POTION = 3;

    private final int effect;
    private final int chargeTime;
    private final int minCharge;
    private final float power;
    private final int cooldown;
    private final float range;
    private final PotionEffects potions;

    Charge(int effect, int chargeTime, int minCharge, float power, int cooldown, float range, PotionEffects potions) {
        this.effect = effect;
        this.chargeTime = chargeTime;
        this.minCharge = minCharge;
        this.power = power;
        this.cooldown = cooldown;
        this.range = range;
        this.potions = potions != null ? potions : PotionEffects.EMPTY;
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
        if (entity == null || stack == null || ToolHelper.isBroken(stack)) return;
        int charged = chargeTime - remaining;
        if (charged < minCharge) return;
        float ratio = Math.min(1f, (float) charged / (float) chargeTime);
        switch (effect) {
            case SLAM:
                slam(stack, world, entity, ratio);
                break;
            case BOOST:
                boost(stack, entity, ratio);
                break;
            case POTION:
                potion(stack, entity, ratio);
                break;
            default:
                lunge(stack, entity, ratio, charged);
        }
    }

    private void lunge(ItemStack stack, EntityLivingBase entity, float ratio, int charged) {
        if (entity instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) entity;
            player.addExhaustion(0.2f * ratio);
            applyCooldown(stack, player);
        }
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
        if (!Combat.strike(stack, entity, victim, base, tool.knockback(), false)) return;

        if (entity instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) entity;
            player.addExhaustion(0.2f * ratio);
            applyCooldown(stack, player);
            ToolHelper.damageTool(stack, 1, player);
        }
    }

    private void boost(ItemStack stack, EntityLivingBase entity, float ratio) {
        if (!(entity instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) entity;
        if (!player.onGround) return;
        Vec3d look = player.getLook(1f).normalize();
        float speed = Math.min(6f * power * ratio, 12f);
        player.motionX = -look.x * speed;
        player.motionY = 0.2d + speed * 0.1d;
        player.motionZ = -look.z * speed;
        applyCooldown(stack, player);
    }

    private void potion(ItemStack stack, EntityLivingBase entity, float ratio) {
        if (entity instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) entity;
            player.addExhaustion(0.2f * ratio);
            applyCooldown(stack, player);
        }
        potions.apply(entity, null, ratio);
    }

    private void applyCooldown(ItemStack stack, EntityPlayer player) {
        if (cooldown > 0) {
            player.getCooldownTracker().setCooldown(stack.getItem(), cooldown);
        }
    }
}
