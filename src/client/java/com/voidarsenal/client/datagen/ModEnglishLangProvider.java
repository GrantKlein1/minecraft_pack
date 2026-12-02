package com.voidarsenal.client.datagen;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.item.ModCreativeTabs;
import com.voidarsenal.item.ModItems;

import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;

import net.minecraft.core.HolderLookup;

public class ModEnglishLangProvider extends FabricLanguageProvider {
	public ModEnglishLangProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registryLookup) {
		super(output, registryLookup);
	}

	@Override
	public void generateTranslations(HolderLookup.Provider registryLookup, TranslationBuilder translationBuilder) {
		translationBuilder.add(ModCreativeTabs.VOID_ARSENAL_TAB, "Void Arsenal");
		translationBuilder.add(ModItems.VOID_SWORD, "Void Sword");
		translationBuilder.add(ModItems.VOID_SHARD, "Void Shard");
		translationBuilder.add(ModItems.VOIDSTEEL_INGOT, "Voidsteel Ingot");
		translationBuilder.add(ModItems.VOIDSTEEL_HELMET, "Voidsteel Helmet");
		translationBuilder.add(ModItems.VOIDSTEEL_CHESTPLATE, "Voidsteel Chestplate");
		translationBuilder.add(ModItems.VOIDSTEEL_LEGGINGS, "Voidsteel Leggings");
		translationBuilder.add(ModItems.VOIDSTEEL_BOOTS, "Voidsteel Boots");
	}

	@Override
	public String getName() {
		return VoidArsenalMod.MOD_ID + " en_us";
	}
}