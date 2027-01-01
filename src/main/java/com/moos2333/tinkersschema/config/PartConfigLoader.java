package com.moos2333.tinkersschema.config;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.moos2333.tinkersschema.Tags;
import org.apache.logging.log4j.Logger;
import slimeknights.tconstruct.library.materials.Material;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PartConfigLoader {

    private static final class GsonHolder {
        static final Gson INSTANCE = new Gson();
    }
    private static final int MAX_COST = 65536;
    private static final Pattern COST_PATTERN = Pattern.compile("^(\\d+(?:\\.\\d+)?)?\\s*([A-Za-z\\x{4E00}-\\x{9FFF}]+)?$",
            Pattern.CASE_INSENSITIVE);
    private static final Map<String, Integer> UNITS = new HashMap<>();
    private static final List<PartConfig> CONFIGS = new ArrayList<>();
    private static final Set<String> IDS = new HashSet<>();

    static {
        UNITS.put("nugget", Material.VALUE_Nugget);
        UNITS.put("fragment", Material.VALUE_Fragment);
        UNITS.put("shard", Material.VALUE_Shard);
        UNITS.put("ingot", Material.VALUE_Ingot);
        UNITS.put("gem", Material.VALUE_Gem);
        UNITS.put("block", Material.VALUE_Block);
        UNITS.put("粒", Material.VALUE_Nugget);
        UNITS.put("碎屑", Material.VALUE_Fragment);
        UNITS.put("碎片", Material.VALUE_Shard);
        UNITS.put("锭", Material.VALUE_Ingot);
        UNITS.put("宝石", Material.VALUE_Gem);
        UNITS.put("块", Material.VALUE_Block);
    }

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
                    PartConfig[] configs = GsonHolder.INSTANCE.fromJson(content, PartConfig[].class);
                    if (configs != null) {
                        for (PartConfig config : configs) {
                            addOne(config, logger, fileName, fallbackId);
                        }
                    }
                } else {
                    addOne(GsonHolder.INSTANCE.fromJson(content, PartConfig.class), logger, fileName, fallbackId);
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
        if (config != null && addConfig(config)) {
            logger.info("Loaded custom part '{}' (cost {})", config.getId(), config.getCostValue());
        } else {
            logger.warn("Skipped part config: {}", fileName);
        }
    }

    private static boolean addConfig(PartConfig config) {
        String id = config.getId();
        Integer cost = parseCost(config.getCost());
        if (id == null || id.trim().isEmpty()) return false;
        id = id.trim().toLowerCase(Locale.ROOT);
        if (!id.matches("[a-z0-9_.-]+") || "_".equals(id) || ".".equals(id)) return false;
        if (cost == null) return false;
        if (!IDS.add(id)) return false;
        config.setId(id);
        config.setCostValue(Math.min(cost.intValue(), MAX_COST));
        CONFIGS.add(config);
        return true;
    }

    private static Integer parseCost(JsonElement element) {
        if (element == null || !element.isJsonPrimitive()) return null;
        JsonPrimitive primitive = element.getAsJsonPrimitive();
        if (primitive.isNumber()) return integral(primitive.getAsDouble());
        if (!primitive.isString()) return null;
        Matcher matcher = COST_PATTERN.matcher(primitive.getAsString().trim());
        if (!matcher.matches()) return null;
        String number = matcher.group(1);
        String unit = matcher.group(2);
        if (unit == null) return number == null ? null : integral(Double.parseDouble(number));
        Integer value = UNITS.get(unit.toLowerCase(Locale.ROOT));
        if (value == null) return null;
        double multiplier = number == null ? 1 : Double.parseDouble(number);
        if (multiplier <= 0) return null;
        return integral(multiplier * value.intValue());
    }

    private static Integer integral(double value) {
        double rounded = Math.rint(value);
        if (rounded <= 0 || rounded > Integer.MAX_VALUE || Math.abs(value - rounded) > 1e-6) return null;
        return (int) rounded;
    }

    public static List<PartConfig> getConfigs() {
        return Collections.unmodifiableList(CONFIGS);
    }

    public static void clear() {
        CONFIGS.clear();
        IDS.clear();
    }
}
