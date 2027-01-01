package com.moos2333.tinkersschema.config;

import com.google.gson.Gson;
import com.moos2333.tinkersschema.Tags;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class PartConfigLoader {

    private static final Gson GSON = new Gson();
    private static final int MAX_COST = 65536;
    private static final List<PartConfig> CONFIGS = new ArrayList<>();
    private static final Set<String> IDS = new HashSet<>();

    private PartConfigLoader() {
    }

    public static void load(File configDir, Logger logger) {
        CONFIGS.clear();
        IDS.clear();
        File dir = new File(configDir, Tags.MOD_ID + "/parts");
        if (!dir.exists() && !dir.mkdirs()) {
            logger.warn("Failed to create directory: {}", dir);
            return;
        }
        File[] files = dir.listFiles((d, name) -> name.endsWith(".json"));
        if (files == null) return;
        Arrays.sort(files);
        for (File file : files) {
            String fileName = file.getName();
            String fallbackId = fileName.substring(0, fileName.length() - 5);
            try {
                String content = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).trim();
                if (!content.isEmpty() && content.charAt(0) == '\uFEFF') content = content.substring(1).trim();
                if (content.startsWith("[")) {
                    PartConfig[] configs = GSON.fromJson(content, PartConfig[].class);
                    if (configs != null) {
                        for (PartConfig config : configs) {
                            addOne(config, logger, fileName, fallbackId);
                        }
                    }
                } else {
                    addOne(GSON.fromJson(content, PartConfig.class), logger, fileName, fallbackId);
                }
            } catch (Exception e) {
                logger.error("Failed to load: {}", fileName, e);
            }
        }
        logger.info("Loaded {} part config(s)", CONFIGS.size());
    }

    private static void addOne(PartConfig config, Logger logger, String fileName, String fallbackId) {
        if (config != null && (config.getId() == null || config.getId().trim().isEmpty())) {
            config.setId(fallbackId);
        }
        if (config != null && addConfig(config, logger)) {
            logger.info("Loaded custom part '{}'", config.getId());
        } else {
            logger.warn("Skipped part config: {}", fileName);
        }
    }

    private static boolean addConfig(PartConfig config, Logger logger) {
        String id = config.getId();
        Integer cost = config.getCost();
        if (id == null || id.trim().isEmpty()) return false;
        id = id.trim().toLowerCase(java.util.Locale.ROOT);
        if (!id.matches("[a-z0-9_.-]+") || "_".equals(id) || ".".equals(id)) return false;
        if (cost == null || cost.intValue() <= 0) return false;
        if (!IDS.add(id)) return false;
        config.setId(id);
        config.setCost(Math.min(cost.intValue(), MAX_COST));
        CONFIGS.add(config);
        return true;
    }

    public static List<PartConfig> getConfigs() {
        return Collections.unmodifiableList(CONFIGS);
    }

    public static void clear() {
        CONFIGS.clear();
        IDS.clear();
    }
}
