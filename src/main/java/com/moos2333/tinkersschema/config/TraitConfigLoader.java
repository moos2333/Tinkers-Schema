package com.moos2333.tinkersschema.config;

import com.google.gson.Gson;
import com.moos2333.tinkersschema.Tags;
import com.moos2333.tinkersschema.traits.DynamicTrait;
import org.apache.logging.log4j.Logger;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.Util;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class TraitConfigLoader {

    private static final class GsonHolder {
        static final Gson INSTANCE = new Gson();
    }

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
            String name = file.getName();
            String fallbackId = name.substring(0, name.length() - 5);
            try {
                String content = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).trim();
                if (!content.isEmpty() && content.charAt(0) == '\uFEFF') content = content.substring(1).trim();
                if (content.startsWith("[")) {
                    TraitConfig[] configs = GsonHolder.INSTANCE.fromJson(content, TraitConfig[].class);
                    if (configs != null) {
                        for (TraitConfig config : configs) {
                            loadOne(config, ids, logger, name, null);
                        }
                    }
                } else {
                    loadOne(GsonHolder.INSTANCE.fromJson(content, TraitConfig.class), ids, logger, name, fallbackId);
                }
            } catch (Exception e) {
                logger.error("Failed to load: {}", name, e);
            }
        }
    }

    private static void loadOne(TraitConfig config, Set<String> ids, Logger logger, String name, String fallbackId) {
        if (config != null && (config.getId() == null || config.getId().trim().isEmpty())) {
            config.setId(fallbackId);
        }
        if (config != null && register(config, ids)) {
            logger.info("Loaded custom trait '{}'", config.getId());
        } else {
            logger.warn("Skipped trait config: {}", name);
        }
    }

    private static boolean register(TraitConfig config, Set<String> ids) {
        String id = config.getId();
        if (id == null || id.trim().isEmpty()) return false;
        String normalized = Util.sanitizeLocalizationString(id.trim());
        if (normalized == null || normalized.isEmpty() || !ids.add(normalized)) return false;
        if (TinkerRegistry.getTrait(normalized) != null || TinkerRegistry.getModifier(normalized) != null) {
            return false;
        }
        config.setId(normalized);
        DynamicTrait trait = new DynamicTrait(config);
        TinkerRegistry.addTrait(trait);
        return true;
    }
}
