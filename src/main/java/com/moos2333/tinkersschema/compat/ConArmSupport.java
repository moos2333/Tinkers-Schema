package com.moos2333.tinkersschema.compat;

import com.moos2333.tinkersschema.config.MaterialConfig;
import net.minecraftforge.fml.common.Loader;
import org.apache.logging.log4j.Logger;
import slimeknights.tconstruct.library.materials.Material;

public final class ConArmSupport {

    public static final String MOD_ID = "conarm";

    private ConArmSupport() {
    }

    public static boolean applyStats(Material material, MaterialConfig.Armor armor, Logger logger, String identifier) {
        if (!Loader.isModLoaded(MOD_ID)) {
            logger.warn("Armor stats ignored in material '{}': conarm is not installed", identifier);
            return false;
        }
        return ArmorStats.apply(material, armor, logger, identifier);
    }

    private static final class ArmorStats {

        private ArmorStats() {
        }

        static boolean apply(Material material, MaterialConfig.Armor armor, Logger logger, String identifier) {
            boolean any = false;
            MaterialConfig.ArmorCore core = armor.getCore();
            if (core != null && core.isComplete()) {
                material.addStats(new c4.conarm.lib.materials.CoreMaterialStats(
                        core.getDurability(), core.getDefense()));
                any = true;
            } else if (core != null) {
                logger.warn("Incomplete armor core stats in material '{}'", identifier);
            }
            MaterialConfig.ArmorPlates plates = armor.getPlates();
            if (plates != null && plates.isComplete()) {
                material.addStats(new c4.conarm.lib.materials.PlatesMaterialStats(
                        plates.getModifier(), plates.getDurability(), plates.getToughness()));
                any = true;
            } else if (plates != null) {
                logger.warn("Incomplete armor plates stats in material '{}'", identifier);
            }
            MaterialConfig.ArmorTrim trim = armor.getTrim();
            if (trim != null && trim.isComplete()) {
                material.addStats(new c4.conarm.lib.materials.TrimMaterialStats(trim.getDurability()));
                any = true;
            } else if (trim != null) {
                logger.warn("Incomplete armor trim stats in material '{}'", identifier);
            }
            return any;
        }
    }
}
