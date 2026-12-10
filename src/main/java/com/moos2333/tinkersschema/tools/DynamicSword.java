package com.moos2333.tinkersschema.tools;

import com.moos2333.tinkersschema.config.ToolConfig;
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
import slimeknights.tconstruct.library.tools.SwordCore;
import slimeknights.tconstruct.library.tools.ToolNBT;

import java.util.List;

public class DynamicSword extends SwordCore implements DynamicTool {

    private static final int[] DEFAULT_REPAIR_PARTS = {1};

    private final ToolConfig config;
    private final int[] repairParts;
    private final Abilities abilities;

    public DynamicSword(ToolConfig config) {
        super(PartTypeResolver.resolveAll(config.getParts()));
        this.config = config;
        this.repairParts = DynamicTool.sanitizeRepairParts(config, DEFAULT_REPAIR_PARTS);
        this.abilities = Abilities.from(config);
        setRegistryName(config.getResourceLocation());
        setTranslationKey(config.getTranslationKey());
        addCategory(resolveCategories());
    }

    @Override
    public ToolConfig getConfig() { return config; }

    @Override
    public float damagePotential() { return config.getStats().getDamagePotential(); }

    @Override
    public double attackSpeed() { return config.getStats().getAttackSpeed(); }

    @Override
    public float knockback() { return config.getStats().getKnockback(); }

    @Override
    public float miningSpeedModifier() { return config.getStats().getMiningSpeedModifier(); }

    @Override
    public float damageCutoff() { return config.getStats().getDamageCutoff(); }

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
        return abilities != null && abilities.hasRightClick()
                ? abilities.onItemRightClick(player.getHeldItem(hand), player, world, hand)
                : super.onItemRightClick(world, player, hand);
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return abilities != null && abilities.hasRightClick()
                ? abilities.getItemUseAction() : super.getItemUseAction(stack);
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return abilities != null && abilities.hasRightClick()
                ? abilities.getMaxItemUseDuration() : super.getMaxItemUseDuration(stack);
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityLivingBase entity, int remaining) {
        if (abilities != null && abilities.hasRightClick()) {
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
    public void addMaterialTraits(NBTTagCompound root, List<Material> materials) {
        super.addMaterialTraits(root, materials);
        TraitApplier.apply(config, root);
    }

    @Override
    protected ToolNBT buildTagData(List<Material> materials) {
        ToolNBT data = ToolNbtBuilder.build(config.getStats(), requiredComponents, materials);
        applyModifiers(data);
        return data;
    }
}