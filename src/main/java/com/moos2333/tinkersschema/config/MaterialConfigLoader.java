package com.moos2333.tinkersschema.config;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.moos2333.tinkersschema.Tags;
import com.moos2333.tinkersschema.TinkersSchema;
import com.moos2333.tinkersschema.common.FluidBlocks;
import com.moos2333.tinkersschema.compat.ConArmSupport;
import com.moos2333.tinkersschema.config.MaterialConfig.Armor;
import com.moos2333.tinkersschema.config.MaterialConfig.Bow;
import com.moos2333.tinkersschema.config.MaterialConfig.BowString;
import com.moos2333.tinkersschema.config.MaterialConfig.Extra;
import com.moos2333.tinkersschema.config.MaterialConfig.Fletching;
import com.moos2333.tinkersschema.config.MaterialConfig.Handle;
import com.moos2333.tinkersschema.config.MaterialConfig.Head;
import com.moos2333.tinkersschema.config.MaterialConfig.Shaft;
import com.moos2333.tinkersschema.config.MaterialConfig.Stats;
import net.minecraft.item.ItemStack;
import net.minecraft.item.EnumRarity;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import org.apache.logging.log4j.Logger;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.materials.ArrowShaftMaterialStats;
import slimeknights.tconstruct.library.materials.BowMaterialStats;
import slimeknights.tconstruct.library.materials.BowStringMaterialStats;
import slimeknights.tconstruct.library.materials.ExtraMaterialStats;
import slimeknights.tconstruct.library.materials.FletchingMaterialStats;
import slimeknights.tconstruct.library.materials.HandleMaterialStats;
import slimeknights.tconstruct.library.materials.HeadMaterialStats;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.modifiers.IModifier;
import slimeknights.tconstruct.library.traits.ITrait;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public final class MaterialConfigLoader {

    private static final class GsonHolder {
        static final Gson INSTANCE = new Gson();
    }

    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_]+");

    private static final String[] FORMS = {"ingot", "nugget", "block", "shard", "fragment", "gem"};
    private static final int[] FORM_VALUES = {
            Material.VALUE_Ingot, Material.VALUE_Nugget, Material.VALUE_Block,
            Material.VALUE_Shard, Material.VALUE_Fragment, Material.VALUE_Gem
    };
    private static final int VALUE_BASE = Material.VALUE_Ingot;
    private static final Set<String> CASTING_SUFFIX_FORMS = new HashSet<>(Arrays.asList("ingot", "nugget", "block"));
    private static final int MAX_VALUE = Material.VALUE_Block * 1024;

    private static List<DeferredItem> deferredItems;
    private static List<DeferredTrait> deferredTraits;
    private static List<FluidBlocks.Entry> fluidBlocks;

    private MaterialConfigLoader() {
    }

    public static void load(File configDir, Logger logger) {
        File dir = new File(configDir, Tags.MOD_ID + "/materials");
        if (!dir.exists() && !dir.mkdirs()) {
            logger.warn("Failed to create directory: {}", dir);
            return;
        }
        File[] files = dir.listFiles((d, name) -> name.endsWith(".json"));
        if (files == null) return;
        fluidBlocks = null;
        Arrays.sort(files);
        for (File file : files) {
            String name = file.getName();
            String fallbackId = name.substring(0, name.length() - 5);
            try {
                String content = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).trim();
                if (!content.isEmpty() && content.charAt(0) == '\uFEFF') content = content.substring(1).trim();
                if (content.startsWith("[")) {
                    MaterialConfig[] configs = GsonHolder.INSTANCE.fromJson(content, MaterialConfig[].class);
                    if (configs != null) {
                        for (MaterialConfig config : configs) {
                            loadOne(config, logger, name, null);
                        }
                    }
                } else {
                    loadOne(GsonHolder.INSTANCE.fromJson(content, MaterialConfig.class), logger, name, fallbackId);
                }
            } catch (Exception e) {
                logger.error("Failed to load: {}", name, e);
            }
        }
        if (fluidBlocks != null) {
            FluidBlocks.install(fluidBlocks);
            fluidBlocks = null;
        }
    }

    public static void finish() {
        if (deferredTraits != null) {
            for (DeferredTrait deferred : deferredTraits) {
                ITrait trait = resolveTrait(deferred.traitId);
                if (trait != null) {
                    if (deferred.statPart != null) {
                        deferred.material.addTrait(trait, deferred.statPart);
                    } else {
                        deferred.material.addTrait(trait);
                    }
                } else {
                    TinkersSchema.LOGGER.warn("Unknown trait '{}' in material '{}'", deferred.traitId, deferred.material.identifier);
                }
            }
            deferredTraits = null;
        }
        if (deferredItems != null) {
            for (DeferredItem deferred : deferredItems) {
                ItemStack stack = DynamicMaterial.resolveItem(deferred.itemId);
                if (stack == null) {
                    TinkersSchema.LOGGER.warn("Unknown item '{}' in material '{}'", deferred.itemId, deferred.material.identifier);
                    continue;
                }
                deferred.material.addItem(stack, 1, deferred.castValue);
                if (deferred.fluid != null) {
                    TinkerRegistry.registerMelting(stack, deferred.fluid, deferred.meltValue);
                    if (deferred.form == FORM_BLOCK) {
                        TinkerRegistry.registerBasinCasting(stack, ItemStack.EMPTY, deferred.fluid, deferred.castValue);
                    } else {
                        ItemStack cast = castForForm(deferred.form);
                        if (cast != null) {
                            TinkerRegistry.registerTableCasting(stack, cast, deferred.fluid, deferred.castValue);
                        }
                    }
                }
                if (deferred.representative) {
                    deferred.material.setRepresentativeItem(stack);
                }
            }
            deferredItems = null;
        }
    }

    private static ITrait resolveTrait(String id) {
        ITrait trait = TinkerRegistry.getTrait(id);
        if (trait != null) return trait;
        IModifier modifier = TinkerRegistry.getModifier(id);
        return modifier instanceof ITrait ? (ITrait) modifier : null;
    }

    private static final int FORM_INGOT = 0;
    private static final int FORM_NUGGET = 1;
    private static final int FORM_BLOCK = 2;

    private static ItemStack castForForm(int form) {
        if (form == FORM_INGOT) return TinkerSmeltery.castIngot;
        if (form == FORM_NUGGET) return TinkerSmeltery.castNugget;
        return null;
    }

    private static void loadOne(MaterialConfig config, Logger logger, String name, String fallbackId) {
        if (config != null && (config.getId() == null || config.getId().trim().isEmpty())) {
            config.setId(fallbackId);
        }
        if (config != null && register(config, logger, name)) {
            logger.info("Loaded custom material '{}'", config.getId());
        } else {
            logger.warn("Skipped material config: {}", name);
        }
    }

    private static boolean register(MaterialConfig config, Logger logger, String name) {
        String id = config.getId();
        if (id == null || id.trim().isEmpty()) return false;
        String identifier = id.trim();
        if (!ID_PATTERN.matcher(identifier).matches()) {
            logger.warn("Invalid material id '{}'; use lowercase letters, digits and underscores only", identifier);
            return false;
        }
        if (TinkerRegistry.getMaterial(identifier) != Material.UNKNOWN) {
            return false;
        }

        int color = DynamicMaterial.resolveColor(config.getColor());
        LocalizedText materialName = LocalizedText.of(config.getName());
        Material material = new DynamicMaterial(identifier, color, materialName);
        Fluid fluid = resolveFluid(config.getFluid(), materialName, color, identifier, logger);
        if (config.getLooks() != null) {
            TinkersSchema.proxy.applyMaterialLooks(material, config.getLooks(), color);
        }

        Stats stats = config.getStats();
        boolean hasStats = applyStats(material, stats, logger, identifier);
        if (!hasStats) {
            logger.warn("Material '{}' has no usable stats; parts cannot be made from it", identifier);
        }

        int[][] formValues = resolveFormValues(config.getBase(), identifier, logger);
        boolean smeltery = !Boolean.FALSE.equals(config.getSmeltery());
        boolean hasItems = applyItems(material, config.getItems(), fluid, formValues[0], formValues[1], smeltery, logger, identifier);

        if (fluid != null) {
            material.setFluid(fluid);
            if (smeltery) {
                material.setCastable(true);
                TinkerSmeltery.registerToolpartMeltingCasting(material);
            }
        }
        Boolean override = config.getCraftableOverride();
        boolean craftable = Boolean.TRUE.equals(override) || (hasItems && !Boolean.FALSE.equals(override));
        if (craftable) {
            material.setCraftable(true);
        }

        deferTraits(material, config.getTraits());

        config.setId(identifier);
        TinkerRegistry.addMaterial(material);
        return true;
    }

    private static Fluid resolveFluid(JsonElement element, LocalizedText materialName, int color,
                                      String identifier, Logger logger) {
        if (element == null || element.isJsonNull()) return null;
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            String id = element.getAsString().trim();
            if (id.isEmpty()) return null;
            Fluid existing = DynamicMaterial.resolveFluid(id);
            if (existing == null) logger.warn("Unknown fluid '{}' in material '{}'", id, identifier);
            return existing;
        }
        if (!element.isJsonObject()) {
            logger.warn("Invalid fluid config in material '{}'", identifier);
            return null;
        }
        return InlineFluid.create(element, materialName, color, identifier, logger);
    }

    private static final class InlineFluid {

        static Fluid create(JsonElement element, LocalizedText materialName, int color,
                            String identifier, Logger logger) {
            FluidConfig config = GsonHolder.INSTANCE.fromJson(element, FluidConfig.class);
            if (config == null) return null;
            if (FluidRegistry.getFluid(identifier) != null) {
                logger.warn("Fluid '{}' is already registered; skipped inline fluid for material '{}'", identifier, identifier);
                return null;
            }
            int fluidColor = config.getColor() == null ? color : DynamicMaterial.resolveColor(config.getColor());
            String type = config.getType();
            LocalizedText inline = LocalizedText.of(config.getName());
            LocalizedText display = inline != null ? inline
                    : (materialName != null ? materialName.withFormat(parsePrefix(config.getPrefix(), logger, identifier),
                            "liquid".equals(type) ? "%s" : "Molten %s",
                            "liquid".equals(type) ? "%s" : "熔融%s") : null);
            DynamicFluid fluid = new DynamicFluid(identifier, fluidColor, type, display);
            fluid.setUnlocalizedName(Tags.MOD_ID + "." + identifier);
            fluid.setTemperature(config.getTemperature());
            fluid.setLuminosity(config.getLuminosity());
            fluid.setDensity(config.getDensity());
            fluid.setViscosity(config.getViscosity());
            fluid.setGaseous(config.isGaseous());
            fluid.setRarity(rarity(config.getRarity(), logger, identifier));
            if (!FluidRegistry.registerFluid(fluid)) {
                logger.warn("Failed to register inline fluid '{}' for material '{}'", identifier, identifier);
                return null;
            }
            if (config.hasBucket()) FluidRegistry.addBucketForFluid(fluid);
            if (config.hasBlock()) {
                if (fluidBlocks == null) fluidBlocks = new ArrayList<>();
                fluidBlocks.add(new FluidBlocks.Entry(fluid, identifier, !"liquid".equals(type)));
            }
            logger.info("Loaded inline fluid '{}' for material '{}'", identifier, identifier);
            return fluid;
        }

        private static Map<String, String> parsePrefix(JsonElement element, Logger logger, String identifier) {
            if (element == null || element.isJsonNull()) return null;
            if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
                String raw = element.getAsString();
                if (raw == null || raw.trim().isEmpty()) return null;
                Map<String, String> single = new LinkedHashMap<>(1);
                single.put("*", raw.trim());
                return single;
            }
            if (!element.isJsonObject()) {
                logger.warn("Invalid prefix format for fluid '{}'; ignoring", identifier);
                return null;
            }
            Map<String, String> formats = new LinkedHashMap<>();
            for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
                JsonElement value = entry.getValue();
                if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
                    logger.warn("Non-string prefix format '{}' for fluid '{}'; ignoring", entry.getKey(), identifier);
                    continue;
                }
                String text = value.getAsString().trim();
                String code = entry.getKey() != null ? entry.getKey().trim().toLowerCase(Locale.ROOT) : "";
                if (!text.isEmpty() && !code.isEmpty()) formats.put(code, text);
            }
            return formats.isEmpty() ? null : formats;
        }

        private static EnumRarity rarity(String raw, Logger logger, String identifier) {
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
                    logger.warn("Unknown rarity '{}' in fluid for material '{}'; using common", raw, identifier);
                    return EnumRarity.COMMON;
            }
        }
    }

    private static boolean applyStats(Material material, Stats stats, Logger logger, String identifier) {
        if (stats == null) return false;
        boolean any = false;
        Head head = stats.getHead();
        if (head != null && head.isComplete()) {
            material.addStats(new HeadMaterialStats(head.getDurability(), head.getMiningSpeed(),
                    head.getAttack(), head.getHarvestLevel()));
            any = true;
        } else if (head != null) {
            logger.warn("Incomplete head stats in material '{}'", identifier);
        }
        Handle handle = stats.getHandle();
        if (handle != null && handle.isComplete()) {
            material.addStats(new HandleMaterialStats(handle.getModifier(), handle.getDurability()));
            any = true;
        } else if (handle != null) {
            logger.warn("Incomplete handle stats in material '{}'", identifier);
        }
        Extra extra = stats.getExtra();
        if (extra != null && extra.isComplete()) {
            material.addStats(new ExtraMaterialStats(extra.getDurability()));
            any = true;
        } else if (extra != null) {
            logger.warn("Incomplete extra stats in material '{}'", identifier);
        }
        Bow bow = stats.getBow();
        if (bow != null && bow.isComplete()) {
            material.addStats(new BowMaterialStats(bow.getDrawSpeed(), bow.getRange(), bow.getBonusDamage()));
            any = true;
        } else if (bow != null) {
            logger.warn("Incomplete bow stats in material '{}'", identifier);
        }
        BowString bowString = stats.getBowString();
        if (bowString != null && bowString.isComplete()) {
            material.addStats(new BowStringMaterialStats(bowString.getMultiplier()));
            any = true;
        } else if (bowString != null) {
            logger.warn("Incomplete bowstring stats in material '{}'", identifier);
        }
        Shaft shaft = stats.getShaft();
        if (shaft != null && shaft.isComplete()) {
            material.addStats(new ArrowShaftMaterialStats(shaft.getMultiplier(), shaft.getBonusAmmo()));
            any = true;
        } else if (shaft != null) {
            logger.warn("Incomplete shaft stats in material '{}'", identifier);
        }
        Fletching fletching = stats.getFletching();
        if (fletching != null && fletching.isComplete()) {
            material.addStats(new FletchingMaterialStats(fletching.getAccuracy(), fletching.getMultiplier()));
            any = true;
        } else if (fletching != null) {
            logger.warn("Incomplete fletching stats in material '{}'", identifier);
        }
        Armor armor = stats.getArmor();
        if (armor != null) {
            any |= ConArmSupport.applyStats(material, armor, logger, identifier);
        }
        return any;
    }

    private static int[][] resolveFormValues(Integer base, String identifier, Logger logger) {
        int[] melt = FORM_VALUES.clone();
        int[] cast = FORM_VALUES.clone();
        if (base == null) return new int[][]{melt, cast};
        long scaledBase = base.longValue();
        if (scaledBase <= 0 || scaledBase > MAX_VALUE) {
            logger.warn("Invalid base value {} in material '{}'; must be 1-{}, using standard values", base, identifier, MAX_VALUE);
            return new int[][]{melt, cast};
        }
        if (scaledBase == VALUE_BASE) return new int[][]{melt, cast};
        for (int i = 0; i < FORM_VALUES.length; i++) {
            long scaled = scaledBase * FORM_VALUES[i];
            melt[i] = (int) Math.min(MAX_VALUE, scaled / VALUE_BASE);
            cast[i] = (int) Math.min(MAX_VALUE, (scaled + VALUE_BASE - 1) / VALUE_BASE);
            if (melt[i] < 1) melt[i] = 1;
            if (cast[i] < 1) cast[i] = 1;
        }
        return new int[][]{melt, cast};
    }

    private static boolean applyItems(Material material, Map<String, JsonElement> items, Fluid fluid,
                                      int[] meltValues, int[] castValues, boolean smeltery,
                                      Logger logger, String identifier) {
        if (items == null || items.isEmpty()) return false;
        Set<String> suffixes = fluid != null && smeltery ? new HashSet<>(2) : null;
        boolean any = false;
        for (Map.Entry<String, JsonElement> entry : items.entrySet()) {
            String key = entry.getKey() != null ? entry.getKey().trim().toLowerCase(Locale.ROOT) : "";
            int form = formIndex(key);
            if (form < 0) {
                logger.warn("Unknown item form '{}' in material '{}'", entry.getKey(), identifier);
                continue;
            }
            List<String> values = itemSources(entry.getValue(), logger, key, identifier);
            if (values.isEmpty()) continue;
            boolean representative = "ingot".equals(key);
            for (String raw : values) {
                String value = raw.trim();
                if (value.isEmpty()) continue;
                if (value.indexOf(':') >= 0) {
                    deferItem(material, value, meltValues[form], castValues[form],
                            smeltery ? fluid : null, representative, form);
                    representative = false;
                    any = true;
                    continue;
                }
                String ore = key + value;
                material.addItem(ore, 1, castValues[form]);
                any = true;
                if (representative) {
                    material.setRepresentativeItem(ore);
                    representative = false;
                }
                if (fluid != null && smeltery) {
                    if (CASTING_SUFFIX_FORMS.contains(key)) {
                        suffixes.add(value);
                    } else {
                        TinkerRegistry.registerMelting(ore, fluid, meltValues[form]);
                    }
                }
            }
        }
        if (suffixes != null) {
            for (String suffix : suffixes) {
                TinkerSmeltery.registerOredictMeltingCasting(fluid, suffix);
            }
        }
        return any;
    }

    private static List<String> itemSources(JsonElement element, Logger logger, String key, String identifier) {
        List<String> values = new ArrayList<>(1);
        if (element == null || element.isJsonNull()) return values;
        if (element.isJsonPrimitive()) {
            JsonPrimitive primitive = element.getAsJsonPrimitive();
            if (primitive.isString()) values.add(primitive.getAsString());
            else logger.warn("Invalid item source in '{}' of material '{}'", key, identifier);
        } else if (element.isJsonArray()) {
            for (JsonElement item : element.getAsJsonArray()) {
                if (item == null || !item.isJsonPrimitive() || !item.getAsJsonPrimitive().isString()) {
                    logger.warn("Invalid item source in '{}' of material '{}'", key, identifier);
                    continue;
                }
                values.add(item.getAsString());
            }
        } else {
            logger.warn("Invalid item source in '{}' of material '{}'", key, identifier);
        }
        return values;
    }

    private static void deferTraits(Material material, JsonElement traits) {
        if (traits == null || traits.isJsonNull()) return;
        if (traits.isJsonArray()) {
            for (JsonElement entry : traits.getAsJsonArray()) {
                deferFlatTrait(material, entry);
            }
            return;
        }
        if (traits.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : traits.getAsJsonObject().entrySet()) {
                String part = entry.getKey();
                if (part == null || part.trim().isEmpty()) continue;
                if (!entry.getValue().isJsonArray()) {
                    TinkersSchema.LOGGER.warn("Trait part '{}' in material '{}' must be an array of trait ids", part, material.identifier);
                    continue;
                }
                String statPart = "all".equals(part.trim().toLowerCase(java.util.Locale.ROOT)) ? null : part.trim();
                for (JsonElement trait : entry.getValue().getAsJsonArray()) {
                    if (trait == null || trait.isJsonNull() || !trait.isJsonPrimitive()) continue;
                    String traitId = trait.getAsString();
                    if (traitId.trim().isEmpty()) continue;
                    if (deferredTraits == null) deferredTraits = new ArrayList<>();
                    deferredTraits.add(new DeferredTrait(material, traitId.trim(), statPart));
                }
            }
            return;
        }
        TinkersSchema.LOGGER.warn("Invalid traits block in material '{}'; use an array or an object of part name to trait id array", material.identifier);
    }

    private static void deferFlatTrait(Material material, JsonElement entry) {
        if (entry == null || entry.isJsonNull() || !entry.isJsonPrimitive()) return;
        String traitId = entry.getAsString();
        if (traitId.trim().isEmpty()) return;
        if (deferredTraits == null) deferredTraits = new ArrayList<>();
        deferredTraits.add(new DeferredTrait(material, traitId.trim(), null));
    }

    private static void deferItem(Material material, String itemId, int meltValue, int castValue,
                                  Fluid fluid, boolean representative, int form) {
        if (deferredItems == null) deferredItems = new ArrayList<>();
        deferredItems.add(new DeferredItem(material, itemId, meltValue, castValue, fluid, representative, form));
    }

    private static int formIndex(String key) {
        for (int i = 0; i < FORMS.length; i++) {
            if (FORMS[i].equals(key)) return i;
        }
        return -1;
    }

    private static final class DeferredItem {
        final Material material;
        final String itemId;
        final int meltValue;
        final int castValue;
        final Fluid fluid;
        final boolean representative;
        final int form;

        DeferredItem(Material material, String itemId, int meltValue, int castValue,
                     Fluid fluid, boolean representative, int form) {
            this.material = material;
            this.itemId = itemId;
            this.meltValue = meltValue;
            this.castValue = castValue;
            this.fluid = fluid;
            this.representative = representative;
            this.form = form;
        }
    }

    private static final class DeferredTrait {
        final Material material;
        final String traitId;
        final String statPart;

        DeferredTrait(Material material, String traitId, String statPart) {
            this.material = material;
            this.traitId = traitId;
            this.statPart = statPart;
        }
    }
}
