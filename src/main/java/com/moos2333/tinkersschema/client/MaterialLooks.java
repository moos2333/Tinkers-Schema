package com.moos2333.tinkersschema.client;

import com.moos2333.tinkersschema.TinkersSchema;
import com.moos2333.tinkersschema.config.DynamicMaterial;
import com.moos2333.tinkersschema.config.MaterialConfig.Looks;
import net.minecraft.util.ResourceLocation;
import slimeknights.tconstruct.library.client.MaterialRenderInfo;
import slimeknights.tconstruct.library.materials.Material;

final class MaterialLooks {

    private MaterialLooks() {
    }

    static void apply(Material material, Looks looks, int color) {
        String type = looks.getType();
        switch (type) {
            case "metal":
                material.setRenderInfo(new MaterialRenderInfo.Metal(
                        color, looks.getShininess(), looks.getBrightness(), looks.getHueshift()));
                return;
            case "metal_textured": {
                ResourceLocation texture = texture(looks, material);
                if (texture == null) return;
                material.setRenderInfo(new MaterialRenderInfo.MetalTextured(
                        texture, color, looks.getShininess(), looks.getBrightness(), looks.getHueshift()));
                return;
            }
            case "multicolor":
            case "inverse_multicolor": {
                Integer dark = color(looks.getDark(), "dark", material);
                Integer mid = color(looks.getMid(), "mid", material);
                Integer bright = color(looks.getBright(), "bright", material);
                if (dark == null || mid == null || bright == null) return;
                MaterialRenderInfo info = "multicolor".equals(type)
                        ? new MaterialRenderInfo.MultiColor(dark.intValue(), mid.intValue(), bright.intValue())
                        : new MaterialRenderInfo.InverseMultiColor(dark.intValue(), mid.intValue(), bright.intValue());
                material.setRenderInfo(info);
                return;
            }
            case "block": {
                ResourceLocation texture = texture(looks, material);
                if (texture == null) return;
                material.setRenderInfo(new MaterialRenderInfo.BlockTexture(texture));
                return;
            }
            case "colored":
            case "default":
                return;
            default:
                TinkersSchema.LOGGER.warn("Unknown looks type '{}' in material '{}'", type, material.getIdentifier());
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
}
