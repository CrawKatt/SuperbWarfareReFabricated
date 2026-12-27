package com.atsuishio.superbwarfare.datagen

import com.atsuishio.superbwarfare.data.attachment.AttachmentSlots
import com.atsuishio.superbwarfare.data.gun.value.AttachmentType
import com.atsuishio.superbwarfare.init.ModItems
import com.atsuishio.superbwarfare.init.ModPerks
import com.atsuishio.superbwarfare.init.ModTags
import com.atsuishio.superbwarfare.init.ModTags.commonItemTag
import com.atsuishio.superbwarfare.item.misc.PerkItem
import com.atsuishio.superbwarfare.perk.Perk
import net.minecraft.core.HolderLookup
import net.minecraft.core.component.DataComponents
import net.minecraft.data.PackOutput
import net.minecraft.data.tags.ItemTagsProvider
import net.minecraft.data.tags.TagsProvider.TagLookup
import net.minecraft.resources.ResourceLocation
import net.minecraft.tags.ItemTags
import net.minecraft.world.item.Item
import net.minecraft.world.item.Items
import net.minecraft.world.item.Rarity
import net.minecraft.world.level.block.Block
import java.util.concurrent.CompletableFuture

class ModItemTagProvider(
    packOutput: PackOutput,
    providerCompletableFuture: CompletableFuture<HolderLookup.Provider>,
    tagLookupCompletableFuture: CompletableFuture<TagLookup<Block>>
) : ItemTagsProvider(packOutput, providerCompletableFuture, tagLookupCompletableFuture) {
    override fun addTags(pProvider: HolderLookup.Provider) {
        this.tag(ModTags.Items.DUSTS)
            .addTag(commonItemTag("dusts/coal_coke"))
            .addTag(commonItemTag("dusts/coal"))
            .addTag(commonItemTag("dusts/iron"))
            .addTag(commonItemTag("dusts/tungsten"))
            .addTag(commonItemTag("dusts/scheelite"))
        this.tag(commonItemTag("dusts/coal_coke")).add(ModItems.COAL_POWDER)
        this.tag(commonItemTag("dusts/coal")).add(ModItems.COAL_POWDER)
        this.tag(commonItemTag("dusts/iron")).add(ModItems.IRON_POWDER)
        this.tag(commonItemTag("dusts/tungsten")).add(ModItems.TUNGSTEN_POWDER)
        this.tag(commonItemTag("dusts/scheelite")).add(ModItems.TUNGSTEN_POWDER)

        this.tag(ModTags.Items.INGOTS)
            .addTag(commonItemTag("ingots/lead"))
            .addTag(commonItemTag("ingots/steel"))
            .addTag(commonItemTag("ingots/tungsten"))
            .addTag(commonItemTag("ingots/silver"))
        this.tag(commonItemTag("ingots/lead")).add(ModItems.LEAD_INGOT)
        this.tag(commonItemTag("ingots/steel")).add(ModItems.STEEL_INGOT)
            .addOptional(ResourceLocation.fromNamespaceAndPath("dreamaticvoyage", "fukamizu_bread_ingot"))
        this.tag(commonItemTag("ingots/tungsten")).add(ModItems.TUNGSTEN_INGOT)
        this.tag(commonItemTag("ingots/silver")).add(ModItems.SILVER_INGOT)

        this.tag(ModTags.Items.INGOTS_CEMENTED_CARBIDE).add(ModItems.CEMENTED_CARBIDE_INGOT)
            .addOptional(ResourceLocation.fromNamespaceAndPath("dreamaticvoyage", "hqss_bread_ingot"))

        this.tag(ModTags.Items.STORAGE_BLOCKS)
            .addTag(commonItemTag("storage_blocks/lead"))
            .addTag(commonItemTag("storage_blocks/steel"))
            .addTag(commonItemTag("storage_blocks/tungsten"))
            .addTag(commonItemTag("storage_blocks/silver"))
            .addTag(commonItemTag("storage_blocks/raw_lead"))
            .addTag(commonItemTag("storage_blocks/raw_tungsten"))
            .addTag(commonItemTag("storage_blocks/raw_silver"))
            .addTag(commonItemTag("storage_blocks/raw_scheelite"))
        this.tag(commonItemTag("storage_blocks/lead")).add(ModItems.LEAD_BLOCK)
        this.tag(commonItemTag("storage_blocks/steel")).add(ModItems.STEEL_BLOCK)
            .addOptional(ResourceLocation.fromNamespaceAndPath("dreamaticvoyage", "fukamizu_bread_bricks"))
        this.tag(commonItemTag("storage_blocks/tungsten")).add(ModItems.TUNGSTEN_BLOCK)
        this.tag(commonItemTag("storage_blocks/silver")).add(ModItems.SILVER_BLOCK)

        this.tag(commonItemTag("storage_blocks/raw_lead")).add(ModItems.RAW_GALENA_BLOCK)
        this.tag(commonItemTag("storage_blocks/raw_tungsten")).add(ModItems.RAW_SCHEELITE_BLOCK)
        this.tag(commonItemTag("storage_blocks/raw_silver")).add(ModItems.RAW_SILVER_BLOCK)
        this.tag(commonItemTag("storage_blocks/raw_scheelite")).add(ModItems.RAW_SCHEELITE_BLOCK)

        this.tag(ModTags.Items.STORAGE_BLOCK_CEMENTED_CARBIDE).add(ModItems.CEMENTED_CARBIDE_BLOCK)
            .addOptional(ResourceLocation.fromNamespaceAndPath("dreamaticvoyage", "hqss_bread_bricks"))

        this.tag(ModTags.Items.ORES)
            .addTag(commonItemTag("ores/lead"))
            .addTag(commonItemTag("ores/tungsten"))
            .addTag(commonItemTag("ores/silver"))
        this.tag(commonItemTag("ores/lead")).add(ModItems.GALENA_ORE, ModItems.DEEPSLATE_GALENA_ORE)
        this.tag(commonItemTag("ores/tungsten"))
            .add(ModItems.SCHEELITE_ORE, ModItems.DEEPSLATE_SCHEELITE_ORE)
        this.tag(commonItemTag("ores/silver")).add(ModItems.SILVER_ORE, ModItems.DEEPSLATE_SILVER_ORE)

        this.tag(ModTags.Items.RAW_MATERIALS)
            .addTag(commonItemTag("raw_materials/lead"))
            .addTag(commonItemTag("raw_materials/tungsten"))
            .addTag(commonItemTag("raw_materials/silver"))
        this.tag(commonItemTag("raw_materials/lead")).add(ModItems.GALENA)
        this.tag(commonItemTag("raw_materials/tungsten")).add(ModItems.SCHEELITE)
        this.tag(commonItemTag("raw_materials/silver")).add(ModItems.RAW_SILVER)

        // 这个tag仅用于其他mod配方兼容，自己家配方不用这个
        this.tag(commonItemTag("ingots/scheelite")).add(ModItems.TUNGSTEN_INGOT)
        this.tag(commonItemTag("ores/scheelite"))
            .add(ModItems.SCHEELITE_ORE, ModItems.DEEPSLATE_SCHEELITE_ORE)
        this.tag(commonItemTag("raw_materials/scheelite")).add(ModItems.SCHEELITE)
        this.tag(commonItemTag("storage_blocks/scheelite")).add(ModItems.TUNGSTEN_BLOCK)

        this.tag(ModTags.Items.ORE_RATES_SINGULAR).add(
            ModItems.GALENA_ORE, ModItems.DEEPSLATE_GALENA_ORE,
            ModItems.SCHEELITE_ORE, ModItems.DEEPSLATE_SCHEELITE_ORE,
            ModItems.SILVER_ORE, ModItems.DEEPSLATE_SILVER_ORE
        )

        this.tag(ModTags.Items.ORES_IN_GROUND_STONE)
            .add(ModItems.GALENA_ORE, ModItems.SCHEELITE_ORE, ModItems.SILVER_ORE)
        this.tag(ModTags.Items.ORES_IN_GROUND_DEEPSLATE).add(
            ModItems.DEEPSLATE_GALENA_ORE,
            ModItems.DEEPSLATE_SCHEELITE_ORE,
            ModItems.DEEPSLATE_SILVER_ORE
        )

        this.tag(ModTags.Items.DUSTS).addTag(commonItemTag("dusts/sulfur"))
        this.tag(commonItemTag("dusts/sulfur")).add(ModItems.SULFUR)
        this.tag(commonItemTag("gems")).addTag(commonItemTag("gems/niter"))
        this.tag(commonItemTag("gems/niter")).add(ModItems.NITER)
        this.tag(ModTags.Items.INGOTS).addTag(commonItemTag("ingots/uranium"))
        this.tag(commonItemTag("ingots/uranium")).add(ModItems.URANIUM_INGOT)
        this.tag(ModTags.Items.RAW_MATERIALS).addTag(commonItemTag("raw_materials/uranium"))
        this.tag(commonItemTag("raw_materials/uranium")).add(ModItems.RAW_URANIUM)
        this.tag(ModTags.Items.STORAGE_BLOCKS).addTag(commonItemTag("storage_blocks/raw_uranium"))
        this.tag(commonItemTag("storage_blocks/raw_uranium")).add(ModItems.RAW_URANIUM_BLOCK)
        this.tag(ModTags.Items.STORAGE_BLOCKS).addTag(commonItemTag("storage_blocks/uranium"))
        this.tag(commonItemTag("storage_blocks/uranium")).add(ModItems.URANIUM_BLOCK)
        this.tag(ModTags.Items.ORES).addTag(commonItemTag("ores/uranium"))
        this.tag(commonItemTag("ores/uranium")).add(ModItems.URANIUM_ORE, ModItems.DEEPSLATE_URANIUM_ORE)
        this.tag(ModTags.Items.ORE_RATES_SINGULAR).add(ModItems.URANIUM_ORE, ModItems.DEEPSLATE_URANIUM_ORE)
        this.tag(ModTags.Items.ORES_IN_GROUND_STONE).add(ModItems.URANIUM_ORE)
        this.tag(ModTags.Items.ORES_IN_GROUND_DEEPSLATE).add(ModItems.DEEPSLATE_URANIUM_ORE)
        this.tag(ModTags.Items.STORAGE_BLOCKS).addTag(commonItemTag("storage_blocks/sulfur"))
        this.tag(commonItemTag("storage_blocks/sulfur")).add(ModItems.SULFUR_BLOCK)
        this.tag(ModTags.Items.ORES).addTag(commonItemTag("ores/sulfur"))
        this.tag(commonItemTag("ores/sulfur")).add(ModItems.SULFUR_ORE, ModItems.DEEPSLATE_SULFUR_ORE)
        this.tag(ModTags.Items.ORE_RATES_SINGULAR).add(ModItems.SULFUR_ORE, ModItems.DEEPSLATE_SULFUR_ORE)
        this.tag(ModTags.Items.ORES_IN_GROUND_STONE).add(ModItems.SULFUR_ORE)
        this.tag(ModTags.Items.ORES_IN_GROUND_DEEPSLATE).add(ModItems.DEEPSLATE_SULFUR_ORE)
        this.tag(ModTags.Items.STORAGE_BLOCKS).addTag(commonItemTag("storage_blocks/niter"))
        this.tag(commonItemTag("storage_blocks/niter")).add(ModItems.NITER_BLOCK)
        this.tag(ModTags.Items.ORES).addTag(commonItemTag("ores/niter"))
        this.tag(commonItemTag("ores/niter")).add(ModItems.NITER_ORE, ModItems.DEEPSLATE_NITER_ORE)
        this.tag(ModTags.Items.ORE_RATES_SINGULAR).add(ModItems.NITER_ORE, ModItems.DEEPSLATE_NITER_ORE)
        this.tag(ModTags.Items.ORES_IN_GROUND_STONE).add(ModItems.NITER_ORE)
        this.tag(ModTags.Items.ORES_IN_GROUND_DEEPSLATE).add(ModItems.DEEPSLATE_NITER_ORE)

        this.tag(commonItemTag("plates"))
            .addTag(commonItemTag("plates/copper"))
            .addTag(commonItemTag("plates/steel"))
            .addTag(commonItemTag("plates/plastic"))
        this.tag(commonItemTag("plates/copper")).add(ModItems.COPPER_PLATE)
        this.tag(commonItemTag("plates/steel")).add(ModItems.STEEL_PLATE)
        this.tag(commonItemTag("plates/plastic")).add(ModItems.ENGINEERING_PLASTIC)

        this.tag(commonItemTag("tools/crowbar")).add(ModItems.CROWBAR)

        this.tag(ModTags.Items.HAMMER).add(
            ModItems.HAMMER,
            ModItems.GOLDEN_HAMMER,
            ModItems.STEEL_HAMMER,
            ModItems.DIAMOND_HAMMER,
            ModItems.CEMENTED_CARBIDE_HAMMER,
            ModItems.NETHERITE_HAMMER
        )
        this.tag(ModTags.Items.TOOLS_HAMMER).addTag(ModTags.Items.HAMMER)

        this.tag(ModTags.Items.ARMORS).add(
            ModItems.RU_HELMET_6B47,
            ModItems.US_HELMET_PASGT,
            ModItems.GE_HELMET_M_35,
            ModItems.RU_CHEST_6B43,
            ModItems.US_CHEST_IOTV
        )

        this.tag(ItemTags.CHEST_ARMOR).add(
            ModItems.RU_CHEST_6B43,
            ModItems.US_CHEST_IOTV
        )
        this.tag(ItemTags.CHEST_ARMOR_ENCHANTABLE).add(
            ModItems.RU_CHEST_6B43,
            ModItems.US_CHEST_IOTV
        )

        this.tag(ItemTags.HEAD_ARMOR).add(
            ModItems.RU_HELMET_6B47,
            ModItems.US_HELMET_PASGT,
            ModItems.GE_HELMET_M_35
        )
        this.tag(ItemTags.HEAD_ARMOR_ENCHANTABLE).add(
            ModItems.RU_HELMET_6B47,
            ModItems.US_HELMET_PASGT,
            ModItems.GE_HELMET_M_35
        )

        this.tag(ModTags.Items.RESEARCH_FUEL).add(Items.GUNPOWDER, Items.GLOWSTONE_DUST, Items.REDSTONE, Items.SUGAR)

        // 专门给其他模组添加动画用的枪械武器分类 tag
        this.tag(ModTags.Items.ANIMATED_PISTOL).add(
            ModItems.TASER,
            ModItems.GLOCK_17,
            ModItems.GLOCK_18,
            ModItems.MP_443,
            ModItems.M_1911,
            ModItems.TRACHELIUM,
            ModItems.REPAIR_TOOL,
            ModItems.GRAVITY_GUN,
            ModItems.SUPERB_GRAVITY_GUN
        )
        this.tag(ModTags.Items.ANIMATED_SNIPER).add(
            ModItems.MOSIN_NAGANT,
            ModItems.SVD,
            ModItems.AWM,
            ModItems.NTW_20
        )
        this.tag(ModTags.Items.ANIMATED_RIFLE).add(
            ModItems.AK_47,
            ModItems.AK_12,
            ModItems.A_762,
            ModItems.SKS,
            ModItems.M_4,
            ModItems.HK_416,
            ModItems.QBZ_95,
            ModItems.QBZ_191,
            ModItems.INSIDIOUS,
            ModItems.MK_14,
            ModItems.MARLIN,
            ModItems.K_98,
            ModItems.HANYANG_88,
            ModItems.HANYANG_88_RE,
            ModItems.M_98B,
            ModItems.SENTINEL,
            ModItems.HUNTING_RIFLE,
            ModItems.QL_1031
        )
        this.tag(ModTags.Items.ANIMATED_SHOTGUN).add(
            ModItems.HOMEMADE_SHOTGUN,
            ModItems.M_870,
            ModItems.M_1897,
            ModItems.AA_12,
            ModItems.M_79,
            ModItems.GP_25,
            ModItems.SECONDARY_CATACLYSM
        )
        this.tag(ModTags.Items.ANIMATED_SMG).add(
            ModItems.MP_5,
            ModItems.VECTOR
        )
        this.tag(ModTags.Items.ANIMATED_RPG).add(
            ModItems.RPG,
            ModItems.JAVELIN,
            ModItems.IGLA_9K38
        )
        this.tag(ModTags.Items.ANIMATED_MG).add(
            ModItems.DEVOTION,
            ModItems.RPK,
            ModItems.M_60,
            ModItems.M_2_HB
        )
        this.tag(ModTags.Items.ANIMATED_MINIGUN).add(
            ModItems.MINIGUN
        )

        ModItems.GUNS.forEach {
            this.tag(ModTags.Items.GUN).add(it)
        }

        this.tag(ModTags.Items.SMG).add(ModItems.VECTOR, ModItems.MP_5)
        this.tag(ModTags.Items.RIFLE).add(
            ModItems.M_4,
            ModItems.HK_416,
            ModItems.SKS,
            ModItems.MK_14,
            ModItems.MARLIN,
            ModItems.AK_47,
            ModItems.AK_12,
            ModItems.A_762,
            ModItems.QBZ_95,
            ModItems.QBZ_191
        )
        this.tag(ModTags.Items.SNIPER_RIFLE).add(
            ModItems.HUNTING_RIFLE,
            ModItems.SENTINEL,
            ModItems.NTW_20,
            ModItems.SVD,
            ModItems.M_98B,
            ModItems.K_98,
            ModItems.HANYANG_88,
            ModItems.HANYANG_88_RE,
            ModItems.MOSIN_NAGANT,
            ModItems.AWM,
            ModItems.QL_1031
        )
        this.tag(ModTags.Items.SHOTGUN)
            .add(ModItems.HOMEMADE_SHOTGUN, ModItems.M_870, ModItems.M_1897, ModItems.AA_12)

        this.tag(ModTags.Items.MACHINE_GUN).add(ModItems.MINIGUN, ModItems.M_2_HB)
        this.tag(ModTags.Items.LAUNCHER).add(
            ModItems.RPG, ModItems.JAVELIN, ModItems.IGLA_9K38,
            ModItems.M_79, ModItems.GP_25, ModItems.SECONDARY_CATACLYSM,
            ModItems.SUPER_STAR_SHOOTER
        )

        this.tag(ModTags.Items.MILITARY_ARMOR).add(ModItems.RU_CHEST_6B43, ModItems.US_CHEST_IOTV)

        this.tag(ModTags.Items.BLUEPRINT)
            .addTag(ModTags.Items.COMMON_BLUEPRINT)
            .addTag(ModTags.Items.RARE_BLUEPRINT)
            .addTag(ModTags.Items.EPIC_BLUEPRINT)
            .addTag(ModTags.Items.LEGENDARY_BLUEPRINT)
            .addTag(ModTags.Items.CANNON_BLUEPRINT)

        this.tag(ModTags.Items.COMMON_BLUEPRINT).add(
            ModItems.GLOCK_17_BLUEPRINT,
            ModItems.MP_443_BLUEPRINT,
            ModItems.MARLIN_BLUEPRINT,
            ModItems.TASER_BLUEPRINT,
            ModItems.M_1911_BLUEPRINT,
        )

        this.tag(ModTags.Items.RARE_BLUEPRINT).add(
            ModItems.GLOCK_18_BLUEPRINT,
            ModItems.M_79_BLUEPRINT,
            ModItems.M_4_BLUEPRINT,
            ModItems.SKS_BLUEPRINT,
            ModItems.M_870_BLUEPRINT,
            ModItems.AK_47_BLUEPRINT,
            ModItems.K_98_BLUEPRINT,
            ModItems.MOSIN_NAGANT_BLUEPRINT,
            ModItems.HANYANG_88_BLUEPRINT,
            ModItems.M_2_HB_BLUEPRINT,
            ModItems.HK_416_BLUEPRINT,
            ModItems.AK_12_BLUEPRINT,
            ModItems.QBZ_95_BLUEPRINT,
            ModItems.RPG_BLUEPRINT,
            ModItems.M_1897_BLUEPRINT,
            ModItems.MP_5_BLUEPRINT,
            ModItems.NAIL_GUN_BLUEPRINT,
        )

        this.tag(ModTags.Items.EPIC_BLUEPRINT).add(
            ModItems.BOCEK_BLUEPRINT,
            ModItems.RPK_BLUEPRINT,
            ModItems.VECTOR_BLUEPRINT,
            ModItems.MK_14_BLUEPRINT,
            ModItems.M_60_BLUEPRINT,
            ModItems.SVD_BLUEPRINT,
            ModItems.M_98B_BLUEPRINT,
            ModItems.DEVOTION_BLUEPRINT,
            ModItems.INSIDIOUS_BLUEPRINT,
            ModItems.QBZ_191_BLUEPRINT,
            ModItems.AWM_BLUEPRINT,
            ModItems.IGLA_BLUEPRINT,
            ModItems.SENTINEL_BLUEPRINT,
            ModItems.HUNTING_RIFLE_BLUEPRINT,
            ModItems.GP_25_BLUEPRINT,
        )

        this.tag(ModTags.Items.LEGENDARY_BLUEPRINT).add(
            ModItems.AA_12_BLUEPRINT,
            ModItems.NTW_20_BLUEPRINT,
            ModItems.MINIGUN_BLUEPRINT,
            ModItems.JAVELIN_BLUEPRINT,
            ModItems.HANYANG_88_RE_BLUEPRINT,
            ModItems.MK_42_BLUEPRINT,
            ModItems.MLE_1934_BLUEPRINT,
            ModItems.ANNIHILATOR_BLUEPRINT,
            ModItems.HPJ_11_BLUEPRINT,
            ModItems.BL_132_BLUEPRINT,
            ModItems.A_762_BLUEPRINT,
        )

        this.tag(ModTags.Items.SUPERB_BLUEPRINT).add(
            ModItems.SUPER_STAR_SHOOTER_BLUEPRINT,
            ModItems.RAUBTIER_BLUEPRINT,
            ModItems.REFORGING_BLUEPRINT,
        )

        this.tag(ModTags.Items.VIRTUAL_BLUEPRINT).add(
            ModItems.TRACHELIUM_BLUEPRINT,
            ModItems.SECONDARY_CATACLYSM_BLUEPRINT,
            ModItems.QL_1031_BLUEPRINT
        )

        this.tag(ModTags.Items.CANNON_BLUEPRINT).add(
            ModItems.MK_42_BLUEPRINT, ModItems.MLE_1934_BLUEPRINT, ModItems.ANNIHILATOR_BLUEPRINT,
            ModItems.HPJ_11_BLUEPRINT, ModItems.BL_132_BLUEPRINT
        )

        this.tag(ModTags.Items.ENLARGED_COMMON_BLUEPRINT)
            .addTag(ModTags.Items.COMMON_BLUEPRINT)
            .addTag(ModTags.Items.RARE_BLUEPRINT)
        this.tag(ModTags.Items.ENLARGED_RARE_BLUEPRINT)
            .addTag(ModTags.Items.RARE_BLUEPRINT)
            .addTag(ModTags.Items.EPIC_BLUEPRINT)
        this.tag(ModTags.Items.ENLARGED_EPIC_BLUEPRINT)
            .addTag(ModTags.Items.EPIC_BLUEPRINT)
            .addTag(ModTags.Items.LEGENDARY_BLUEPRINT)
        this.tag(ModTags.Items.ENLARGED_LEGENDARY_BLUEPRINT)
            .addTag(ModTags.Items.LEGENDARY_BLUEPRINT)
            .addTag(ModTags.Items.SUPERB_BLUEPRINT)

        val swords = arrayOf<Item>(
            ModItems.MILITARY_SHOVEL,
            ModItems.CROWBAR,
            ModItems.CEMENTED_CARBIDE_SWORD,
            ModItems.KNIFE,
            ModItems.KNIFE_6KH2,
            ModItems.KNIFE_SEITENGEWEHR_84,
            ModItems.KNIFE_HANYANG_88_RE_STANDARD,
            ModItems.KNIFE_M1917,
            ModItems.MIAODAO,
            ModItems.T_BATON,
            ModItems.ELECTRIC_BATON,
            ModItems.STEEL_PIPE,
            ModItems.HAMMER,
            ModItems.GOLDEN_HAMMER,
            ModItems.STEEL_HAMMER,
            ModItems.DIAMOND_HAMMER,
            ModItems.CEMENTED_CARBIDE_HAMMER,
            ModItems.NETHERITE_HAMMER,
            ModItems.FIRE_AXE
        )

        this.tag(ItemTags.SWORDS).add(*swords)
        this.tag(ItemTags.SWORD_ENCHANTABLE).add(*swords)

        this.tag(ItemTags.AXES).add(ModItems.MILITARY_SHOVEL, ModItems.CEMENTED_CARBIDE_AXE)
        this.tag(ItemTags.SHOVELS).add(ModItems.MILITARY_SHOVEL, ModItems.CEMENTED_CARBIDE_SHOVEL)
        this.tag(ItemTags.HOES).add(ModItems.MILITARY_SHOVEL, ModItems.CEMENTED_CARBIDE_HOE)
        this.tag(ItemTags.PICKAXES).add(ModItems.CEMENTED_CARBIDE_PICKAXE)

        this.tag(ItemTags.MINING_ENCHANTABLE).add(
            ModItems.MILITARY_SHOVEL,
            ModItems.CEMENTED_CARBIDE_AXE,
            ModItems.CEMENTED_CARBIDE_SHOVEL,
            ModItems.CEMENTED_CARBIDE_PICKAXE
        )
        this.tag(ItemTags.VANISHING_ENCHANTABLE).add(
            ModItems.MILITARY_SHOVEL,
            ModItems.CEMENTED_CARBIDE_AXE,
            ModItems.CEMENTED_CARBIDE_SHOVEL,
            ModItems.CEMENTED_CARBIDE_PICKAXE,
            ModItems.CEMENTED_CARBIDE_HOE,
            ModItems.CEMENTED_CARBIDE_SWORD
        )
        this.tag(ItemTags.DURABILITY_ENCHANTABLE).add(
            ModItems.MILITARY_SHOVEL,
            ModItems.CEMENTED_CARBIDE_AXE,
            ModItems.CEMENTED_CARBIDE_SHOVEL,
            ModItems.CEMENTED_CARBIDE_PICKAXE,
            ModItems.CEMENTED_CARBIDE_HOE,
            ModItems.CEMENTED_CARBIDE_SWORD
        )

        this.addPerkTags()
        this.addAttachmentTags()
    }

    private fun addPerkTags() {
        ModItems.PERKS.forEach { item ->
            if (item is PerkItem) {
                when (item.perk.type) {
                    Perk.Type.AMMO -> {
                        this.tag(ModTags.Items.AMMO_PERK).add(item)
                        if (item.perk != ModPerks.BEAST_BULLET) {
                            this.tag(ModTags.Items.RESEARCHABLE_AMMO_PERK).add(item)
                        }
                    }

                    Perk.Type.FUNCTIONAL -> {
                        this.tag(ModTags.Items.FUNCTIONAL_PERK).add(item)
                        this.tag(ModTags.Items.RESEARCHABLE_FUNCTIONAL_PERK).add(item)
                    }

                    Perk.Type.DAMAGE -> {
                        this.tag(ModTags.Items.DAMAGE_PERK).add(item)
                        this.tag(ModTags.Items.RESEARCHABLE_DAMAGE_PERK).add(item)
                    }
                }
            }
        }

        this.tag(ModTags.Items.RESEARCHABLE_AMMO_PERK_COMMON).add(
            perkItem(ModPerks.FLAME_BLADE),
            perkItem(ModPerks.SILVER_BLADE),
            perkItem(ModPerks.AQUA_BULLET),
            perkItem(ModPerks.POISONOUS_BULLET),
            perkItem(ModPerks.INCENDIARY_BULLET),
            perkItem(ModPerks.JHP_BULLET),
            perkItem(ModPerks.LONGER_WIRE),
            perkItem(ModPerks.RIOT_BULLET),
            perkItem(ModPerks.SILVER_BULLET)
        )
        this.tag(ModTags.Items.RESEARCHABLE_AMMO_PERK_RARE).add(
            perkItem(ModPerks.FROSTMOURNE),
            perkItem(ModPerks.CUPID_ARROW),
            perkItem(ModPerks.ARRSOW_DISCORD),
            perkItem(ModPerks.HE_BULLET),
            perkItem(ModPerks.MICRO_MISSILE),
            perkItem(ModPerks.AP_BULLET),
            perkItem(ModPerks.SUPER_HEAVY_BULLET),
            perkItem(ModPerks.SHATTER_CAPS),
            perkItem(ModPerks.ACID_BULLET)
        )
        this.tag(ModTags.Items.RESEARCHABLE_AMMO_PERK_EPIC).add(
            perkItem(ModPerks.BLADE_BULLET),
            perkItem(ModPerks.HOMING_BULLET),
            perkItem(ModPerks.CHAIN_LIGHTNING),
            perkItem(ModPerks.PHASE_PENETRATING_BULLET),
            perkItem(ModPerks.PHOSPHORUS_FLAME_BULLET),
            perkItem(ModPerks.CLUSTER_BOMB),
            perkItem(ModPerks.RUSTED_BLADE)
        )
        this.tag(ModTags.Items.RESEARCHABLE_AMMO_PERK_LEGENDARY).add(
            perkItem(ModPerks.IRRADIATION_BULLET)
        )

        this.tag(ModTags.Items.RESEARCHABLE_FUNCTIONAL_PERK_COMMON).add(
            perkItem(ModPerks.EAGER_EDGE),
            perkItem(ModPerks.FIELD_DOCTOR),
            perkItem(ModPerks.TRIPLE_TAP),
            perkItem(ModPerks.POWERFUL_ATTRACTION),
            perkItem(ModPerks.QUICKDRAW),
            perkItem(ModPerks.SNAPSHOT_SIGHTS)
        )
        this.tag(ModTags.Items.RESEARCHABLE_FUNCTIONAL_PERK_RARE).add(
            perkItem(ModPerks.CAST_NO_SHADOWS),
            perkItem(ModPerks.POWERFUL_COOLER),
            perkItem(ModPerks.SUBSISTENCE),
            perkItem(ModPerks.FOURTH_TIMES_CHARM),
            perkItem(ModPerks.HEAL_CLIP),
            perkItem(ModPerks.REGENERATION)
        )
        this.tag(ModTags.Items.RESEARCHABLE_FUNCTIONAL_PERK_EPIC).add(
            perkItem(ModPerks.BACKPACK_LINKED_MAGAZINE),
            perkItem(ModPerks.ADRENALINE_RUSH),
            perkItem(ModPerks.TURBO_CHARGER),
            perkItem(ModPerks.STRIVING_FOR_PERFECTION),
            perkItem(ModPerks.SHADOWS_OF_SWORD)
        )
        this.tag(ModTags.Items.RESEARCHABLE_FUNCTIONAL_PERK_LEGENDARY).add(
            perkItem(ModPerks.PRACTICE_MAKES_PERFECT),
            perkItem(ModPerks.INTELLIGENT_CHIP)
        )

        this.tag(ModTags.Items.RESEARCHABLE_DAMAGE_PERK_COMMON).add(
            perkItem(ModPerks.BRAIN_STORM),
            perkItem(ModPerks.DESPERADO),
            perkItem(ModPerks.FIREFLY),
            perkItem(ModPerks.GUTSHOT_STRAIGHT),
            perkItem(ModPerks.HEAD_SEEKER),
            perkItem(ModPerks.HIGH_IMPACT_RESERVES),
            perkItem(ModPerks.MAGNIFICENT_HOWL),
            perkItem(ModPerks.VOLT_OVERLOAD)
        )
        this.tag(ModTags.Items.RESEARCHABLE_DAMAGE_PERK_RARE).add(
            perkItem(ModPerks.CRUSHING_FORCE),
            perkItem(ModPerks.KILLING_TALLY),
            perkItem(ModPerks.KILL_CLIP),
            perkItem(ModPerks.MONSTER_HUNTER),
            perkItem(ModPerks.ONE_TWO_PUNCH),
            perkItem(ModPerks.STEADY_RESOLVE),
            perkItem(ModPerks.VORPAL_WEAPON)
        )
        this.tag(ModTags.Items.RESEARCHABLE_DAMAGE_PERK_EPIC).add(
            perkItem(ModPerks.FAIR_MEANS),
            perkItem(ModPerks.TARGET_LOCK),
            perkItem(ModPerks.BATTLE_OF_WITS),
            perkItem(ModPerks.STOP_GAP),
            perkItem(ModPerks.INVISIBLE_BLADE_SHARPNESS)
        )
        this.tag(ModTags.Items.RESEARCHABLE_DAMAGE_PERK_LEGENDARY).add(
            perkItem(ModPerks.SOUL_REAVER)
        )
    }

    private fun perkItem(perk: Perk): Item {
        return ModItems.PERK_ITEMS[perk]!!
    }

    /**
     * Slot to registered attachment items. Slot and rarity tag structure comes from [AttachmentSlots].
     */
    private fun attachmentItemsBySlot(): Map<AttachmentType, List<Item>> = mapOf(
        AttachmentType.STOCK to listOf(
            ModItems.OEM_STOCK_LIGHT,
            ModItems.OEM_STOCK_HEAVY,
            ModItems.STOCK_UBR,
            ModItems.STOCK_PRS,
            ModItems.STOCK_AR_TACTICAL,
            ModItems.STOCK_ZENIT_PT_1,
            ModItems.STOCK_STR,
            ModItems.STOCK_ELITE,
            ModItems.STEEL_PIPE_STOCK
        ),
        AttachmentType.MAGAZINE to listOf(
            ModItems.MAGAZINE_EXTEND,
            ModItems.MAGAZINE_EXTEND_PRO
        ),
        AttachmentType.MUZZLE to listOf(
            ModItems.MEOWLENCER,
            ModItems.HISSILENCER,
            ModItems.SILAOWUNCER,
            ModItems.MILENCER,
            ModItems.RU_SILENCER,
            ModItems.MUZZLE_BRAKE_RU,
            ModItems.MUZZLE_BRAKE_AR,
            ModItems.MUZZLE_BREAK_BIRDCAGE,
            ModItems.MUZZLE_ZENIT_DTK_1,
            ModItems.MUZZLE_COMPENSATOR_R_17,
            ModItems.SILENCER_SUPERB_12,
            ModItems.SILENCER_50_CAL,
            ModItems.AR_SILENCER,
            ModItems.HANDGUN_SILENCER,
            ModItems.OSPREY_SILENCER,
            ModItems.LOUDSPEAKER,
            ModItems.TRIANGULAR_MUZZLE,
            ModItems.LINEAR_MUZZLE,
            ModItems.CROSS_MUZZLE,
            ModItems.STAR_MUZZLE,
            ModItems.LOVE_MUZZLE,
            ModItems.STEEL_PIPE_SILENCER,
            // 刺刀是枪口配件的一种（`IsBayonet`），住同一个 tag
            ModItems.BAYONET_M_9,
            ModItems.BAYONET_6KH2,
            ModItems.BAYONET_SEITENGEWEHR_84,
            ModItems.BAYONET_HANYANG_88_RE_STANDARD,
            ModItems.BAYONET_M_91_30,
            ModItems.BAYONET_TRIANGULAR,
            ModItems.BAYONET_M1917
        ),
        AttachmentType.SCOPE to listOf(
            ModItems.SCOPE_RAISER,
            ModItems.SCOPE_COYOTE,
            ModItems.SCOPE_AIMPOINT_T2,
            ModItems.SCOPE_HANDGUN_RED_DOT,
            ModItems.SCOPE_EOTECH_551,
            ModItems.SCOPE_DRS_TH,
            ModItems.SCOPE_OKP_7,
            ModItems.SCOPE_PKAS,
            ModItems.SCOPE_BRUISER,
            ModItems.SCOPE_ACOG,
            ModItems.SCOPE_1P_78,
            ModItems.SCOPE_SPYGLASS,
            ModItems.SCOPE_PSO_1,
            ModItems.SCOPE_PU,
            ModItems.SCOPE_PK_A,
            ModItems.SCOPE_RANGER,
            ModItems.SCOPE_QMK171,
            ModItems.SCOPE_HAMR,
            ModItems.SCOPE_ELCAN_4X,
            ModItems.SCOPE_LPVO,
            ModItems.SCOPE_SNIPER,
            ModItems.SCOPE_HANYANG_88_RE_STANDARD,
            ModItems.SCOPE_WINEFOX,
            ModItems.STEEL_PIPE_SCOPE
        ),
        AttachmentType.GRIP to listOf(
            ModItems.VERTICAL_GRIP,
            ModItems.GRIP_RECTANGLE_VERTICAL,
            ModItems.TRIANGLE_GRIP,
            ModItems.GRIP_VERTICAL_PINEAPPLE,
            ModItems.GRIP_CQR_GEN2,
            ModItems.GRIP_VERTICAL_BIPOD,
            ModItems.STEEL_PIPE_GRIP
        ),
        AttachmentType.SUBWEAPON to listOf(
            ModItems.SUB_WEAPON_GP_25
        ),
        AttachmentType.CHARM to listOf(
            ModItems.CHARM_PIG,
            ModItems.CHARM_BEE,
            ModItems.CHARM_CHEST,
            ModItems.CHARM_AXOLOTL,
            ModItems.CHARM_COW,
            ModItems.CHARM_SNOWGOLEM,
            ModItems.CHARM_SMALL_CONTAINER,
            ModItems.CHARM_SHEEP,
            ModItems.CHARM_CHICKEN,
            ModItems.CHARM_PUFFERFISH,
            ModItems.CHARM_DOG_TAG,
            ModItems.CHARM_ZOMBIE_HEAD,
            ModItems.CHARM_SKELETON_SKULL,
            ModItems.CHARM_CREEPER_HEAD,
            ModItems.CHARM_AXOLOTL_BLUE,
            ModItems.CHARM_MOOSHROOM,
            ModItems.CHARM_PIGLIN_HEAD,
            ModItems.CHARM_CONTAINER,
            ModItems.CHARM_M67_GRENADE,
            ModItems.CHARM_CAKE,
            ModItems.CHARM_SPIDER_HEAD,
            ModItems.CHARM_FUKAMIZU_FISH,
            ModItems.CHARM_WITHER_SKELETON_SKULL,
            ModItems.CHARM_NETHER_STAR,
            ModItems.CHARM_CONDUIT,
            ModItems.CHARM_RICE_CAKE_FOX_LOLITA,
            ModItems.CHARM_WINEFOX_TAIL,
            ModItems.CHARM_ELDER_GUARDIAN,
            ModItems.CHARM_SUI_CONTAINER,
            ModItems.CHARM_STARS_IL,
            ModItems.CHARM_MK_82,
            ModItems.CHARM_GOLDEN_APPLE,
            ModItems.CHARM_ORANGE_PLUSHIE,
            ModItems.CHARM_HAKUREI_REIMU,
            ModItems.CHARM_KIRISAME_MARISA,
            ModItems.CHARM_FLANDRE_SCARLET,
            ModItems.CHARM_SAIGYOUJI_YUYUKO,
            ModItems.CHARM_HOURAISAN_KAGUYA,
            ModItems.CHARM_MOON_HEART,
            ModItems.CHARM_TYPE_88_CLUSTER_GRENADES,
            ModItems.CHARM_SEPT_WOLVES,
            ModItems.CHARM_ANCIENT_CPU,
            ModItems.CHARM_DRAGON_HEAD,
            ModItems.CHARM_THE_EMPERORS_NEW_CHARM,
            ModItems.CHARM_BEAST,
            ModItems.CHARM_CRYSTAL_POPCORN,
            ModItems.CHARM_GOLDEN_RINGO_GUN_KING_MEDAL,
            ModItems.CHARM_BEACON,
            ModItems.CHARM_SENPAI,
            ModItems.CHARM_MRAHC,
            ModItems.CHARM_EXPERIENCE_BOTTLE,
            ModItems.CHARM_TOTEM_OF_UNDYING,
            ModItems.CHARM_CHIRAM_CORE,
            ModItems.CHARM_LILY,
            ModItems.CHARM_HIRU_HEAD,
            ModItems.CHARM_SWISS_COIL,
            ModItems.CHARM_INSIGNIA_OF_THE_HEART_SEEKER,
            ModItems.CHARM_COOING_BELL,
            ModItems.CHARM_TEMPERED_FEATHER,
            ModItems.CHARM_RADIANT_VOW
        ),
        AttachmentType.LOWER_RAIL to listOf(
            ModItems.LOWER_RAIL_BIPOD,
            ModItems.PEQ_15,
            ModItems.PISTOL_LASER,
            ModItems.HANDGUN_SHIELD,
            ModItems.SUREFIRE_X400_ULTRA_FLASHLIGHT
        ),
        AttachmentType.UPPER_RAIL to listOf(
            ModItems.PEQ_15,
            ModItems.PISTOL_LASER,
            ModItems.STANDARD_GUN_SHIELD,
            ModItems.HYPERION_SHIELD_MODULE,
            ModItems.SUREFIRE_X400_ULTRA_FLASHLIGHT
        ),
        AttachmentType.LEFT_RAIL to listOf(
            ModItems.PEQ_15,
            ModItems.PISTOL_LASER,
            ModItems.RANGE_FINDER,
            ModItems.SUREFIRE_X400_ULTRA_FLASHLIGHT
        ),
        AttachmentType.RIGHT_RAIL to listOf(
            ModItems.PEQ_15,
            ModItems.PISTOL_LASER,
            ModItems.SUREFIRE_X400_ULTRA_FLASHLIGHT
        ),
    )

    private fun addAttachmentTags() {
        val items = attachmentItemsBySlot()

        AttachmentSlots.ALL
            .mapNotNull { ModTags.Items.ATTACHMENT_BY_SLOT[it.type] }
            .forEach { this.tag(ModTags.Items.ATTACHMENT).addTag(it) }

        for (slot in AttachmentSlots.ALL) {
            val typeTag = ModTags.Items.ATTACHMENT_BY_SLOT[slot.type] ?: continue
            val rarityTags = ModTags.Items.ATTACHMENT_RARITY_SUFFIXES
                .mapNotNull { (rarity, _) -> ModTags.Items.attachmentRarityTag(slot.type, rarity) }

            rarityTags.forEach { this.tag(typeTag).addTag(it) }
            rarityTags.forEach { this.tag(it) }
            items[slot.type].orEmpty().forEach { addAttachmentItem(it, slot.type) }
        }

        for ((rarity, researchable) in ModTags.Items.ATTACHMENT_RESEARCHABLE_BY_RARITY) {
            AttachmentSlots.ALL
                .filter { it.researchable }
                .mapNotNull { ModTags.Items.attachmentRarityTag(it.type, rarity) }
                .forEach { this.tag(researchable).addTag(it) }
        }

        // 皮卡汀尼标准瞄准镜：标准导轨枪械通用的那一组镜，顺序与枪械 Scope 列表保持一致。
        // 枪械的 AvailableAttachments.Scope 里写 "#superbwarfare:attachment/scope/picatinny" 即可整组引用。
        this.tag(ModTags.Items.ATTACHMENT_SCOPE_PICATINNY).add(
            ModItems.SCOPE_RAISER,
            ModItems.SCOPE_COYOTE,
            ModItems.SCOPE_AIMPOINT_T2,
            ModItems.SCOPE_EOTECH_551,
            ModItems.SCOPE_DRS_TH,
            ModItems.SCOPE_OKP_7,
            ModItems.SCOPE_PKAS,
            ModItems.SCOPE_BRUISER,
            ModItems.SCOPE_RANGER,
            ModItems.SCOPE_1P_78,
            ModItems.SCOPE_PK_A,
            ModItems.SCOPE_ACOG,
            ModItems.SCOPE_QMK171,
            ModItems.SCOPE_HAMR,
            ModItems.SCOPE_ELCAN_4X,
            ModItems.SCOPE_LPVO,
            ModItems.SCOPE_SNIPER,
            ModItems.SCOPE_HANYANG_88_RE_STANDARD,
            ModItems.SCOPE_WINEFOX,
            ModItems.SCOPE_SPYGLASS,
            ModItems.STEEL_PIPE_SCOPE,
        )

        // 其余槽位的通用配件 tag，条目顺序取现有枪械列表的多数派顺序
        this.tag(ModTags.Items.ATTACHMENT_GRIP_STANDARD).add(
            ModItems.VERTICAL_GRIP,
            ModItems.GRIP_VERTICAL_PINEAPPLE,
            ModItems.GRIP_VERTICAL_BIPOD,
            ModItems.GRIP_RECTANGLE_VERTICAL,
            ModItems.TRIANGLE_GRIP,
            ModItems.GRIP_CQR_GEN2,
            ModItems.STEEL_PIPE_GRIP,
        )

        this.tag(ModTags.Items.ATTACHMENT_LOWER_RAIL_STANDARD).add(
            ModItems.LOWER_RAIL_BIPOD,
            ModItems.PEQ_15,
            ModItems.PISTOL_LASER,
            ModItems.SUREFIRE_X400_ULTRA_FLASHLIGHT,
        )

        this.tag(ModTags.Items.ATTACHMENT_UPPER_RAIL_STANDARD).add(
            ModItems.PEQ_15,
            ModItems.STANDARD_GUN_SHIELD,
            ModItems.PISTOL_LASER,
            ModItems.HYPERION_SHIELD_MODULE,
            ModItems.SUREFIRE_X400_ULTRA_FLASHLIGHT,
        )

        this.tag(ModTags.Items.ATTACHMENT_LEFT_RAIL_STANDARD).add(
            ModItems.PEQ_15,
            ModItems.RANGE_FINDER,
            ModItems.PISTOL_LASER,
            ModItems.SUREFIRE_X400_ULTRA_FLASHLIGHT,
        )

        this.tag(ModTags.Items.ATTACHMENT_RIGHT_RAIL_STANDARD).add(
            ModItems.PEQ_15,
            ModItems.PISTOL_LASER,
            ModItems.SUREFIRE_X400_ULTRA_FLASHLIGHT,
        )

        // stock_zenit_pt_1 是 AK 系专属，不进通用 tag
        this.tag(ModTags.Items.ATTACHMENT_STOCK_STANDARD).add(
            ModItems.STOCK_AR_TACTICAL,
            ModItems.STOCK_ELITE,
            ModItems.STOCK_STR,
            ModItems.STOCK_UBR,
            ModItems.STOCK_PRS,
            ModItems.STEEL_PIPE_STOCK,
        )

        this.tag(ModTags.Items.ATTACHMENT_SUBWEAPON_STANDARD).add(
            ModItems.SUB_WEAPON_GP_25,
        )

        this.tag(ModTags.Items.ATTACHMENT_MUZZLE_STANDARD).add(
            ModItems.MEOWLENCER,
            ModItems.HISSILENCER,
            ModItems.SILAOWUNCER,
            ModItems.LOUDSPEAKER,
            ModItems.MILENCER,
            ModItems.STEEL_PIPE_SILENCER,
        )

        this.tag(ModTags.Items.ATTACHMENT_MUZZLE_RIFLE).add(
            ModItems.RU_SILENCER,
            ModItems.MUZZLE_BRAKE_RU,
            ModItems.MUZZLE_BRAKE_AR,
            ModItems.MUZZLE_BREAK_BIRDCAGE,
            ModItems.MUZZLE_ZENIT_DTK_1,
            ModItems.MUZZLE_COMPENSATOR_R_17,
            ModItems.AR_SILENCER,
        )

        this.tag(ModTags.Items.FOOD_RAIN_FOODS).add(
            Items.BREAD, Items.COOKED_BEEF, Items.COOKED_CHICKEN, Items.BAKED_POTATO,
            Items.APPLE, Items.CARROT, Items.COOKIE, Items.PUMPKIN_PIE, Items.MELON_SLICE,
            Items.CAKE, Items.MUSHROOM_STEW, Items.GOLDEN_CARROT, Items.GOLDEN_APPLE,
            Items.COOKED_PORKCHOP, Items.COOKED_MUTTON, Items.COOKED_RABBIT,
            Items.COOKED_COD, Items.COOKED_SALMON
        )
    }

    private fun addAttachmentItem(item: Item, slot: AttachmentType) {
        val rarity = item.defaultInstance.getOrDefault(DataComponents.RARITY, Rarity.COMMON)
        val rarityTag = ModTags.Items.attachmentRarityTag(slot, rarity)
            ?: error("Unsupported attachment rarity for $item: $rarity")

        this.tag(rarityTag).add(item)
    }
}
