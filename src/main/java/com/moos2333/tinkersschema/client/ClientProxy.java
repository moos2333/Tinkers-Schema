package com.moos2333.tinkersschema.client;

import com.moos2333.tinkersschema.Tags;
import com.moos2333.tinkersschema.common.CommonProxy;
import com.moos2333.tinkersschema.config.MaterialConfig.Looks;
import com.moos2333.tinkersschema.config.ToolConfig;
import com.moos2333.tinkersschema.tools.DynamicTool;
import com.moos2333.tinkersschema.tools.DynamicToolRegister;
import net.minecraft.block.Block;
import net.minecraftforge.fluids.Fluid;
import slimeknights.mantle.client.book.repository.FileRepository;
import slimeknights.tconstruct.library.TinkerRegistryClient;
import slimeknights.tconstruct.library.book.TinkerBook;
import slimeknights.tconstruct.library.client.ToolBuildGuiInfo;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.tools.ToolCore;

import java.io.File;
import java.util.List;

public class ClientProxy extends CommonProxy {

    private static final int[][] DEFAULT_SLOTS = {
            {12, 62}, {48, 26}, {30, 44}, {48, 62}, {12, 26}, {30, 26}
    };

    @Override
    public void loadResources(File configDir) {
        ConfigResources.mount(configDir);
        MaterialLooks.installReloadListener();
    }

    @Override
    public void initToolGuis() {
        List<ToolCore> tools = DynamicToolRegister.getDynamicTools();
        if (tools.isEmpty()) return;
        for (ToolCore tool : tools) {
            if (!(tool instanceof DynamicTool)) continue;
            ToolConfig config = ((DynamicTool) tool).getConfig();
            List<String> slots = config.getGuiSlots();
            int count = config.getParts().size();
            ToolBuildGuiInfo info = new ToolBuildGuiInfo(tool);
            for (int i = 0; i < count; i++) {
                int[] pos = null;
                if (slots != null && i < slots.size()) {
                    pos = SlotResolver.resolve(slots.get(i));
                }
                if (pos == null) {
                    pos = DEFAULT_SLOTS[i % DEFAULT_SLOTS.length];
                }
                info.addSlotPosition(pos[0], pos[1]);
            }
            TinkerRegistryClient.addToolBuilding(info);
        }
    }

    @Override
    public void applyMaterialLooks(Material material, Looks looks, int color) {
        MaterialLooks.apply(material, looks, color);
    }

    @Override
    public void applyFluidBlock(Block block, String id, Fluid fluid) {
        FluidModels.register(block, id, fluid);
    }

    @Override
    public void registerBookPages() {
        if (DynamicToolRegister.getDynamicTools().isEmpty()) return;
        TinkerBook.INSTANCE.addRepository(new FileRepository(Tags.MOD_ID + ":book"));
    }
}