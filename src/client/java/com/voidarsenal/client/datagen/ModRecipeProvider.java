package com.voidarsenal.client.datagen;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.item.ModItemIds;

import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.references.ItemIds;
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
				shapeless(RecipeCategory.MISC, ModItemIds.VOIDSTEEL_INGOT)
					.requires(ItemIds.DIAMOND)
					.requires(ModItemIds.VOID_SHARD, 4)
					.unlockedBy("has_void_shard", has(ModItemIds.VOID_SHARD))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItemIds.VOID_SWORD)
					.pattern(" V ")
					.pattern(" V ")
					.pattern(" S ")
					.define('V', ModItemIds.VOIDSTEEL_INGOT)
					.define('S', ItemIds.STICK)
					.unlockedBy("has_voidsteel_ingot", has(ModItemIds.VOIDSTEEL_INGOT))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItemIds.VOIDSTEEL_HELMET)
					.pattern("XXX")
					.pattern("X X")
					.define('X', ModItemIds.VOIDSTEEL_INGOT)
					.unlockedBy("has_voidsteel_ingot", has(ModItemIds.VOIDSTEEL_INGOT))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItemIds.VOIDSTEEL_CHESTPLATE)
					.pattern("X X")
					.pattern("XXX")
					.pattern("XXX")
					.define('X', ModItemIds.VOIDSTEEL_INGOT)
					.unlockedBy("has_voidsteel_ingot", has(ModItemIds.VOIDSTEEL_INGOT))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItemIds.VOIDSTEEL_LEGGINGS)
					.pattern("XXX")
					.pattern("X X")
					.pattern("X X")
					.define('X', ModItemIds.VOIDSTEEL_INGOT)
					.unlockedBy("has_voidsteel_ingot", has(ModItemIds.VOIDSTEEL_INGOT))
					.save(output);

				shaped(RecipeCategory.COMBAT, ModItemIds.VOIDSTEEL_BOOTS)
					.pattern("X X")
					.pattern("X X")
					.define('X', ModItemIds.VOIDSTEEL_INGOT)
					.unlockedBy("has_voidsteel_ingot", has(ModItemIds.VOIDSTEEL_INGOT))
					.save(output);
			}
		};
	}

	@Override
	public String getName() {
		return VoidArsenalMod.MOD_ID + " recipes";
	}
}