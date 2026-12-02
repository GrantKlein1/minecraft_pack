package com.voidarsenal.client.datagen;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.entity.ModEntityTypes;
import com.voidarsenal.item.ModItems;

import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;

import net.minecraft.core.HolderLookup;

public class ModEnglishLangProvider extends FabricLanguageProvider {
	public ModEnglishLangProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registryLookup) {
		super(output, registryLookup);
	}

	@Override
	public void generateTranslations(HolderLookup.Provider registryLookup, TranslationBuilder translationBuilder) {
		translationBuilder.add("itemGroup.voidarsenal", "Void Arsenal");
		translationBuilder.add(ModItems.VOID_SWORD, "Void Sword");
		translationBuilder.add(ModItems.VOID_SHARD, "Void Shard");
		translationBuilder.add(ModItems.VOIDSTEEL_INGOT, "Voidsteel Ingot");
		translationBuilder.add(ModItems.VOIDSTEEL_HELMET, "Voidsteel Helmet");
		translationBuilder.add(ModItems.VOIDSTEEL_CHESTPLATE, "Voidsteel Chestplate");
		translationBuilder.add(ModItems.VOIDSTEEL_LEGGINGS, "Voidsteel Leggings");
		translationBuilder.add(ModItems.VOIDSTEEL_BOOTS, "Voidsteel Boots");
		translationBuilder.add(ModItems.VOIDHEART_CORE, "Voidheart Core");
		translationBuilder.add(ModItems.VOIDHEART_HELMET, "Voidheart Helmet");
		translationBuilder.add(ModItems.VOIDHEART_CHESTPLATE, "Voidheart Chestplate");
		translationBuilder.add(ModItems.VOIDHEART_LEGGINGS, "Voidheart Leggings");
		translationBuilder.add(ModItems.VOIDHEART_BOOTS, "Voidheart Boots");
		translationBuilder.add(ModEntityTypes.HOLLOW_STALKER, "Hollow Stalker");
		translationBuilder.add(ModItems.HOLLOW_STALKER_SPAWN_EGG, "Hollow Stalker Spawn Egg");
	}

	@Override
	public String getName() {
		return VoidArsenalMod.MOD_ID + " en_us";
	}
}