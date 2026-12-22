package com.atsuishio.superbwarfare.compat.jei

import com.atsuishio.superbwarfare.Mod.Companion.loc
import com.atsuishio.superbwarfare.client.screens.BlueprintResearchTableScreen
import com.atsuishio.superbwarfare.client.screens.NuclearChargingStationScreen
import com.atsuishio.superbwarfare.init.ModItems
import com.atsuishio.superbwarfare.init.ModRecipes
import com.atsuishio.superbwarfare.init.ModTags
import com.atsuishio.superbwarfare.item.gun.GunItem
import com.atsuishio.superbwarfare.item.projectile.SeaMineItem
import com.atsuishio.superbwarfare.recipe.UpgradeRecipe
import com.atsuishio.superbwarfare.tools.clientLevel
import mezz.jei.api.IModPlugin
import mezz.jei.api.JeiPlugin
import mezz.jei.api.constants.RecipeTypes
import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter
import mezz.jei.api.recipe.RecipeIngredientRole
import mezz.jei.api.registration.IGuiHandlerRegistration
import mezz.jei.api.registration.IRecipeCatalystRegistration
import mezz.jei.api.registration.IRecipeCategoryRegistration
import mezz.jei.api.registration.IRecipeRegistration
import mezz.jei.api.registration.ISubtypeRegistration
import mezz.jei.api.runtime.IJeiRuntime
import net.fabricmc.fabric.api.recipe.v1.ingredient.DefaultCustomIngredients
import net.minecraft.core.NonNullList
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.alchemy.PotionUtils
import net.minecraft.world.item.crafting.*
import java.util.Optional

@JeiPlugin
class SbwJEIPlugin : IModPlugin {
    override fun getPluginUid(): ResourceLocation {
        return loc("jei_plugin")
    }

    override fun onRuntimeAvailable(jeiRuntime: IJeiRuntime) {
        Companion.jeiRuntime = jeiRuntime
    }

    override fun registerCategories(registration: IRecipeCategoryRegistration) {
        registration.addRecipeCategories(GunPerksCategory(registration.jeiHelpers.guiHelper))
        registration.addRecipeCategories(GunPerkUsagesCategory(registration.jeiHelpers.guiHelper))
        registration.addRecipeCategories(GunAttachmentsCategory(registration.jeiHelpers.guiHelper))
        registration.addRecipeCategories(GunAttachmentUsagesCategory(registration.jeiHelpers.guiHelper))
        registration.addRecipeCategories(VehicleAssemblingCategory(registration.jeiHelpers.guiHelper))
        registration.addRecipeCategories(ResearchingCategory(registration.jeiHelpers.guiHelper))
        registration.addRecipeCategories(NuclearChargingCategory(registration.jeiHelpers.guiHelper))
    }

    override fun registerRecipeCatalysts(registration: IRecipeCatalystRegistration) {
        registration.addRecipeCatalyst(ItemStack(ModItems.NUCLEAR_CHARGING_STATION), NuclearChargingCategory.TYPE)
        registration.addRecipeCatalyst(ItemStack(ModItems.REFORGING_TABLE), GunPerksCategory.TYPE)
        registration.addRecipeCatalyst(ItemStack(ModItems.REFORGING_TABLE), GunPerkUsagesCategory.TYPE)
        registration.addRecipeCatalyst(
            ItemStack(ModItems.VEHICLE_ASSEMBLING_TABLE),
            VehicleAssemblingCategory.TYPE
        )
        registration.addRecipeCatalyst(
            ItemStack(ModItems.BLUEPRINT_RESEARCH_TABLE),
            ResearchingCategory.TYPE
        )
    }

    override fun registerRecipes(registration: IRecipeRegistration) {
        val level = clientLevel ?: return
        val recipeManager = level.recipeManager

        val guns = BuiltInRegistries.ITEM.stream()
            .filter { it is GunItem }
            .map { it.defaultInstance }
            .toList()

        registration.addRecipes(GunPerksCategory.TYPE, guns)
        registration.addRecipes(GunPerkUsagesCategory.TYPE, GunPerkUsagesCategory.createRecipes(guns))
        registration.addRecipes(GunAttachmentsCategory.TYPE, GunAttachmentsCategory.createRecipes(guns))
        registration.addRecipes(GunAttachmentUsagesCategory.TYPE, GunAttachmentUsagesCategory.createRecipes(guns))
        registration.addRecipes(
            VehicleAssemblingCategory.TYPE,
            recipeManager.getAllRecipesFor(ModRecipes.VEHICLE_ASSEMBLING_TYPE)
        )
        registration.addRecipes(
            ResearchingCategory.TYPE,
            recipeManager.getAllRecipesFor(ModRecipes.RESEARCHING_TYPE)
        )
        registration.addRecipes(
            NuclearChargingCategory.TYPE,
            recipeManager.getAllRecipesFor(ModRecipes.NUCLEAR_CHARGING_TYPE)
        )

        registration.addItemStackInfo(
            ItemStack(ModItems.ANCIENT_CPU),
            Component.translatable("jei.superbwarfare.ancient_cpu")
        )
        registration.addItemStackInfo(
            ItemStack(ModItems.CHARGING_STATION),
            Component.translatable("jei.superbwarfare.charging_station")
        )

        recipeManager.getAllRecipesFor(RecipeType.CRAFTING).filterIsInstance<UpgradeRecipe>()
            .flatMap { listOf(it.base, it.getResultItem(level.registryAccess()).item) }
            .distinct()
            .forEach { item ->
                registration.addItemStackInfo(ItemStack(item), Component.translatable("jei.superbwarfare.upgrade"))
            }

        val specialCraftingRecipes = PotionMortarShellRecipeMaker.createRecipes()
        registration.addRecipes(RecipeTypes.CRAFTING, specialCraftingRecipes)
        registration.addRecipes(RecipeTypes.CRAFTING, createSeaMineRecipes())
    }

