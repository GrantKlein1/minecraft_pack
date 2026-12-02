package com.voidarsenal.client.datagen;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.item.ModItems;

import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.world.item.Items;

public class ModRecipeProvider extends FabricRecipeProvider {
	public ModRecipeProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	protected void buildRecipes(RecipeOutput recipeOutput) {
		ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.VOIDSTEEL_INGOT)
			.requires(Items.DIAMOND)
			.requires(ModItems.VOID_SHARD, 4)
			.unlockedBy("has_void_shard", has(ModItems.VOID_SHARD))
			.save(recipeOutput);

		ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.VOID_SWORD)
			.pattern(" V ")
			.pattern(" V ")
			.pattern(" S ")
			.define('V', ModItems.VOIDSTEEL_INGOT)
			.define('S', Items.STICK)
			.unlockedBy("has_voidsteel_ingot", has(ModItems.VOIDSTEEL_INGOT))
			.save(recipeOutput);

		ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.VOIDSTEEL_HELMET)
			.pattern("XXX")
			.pattern("X X")
			.define('X', ModItems.VOIDSTEEL_INGOT)
			.unlockedBy("has_voidsteel_ingot", has(ModItems.VOIDSTEEL_INGOT))
			.save(recipeOutput);

		ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.VOIDSTEEL_CHESTPLATE)
			.pattern("X X")
			.pattern("XXX")
			.pattern("XXX")
			.define('X', ModItems.VOIDSTEEL_INGOT)
			.unlockedBy("has_voidsteel_ingot", has(ModItems.VOIDSTEEL_INGOT))
			.save(recipeOutput);

		ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.VOIDSTEEL_LEGGINGS)
			.pattern("XXX")
			.pattern("X X")
			.pattern("X X")
			.define('X', ModItems.VOIDSTEEL_INGOT)
			.unlockedBy("has_voidsteel_ingot", has(ModItems.VOIDSTEEL_INGOT))
			.save(recipeOutput);

		ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.VOIDSTEEL_BOOTS)
			.pattern("X X")
			.pattern("X X")
			.define('X', ModItems.VOIDSTEEL_INGOT)
			.unlockedBy("has_voidsteel_ingot", has(ModItems.VOIDSTEEL_INGOT))
			.save(recipeOutput);
	}

	@Override
	public String getName() {
		return VoidArsenalMod.MOD_ID + " recipes";
	}
}