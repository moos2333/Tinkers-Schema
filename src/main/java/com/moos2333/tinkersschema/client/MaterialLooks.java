package com.moos2333.tinkersschema.client;

import com.moos2333.tinkersschema.TinkersSchema;
import com.moos2333.tinkersschema.config.DynamicMaterial;
import com.moos2333.tinkersschema.config.MaterialConfig.Looks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.SimpleReloadableResourceManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.resource.ISelectiveResourceReloadListener;
import net.minecraftforge.client.resource.IResourceType;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import slimeknights.tconstruct.library.client.MaterialRenderInfo;
import slimeknights.tconstruct.library.materials.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Pattern;

@SideOnly(Side.CLIENT)
final class MaterialLooks {

    private static final Pattern SUFFIX_PATTERN = Pattern.compile("[a-z0-9_]+");
    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static boolean installed;

    private MaterialLooks() {
    }

    static void apply(Material material, Looks looks, int color) {
        applyLooks(material, looks, color);
        ENTRIES.add(new Entry(material, looks, color));
    }

    private static void applyLooks(Material material, Looks looks, int color) {
        String suffix = looks.getSuffix();
        if (!suffix.isEmpty() && !SUFFIX_PATTERN.matcher(suffix).matches()) {
            TinkersSchema.LOGGER.warn("Invalid looks.suffix '{}' in material '{}'", suffix, material.getIdentifier());
            suffix = "";
        }
        MaterialRenderInfo info = create(material, looks, color, suffix);
        if (info != null) {
            if (!suffix.isEmpty()) info.setTextureSuffix(suffix);
            material.setRenderInfo(info);
        }
    }

    static void installReloadListener() {
        if (installed || ENTRIES.isEmpty()) return;
        IResourceManager manager = Minecraft.getMinecraft().getResourceManager();
        if (!(manager instanceof SimpleReloadableResourceManager)) return;
        ((SimpleReloadableResourceManager) manager).registerReloadListener(new ReloadListener());
        installed = true;
    }

    private static MaterialRenderInfo create(Material material, Looks looks, int color, String suffix) {
        String type = looks.getType();
        switch (type) {
            case "metal":
                return new MaterialRenderInfo.Metal(
                        color, looks.getShininess(), looks.getBrightness(), looks.getHueshift());
            case "metal_textured": {
                ResourceLocation texture = texture(looks, material);
                return texture == null ? null : new MaterialRenderInfo.MetalTextured(
                        texture, color, looks.getShininess(), looks.getBrightness(), looks.getHueshift());
            }
            case "multicolor":
            case "inverse_multicolor": {
                Integer dark = color(looks.getDark(), "dark", material);
                Integer mid = color(looks.getMid(), "mid", material);
                Integer bright = color(looks.getBright(), "bright", material);
                if (dark == null || mid == null || bright == null) return null;
                return "multicolor".equals(type)
                        ? new MaterialRenderInfo.MultiColor(dark.intValue(), mid.intValue(), bright.intValue())
                        : new MaterialRenderInfo.InverseMultiColor(dark.intValue(), mid.intValue(), bright.intValue());
            }
            case "block": {
                ResourceLocation texture = texture(looks, material);
                return texture == null ? null : new MaterialRenderInfo.BlockTexture(texture);
            }
            case "colored":
            case "default":
                return suffix.isEmpty() ? null : new MaterialRenderInfo.Default(color);
            default:
                TinkersSchema.LOGGER.warn("Unknown looks type '{}' in material '{}'", type, material.getIdentifier());
                return null;
        }
    }

    private static ResourceLocation texture(Looks looks, Material material) {
        String raw = looks.getTexture();
        if (raw == null || raw.trim().isEmpty()) {
            TinkersSchema.LOGGER.warn("looks.texture is required in material '{}'", material.getIdentifier());
            return null;
        }
        try {
            return new ResourceLocation(raw.trim());
        } catch (RuntimeException e) {
            TinkersSchema.LOGGER.warn("Invalid looks.texture '{}' in material '{}'", raw, material.getIdentifier());
            return null;
        }
    }

    private static Integer color(String raw, String field, Material material) {
        if (raw == null || raw.trim().isEmpty()) {
            TinkersSchema.LOGGER.warn("looks.{} is required in material '{}'", field, material.getIdentifier());
            return null;
        }
        return Integer.valueOf(DynamicMaterial.resolveColor(raw));
    }

    private static final class Entry {
        final Material material;
        final Looks looks;
        final int color;

        Entry(Material material, Looks looks, int color) {
            this.material = material;
            this.looks = looks;
            this.color = color;
        }
    }

    private static final class ReloadListener implements ISelectiveResourceReloadListener {
        @Override
        public void onResourceManagerReload(IResourceManager manager, Predicate<IResourceType> types) {
            for (Entry entry : ENTRIES) {
                applyLooks(entry.material, entry.looks, entry.color);
            }
        }
    }
}
