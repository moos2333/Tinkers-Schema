package com.moos2333.tinkersschema.config;

import com.google.gson.Gson;
import com.moos2333.tinkersschema.Tags;
import com.moos2333.tinkersschema.common.FluidBlocks;
import net.minecraft.item.EnumRarity;
import net.minecraftforge.fluids.FluidRegistry;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

public final class FluidConfigLoader {

    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_]+");

    private FluidConfigLoader() {
    }

    public static void load(File configDir, Logger logger) {
        File dir = new File(configDir, Tags.MOD_ID + "/fluids");
        if (!dir.exists() && !dir.mkdirs()) {
            logger.warn("Failed to create directory: {}", dir);
            return;
        }
        File[] files = dir.listFiles((d, name) -> name.endsWith(".json"));
        if (files == null || files.length == 0) return;
        Registrar.load(files, logger);
    }

    private static final class Registrar {

        private static final class GsonHolder {
            static final Gson INSTANCE = new Gson();
        }

        private static void load(File[] files, Logger logger) {
            Arrays.sort(files);
            List<FluidBlocks.Entry> blocks = null;
            for (File file : files) {
                String name = file.getName();
                String fallbackId = name.substring(0, name.length() - 5);
                try {
                    String content = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).trim();
                    if (!content.isEmpty() && content.charAt(0) == '\uFEFF') content = content.substring(1).trim();
                    if (content.startsWith("[")) {
                        FluidConfig[] configs = GsonHolder.INSTANCE.fromJson(content, FluidConfig[].class);
                        if (configs != null) {
                            for (FluidConfig config : configs) {
                                FluidBlocks.Entry entry = loadOne(config, logger, name, null);
                                if (entry != null) {
                                    if (blocks == null) blocks = new ArrayList<>();
                                    blocks.add(entry);
                                }
                            }
                        }
                    } else {
                        FluidBlocks.Entry entry = loadOne(GsonHolder.INSTANCE.fromJson(content, FluidConfig.class), logger, name, fallbackId);
                        if (entry != null) {
                            if (blocks == null) blocks = new ArrayList<>();
                            blocks.add(entry);
                        }
                    }
                } catch (Exception e) {
                    logger.error("Failed to load: {}", name, e);
                }
            }
            if (blocks != null) FluidBlocks.install(blocks);
        }

        private static FluidBlocks.Entry loadOne(FluidConfig config, Logger logger, String name, String fallbackId) {
            if (config != null && (config.getId() == null || config.getId().trim().isEmpty())) {
                config.setId(fallbackId);
            }
            if (config == null || config.getId() == null || config.getId().trim().isEmpty()) {
                logger.warn("Skipped fluid config: {}", name);
                return null;
            }
            String id = config.getId().trim();
            if (!ID_PATTERN.matcher(id).matches()) {
                logger.warn("Invalid fluid id '{}'; use lowercase letters, digits and underscores only", id);
                return null;
            }
            if (FluidRegistry.getFluid(id) != null) {
                logger.warn("Fluid '{}' is already registered; skipped", id);
                return null;
            }
            String type = config.getType();
            if (!"molten".equals(type) && !"liquid".equals(type) && !"stone".equals(type)) {
                logger.warn("Unknown fluid type '{}' in '{}'; using molten", type, id);
                type = "molten";
            }
            int color = DynamicMaterial.resolveColor(config.getColor());
            DynamicFluid fluid = new DynamicFluid(id, color, type, LocalizedText.of(config.getName()));
            fluid.setUnlocalizedName(Tags.MOD_ID + "." + id);
            fluid.setTemperature(config.getTemperature());
            fluid.setLuminosity(config.getLuminosity());
            fluid.setDensity(config.getDensity());
            fluid.setViscosity(config.getViscosity());
            fluid.setGaseous(config.isGaseous());
            fluid.setRarity(rarity(config.getRarity(), logger, id));
            if (!FluidRegistry.registerFluid(fluid)) {
                logger.warn("Failed to register fluid '{}'", id);
                return null;
            }
            if (config.hasBucket()) {
                FluidRegistry.addBucketForFluid(fluid);
            }
            logger.info("Loaded custom fluid '{}'", id);
            return config.hasBlock() ? new FluidBlocks.Entry(fluid, id, !"liquid".equals(type)) : null;
        }

        private static EnumRarity rarity(String raw, Logger logger, String id) {
            if (raw == null || raw.isEmpty()) return EnumRarity.COMMON;
            switch (raw) {
                case "common":
                    return EnumRarity.COMMON;
                case "uncommon":
                    return EnumRarity.UNCOMMON;
                case "rare":
                    return EnumRarity.RARE;
                case "epic":
                    return EnumRarity.EPIC;
                default:
                    logger.warn("Unknown rarity '{}' in fluid '{}'; using common", raw, id);
                    return EnumRarity.COMMON;
            }
        }
    }
}
