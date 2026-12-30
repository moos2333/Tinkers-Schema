package com.moos2333.tinkersschema.traits;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.moos2333.tinkersschema.config.TraitConfig;
import net.minecraft.entity.EntityLivingBase;

import java.util.Random;

public final class TraitEffects {

    private static final float MAX_AMOUNT = 1_000_000f;

    public static final TraitEffects EMPTY = new TraitEffects(null);

    private final TraitCondition condition;
    private final PotionEffects potions;
    private final int fire;
    private final Amount heal;
    private final Amount healthPercentDelta;
    private final Amount healthDelta;
    private final boolean empty;

    public TraitEffects(TraitConfig.AfterHit source) {
        if (source == null) {
            this.condition = new TraitCondition(null);
            this.potions = PotionEffects.EMPTY;
            this.fire = 0;
            this.heal = null;
            this.healthPercentDelta = null;
            this.healthDelta = null;
            this.empty = true;
            return;
        }
        this.condition = new TraitCondition(source.getConditions());
        this.potions = PotionEffects.from(source.getPotions(), false);
        this.fire = source.getFire();
        this.heal = Amount.of(source.getHeal(), false, true);
        this.healthPercentDelta = Amount.of(source.getHealthPercentDelta(), true, false);
        this.healthDelta = Amount.of(source.getHealthDelta(), true, false);
        this.empty = potions.isEmpty() && fire == 0 && heal == null && healthPercentDelta == null && healthDelta == null;
    }

    public boolean isEmpty() { return empty; }

    public void apply(EntityLivingBase attacker, EntityLivingBase victim, float dealt, boolean critical, Random random) {
        if (empty || attacker == null || victim == null) return;
        if (attacker.getEntityWorld() == null || attacker.getEntityWorld().isRemote) return;
        if (dealt <= 0f || (condition.requiresTargetAlive() && !victim.isEntityAlive())) return;
        if (!condition.test(attacker, victim, critical)) return;
        if (!condition.roll(random)) return;

        potions.apply(attacker, victim, 1f);
        if (fire > 0 && victim.isEntityAlive() && !victim.isImmuneToFire()) victim.setFire(fire);
        applyAmount(heal, attacker, victim, false, false);
        applyAmount(healthPercentDelta, attacker, victim, true, true);
        applyAmount(healthDelta, attacker, victim, true, false);
    }

    private static void applyAmount(Amount amount, EntityLivingBase attacker, EntityLivingBase victim,
                                    boolean signed, boolean ofMax) {
        if (amount == null) return;
        EntityLivingBase target = amount.player ? attacker : victim;
        if (target == null || !target.isEntityAlive()) return;
        float max = target.getMaxHealth();
        if (!(max > 0f)) return;
        float value = ofMax ? amount.value * max : amount.value;
        if (!signed) {
            if (value > 0f) target.heal(value);
            return;
        }
        float next = target.getHealth() + value;
        if (next > max) next = max;
        else if (next <= 0f) next = Math.min(max, 1f);
        target.setHealth(next);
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
                    player = PotionEffects.isPlayer(target.getAsString());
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
