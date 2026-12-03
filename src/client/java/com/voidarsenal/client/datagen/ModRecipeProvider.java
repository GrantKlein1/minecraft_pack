package com.voidarsenal.client.datagen;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.item.ModItems;

import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

public class ModRecipeProvider extends FabricRecipeProvider {
	public ModRecipeProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
		super(output, registriesFuture);
	}

	@Override
	protected RecipeProvider createRecipeProvider(
		HolderLookup.Provider registries,
		BootstrapContext<Recipe<?>> recipeContext,
		BootstrapContext<Advancement> advancementContext
	) {
		return new RecipeProvider(recipeContext, advancementContext) {
			@Override
			public void buildRecipes() {
				shapeless(RecipeCategory.MISC, ModItems.VOIDSTEEL_INGOT)
					.requires(Items.DIAMOND)
					.requires(ModItems.VOID_SHARD, 4)
					.unlockedBy("has_void_shard", has(ModItems.VOID_SHARD))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItems.VOID_SWORD)
					.pattern(" V ")
					.pattern(" V ")
					.pattern(" S ")
					.define('V', ModItems.VOIDSTEEL_INGOT)
					.define('S', Items.STICK)
					.unlockedBy("has_voidsteel_ingot", has(ModItems.VOIDSTEEL_INGOT))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItems.DAWNBLADE)
					.pattern(" I ")
					.pattern(" C ")
					.pattern(" S ")
					.define('I', ModItems.DAWNSTEEL_INGOT)
					.define('C', ModItems.SUNHEART_CORE)
					.define('S', Items.STICK)
					.unlockedBy("has_dawnsteel_ingot", has(ModItems.DAWNSTEEL_INGOT))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItems.VOIDSTEEL_HELMET)
					.pattern("XXX")
					.pattern("X X")
					.define('X', ModItems.VOIDSTEEL_INGOT)
					.unlockedBy("has_voidsteel_ingot", has(ModItems.VOIDSTEEL_INGOT))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItems.VOIDSTEEL_CHESTPLATE)
					.pattern("X X")
					.pattern("XXX")
					.pattern("XXX")
					.define('X', ModItems.VOIDSTEEL_INGOT)
					.unlockedBy("has_voidsteel_ingot", has(ModItems.VOIDSTEEL_INGOT))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItems.VOIDSTEEL_LEGGINGS)
					.pattern("XXX")
					.pattern("X X")
					.pattern("X X")
					.define('X', ModItems.VOIDSTEEL_INGOT)
					.unlockedBy("has_voidsteel_ingot", has(ModItems.VOIDSTEEL_INGOT))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItems.VOIDSTEEL_BOOTS)
					.pattern("X X")
					.pattern("X X")
					.define('X', ModItems.VOIDSTEEL_INGOT)
					.unlockedBy("has_voidsteel_ingot", has(ModItems.VOIDSTEEL_INGOT))
					.save(output);

				shapeless(RecipeCategory.MISC, ModItems.VOIDHEART_CORE)
					.requires(Items.NETHERITE_INGOT)
					.requires(ModItems.VOIDSTEEL_INGOT, 2)
					.requires(ModItems.VOID_SHARD, 4)
					.unlockedBy("has_voidsteel_ingot", has(ModItems.VOIDSTEEL_INGOT))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItems.VOIDHEART_HELMET)
					.pattern("XXX")
					.pattern("X X")
					.define('X', ModItems.VOIDHEART_CORE)
					.unlockedBy("has_voidheart_core", has(ModItems.VOIDHEART_CORE))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItems.VOIDHEART_CHESTPLATE)
					.pattern("X X")
					.pattern("XXX")
					.pattern("XXX")
					.define('X', ModItems.VOIDHEART_CORE)
					.unlockedBy("has_voidheart_core", has(ModItems.VOIDHEART_CORE))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItems.VOIDHEART_LEGGINGS)
					.pattern("XXX")
					.pattern("X X")
					.pattern("X X")
					.define('X', ModItems.VOIDHEART_CORE)
					.unlockedBy("has_voidheart_core", has(ModItems.VOIDHEART_CORE))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItems.VOIDHEART_BOOTS)
					.pattern("X X")
					.pattern("X X")
					.define('X', ModItems.VOIDHEART_CORE)
					.unlockedBy("has_voidheart_core", has(ModItems.VOIDHEART_CORE))
					.save(output);

				shapeless(RecipeCategory.MISC, ModItems.DAWNSTEEL_INGOT)
					.requires(Items.GOLD_INGOT)
					.requires(ModItems.SUN_SHARD, 4)
					.unlockedBy("has_sun_shard", has(ModItems.SUN_SHARD))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItems.DAWNSTEEL_HELMET)
					.pattern("XXX")
					.pattern("X X")
					.define('X', ModItems.DAWNSTEEL_INGOT)
					.unlockedBy("has_dawnsteel_ingot", has(ModItems.DAWNSTEEL_INGOT))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItems.DAWNSTEEL_CHESTPLATE)
					.pattern("X X")
					.pattern("XXX")
					.pattern("XXX")
					.define('X', ModItems.DAWNSTEEL_INGOT)
					.unlockedBy("has_dawnsteel_ingot", has(ModItems.DAWNSTEEL_INGOT))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItems.DAWNSTEEL_LEGGINGS)
					.pattern("XXX")
					.pattern("X X")
					.pattern("X X")
					.define('X', ModItems.DAWNSTEEL_INGOT)
					.unlockedBy("has_dawnsteel_ingot", has(ModItems.DAWNSTEEL_INGOT))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItems.DAWNSTEEL_BOOTS)
					.pattern("X X")
					.pattern("X X")
					.define('X', ModItems.DAWNSTEEL_INGOT)
					.unlockedBy("has_dawnsteel_ingot", has(ModItems.DAWNSTEEL_INGOT))
					.save(output);

				shapeless(RecipeCategory.MISC, ModItems.SUNHEART_CORE)
					.requires(Items.NETHERITE_INGOT)
					.requires(ModItems.DAWNSTEEL_INGOT, 2)
					.requires(ModItems.SUN_SHARD, 4)
					.unlockedBy("has_dawnsteel_ingot", has(ModItems.DAWNSTEEL_INGOT))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItems.SUNHEART_HELMET)
					.pattern("XXX")
					.pattern("X X")
					.define('X', ModItems.SUNHEART_CORE)
					.unlockedBy("has_sunheart_core", has(ModItems.SUNHEART_CORE))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItems.SUNHEART_CHESTPLATE)
					.pattern("X X")
					.pattern("XXX")
					.pattern("XXX")
					.define('X', ModItems.SUNHEART_CORE)
					.unlockedBy("has_sunheart_core", has(ModItems.SUNHEART_CORE))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItems.SUNHEART_LEGGINGS)
					.pattern("XXX")
					.pattern("X X")
					.pattern("X X")
					.define('X', ModItems.SUNHEART_CORE)
					.unlockedBy("has_sunheart_core", has(ModItems.SUNHEART_CORE))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItems.SUNHEART_BOOTS)
					.pattern("X X")
					.pattern("X X")
					.define('X', ModItems.SUNHEART_CORE)
					.unlockedBy("has_sunheart_core", has(ModItems.SUNHEART_CORE))
					.save(output);
			}
		};
	}

	@Override
	public String getName() {
		return VoidArsenalMod.MOD_ID + " recipes";
	}
}