package com.atsuishio.superbwarfare.datagen

import com.atsuishio.superbwarfare.Mod
import com.atsuishio.superbwarfare.init.ModEntities
import com.atsuishio.superbwarfare.init.ModTags
import net.minecraft.core.HolderLookup
import net.minecraft.core.registries.Registries
import net.minecraft.data.PackOutput
import net.minecraft.data.tags.EntityTypeTagsProvider
import net.minecraft.tags.TagKey
import net.minecraft.world.entity.EntityType
import java.util.concurrent.CompletableFuture

class ModEntityTypeTagProvider(
    pOutput: PackOutput,
    pProvider: CompletableFuture<HolderLookup.Provider>
) : EntityTypeTagsProvider(pOutput, pProvider) {
    override fun addTags(pProvider: HolderLookup.Provider) {
        this.tag(ModTags.EntityTypes.AERIAL_BOMB).add(
            ModEntities.MELON_BOMB,
            ModEntities.MK_82,
            ModEntities.MK_84,
            ModEntities.BOR_57,
            ModEntities.SC_50,
            ModEntities.SC_250,
            ModEntities.RU_3M14_MISSILE
        )

        this.tag(ModTags.EntityTypes.DESTROYABLE_PROJECTILE).add(
            ModEntities.AGM_65,
            ModEntities.JAVELIN_MISSILE,
            ModEntities.MELON_BOMB,
            ModEntities.MK_82,
            ModEntities.MK_84,
            ModEntities.BOR_57,
            ModEntities.SWARM_DRONE,
            ModEntities.WIRE_GUIDE_MISSILE,
            ModEntities.RU_3M14_MISSILE
        )

        this.tag(ModTags.EntityTypes.DECOY).add(
            ModEntities.SMOKE_DECOY,
            ModEntities.FLARE_DECOY
        )

        this.tag(ModTags.EntityTypes.NO_EXPERIENCE).add(ModEntities.TARGET, ModEntities.DPS_GENERATOR)
            .addOptional(Mod.rl("dummmmmmy", "target_dummy"))
            .addOptional(Mod.rl("powerful_dummy", "test_dummy"))

        this.tag(ModTags.EntityTypes.CAN_REPAIR).add(
            EntityType.IRON_GOLEM
        ).addOptional(Mod.rl("touhou_little_maid", "maid"))

        this.tag(ModTags.EntityTypes.MINE).add(
            ModEntities.BLU_43,
            ModEntities.TM_62,
            ModEntities.PTKM_1R,
            ModEntities.CLAYMORE,
            ModEntities.PTKM_PROJECTILE
        )

        this.tag(ModTags.EntityTypes.AT_ROCKET).add(
            ModEntities.RPG_ROCKET_STANDARD,
            ModEntities.RPG_ROCKET_TBG
        )

        this.tag(ModTags.EntityTypes.AA_MISSILE).add(
            ModEntities.IGLA_MISSILE,
            ModEntities.RU_9M336_MISSILE,
            ModEntities.RU_9M100_MISSILE,
            ModEntities.FIM_92_MISSILE
        )

        this.tag(ModTags.EntityTypes.BEAM).add(
            ModEntities.HIGH_ENERGY_LASER,
            ModEntities.REFORGING_LASER
        )

        this.tag(ModTags.EntityTypes.SEEK_BLACKLIST).add(
            EntityType.ITEM,
            EntityType.ARMOR_STAND,
            EntityType.EXPERIENCE_ORB,
            EntityType.ITEM_DISPLAY,
            EntityType.FALLING_BLOCK,
            EntityType.ITEM_FRAME,
            EntityType.FIREWORK_ROCKET,
            EntityType.GLOW_ITEM_FRAME,
            EntityType.AREA_EFFECT_CLOUD,
            ModEntities.CLAYMORE,
            ModEntities.C4
        ).addOptional(Mod.rl("touhou_little_maid", "power_point"))
            .addOptional(Mod.rl("evilcraft", "vengeance_spirit"))
            .addOptional(Mod.rl("mts", "builder_rendering"))
            .addOptional(Mod.rl("create", "carriage_contraption"))
            .addOptional(Mod.rl("create", "stationary_contraption"))
            .addOptional(Mod.rl("create", "gantry_contraption"))
            .addOptional(Mod.rl("create", "super_glue"))
            .addOptional(Mod.rl("zombiekit", "flares"))

        // 载具 OBB 不能支撑/携带/推挤这些实体。
        // 原版技术性实体：没有正常物理运动能力，或附属于方块/世界状态，被 OBB 顶起后只会被错误地搬走。
        this.tag(ModTags.EntityTypes.VEHICLE_OBB_BLACKLIST).add(
            EntityType.AREA_EFFECT_CLOUD,
            EntityType.FALLING_BLOCK,
            EntityType.END_CRYSTAL,
            EntityType.EVOKER_FANGS,
            EntityType.EYE_OF_ENDER,
            EntityType.LIGHTNING_BOLT,
            EntityType.ITEM_FRAME,
            EntityType.GLOW_ITEM_FRAME,
            EntityType.PAINTING,
            EntityType.LEASH_KNOT,
            EntityType.ITEM_DISPLAY,
            EntityType.BLOCK_DISPLAY,
            EntityType.TEXT_DISPLAY,
            EntityType.MARKER,
            EntityType.INTERACTION
        )
            // 机械动力：各类动态结构（旋转/平移/龙门/列车）以及 seat、超级胶水等附属技术实体。
            // 使用 addOptional，未安装机械动力时不会强制要求这些实体类型存在。
            .addOptional(Mod.rl("create", "contraption"))
            .addOptional(Mod.rl("create", "stationary_contraption"))
            .addOptional(Mod.rl("create", "gantry_contraption"))
            .addOptional(Mod.rl("create", "carriage_contraption"))
            .addOptional(Mod.rl("create", "super_glue"))
            .addOptional(Mod.rl("create", "seat"))
            .addOptional(Mod.rl("create", "crafting_blueprint"))

        this.tag(ModTags.EntityTypes.BIOGAS_GENERATOR_WHITELIST).add(
            EntityType.PLAYER,
            EntityType.VILLAGER,
            EntityType.WANDERING_TRADER,
            ModEntities.SENPAI,
            ModEntities.CREEPING_SENPAI
        ).addOptional(Mod.rl("touhou_little_maid", "maid"))

        this.tag(ModTags.EntityTypes.SENPAI).add(
            ModEntities.SENPAI,
            ModEntities.CREEPING_SENPAI
        )

        this.tag(
            TagKey.create(
                Registries.ENTITY_TYPE,
                Mod.rl("touhou_little_maid", "maid_vehicle_rotate_blocklist")
            )
        ).add(
            ModEntities.TYPE_63,
            ModEntities.MK_42,
            ModEntities.HPJ_11,
            ModEntities.MLE_1934,
            ModEntities.BL_132,
            ModEntities.ANNIHILATOR,
            ModEntities.LASER_TOWER,
            ModEntities.WAVEFORCE_TOWER,
            ModEntities.TOW,
            ModEntities.SPEEDBOAT,
            ModEntities.TINY_SPEEDBOAT,
            ModEntities.WHEEL_CHAIR,
            ModEntities.LAV_150,
            ModEntities.LAV_AD,
            ModEntities.LAV_25,
            ModEntities.BMP_2,
            ModEntities.BRADLEY,
            ModEntities.ZTZ_99A,
            ModEntities.T_90A,
            ModEntities.M_1A_2,
            ModEntities.YX_100,
            ModEntities.PRISM_TANK,
            ModEntities.PLZ_05,
            ModEntities.FH_77BW,
            ModEntities.TOM_6,
            ModEntities.AH_6,
            ModEntities.MI_28,
            ModEntities.KV_16,
            ModEntities.JU_87,
            ModEntities.A_10A,
            ModEntities.AC_130H,
            ModEntities.AIR_SHEEP,
            ModEntities.HAPPIEST_GHAST,
            ModEntities.KIROV,
            ModEntities.MORTAR,
            ModEntities.VEHICLE_ASSEMBLING_TABLE,
            ModEntities.SODAYO_PICK_UP,
            ModEntities.SODAYO_PICK_UP_HMG,
            ModEntities.SODAYO_PICK_UP_ROCKET,
            ModEntities.SODAYO_PICK_UP_TOW,
            ModEntities.TRUCK,
        )
    }
}
