package com.moos2333.tinkersschema.config;

import com.google.gson.JsonElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.Language;
import net.minecraft.client.resources.LanguageManager;
import net.minecraft.util.text.translation.I18n;
import net.minecraftforge.fml.common.FMLCommonHandler;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class LocalizedText {

    private final String fallback;
    private final Map<String, String> variants;
    private final String key;

    private LocalizedText(String fallback, Map<String, String> variants, String key) {
        this.fallback = fallback;
        this.variants = variants;
        this.key = key;
    }

    public static LocalizedText of(JsonElement element) {
        if (element == null || element.isJsonNull()) return null;
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            String raw = element.getAsString();
            if (raw == null) return null;
            String trimmed = raw.trim();
            if (trimmed.isEmpty()) return null;
            if (trimmed.charAt(0) == '@') {
                String key = trimmed.substring(1).trim();
                return key.isEmpty() ? null : new LocalizedText(null, null, key);
            }
            String text = clean(raw);
            return text == null ? null : new LocalizedText(text, null, null);
        }
        if (!element.isJsonObject()) return null;
        Map<String, String> map = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
            JsonElement value = entry.getValue();
            if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) continue;
            String text = clean(value.getAsString());
            String code = entry.getKey() != null ? entry.getKey().trim().toLowerCase(Locale.ROOT) : "";
            if (text != null && !code.isEmpty()) map.put(code, text);
        }
        if (map.isEmpty()) return null;
        String fallback = map.get("en_us");
        if (fallback == null) fallback = map.values().iterator().next();
        return new LocalizedText(fallback, map, null);
    }

    public LocalizedText withFormat(Map<String, String> formats, String enDefault, String zhDefault) {
        if (variants != null) {
            Map<String, String> mapped = new LinkedHashMap<>();
            for (Map.Entry<String, String> entry : variants.entrySet()) {
                String code = entry.getKey();
                String template = pick(formats, code);
                mapped.put(code, format(entry.getValue(), template,
                        template == null && code.startsWith("zh") ? zhDefault : enDefault));
            }
            String fallback = mapped.get("en_us");
            if (fallback == null) fallback = mapped.values().iterator().next();
            return new LocalizedText(fallback, mapped, null);
        }
        return fallback != null
                ? new LocalizedText(format(fallback, pick(formats, null), enDefault), null, null) : null;
    }

    private static String pick(Map<String, String> formats, String code) {
        if (formats == null) return null;
        String wildcard = formats.get("*");
        return code != null && formats.containsKey(code) ? formats.get(code) : wildcard;
    }

    private static String format(String name, String template, String defaultTemplate) {
        String pattern = template != null && !template.trim().isEmpty() ? template.trim() : defaultTemplate;
        if (pattern == null || pattern.isEmpty()) return name;
        int index = pattern.indexOf("%s");
        return index >= 0 ? pattern.substring(0, index) + name + pattern.substring(index + 2) : pattern + name;
    }

    public String get() {
        if (key != null) return I18n.translateToLocal(key);
        if (variants == null || !FMLCommonHandler.instance().getEffectiveSide().isClient()) return fallback;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null) return fallback;
        LanguageManager manager = mc.getLanguageManager();
        if (manager == null) return fallback;
        Language language = manager.getCurrentLanguage();
        return language != null ? resolve(language.getLanguageCode()) : fallback;
    }

    String resolve(String code) {
        if (variants == null || code == null) return fallback;
        String value = variants.get(code);
        if (value != null) return value;
        value = variants.get(code.toLowerCase(Locale.ROOT));
        return value != null ? value : fallback;
    }

    private static String clean(String value) {
        if (value == null) return null;
        String text = value.replace("\\n", "\n").trim();
        return text.isEmpty() ? null : text;
    }
}
