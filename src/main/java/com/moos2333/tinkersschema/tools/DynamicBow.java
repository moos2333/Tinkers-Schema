package com.moos2333.tinkersschema.tools;

import com.moos2333.tinkersschema.TinkersSchema;
import com.moos2333.tinkersschema.config.LocalizedText;
import com.moos2333.tinkersschema.config.ToolConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import slimeknights.tconstruct.library.client.crosshair.Crosshairs;
import slimeknights.tconstruct.library.client.crosshair.ICrosshair;
import slimeknights.tconstruct.library.client.crosshair.ICustomCrosshairUser;
import slimeknights.tconstruct.library.materials.BowMaterialStats;
import slimeknights.tconstruct.library.materials.BowStringMaterialStats;
import slimeknights.tconstruct.library.materials.ExtraMaterialStats;
import slimeknights.tconstruct.library.materials.HeadMaterialStats;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.tinkering.PartMaterialType;
import slimeknights.tconstruct.library.tools.ProjectileLauncherNBT;
import slimeknights.tconstruct.library.tools.ranged.BowCore;
import slimeknights.tconstruct.library.tools.ranged.IAmmo;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DynamicBow extends BowCore implements DynamicTool, ICustomCrosshairUser {

    private static final int CROSSHAIR_SQUARE = 0;
    private static final int CROSSHAIR_X = 1;
    private static final int CROSSHAIR_INVERSE = 2;
    private static final int CROSSHAIR_PLUS = 3;
    private static final int CROSSHAIR_T = 4;

    private static final int[] DEFAULT_REPAIR_PARTS = {0, 1};

    private final ToolConfig config;
    private final ToolConfig.StatsConfig stats;
    private final List<String> ammoIds;
    private volatile List<Item> ammoItems;
    private volatile boolean ammoResolved;
    private final Float drawMoveSpeed;
    private final float baseProjectileSpeed;
    private final int crosshairKind;
    private final int[] repairParts;
    private final Abilities abilities;

    public DynamicBow(ToolConfig config) {
        super(PartTypeResolver.resolveAll(config.getParts()));
        this.config = config;
        this.stats = config.getStats();
        this.ammoIds = config.getAmmo();
        this.drawMoveSpeed = stats.getDrawMoveSpeed();
        this.baseProjectileSpeed = 3.0f * stats.getProjectileSpeedMultiplier();
        this.crosshairKind = resolveCrosshair(config.getCrosshair());
        this.repairParts = DynamicTool.sanitizeRepairParts(config, DEFAULT_REPAIR_PARTS);
        this.abilities = Abilities.from(config);

        setRegistryName(config.getResourceLocation());
        setTranslationKey(config.getTranslationKey());
        addCategory(resolveCategories());
    }

    private static List<Item> resolveAmmo(List<String> ids) {
        if (ids == null || ids.isEmpty()) return null;
        List<Item> result = new ArrayList<>(ids.size());
        for (String id : ids) {
            if (id == null || id.trim().isEmpty()) continue;
            ResourceLocation location;
            try {
                location = new ResourceLocation(id.trim());
            } catch (IllegalArgumentException e) {
                TinkersSchema.LOGGER.warn("Invalid ammo item: {}", id);
                continue;
            }
            Item item = ForgeRegistries.ITEMS.getValue(location);
            if (item == null) {
                TinkersSchema.LOGGER.warn("Unknown ammo item: {}", id);
                continue;
            }
            if (!(item instanceof IAmmo) && !(item instanceof ItemArrow)) {
                TinkersSchema.LOGGER.warn("Item '{}' is not a valid ammo type, skipping", id);
                continue;
            }
            result.add(item);
        }
        if (result.isEmpty()) {
            TinkersSchema.LOGGER.warn("No valid ammo entries, falling back to default arrows");
            return null;
        }
        return result;
    }

    private static int resolveCrosshair(String type) {
        if (type == null || type.isEmpty()) return CROSSHAIR_SQUARE;
        switch (type.trim().toUpperCase(Locale.ROOT)) {
            case "X":       return CROSSHAIR_X;
            case "INVERSE": return CROSSHAIR_INVERSE;
            case "PLUS":    return CROSSHAIR_PLUS;
            case "T":       return CROSSHAIR_T;
            default:        return CROSSHAIR_SQUARE;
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
    public float damagePotential() { return stats.getDamagePotential(); }

    @Override
    public double attackSpeed() { return stats.getAttackSpeed(); }

    @Override
    public float knockback() { return stats.getKnockback(); }

    @Override
    public float damageCutoff() { return stats.getDamageCutoff(); }

    @Override
    public float miningSpeedModifier() { return stats.getMiningSpeedModifier(); }

    @Override
    public float baseProjectileDamage() { return stats.getBaseProjectileDamage(); }

    @Override
    public float projectileDamageModifier() { return stats.getProjectileDamageModifier(); }

    @Override
    protected float baseInaccuracy() { return stats.getBaseInaccuracy(); }

    @Override
    protected float baseProjectileSpeed() { return baseProjectileSpeed; }

    @Override
    protected List<Item> getAmmoItems() {
        if (!ammoResolved) {
            synchronized (this) {
                if (!ammoResolved) {
                    ammoItems = resolveAmmo(ammoIds);
                    ammoResolved = true;
                }
            }
        }
        List<Item> resolved = ammoItems;
        return resolved != null ? resolved : DynamicToolRegister.getDefaultAmmo();
    }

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
    public void onUpdate(ItemStack stack, World worldIn, Entity entityIn, int itemSlot, boolean isSelected) {
        if (drawMoveSpeed != null) {
            preventSlowDown(entityIn, drawMoveSpeed);
        }
        super.onUpdate(stack, worldIn, entityIn, itemSlot, isSelected);
    }

    @Override
    public void addMaterialTraits(NBTTagCompound root, List<Material> materials) {
        super.addMaterialTraits(root, materials);
        TraitApplier.apply(config, root);
    }

    @Override
    public ProjectileLauncherNBT buildTagData(List<Material> materials) {
        List<HeadMaterialStats> heads = new ArrayList<>();
        List<BowMaterialStats> limbs = new ArrayList<>();
        List<ExtraMaterialStats> extras = new ArrayList<>();
        List<BowStringMaterialStats> bowstrings = new ArrayList<>();

        int size = Math.min(requiredComponents.length, materials.size());
        for (int i = 0; i < size; i++) {
            PartMaterialType part = requiredComponents[i];
            Material material = materials.get(i);
            if (part.usesStat("bow")) {
                heads.add(material.getStatsOrUnknown("head"));
                limbs.add(material.getStatsOrUnknown("bow"));
            }
            if (part.usesStat("bowstring")) {
                bowstrings.add(material.getStatsOrUnknown("bowstring"));
            }
            if (part.usesStat("extra")) {
                extras.add(material.getStatsOrUnknown("extra"));
            }
        }

        ProjectileLauncherNBT data = new ProjectileLauncherNBT();
        if (!heads.isEmpty())      data.head(heads.toArray(new HeadMaterialStats[0]));
        if (!limbs.isEmpty())      data.limb(limbs.toArray(new BowMaterialStats[0]));
        if (!extras.isEmpty())     data.extra(extras.toArray(new ExtraMaterialStats[0]));
        if (!bowstrings.isEmpty()) data.bowstring(bowstrings.toArray(new BowStringMaterialStats[0]));

        data.drawSpeed   = Math.max(0.001f, data.drawSpeed * stats.getDrawSpeedMultiplier());
        data.range       = Math.max(0.001f, data.range * stats.getRangeMultiplier());
        data.bonusDamage = data.bonusDamage * stats.getBonusDamageMultiplier();

        data.attack     *= stats.getAttackMultiplier();
        data.attack     += stats.getBonusAttack();
        data.durability *= stats.getDurabilityMultiplier();

        applyModifiers(data);
        return data;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public ICrosshair getCrosshair(ItemStack itemStack, EntityPlayer player) {
        switch (crosshairKind) {
            case CROSSHAIR_X:       return Crosshairs.X;
            case CROSSHAIR_INVERSE: return Crosshairs.INVERSE;
            case CROSSHAIR_PLUS:    return Crosshairs.PLUS;
            case CROSSHAIR_T:       return Crosshairs.T;
            default:                return Crosshairs.SQUARE;
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public float getCrosshairState(ItemStack itemStack, EntityPlayer player) {
        return getDrawbackProgress(itemStack, player);
    }
}