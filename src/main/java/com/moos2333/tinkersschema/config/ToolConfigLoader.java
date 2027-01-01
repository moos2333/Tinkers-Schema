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

public final class ToolConfigLoader {

    private static final class GsonHolder {
        static final Gson INSTANCE = new Gson();
    }
    private static final List<ToolConfig> CONFIGS = new ArrayList<>();
    private static final Set<String> IDS = new HashSet<>();

    private ToolConfigLoader() {
    }

    public static void load(File configDir, Logger logger) {
        CONFIGS.clear();
        IDS.clear();
        File dir = new File(configDir, Tags.MOD_ID + "/tools");
        if (!dir.exists() && !dir.mkdirs()) {
            logger.warn("Failed to create directory: {}", dir);
            return;
        }
        File[] files = dir.listFiles((d, name) -> name.endsWith(".json"));
        if (files == null) return;
        Arrays.sort(files);
        for (File file : files) {
            try {
                String content = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).trim();
                if (!content.isEmpty() && content.charAt(0) == '\uFEFF') content = content.substring(1).trim();
                ToolConfig config = GsonHolder.INSTANCE.fromJson(content, ToolConfig.class);
                if (!addConfig(config)) {
                    logger.warn("Skipped tool config: {}", file.getName());
                }
            } catch (Exception e) {
                logger.error("Failed to load: {}", file.getName(), e);
            }
        }
        logger.info("Loaded {} tool config(s)", CONFIGS.size());
    }

    public static boolean addConfig(ToolConfig config) {
        if (config == null || !isValid(config)) return false;
        if (!IDS.add(config.getResourceLocation().toString())) return false;
        CONFIGS.add(config);
        return true;
    }

    private static boolean isValid(ToolConfig config) {
        if (config.getId() == null || config.getId().trim().isEmpty()) return false;
        if (config.getTooltype() == null || config.getTooltype().trim().isEmpty()) return false;
        List<ToolConfig.PartConfig> parts = config.getParts();
        if (parts == null || parts.isEmpty()) return false;
        for (ToolConfig.PartConfig part : parts) {
            if (part == null || part.getItem() == null || part.getType() == null) return false;
        }
        try {
            config.getResourceLocation();
        } catch (IllegalArgumentException e) {
            return false;
        }
        return true;
    }

    public static List<ToolConfig> getConfigs() {
        return Collections.unmodifiableList(CONFIGS);
    }

    public static void clear() {
        CONFIGS.clear();
        IDS.clear();
    }
}