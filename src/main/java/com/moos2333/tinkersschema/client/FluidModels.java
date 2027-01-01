package com.moos2333.tinkersschema.client;

import com.moos2333.tinkersschema.Tags;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMapperBase;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.ICustomModelLoader;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.client.model.ModelFluid;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.fluids.Fluid;

import java.util.HashMap;
import java.util.Map;

final class FluidModels {

    private static final Map<String, Fluid> FLUIDS = new HashMap<>();
    private static boolean installed;

    private FluidModels() {
    }

    static void register(Block block, String id, Fluid fluid) {
        FLUIDS.put(id, fluid);
        if (!installed) {
            ModelLoaderRegistry.registerLoader(Loader.INSTANCE);
            installed = true;
        }
        ModelLoader.setCustomStateMapper(block, new StateMapperBase() {
            @Override
            protected ModelResourceLocation getModelResourceLocation(IBlockState state) {
                return new ModelResourceLocation(Tags.MOD_ID + ":fluid", id);
            }
        });
    }

    private enum Loader implements ICustomModelLoader {
        INSTANCE;

        @Override
        public void onResourceManagerReload(IResourceManager resourceManager) {
        }

        @Override
        public boolean accepts(ResourceLocation modelLocation) {
            return modelLocation instanceof ModelResourceLocation
                    && Tags.MOD_ID.equals(modelLocation.getNamespace())
                    && "fluid".equals(modelLocation.getPath());
        }

        @Override
        public IModel loadModel(ResourceLocation modelLocation) throws Exception {
            String variant = ((ModelResourceLocation) modelLocation).getVariant();
            Fluid fluid = FLUIDS.get(variant);
            if (fluid == null) throw new IllegalArgumentException("Unknown fluid model '" + variant + "'");
            return new ModelFluid(fluid);
        }
    }
}
