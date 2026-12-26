package com.moos2333.tinkersschema.traits;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.moos2333.tinkersschema.config.TraitConfig;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public final class TraitEffects {

    private static final float MAX_AMOUNT = 1_000_000f;

    public static final TraitEffects EMPTY = new TraitEffects(null);

    private final TraitCondition condition;
    private final Map<Potion, PotionSpec> potions;
    private final Amount heal;
    private final Amount healthPercent;
    private final Amount healthDelta;
    private final boolean empty;

    public TraitEffects(TraitConfig.AfterHit source) {
        if (source == null) {
            this.condition = new TraitCondition(null);
            this.potions = Collections.emptyMap();
            this.heal = null;
            this.healthPercent = null;
            this.healthDelta = null;
            this.empty = true;
            return;
        }
        this.condition = new TraitCondition(source.getConditions());
        this.potions = resolvePotions(source.getPotions());
        this.heal = Amount.of(source.getHeal(), false, true);
        this.healthPercent = Amount.of(source.getHealthPercent(), true, false);
        this.healthDelta = Amount.of(source.getHealthDelta(), true, false);
        this.empty = potions.isEmpty() && heal == null && healthPercent == null && healthDelta == null;
    }

    public boolean isEmpty() { return empty; }

    public void apply(EntityLivingBase attacker, EntityLivingBase victim, float dealt, boolean critical, Random random) {
        if (empty || attacker == null || victim == null) return;
        if (attacker.getEntityWorld() == null || attacker.getEntityWorld().isRemote) return;
        if (dealt <= 0f || !victim.isEntityAlive()) return;
        if (!condition.test(attacker, victim, critical)) return;
        if (!condition.roll(random)) return;

        for (Map.Entry<Potion, PotionSpec> entry : potions.entrySet()) {
            EntityLivingBase target = entry.getValue().player ? attacker : victim;
            if (target != null && target.isEntityAlive()) {
                target.addPotionEffect(new PotionEffect(entry.getKey(), entry.getValue().duration, entry.getValue().amplifier));
            }
        }
        applyAmount(heal, attacker, victim, false);
        applyAmount(healthPercent, attacker, victim, true);
        applyAmount(healthDelta, attacker, victim, true);
    }

    private static void applyAmount(Amount amount, EntityLivingBase attacker, EntityLivingBase victim, boolean signed) {
        if (amount == null) return;
        EntityLivingBase target = amount.player ? attacker : victim;
        if (target == null || !target.isEntityAlive()) return;
        float max = target.getMaxHealth();
        if (!(max > 0f)) return;
        float value = amount.value;
        if (!signed) {
            if (value > 0f) target.heal(value);
            return;
        }
        float next = Math.max(0f, Math.min(max, target.getHealth() + value));
        target.setHealth(next);
    }

    private static Map<Potion, PotionSpec> resolvePotions(Map<String, TraitConfig.PotionSpec> source) {
        if (source == null || source.isEmpty() || ForgeRegistries.POTIONS == null) return Collections.emptyMap();
        Map<Potion, PotionSpec> resolved = new HashMap<>();
        for (Map.Entry<String, TraitConfig.PotionSpec> entry : source.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) continue;
            Potion potion;
            try {
                potion = ForgeRegistries.POTIONS.getValue(new ResourceLocation(entry.getKey()));
            } catch (IllegalArgumentException e) {
                continue;
            }
            if (potion == null) continue;
            TraitConfig.PotionSpec spec = entry.getValue();
            resolved.put(potion, new PotionSpec(spec.getDuration(), spec.getAmplifier(), isPlayer(spec.getTarget())));
        }
        return resolved.isEmpty() ? Collections.emptyMap() : resolved;
    }

    private static boolean isPlayer(String name) {
        return "player".equalsIgnoreCase(name);
    }

    private static final class PotionSpec {
        final int duration;
        final int amplifier;
        final boolean player;

        PotionSpec(int duration, int amplifier, boolean player) {
            this.duration = duration;
            this.amplifier = amplifier;
            this.player = player;
        }
    }

    private static final class Amount {
        final float value;
        final boolean player;

        Amount(float value, boolean player) {
            this.value = value;
            this.player = player;
        }

        static Amount of(JsonElement element, boolean signed, boolean defaultPlayer) {
            if (element == null || element.isJsonNull()) return null;
            float value;
            boolean player = defaultPlayer;
            if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
                value = element.getAsFloat();
            } else if (element.isJsonObject()) {
                JsonObject obj = element.getAsJsonObject();
                JsonElement amount = obj.get("amount");
                value = amount != null && amount.isJsonPrimitive() && amount.getAsJsonPrimitive().isNumber()
                        ? amount.getAsFloat() : 0f;
                JsonElement target = obj.get("target");
                if (target != null && target.isJsonPrimitive()) {
                    player = isPlayer(target.getAsString());
                }
            } else {
                return null;
            }
            if (!Float.isFinite(value)) return null;
            value = Math.max(-MAX_AMOUNT, Math.min(value, MAX_AMOUNT));
            if (!signed && value <= 0f) return null;
            return value == 0f ? null : new Amount(value, player);
        }
    }
}
