package com.moos2333.tinkersschema.client;

import com.moos2333.tinkersschema.Tags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.FolderResourcePack;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.SimpleReloadableResourceManager;
import net.minecraftforge.client.resource.ISelectiveResourceReloadListener;
import net.minecraftforge.client.resource.IResourceType;
import net.minecraftforge.client.resource.VanillaResourceType;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import java.util.function.Predicate;

@SideOnly(Side.CLIENT)
public final class ConfigResources implements ISelectiveResourceReloadListener {

    private static final String PREFIX = "assets/" + Tags.MOD_ID + "/";

    private final IResourcePack pack;
    private final boolean lang;

    private ConfigResources(File dir, boolean lang) {
        this.pack = new SchemaPack(dir);
        this.lang = lang;
    }

    public static void mount(File configDir) {
        File dir = new File(configDir, Tags.MOD_ID + "/resources");
        if (!dir.isDirectory()) return;
        IResourceManager manager = Minecraft.getMinecraft().getResourceManager();
        if (!(manager instanceof SimpleReloadableResourceManager)) return;
        ((SimpleReloadableResourceManager) manager).registerReloadListener(new ConfigResources(dir, hasLang(dir)));
    }

    private static boolean hasLang(File root) {
        if (new File(root, "lang").isDirectory()) return true;
        File[] namespaces = new File(root, "assets").listFiles(File::isDirectory);
        if (namespaces == null) return false;
        for (File namespace : namespaces) {
            if (new File(namespace, "lang").isDirectory()) return true;
        }
        return false;
    }

    @Override
    public void onResourceManagerReload(IResourceManager manager, Predicate<IResourceType> types) {
        boolean loaded = !manager.getResourceDomains().isEmpty();
        ((SimpleReloadableResourceManager) manager).reloadResourcePack(pack);
        if (loaded && lang && types.test(VanillaResourceType.LANGUAGES)) {
            Minecraft.getMinecraft().getLanguageManager().onResourceManagerReload(manager);
        }
    }

    private static final class SchemaPack extends FolderResourcePack {

        SchemaPack(File dir) {
            super(dir);
        }

        @Override
        protected boolean hasResourceName(String name) {
            if (name.startsWith(PREFIX) && super.hasResourceName(name.substring(PREFIX.length()))) return true;
            return super.hasResourceName(name);
        }

        @Override
        protected InputStream getInputStreamByName(String name) throws IOException {
            if (name.startsWith(PREFIX)) {
                String shortName = name.substring(PREFIX.length());
                if (super.hasResourceName(shortName)) return super.getInputStreamByName(shortName);
            }
            return super.getInputStreamByName(name);
        }

        @Override
        public Set<String> getResourceDomains() {
            Set<String> domains = super.getResourceDomains();
            domains.add(Tags.MOD_ID);
            return domains;
        }
    }
}
