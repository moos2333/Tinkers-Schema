package com.moos2333.tinkersschema.traits;

import com.moos2333.tinkersschema.config.TraitConfig;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class PotionEffects {

    public static final PotionEffects EMPTY = new PotionEffects(Collections.emptyMap());

    private static final int MAX_DURATION = 32767;
    private static final float MAX_SCALE = 100f;

    private final Map<Potion, Spec> effects;

    private PotionEffects(Map<Potion, Spec> effects) {
        this.effects = effects;
    }

    public static PotionEffects from(Map<String, TraitConfig.PotionSpec> source, boolean defaultPlayer) {
        if (source == null || source.isEmpty() || ForgeRegistries.POTIONS == null) return EMPTY;
        Map<Potion, Spec> resolved = new HashMap<>();
        for (Map.Entry<String, TraitConfig.PotionSpec> entry : source.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) continue;
            Potion potion;
            try {
                potion = ForgeRegistries.POTIONS.getValue(new ResourceLocation(entry.getKey().trim()));
            } catch (IllegalArgumentException e) {
                continue;
            }
            if (potion == null) continue;
            TraitConfig.PotionSpec spec = entry.getValue();
            boolean player = spec.getTarget() == null ? defaultPlayer : isPlayer(spec.getTarget());
            resolved.put(potion, new Spec(spec.getDuration(), spec.getAmp(), player));
        }
        return resolved.isEmpty() ? EMPTY : new PotionEffects(resolved);
    }

    public boolean isEmpty() { return effects.isEmpty(); }

    public void apply(EntityLivingBase attacker, EntityLivingBase victim, float scale) {
        if (effects.isEmpty() || attacker == null) return;
        if (attacker.getEntityWorld() == null || attacker.getEntityWorld().isRemote) return;
        float factor = Float.isFinite(scale) && scale > 0f ? Math.min(scale, MAX_SCALE) : 1f;
        for (Map.Entry<Potion, Spec> entry : effects.entrySet()) {
            Spec spec = entry.getValue();
            EntityLivingBase target = spec.player ? attacker : victim;
            if (target == null || !target.isEntityAlive()) continue;
            int duration = Math.max(1, Math.min(MAX_DURATION, Math.round(spec.duration * factor)));
            target.addPotionEffect(new PotionEffect(entry.getKey(), duration, spec.amplifier));
        }
    }

    public static boolean isPlayer(String name) {
        return name != null && "player".equalsIgnoreCase(name.trim());
    }

    private static final class Spec {
        final int duration;
        final int amplifier;
        final boolean player;

        Spec(int duration, int amplifier, boolean player) {
            this.duration = duration;
            this.amplifier = amplifier;
            this.player = player;
        }
    }
}
