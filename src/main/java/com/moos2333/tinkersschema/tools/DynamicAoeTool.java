package com.moos2333.tinkersschema.tools;

import com.google.common.collect.ImmutableList;
import com.moos2333.tinkersschema.config.LocalizedText;
import com.moos2333.tinkersschema.config.MaterialResolver;
import com.moos2333.tinkersschema.config.ToolConfig;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.tools.AoeToolCore;
import slimeknights.tconstruct.library.tools.ToolNBT;
import slimeknights.tconstruct.library.utils.ToolHelper;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

public class DynamicAoeTool extends AoeToolCore implements DynamicTool {

    private static final int[] DEFAULT_REPAIR_PARTS = {1};

    private final ToolConfig config;
    private final ToolConfig.StatsConfig stats;
    private final Set<net.minecraft.block.material.Material> effectiveMaterials;
    private final int[] aoeRange;
    private final int[] repairParts;
    private final Abilities abilities;

    public DynamicAoeTool(ToolConfig config) {
        super(PartTypeResolver.resolveAll(config.getParts()));
        this.config = config;
        this.stats = config.getStats();
        this.effectiveMaterials = MaterialResolver.resolve(config.getEffectiveMaterials());
        this.repairParts = DynamicTool.sanitizeRepairParts(config, DEFAULT_REPAIR_PARTS);
        this.abilities = Abilities.from(config);

        int[] range = config.getAoeRange();
        this.aoeRange = (range != null && range.length >= 3)
                ? Arrays.copyOf(range, 3) : new int[]{1, 1, 1};

        setRegistryName(config.getResourceLocation());
        setTranslationKey(config.getTranslationKey());
        addCategory(resolveCategories());
        if (config.getHarvestToolClass() != null) {
            setHarvestLevel(config.getHarvestToolClass(), 0);
        }
    }

    @Override
    public ToolConfig getConfig() { return config; }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        LocalizedText name = getConfig().getLocalizedName();
        return name != null ? DynamicTool.displayName(name.get(), stack, repairParts) : super.getItemStackDisplayName(stack);
    }

    @Override
    public String getLocalizedToolName() {
        LocalizedText name = getConfig().getLocalizedName();
        return name != null ? name.get() : super.getLocalizedToolName();
    }

    @Override
    public String getLocalizedDescription() {
        LocalizedText desc = getConfig().getLocalizedDesc();
        return desc != null ? desc.get() : super.getLocalizedDescription();
    }

    @Override
    public boolean isEffective(IBlockState state) {
        return effectiveMaterials.contains(state.getMaterial());
    }

    @Override
    public ImmutableList<BlockPos> getAOEBlocks(ItemStack stack, World world, EntityPlayer player, BlockPos origin) {
        return ToolHelper.calcAOEBlocks(stack, world, player, origin, aoeRange[0], aoeRange[1], aoeRange[2]);
    }

    @Override
    public float damagePotential() { return stats.getDamagePotential(); }

    @Override
    public double attackSpeed() { return stats.getAttackSpeed(); }

    @Override
    public float knockback() { return stats.getKnockback(); }

    @Override
    public float miningSpeedModifier() { return stats.getMiningSpeedModifier(); }

    @Override
    public float damageCutoff() { return stats.getDamageCutoff(); }

    @Override
    public int[] getRepairParts() {
        return repairParts;
    }

    @Override
    public float getRepairModifierForPart(int index) {
        return DynamicTool.super.getRepairModifierForPart(index);
    }

    @Override
    public boolean dealDamage(ItemStack stack, EntityLivingBase attacker, Entity target, float damage) {
        boolean hit = super.dealDamage(stack, attacker, target, damage);
        if (abilities != null) abilities.dealDamage(stack, attacker, target, damage, hit);
        return hit;
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        EnumActionResult result = super.onItemUse(player, world, pos, hand, facing, hitX, hitY, hitZ);
        return abilities != null && result != EnumActionResult.SUCCESS
                ? abilities.onItemUse(player.getHeldItem(hand), player, world, pos, hand, facing, hitX, hitY, hitZ)
                : result;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        if (abilities != null && hand == EnumHand.OFF_HAND && abilities.hasOffhand()) {
            ActionResult<ItemStack> result = abilities.onOffhandRightClick(player.getHeldItem(hand), player, world, hand);
            if (result != null) return result;
        }
        return abilities != null && abilities.hasCharge()
                ? abilities.onItemRightClick(player.getHeldItem(hand), player, world, hand)
                : super.onItemRightClick(world, player, hand);
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return abilities != null && abilities.hasCharge()
                ? abilities.getItemUseAction() : super.getItemUseAction(stack);
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return abilities != null && abilities.hasCharge()
                ? abilities.getMaxItemUseDuration() : super.getMaxItemUseDuration(stack);
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityLivingBase entity, int remaining) {
        if (abilities != null && abilities.hasCharge()) {
            abilities.onPlayerStoppedUsing(stack, world, entity, remaining);
        }
        super.onPlayerStoppedUsing(stack, world, entity, remaining);
    }

    @Override
    public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer player, EntityLivingBase target, EnumHand hand) {
        return (abilities != null && abilities.itemInteractionForEntity(stack, player, target, hand))
                || super.itemInteractionForEntity(stack, player, target, hand);
    }

    @Override
    public boolean canDisableShield(ItemStack stack, ItemStack shield, EntityLivingBase entity, EntityLivingBase attacker) {
        return (abilities != null && abilities.canDisableShield())
                || super.canDisableShield(stack, shield, entity, attacker);
    }

    @Override
    public void addMaterialTraits(NBTTagCompound root, List<Material> materials) {
        super.addMaterialTraits(root, materials);
        TraitApplier.apply(config, root);
    }

    @Override
    protected ToolNBT buildTagData(List<Material> materials) {
        ToolNBT data = ToolNbtBuilder.build(stats, requiredComponents, materials);
        applyModifiers(data);
        return data;
    }
}