    private fun createSeaMineRecipes(): List<CraftingRecipe> = buildList {
        val group = "superbwarfare.sea_mine"
        val iron = Ingredient.of(ModTags.Items.INGOTS_IRON)
        add(ShapedRecipe(
            loc("jei/sea_mine/ballast"), group, CraftingBookCategory.MISC,
            3, 3,
            NonNullList.of(Ingredient.EMPTY,
                Ingredient.EMPTY, iron, Ingredient.EMPTY,
                iron, DefaultCustomIngredients.nbt(SeaMineItem.makeInstance(), true), iron,
                Ingredient.EMPTY, iron, Ingredient.EMPTY),
            SeaMineItem.makeInstance(ballast = true)
        ))
        // A crafting table has eight free slots beside the floating mine.
        for (length in 1..8) {
            val ingredients = NonNullList.create<Ingredient>()
            ingredients.add(DefaultCustomIngredients.nbt(SeaMineItem.makeInstance(), true))
            repeat(length) { ingredients.add(Ingredient.of(Items.CHAIN)) }
            add(ShapelessRecipe(
                loc("jei/sea_mine/chain_$length"), group, CraftingBookCategory.MISC,
                SeaMineItem.makeInstance(chainLength = length), ingredients
            ))
        }
        for (length in 1 until SeaMineItem.MAX_CHAIN_LENGTH) {
            add(ShapelessRecipe(
                loc("jei/sea_mine/extend_$length"), group, CraftingBookCategory.MISC,
                SeaMineItem.makeInstance(chainLength = length + 1),
                NonNullList.of(Ingredient.EMPTY,
                    DefaultCustomIngredients.nbt(SeaMineItem.makeInstance(chainLength = length), true), Ingredient.of(Items.CHAIN))
            ))
        }
    }

    override fun registerItemSubtypes(registration: ISubtypeRegistration) {
        registration.registerSubtypeInterpreter(ModItems.SEA_MINE) { stack, _ ->
            "${SeaMineItem.hasBallast(stack)};${SeaMineItem.chainLength(stack)}"
        }
        registration.registerSubtypeInterpreter(ModItems.CONTAINER) { ingredient, _ ->
            if (ingredient.tag == null) return@registerSubtypeInterpreter IIngredientSubtypeInterpreter.NONE
            ingredient.tag!!.getCompound("BlockEntityTag").getString("EntityType")
        }

        registration.registerSubtypeInterpreter(ModItems.POTION_MORTAR_SHELL) { stack, _ ->
            if (!stack.hasTag()) {
                return@registerSubtypeInterpreter IIngredientSubtypeInterpreter.NONE
            }

            val potionTypeString = PotionUtils.getPotion(stack).getName("")
            val stringBuilder = StringBuilder(potionTypeString)
            for (effect in PotionUtils.getMobEffects(stack)) {
                stringBuilder.append(";").append(effect)
            }
            stringBuilder.toString()
        }

        registration.registerSubtypeInterpreter(ModItems.C4_BOMB) { ingredient, _ ->
            val tag = ingredient.tag ?: return@registerSubtypeInterpreter IIngredientSubtypeInterpreter.NONE
            tag.getBoolean("Control").toString()
        }
    }

    override fun registerGuiHandlers(registration: IGuiHandlerRegistration) {
        registration.addRecipeClickArea(
            NuclearChargingStationScreen::class.java,
            45, 38, 13, 13, NuclearChargingCategory.TYPE
        )
        registration.addRecipeClickArea(
            BlueprintResearchTableScreen::class.java,
            64,
            23,
            48,
            12,
            ResearchingCategory.TYPE
        )
    }

    companion object {
        private var jeiRuntime: IJeiRuntime? = null

        fun getJeiRuntime(): Optional<IJeiRuntime> {
            return Optional.ofNullable(jeiRuntime)
        }

        /**
         * Code based on @Mafuyu404's [TACZ-addon](https://github.com/Mafuyu404/TACZ-addon)
         */
        @JvmStatic
        fun showRecipes(itemStack: ItemStack): Boolean {
            val result = booleanArrayOf(false)
            getJeiRuntime().ifPresent { runtime ->
                runtime.ingredientManager.getIngredientTypeChecked(itemStack).ifPresent { type ->
                    runtime.recipesGui.show(
                        runtime.jeiHelpers.focusFactory.createFocus(
                            RecipeIngredientRole.OUTPUT,
                            type,
                            itemStack
                        )
                    )
                    result[0] = true
                }
            }
            return result[0]
        }
    }
}
