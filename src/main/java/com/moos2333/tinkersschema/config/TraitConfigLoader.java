package com.moos2333.tinkersschema.config;

import com.google.gson.Gson;
import com.moos2333.tinkersschema.Tags;
import com.moos2333.tinkersschema.traits.DynamicTrait;
import org.apache.logging.log4j.Logger;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.Util;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class TraitConfigLoader {

    private static final Gson GSON = new Gson();

    private TraitConfigLoader() {
    }

    public static void load(File configDir, Logger logger) {
        Set<String> ids = new HashSet<>();
        File dir = new File(configDir, Tags.MOD_ID + "/traits");
        if (!dir.exists() && !dir.mkdirs()) {
            logger.warn("Failed to create directory: {}", dir);
            return;
        }
        File[] files = dir.listFiles((d, name) -> name.endsWith(".json"));
        if (files == null) return;
        Arrays.sort(files);
        for (File file : files) {
            try (InputStreamReader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
                TraitConfig config = GSON.fromJson(reader, TraitConfig.class);
                if (config != null && register(config, ids)) {
                    logger.info("Loaded custom trait '{}'", config.getId());
                } else {
                    logger.warn("Skipped trait config: {}", file.getName());
                }
            } catch (Exception e) {
                logger.error("Failed to load: {}", file.getName(), e);
            }
        }
    }

    private static boolean register(TraitConfig config, Set<String> ids) {
        String id = config.getId();
        if (id == null || id.trim().isEmpty()) return false;
        String normalized = Util.sanitizeLocalizationString(id.trim());
        if (normalized.isEmpty() || !ids.add(normalized)) return false;
        if (TinkerRegistry.getTrait(normalized) != null || TinkerRegistry.getModifier(normalized) != null) {
            return false;
        }
        config.setId(normalized);
        DynamicTrait trait = new DynamicTrait(config);
        TinkerRegistry.addTrait(trait);
        return true;
    }
}
