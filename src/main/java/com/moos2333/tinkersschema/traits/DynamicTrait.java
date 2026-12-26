package com.moos2333.tinkersschema.traits;

import com.moos2333.tinkersschema.config.TraitConfig;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import slimeknights.tconstruct.library.tools.ToolNBT;
import slimeknights.tconstruct.library.traits.AbstractTrait;
import slimeknights.tconstruct.library.utils.TagUtil;
import slimeknights.tconstruct.library.utils.ToolBuilder;
import slimeknights.tconstruct.library.utils.TinkerUtil;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public final class DynamicTrait extends AbstractTrait {

    private static final int DEFAULT_COLOR = 0xFFFFFF;

    private final float attackBonus;
    private final float miningSpeedBonus;
    private final float attackSpeedMultiplier;
    private final int durabilityBonus;
    private final int modifierSlots;
    private final Map<Enchantment, Integer> enchantments;
    private final Hook damage;
    private final Hook knockback;
    private final Hook mining;
    private final Hook durability;
    private final TraitEffects afterHit;

    public DynamicTrait(TraitConfig config) {
        super(config.getId(), DEFAULT_COLOR);
        TraitConfig.Stats stats = config.getStats();
        this.attackBonus = stats != null ? stats.getAttackBonus() : 0f;
        this.miningSpeedBonus = stats != null ? stats.getMiningSpeedBonus() : 0f;
        this.attackSpeedMultiplier = stats != null ? stats.getAttackSpeedMultiplier() : 1f;
        this.durabilityBonus = stats != null ? stats.getDurabilityBonus() : 0;
        this.modifierSlots = stats != null ? stats.getModifierSlots() : 0;
        this.enchantments = resolveEnchantments(config.getEnchants());
        this.damage = Hook.of(config.getDamage());
        this.knockback = Hook.of(config.getKnockback());
        this.mining = Hook.of(config.getMining());
        this.durability = Hook.of(config.getDurability());
        this.afterHit = new TraitEffects(config.getAfterHit());
    }

    private static Map<Enchantment, Integer> resolveEnchantments(Map<String, Integer> source) {
        if (source == null || source.isEmpty() || ForgeRegistries.ENCHANTMENTS == null) return Collections.emptyMap();
        Map<Enchantment, Integer> resolved = new HashMap<>();
        for (Map.Entry<String, Integer> entry : source.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) continue;
            Enchantment enchantment;
            try {
                enchantment = ForgeRegistries.ENCHANTMENTS.getValue(new ResourceLocation(entry.getKey()));
            } catch (IllegalArgumentException e) {
                continue;
            }
            if (enchantment == null) continue;
            int level = Math.max(1, Math.min(entry.getValue(), Short.MAX_VALUE));
            resolved.merge(enchantment, level, Integer::sum);
        }
        return resolved.isEmpty() ? Collections.emptyMap() : resolved;
    }

    @Override
    public void applyEffect(NBTTagCompound root, NBTTagCompound tag) {
        if (!TinkerUtil.hasTrait(root, identifier)) {
            boolean modified = false;
            ToolNBT data = TagUtil.getToolStats(root);
            if (attackBonus != 0f) { data.attack += attackBonus; modified = true; }
            if (miningSpeedBonus != 0f) { data.speed += miningSpeedBonus; modified = true; }
            if (attackSpeedMultiplier != 1f) { data.attackSpeedMultiplier *= attackSpeedMultiplier; modified = true; }
            if (durabilityBonus != 0) { data.durability += durabilityBonus; modified = true; }
            if (modifierSlots != 0) { data.modifiers += modifierSlots; modified = true; }
            if (modified) TagUtil.setToolTag(root, data.get());

            for (Map.Entry<Enchantment, Integer> entry : enchantments.entrySet()) {
                int cap = Math.min(entry.getValue(), entry.getKey().getMaxLevel());
                for (int i = 0; i < cap; i++) {
                    ToolBuilder.addEnchantment(root, entry.getKey());
                }
            }
        }
        super.applyEffect(root, tag);
    }

    @Override
    public float damage(ItemStack stack, EntityLivingBase attacker, EntityLivingBase victim,
                        float damage, float newDamage, boolean critical) {
        Hook hook = this.damage;
        if (hook == null || hook.formula.isIdentity() || !hook.condition.test(attacker, victim, critical)) {
            return newDamage;
        }
        if (!TraitCondition.roll(hook.chance, random(attacker))) return newDamage;
        return hook.formula.apply(newDamage, damage);
    }

    @Override
    public float knockBack(ItemStack stack, EntityLivingBase attacker, EntityLivingBase victim,
                           float damage, float knock, float currentKnock, boolean critical) {
        if (knockback == null || knockback.formula.isIdentity() || !knockback.condition.test(attacker, victim, critical)) {
            return currentKnock;
        }
        if (!TraitCondition.roll(knockback.chance, random(attacker))) return currentKnock;
        return knockback.formula.apply(currentKnock, knock);
    }

    @Override
    public void miningSpeed(ItemStack stack, PlayerEvent.BreakSpeed event) {
        if (mining == null || mining.formula.isIdentity() || event == null) return;
        EntityPlayer player = event.getEntityPlayer();
        if (!mining.condition.test(player, null, false)) return;
        int seed = (player != null ? player.getEntityId() : 0) ^ event.getPos().hashCode()
                ^ (stack.getTagCompound() != null ? stack.getTagCompound().hashCode() : 0);
        if (!TraitCondition.rollDeterministic(mining.chance, seed)) return;
        float speed = mining.formula.apply(event.getNewSpeed(), event.getOriginalSpeed());
        event.setNewSpeed(Float.isFinite(speed) && speed > 0f ? speed : 0f);
    }

    @Override
    public int onToolDamage(ItemStack stack, int damage, int newDamage, EntityLivingBase entity) {
        if (this.durability == null || this.durability.formula.isIdentity()
                || !this.durability.condition.test(entity, null, false)) {
            return newDamage;
        }
        if (!TraitCondition.roll(this.durability.chance, random(entity))) return newDamage;
        return this.durability.formula.applyInt(newDamage, damage);
    }

    @Override
    public void afterHit(ItemStack stack, EntityLivingBase attacker, EntityLivingBase victim,
                         float damageDealt, boolean critical, boolean impact) {
        if (afterHit.isEmpty()) return;
        afterHit.apply(attacker, victim, damageDealt, critical, random(attacker));
    }

    private static Random random(EntityLivingBase entity) {
        return entity != null && entity.getEntityWorld() != null ? entity.getEntityWorld().rand : null;
    }

    private static final class Hook {
        final TraitCondition condition;
        final TraitFormula formula;
        final float chance;

        private Hook(TraitConfig.Hook source) {
            this.condition = new TraitCondition(source.getCondition());
            this.formula = new TraitFormula(source);
            this.chance = source.getChance();
        }

        static Hook of(TraitConfig.Hook source) {
            return source == null ? null : new Hook(source);
        }
    }
}
