package com.moos2333.tinkersschema.tools;

import com.moos2333.tinkersschema.TinkersSchema;
import com.moos2333.tinkersschema.config.LocalizedText;
import com.moos2333.tinkersschema.config.ToolConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import slimeknights.tconstruct.library.entity.EntityProjectileBase;
import slimeknights.tconstruct.library.materials.ArrowShaftMaterialStats;
import slimeknights.tconstruct.library.materials.ExtraMaterialStats;
import slimeknights.tconstruct.library.materials.FletchingMaterialStats;
import slimeknights.tconstruct.library.materials.HeadMaterialStats;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.tinkering.Category;
import slimeknights.tconstruct.library.tinkering.PartMaterialType;
import slimeknights.tconstruct.library.tools.ProjectileNBT;
import slimeknights.tconstruct.library.tools.ranged.ProjectileCore;
import slimeknights.tconstruct.tools.common.entity.EntityArrow;
import slimeknights.tconstruct.tools.common.entity.EntityBolt;
import slimeknights.tconstruct.tools.common.entity.EntityShuriken;

import java.util.ArrayList;
import java.util.List;

public abstract class DynamicProjectile extends ProjectileCore implements DynamicTool {

    private static final Category[] DEFAULT_CATEGORIES = {Category.NO_MELEE, Category.PROJECTILE};
    private static final int[] DEFAULT_REPAIR_PARTS = {1};

    private static final int SHURIKEN = 0;
    private static final int ARROW = 1;
    private static final int BOLT = 2;

    private final ToolConfig config;
    private final ToolConfig.StatsConfig stats;
    private final int projectileKind;
    private final int[] repairParts;
    private final Abilities abilities;

    protected DynamicProjectile(ToolConfig config) {
        super(PartTypeResolver.resolveAll(config.getParts()));
        this.config = config;
        this.stats = config.getStats();
        this.projectileKind = resolveProjectile(config.getProjectile());
        this.repairParts = DynamicTool.sanitizeRepairParts(config, DEFAULT_REPAIR_PARTS);
        this.abilities = Abilities.from(config);
        setDurabilityPerAmmo(Math.max(1, config.getDurabilityPerAmmo()));

        setRegistryName(config.getResourceLocation());
        setTranslationKey(config.getTranslationKey());
        Category[] categories = resolveCategories();
        addCategory(categories.length > 0 ? categories : DEFAULT_CATEGORIES);
    }

    private static int resolveProjectile(String name) {
        if (name == null) return SHURIKEN;
        String key = name.trim();
        if (key.isEmpty() || "shuriken".equalsIgnoreCase(key)) return SHURIKEN;
        if ("arrow".equalsIgnoreCase(key)) return ARROW;
        if ("bolt".equalsIgnoreCase(key)) return BOLT;
        TinkersSchema.LOGGER.warn("Unknown projectile '{}', falling back to shuriken", name);
        return SHURIKEN;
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
    public float damagePotential() { return stats.getDamagePotential(); }

    @Override
    public int[] getRepairParts() { return repairParts; }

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
    public void addMaterialTraits(NBTTagCompound root, List<Material> materials) {
        super.addMaterialTraits(root, materials);
        TraitApplier.apply(config, root);
    }

    @Override
    public ProjectileNBT buildTagData(List<Material> materials) {
        List<HeadMaterialStats> heads = new ArrayList<>();
        List<ArrowShaftMaterialStats> shafts = new ArrayList<>();
        List<FletchingMaterialStats> fletchings = new ArrayList<>();
        List<ExtraMaterialStats> extras = new ArrayList<>();

        int size = Math.min(requiredComponents.length, materials.size());
        for (int i = 0; i < size; i++) {
            PartMaterialType part = requiredComponents[i];
            Material material = materials.get(i);
            if (part.usesStat("head")) {
                heads.add(material.getStatsOrUnknown("head"));
            }
            if (part.usesStat("shaft")) {
                shafts.add(material.getStatsOrUnknown("shaft"));
            }
            if (part.usesStat("fletching")) {
                fletchings.add(material.getStatsOrUnknown("fletching"));
            }
            if (part.usesStat("extra")) {
                extras.add(material.getStatsOrUnknown("extra"));
            }
        }

        ProjectileNBT data = new ProjectileNBT();
        if (!heads.isEmpty())      data.head(heads.toArray(new HeadMaterialStats[0]));
        if (!extras.isEmpty())     data.extra(extras.toArray(new ExtraMaterialStats[0]));
        if (!fletchings.isEmpty()) data.fletchings(fletchings.toArray(new FletchingMaterialStats[0]));
        if (!shafts.isEmpty())     data.shafts(this, shafts.toArray(new ArrowShaftMaterialStats[0]));

        data.attack     *= stats.getAttackMultiplier();
        data.attack     += stats.getBonusAttack();
        data.durability *= stats.getDurabilityMultiplier();

        applyModifiers(data);
        return data;
    }

    @Override
    public EntityProjectileBase getProjectile(ItemStack stack, ItemStack launcher, World world, EntityPlayer player,
                                              float speed, float inaccuracy, float progress, boolean usedAmmo) {
        ItemStack projectile = getProjectileStack(stack, world, player, usedAmmo);
        float accuracy = ProjectileNBT.from(stack).accuracy;
        float deviation = 1f - 1f / (Float.isFinite(accuracy) ? Math.max(0.01f, accuracy) : 1f);
        float safeInaccuracy = Float.isFinite(inaccuracy) ? inaccuracy : 0f;
        float spread = safeInaccuracy - deviation * speed * 0.5f;
        if (!Float.isFinite(spread)) spread = safeInaccuracy;
        switch (projectileKind) {
            case ARROW: return new EntityArrow(world, player, speed, spread, progress, projectile, launcher);
            case BOLT:  return new EntityBolt(world, player, speed, spread, progress, projectile, launcher);
            default:    return new EntityShuriken(world, player, speed, spread, projectile, launcher);
        }
    }
}
