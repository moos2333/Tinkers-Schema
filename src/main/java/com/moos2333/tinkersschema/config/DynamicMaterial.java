package com.moos2333.tinkersschema.config;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import slimeknights.tconstruct.library.Util;
import slimeknights.tconstruct.library.materials.Material;

import java.util.Locale;

public final class DynamicMaterial extends Material {

    private final LocalizedText name;

    public DynamicMaterial(String identifier, int color, LocalizedText name) {
        super(identifier, color);
        this.name = name;
    }

    @Override
    public String getLocalizedName() {
        return name != null ? name.get() : super.getLocalizedName();
    }

    static ItemStack resolveItem(String itemId) {
        Item item = Item.getByNameOrId(itemId);
        return item != null ? new ItemStack(item, 1, 0) : null;
    }

    static Fluid resolveFluid(String fluidId) {
        if (fluidId == null || fluidId.trim().isEmpty()) return null;
        String name = fluidId.trim();
        int split = name.lastIndexOf(':');
        if (split >= 0) name = name.substring(split + 1);
        return FluidRegistry.getFluid(name);
    }

    public static int resolveColor(String raw) {
        if (raw == null) return DEFAULT;
        String value = raw.trim();
        if (value.isEmpty()) return DEFAULT;
        String digits;
        if (value.charAt(0) == '#') {
            digits = value.substring(1);
        } else if (value.length() > 2 && value.charAt(0) == '0'
                && (value.charAt(1) == 'x' || value.charAt(1) == 'X')) {
            digits = value.substring(2);
        } else {
            try {
                TextFormatting formatting = TextFormatting.valueOf(value.toUpperCase(Locale.ROOT));
                int color = formatting.getColorIndex();
                return color >= 0 ? Util.enumChatFormattingToColor(formatting) : DEFAULT;
            } catch (IllegalArgumentException e) {
                return DEFAULT;
            }
        }
        try {
            long parsed = Long.parseLong(digits, 16);
            return (int) Math.max(0L, Math.min(parsed, 0xFFFFFFL));
        } catch (NumberFormatException e) {
            return DEFAULT;
        }
    }

    private static final int DEFAULT = 0xFFFFFF;
}
