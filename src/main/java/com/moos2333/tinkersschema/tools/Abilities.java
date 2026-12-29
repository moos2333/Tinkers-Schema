package com.moos2333.tinkersschema.tools;

import com.moos2333.tinkersschema.TinkersSchema;
import com.moos2333.tinkersschema.config.ToolConfig;
import com.moos2333.tinkersschema.traits.PotionEffects;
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
    private final Ground ground;
    private final Charge charge;
    private final Offhand offhand;
    private final Shear shear;
    private final Harvest harvest;
    private final boolean disableShield;

    private Abilities(Sweep sweep, Ground ground, Charge charge, Offhand offhand, Shear shear, Harvest harvest,
                      boolean disableShield) {
        this.sweep = sweep;
        this.ground = ground;
        this.charge = charge;
        this.offhand = offhand;
        this.shear = shear;
        this.harvest = harvest;
        this.disableShield = disableShield;
    }

    public static Abilities from(ToolConfig config) {
        ToolConfig.AbilitiesConfig source = config.getAbilities();
        if (source == null) return null;

        Sweep sweep = source.getSweep() != null
                ? new Sweep(source.getSweep().getRadius(), source.getSweep().getDamageMultiplier()) : null;
        Ground ground = resolveGround(source, config.getId());
        Charge charge = resolveCharge(source, config.getId());
        Offhand offhand = source.getOffhand() != null
                ? new Offhand(source.getOffhand().getDamageMultiplier(), source.getOffhand().getCooldownMultiplier()) : null;
        Shear shear = source.getShear() != null ? new Shear() : null;
        Harvest harvest = source.getHarvest() != null ? new Harvest(source.getHarvest().getRadius()) : null;
        boolean disableShield = source.getDisableShield() != null;

        return sweep == null && ground == null && charge == null && offhand == null && shear == null
                && harvest == null && !disableShield
                ? null : new Abilities(sweep, ground, charge, offhand, shear, harvest, disableShield);
    }

    private static Ground resolveGround(ToolConfig.AbilitiesConfig source, String id) {
        if (source.getGround() != null) {
            return Ground.of(source.getGround().getMode(), source.getGround().getRadius());
        }
        ToolConfig.GroundConfig legacyTill = source.getLegacyTill();
        ToolConfig.GroundConfig legacyPath = source.getLegacyPath();
        if (legacyTill == null && legacyPath == null) return null;

        TinkersSchema.LOGGER.warn("Tool '{}' uses deprecated abilities.till/abilities.path; use abilities.ground with mode instead", id);
        return Ground.of(
                legacyTill != null ? Till.till(legacyTill.getRadius()) : null,
                legacyPath != null ? Till.path(legacyPath.getRadius()) : null);
    }

    private static Charge resolveCharge(ToolConfig.AbilitiesConfig source, String id) {
        ToolConfig.ChargeConfig cfg = source.getCharge();
        if (cfg == null) cfg = source.getLegacyRightClick();
        if (cfg == null || cfg.getEffect() == null) return null;

        if (cfg.usedLegacyKey()) {
            TinkersSchema.LOGGER.warn("Tool '{}' uses deprecated abilities.rightClick.type; use abilities.charge.effect instead", id);
        }

        int effect;
        switch (cfg.getEffect().trim().toLowerCase(java.util.Locale.ROOT)) {
            case "lunge":  effect = Charge.LUNGE; break;
            case "slam":   effect = Charge.SLAM; break;
            case "boost":  effect = Charge.BOOST; break;
            case "potion": effect = Charge.POTION; break;
            default: return null;
        }
        PotionEffects potions = effect == Charge.POTION
                ? PotionEffects.from(cfg.getPotions(), true) : PotionEffects.EMPTY;
        if (effect == Charge.POTION && potions.isEmpty()) return null;
        return new Charge(effect, cfg.getChargeTime(), cfg.getMinCharge(), cfg.getPower(),
                cfg.getCooldown(), cfg.getRange(), potions);
    }

    public void dealDamage(ItemStack stack, EntityLivingBase attacker, Entity target, float damage, boolean hit) {
        if (hit && sweep != null) {
            sweep.apply(stack, attacker, target, damage);
        }
    }

    public EnumActionResult onItemUse(ItemStack stack, EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        EnumActionResult result = ground != null
                ? ground.apply(stack, player, world, pos, hand, facing, hitX, hitY, hitZ)
                : EnumActionResult.PASS;
        if (harvest != null && result != EnumActionResult.SUCCESS) {
            EnumActionResult harvested = harvest.apply(stack, player, world, pos, hand, facing, hitX, hitY, hitZ);
            if (harvested != EnumActionResult.PASS) result = harvested;
        }
        return result;
    }

    public ActionResult<ItemStack> onItemRightClick(ItemStack stack, EntityPlayer player, World world, EnumHand hand) {
        return charge.onItemRightClick(stack, player, world, hand);
    }

    public ActionResult<ItemStack> onOffhandRightClick(ItemStack stack, EntityPlayer player, World world, EnumHand hand) {
        return offhand.apply(stack, player, world, hand);
    }

    public EnumAction getItemUseAction() {
        return charge.getItemUseAction();
    }

    public int getMaxItemUseDuration() {
        return charge.getMaxItemUseDuration();
    }

    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityLivingBase entity, int remaining) {
        charge.onPlayerStoppedUsing(stack, world, entity, remaining);
    }

    public boolean hasCharge() {
        return charge != null;
    }

    public boolean hasOffhand() {
        return offhand != null;
    }

    public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer player, EntityLivingBase target, EnumHand hand) {
        return shear != null && shear.apply(stack, player, target, hand);
    }

    public boolean canDisableShield() {
        return disableShield;
    }
}
