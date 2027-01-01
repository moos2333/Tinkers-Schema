package com.moos2333.tinkersschema.common;

import com.moos2333.tinkersschema.Tags;
import com.moos2333.tinkersschema.TinkersSchema;
import net.minecraft.block.Block;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.registries.IForgeRegistry;

import java.util.List;

public final class FluidBlocks {

    public static final class Entry {
        final Fluid fluid;
        final String id;
        final boolean molten;

        public Entry(Fluid fluid, String id, boolean molten) {
            this.fluid = fluid;
            this.id = id;
            this.molten = molten;
        }
    }

    private final List<Entry> entries;

    private FluidBlocks(List<Entry> entries) {
        this.entries = entries;
    }

    public static void install(List<Entry> entries) {
        MinecraftForge.EVENT_BUS.register(new FluidBlocks(entries));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void registerBlocks(RegistryEvent.Register<Block> event) {
        IForgeRegistry<Block> registry = event.getRegistry();
        for (Entry entry : entries) {
            Block block = new DynamicFluidBlock(entry.fluid, entry.molten);
            block.setRegistryName(Tags.MOD_ID, "molten_" + entry.id);
            registry.register(block);
            TinkersSchema.proxy.applyFluidBlock(block, entry.id, entry.fluid);
        }
    }
}
