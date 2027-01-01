package com.atsuishio.superbwarfare.datagen

import com.atsuishio.superbwarfare.Mod
import com.atsuishio.superbwarfare.init.ModDamageTypes
import com.atsuishio.superbwarfare.init.ModTags
import net.minecraft.core.HolderLookup
import net.minecraft.core.registries.Registries
import net.minecraft.data.PackOutput
import net.minecraft.data.tags.DamageTypeTagsProvider
import net.minecraft.resources.ResourceKey
import net.minecraft.tags.DamageTypeTags
import net.minecraft.tags.TagKey
import net.minecraft.world.damagesource.DamageType
import net.minecraft.world.damagesource.DamageTypes
import java.util.concurrent.CompletableFuture

class ModDamageTypeTagProvider(
    pOutput: PackOutput,
    pLookupProvider: CompletableFuture<HolderLookup.Provider>
) : DamageTypeTagsProvider(pOutput, pLookupProvider) {
    override fun addTags(pProvider: HolderLookup.Provider) {
        val mod = { key: ResourceKey<DamageType> -> key.location() }

        this.tag(ModTags.DamageTypes.PROJECTILE)
            .addOptional(mod(ModDamageTypes.GUN_FIRE))
            .addOptional(mod(ModDamageTypes.GUN_FIRE_HEADSHOT))
            .addOptional(mod(ModDamageTypes.SUPER_STAR_HIT))
            .addOptional(mod(ModDamageTypes.SUPER_STAR_SLASH))
            .add(DamageTypes.ARROW, DamageTypes.TRIDENT, DamageTypes.THROWN)
            .addOptional(Mod.rl("tacz", "bullet"))
            .addOptional(Mod.rl("tacz", "bullet_void"))
            .addOptional(Mod.rl("virtuarealcraft", "rain_crystal"))
            .addOptional(Mod.rl("virtuarealcraft", "rain_shower_butterfly"))
            .addOptional(Mod.rl("virtuarealcraft", "sparkle_butterfly"))
            .addOptional(Mod.rl("dreamaticvoyage", "blood_crystal"))
            .addOptional(Mod.rl("dreamaticvoyage", "leviy_beam"))
        this.tag(ModTags.DamageTypes.PROJECTILE_ABSOLUTE)
            .addOptional(mod(ModDamageTypes.GUN_FIRE_ABSOLUTE))
            .addOptional(mod(ModDamageTypes.GUN_FIRE_HEADSHOT_ABSOLUTE))
            .addOptional(Mod.rl("tacz", "bullet_ignore_armor"))
            .addOptional(Mod.rl("tacz", "bullet_void_ignore_armor"))
            .addOptional(Mod.rl("dreamaticvoyage", "leviy_beam_absolute"))
        this.tag(ModTags.DamageTypes.VEHICLE_IGNORE)
            .addOptional(Mod.rl("sona", "injury"))
        this.tag(ModTags.DamageTypes.VEHICLE_NOT_ABSORB)
            .add(DamageTypes.EXPLOSION, DamageTypes.PLAYER_EXPLOSION)
            .addOptional(mod(ModDamageTypes.CUSTOM_EXPLOSION))
            .addOptional(mod(ModDamageTypes.MINE))
            .addOptional(mod(ModDamageTypes.PROJECTILE_EXPLOSION))
            .addOptional(mod(ModDamageTypes.AMMO_CONSUMPTION))
        this.tag(ModTags.DamageTypes.VEHICLE_IMMUNE)
            .add(DamageTypes.CACTUS, DamageTypes.SWEET_BERRY_BUSH, DamageTypes.IN_WALL)
            .addOptional(Mod.rl("iceandfire", "gorgon"))
        this.tag(ModTags.DamageTypes.GUN_DAMAGE).add(
            ModDamageTypes.GUN_FIRE,
            ModDamageTypes.GUN_FIRE_HEADSHOT,
            ModDamageTypes.GUN_FIRE_ABSOLUTE,
            ModDamageTypes.GUN_FIRE_HEADSHOT_ABSOLUTE,
            ModDamageTypes.LASER,
            ModDamageTypes.LASER_HEADSHOT,
            ModDamageTypes.SHOCK,
            ModDamageTypes.GRAVITY,
            ModDamageTypes.GRAVITY_CONTROL,
            ModDamageTypes.BURN,
            ModDamageTypes.REPAIR_TOOL,
            ModDamageTypes.PROJECTILE_HIT,
            ModDamageTypes.PROJECTILE_HIT_HEADSHOT,
            ModDamageTypes.PROJECTILE_EXPLOSION,
            ModDamageTypes.SUPER_STAR_HIT,
            ModDamageTypes.SUPER_STAR_SLASH,
            ModDamageTypes.PHOSPHORUS_FIRE,
            ModDamageTypes.CUSTOM_EXPLOSION,
            ModDamageTypes.RADIATION
        )
            .addOptional(Mod.rl("tacz", "bullet"))
            .addOptional(Mod.rl("tacz", "bullet_void"))
            .addOptional(Mod.rl("tacz", "bullet_ignore_armor"))
            .addOptional(Mod.rl("tacz", "bullet_void_ignore_armor"))
        // 近战伤害：枪械近战 + 原版玩家近战。数据包/其它模组可以往里加自己的近战类型
        this.tag(ModTags.DamageTypes.MELEE).add(
            ModDamageTypes.GUN_MELEE,
            ModDamageTypes.GUN_MELEE_HEADSHOT,
            DamageTypes.PLAYER_ATTACK
        )

        this.tag(DamageTypeTags.ALWAYS_HURTS_ENDER_DRAGONS).add(
            ModDamageTypes.PROJECTILE_EXPLOSION,
            ModDamageTypes.CUSTOM_EXPLOSION,
            ModDamageTypes.PROJECTILE_HIT,
            ModDamageTypes.GRAPESHOT_HIT,
            ModDamageTypes.LASER,
            ModDamageTypes.LASER_HEADSHOT,
            ModDamageTypes.LASER_STATIC,
            ModDamageTypes.REPAIR_TOOL,
            ModDamageTypes.SUPER_STAR_HIT,
            ModDamageTypes.SUPER_STAR_SLASH,
            ModDamageTypes.PHOSPHORUS_FIRE,
            ModDamageTypes.RADIATION
        )
        this.tag(DamageTypeTags.BYPASSES_ARMOR).add(
            ModDamageTypes.GUN_FIRE_ABSOLUTE,
            ModDamageTypes.GUN_FIRE_HEADSHOT_ABSOLUTE,
            ModDamageTypes.SHOCK,
            ModDamageTypes.PROJECTILE_HIT,
            ModDamageTypes.GRAPESHOT_HIT,
            ModDamageTypes.LASER,
            ModDamageTypes.LASER_HEADSHOT,
            ModDamageTypes.LASER_STATIC,
            ModDamageTypes.VEHICLE_STRIKE,
            ModDamageTypes.VEHICLE_CRUSH,
            ModDamageTypes.GRAVITY_CONTROL,
            ModDamageTypes.VEHICLE_EXPLOSION,
            ModDamageTypes.AIR_CRASH,
            ModDamageTypes.REPAIR_TOOL,
            ModDamageTypes.SUPER_STAR_HIT,
            ModDamageTypes.SUPER_STAR_SLASH,
            ModDamageTypes.PHOSPHORUS_FIRE,
            ModDamageTypes.RADIATION,
            ModDamageTypes.AMMO_CONSUMPTION
        )
        this.tag(DamageTypeTags.BYPASSES_EFFECTS).add(
            ModDamageTypes.SHOCK,
            ModDamageTypes.PHOSPHORUS_FIRE,
            ModDamageTypes.RADIATION,
            ModDamageTypes.AMMO_CONSUMPTION
        )
        this.tag(DamageTypeTags.BYPASSES_ENCHANTMENTS).add(
            ModDamageTypes.GUN_FIRE_ABSOLUTE,
            ModDamageTypes.GUN_FIRE_HEADSHOT_ABSOLUTE,
            ModDamageTypes.SHOCK,
            ModDamageTypes.PROJECTILE_HIT,
            ModDamageTypes.GRAPESHOT_HIT,
            ModDamageTypes.LASER,
            ModDamageTypes.LASER_HEADSHOT,
            ModDamageTypes.LASER_STATIC,
            ModDamageTypes.VEHICLE_STRIKE,
            ModDamageTypes.VEHICLE_CRUSH,
            ModDamageTypes.GRAVITY_CONTROL,
            ModDamageTypes.VEHICLE_EXPLOSION,
            ModDamageTypes.AIR_CRASH,
            ModDamageTypes.SUPER_STAR_HIT,
            ModDamageTypes.SUPER_STAR_SLASH,
            ModDamageTypes.PHOSPHORUS_FIRE,
            ModDamageTypes.AMMO_CONSUMPTION
        )
        this.tag(DamageTypeTags.IS_EXPLOSION).add(
            ModDamageTypes.PROJECTILE_EXPLOSION,
            ModDamageTypes.CUSTOM_EXPLOSION,
            ModDamageTypes.LUNGE_MINE,
            ModDamageTypes.AMMO_CONSUMPTION
        )
        this.tag(DamageTypeTags.NO_KNOCKBACK).add(
            ModDamageTypes.AMMO_CONSUMPTION,
            ModDamageTypes.GUN_FIRE,
            ModDamageTypes.GUN_FIRE_HEADSHOT,
            ModDamageTypes.GUN_FIRE_ABSOLUTE,
            ModDamageTypes.GUN_FIRE_HEADSHOT_ABSOLUTE,
            ModDamageTypes.LASER,
            ModDamageTypes.LASER_STATIC,
            ModDamageTypes.LASER_HEADSHOT,
            ModDamageTypes.BURN,
            ModDamageTypes.SHOCK,
            ModDamageTypes.PROJECTILE_HIT,
            ModDamageTypes.REPAIR_TOOL,
            ModDamageTypes.SUPER_STAR_HIT,
            ModDamageTypes.SUPER_STAR_SLASH,
            ModDamageTypes.AIR_CRASH,
            ModDamageTypes.PHOSPHORUS_FIRE,
        )
        this.tag(DamageTypeTags.IS_FIRE).add(ModDamageTypes.BURN)
        this.tag(ModTags.DamageTypes.BYPASSES_VEHICLE).add(ModDamageTypes.REPAIR_TOOL)
        this.tag(ModTags.DamageTypes.NO_HURT_EFFECT).add(ModDamageTypes.AMMO_CONSUMPTION)

        val cataclysm = otherModTag("cataclysm", "bypasses_hurt_time")
        this.tag(cataclysm)
            .addOptional(mod(ModDamageTypes.GUN_FIRE_ABSOLUTE))
            .addOptional(mod(ModDamageTypes.GUN_FIRE_HEADSHOT_ABSOLUTE))
            .addOptional(mod(ModDamageTypes.AIR_CRASH))
            .addOptional(mod(ModDamageTypes.BURN))
            .addOptional(mod(ModDamageTypes.REPAIR_TOOL))
            .addOptional(mod(ModDamageTypes.PROJECTILE_HIT))
            .addOptional(mod(ModDamageTypes.GRAPESHOT_HIT))
            .addOptional(mod(ModDamageTypes.CUSTOM_EXPLOSION))
            .addOptional(mod(ModDamageTypes.LASER))
            .addOptional(mod(ModDamageTypes.LASER_HEADSHOT))
            .addOptional(mod(ModDamageTypes.LASER_STATIC))
            .addOptional(mod(ModDamageTypes.LUNGE_MINE))
            .addOptional(mod(ModDamageTypes.MINE))
            .addOptional(mod(ModDamageTypes.PROJECTILE_EXPLOSION))
            .addOptional(mod(ModDamageTypes.SHOCK))
            .addOptional(mod(ModDamageTypes.VEHICLE_EXPLOSION))
            .addOptional(mod(ModDamageTypes.VEHICLE_STRIKE))
            .addOptional(mod(ModDamageTypes.SUPER_STAR_HIT))
            .addOptional(mod(ModDamageTypes.SUPER_STAR_SLASH))
            .addOptional(mod(ModDamageTypes.PHOSPHORUS_FIRE))
            .addOptional(mod(ModDamageTypes.RADIATION))
    }

    companion object {
        fun otherModTag(modId: String, name: String): TagKey<DamageType> {
            return TagKey.create(Registries.DAMAGE_TYPE, Mod.rl(modId, name))
        }
    }
}
