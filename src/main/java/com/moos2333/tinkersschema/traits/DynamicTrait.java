package com.moos2333.tinkersschema.traits;

import com.google.gson.JsonElement;
import com.moos2333.tinkersschema.config.LocalizedText;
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
    private static final Hook EMPTY_HOOK = new Hook(null);

    private final float attackBonus;
    private final float miningSpeedBonus;
    private final float attackSpeedMultiplier;
    private final int durabilityBonus;
    private final int modifierSlots;
    private final LocalizedText name;
    private final LocalizedText desc;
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
        this.name = LocalizedText.of(config.getName());
        this.desc = LocalizedText.of(config.getDesc());
        this.enchantments = resolveEnchantments(config.getEnchants());
        this.damage = Hook.of(config.getDamage());
        this.knockback = Hook.of(config.getKnockback());
        this.mining = Hook.of(config.getMining());
        this.durability = Hook.of(config.getDurability());
        TraitConfig.AfterHit afterHit = config.getAfterHit();
        this.afterHit = afterHit == null ? TraitEffects.EMPTY : new TraitEffects(afterHit);
    }

    @Override
    public String getLocalizedName() {
        return name != null ? name.get() : super.getLocalizedName();
    }

    @Override
    public String getLocalizedDesc() {
        return desc != null ? desc.get() : super.getLocalizedDesc();
    }

    private static Map<Enchantment, Integer> resolveEnchantments(Map<String, Integer> source) {
        if (source == null || source.isEmpty() || ForgeRegistries.ENCHANTMENTS == null) return Collections.emptyMap();
        Map<Enchantment, Integer> resolved = new HashMap<>();
        for (Map.Entry<String, Integer> entry : source.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) continue;
            Enchantment enchantment;
            try {
                enchantment = ForgeRegistries.ENCHANTMENTS.getValue(new ResourceLocation(entry.getKey().trim()));
            } catch (IllegalArgumentException e) {
                continue;
            }
            if (enchantment == null) continue;
            int level = Math.max(1, Math.min(entry.getValue(), Short.MAX_VALUE));
            int prev = resolved.getOrDefault(enchantment, 0);
            resolved.put(enchantment, Math.min(prev + level, Short.MAX_VALUE));
        }
        return resolved.isEmpty() ? Collections.emptyMap() : resolved;
    }

    @Override
    public void applyEffect(NBTTagCompound root, NBTTagCompound tag) {
        if (root == null) return;
        if (!TinkerUtil.hasTrait(root, identifier)) {
            if (attackBonus != 0f || miningSpeedBonus != 0f || attackSpeedMultiplier != 1f
                    || durabilityBonus != 0 || modifierSlots != 0) {
                ToolNBT data = TagUtil.getToolStats(root);
                if (attackBonus != 0f) data.attack += attackBonus;
                if (miningSpeedBonus != 0f) data.speed += miningSpeedBonus;
                if (attackSpeedMultiplier != 1f) data.attackSpeedMultiplier *= attackSpeedMultiplier;
                if (durabilityBonus != 0) data.durability += durabilityBonus;
                if (modifierSlots != 0) data.modifiers += modifierSlots;
                TagUtil.setToolTag(root, data.get());
            }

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
        if (!ready(hook, attacker, victim, critical) || !hook.condition.roll(random(attacker))) return newDamage;
        return hook.formula.apply(newDamage, damage, attacker, victim);
    }

    @Override
    public float knockBack(ItemStack stack, EntityLivingBase attacker, EntityLivingBase victim,
                           float damage, float knock, float currentKnock, boolean critical) {
        Hook hook = this.knockback;
        if (!ready(hook, attacker, victim, critical) || !hook.condition.roll(random(attacker))) return currentKnock;
        return hook.formula.apply(currentKnock, knock, attacker, victim);
    }

    @Override
    public void miningSpeed(ItemStack stack, PlayerEvent.BreakSpeed event) {
        Hook hook = this.mining;
        if (event == null || hook.formula.isIdentity()) return;
        EntityPlayer player = event.getEntityPlayer();
        if (!hook.condition.test(player, null, false)) return;
        int seed = (player != null ? player.getEntityId() : 0)
                ^ (event.getPos() != null ? event.getPos().hashCode() : 0)
                ^ (stack != null && stack.getTagCompound() != null ? stack.getTagCompound().hashCode() : 0);
        if (!hook.condition.rollDeterministic(seed)) return;
        float speed = hook.formula.apply(event.getNewSpeed(), event.getOriginalSpeed());
        event.setNewSpeed(speed > 0f ? speed : 0f);
    }

    @Override
    public int onToolDamage(ItemStack stack, int damage, int newDamage, EntityLivingBase entity) {
        Hook hook = this.durability;
        if (!ready(hook, entity, null, false) || !hook.condition.roll(random(entity))) return newDamage;
        return hook.formula.applyInt(newDamage, damage);
    }

    @Override
    public void afterHit(ItemStack stack, EntityLivingBase attacker, EntityLivingBase victim,
                         float damageDealt, boolean critical, boolean impact) {
        if (afterHit.isEmpty()) return;
        afterHit.apply(attacker, victim, damageDealt, critical, random(attacker));
    }

    private static boolean ready(Hook hook, EntityLivingBase attacker, EntityLivingBase victim, boolean critical) {
        return !hook.formula.isIdentity() && hook.condition.test(attacker, victim, critical);
    }

    private static Random random(EntityLivingBase entity) {
        return entity != null && entity.getEntityWorld() != null ? entity.getEntityWorld().rand : null;
    }

    private static final class Hook {
        final TraitCondition condition;
        final TraitFormula formula;

        private Hook(TraitConfig.Hook source) {
            this.condition = new TraitCondition(source != null ? source.getConditions() : null);
            this.formula = new TraitFormula(source);
        }

        static Hook of(TraitConfig.Hook source) {
            return source == null ? EMPTY_HOOK : new Hook(source);
        }
    }
}
