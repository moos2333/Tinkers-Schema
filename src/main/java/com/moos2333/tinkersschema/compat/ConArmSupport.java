package com.moos2333.tinkersschema.compat;

import c4.conarm.lib.materials.CoreMaterialStats;
import c4.conarm.lib.materials.PlatesMaterialStats;
import c4.conarm.lib.materials.TrimMaterialStats;
import com.moos2333.tinkersschema.config.MaterialConfig;
import net.minecraftforge.fml.common.Loader;
import org.apache.logging.log4j.Logger;
import slimeknights.tconstruct.library.materials.Material;

public final class ConArmSupport {

    public static final String MOD_ID = "conarm";

    private ConArmSupport() {
    }

    public static void applyStats(Material material, MaterialConfig.Armor armor, Logger logger, String identifier) {
        if (!Loader.isModLoaded(MOD_ID)) {
            logger.warn("Armor stats ignored in material '{}': conarm is not installed", identifier);
            return;
        }
        MaterialConfig.ArmorCore core = armor.getCore();
        if (core != null && core.isComplete()) {
            material.addStats(new CoreMaterialStats(core.getDurability(), core.getDefense()));
        } else if (core != null) {
            logger.warn("Incomplete armor core stats in material '{}'", identifier);
        }
        MaterialConfig.ArmorPlates plates = armor.getPlates();
        if (plates != null && plates.isComplete()) {
            material.addStats(new PlatesMaterialStats(plates.getModifier(), plates.getDurability(),
                    plates.getToughness()));
        } else if (plates != null) {
            logger.warn("Incomplete armor plates stats in material '{}'", identifier);
        }
        MaterialConfig.ArmorTrim trim = armor.getTrim();
        if (trim != null && trim.isComplete()) {
            material.addStats(new TrimMaterialStats(trim.getDurability()));
        } else if (trim != null) {
            logger.warn("Incomplete armor trim stats in material '{}'", identifier);
        }
    }
}
