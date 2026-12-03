package com.voidarsenal.client.datagen;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.entity.ModEntityTypes;
import com.voidarsenal.block.ModBlocks;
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
		translationBuilder.add(ModItems.DAWNBLADE, "Dawnblade");
		translationBuilder.add("item.voidarsenal.dawnblade.lore.radiance", "Radiance: 25% on hit (4s) — extra damage; heal on radiant foes");
		translationBuilder.add("item.voidarsenal.dawnblade.lore.aegis", "Aegis Flare (R): golden dome deflects projectiles");
		translationBuilder.add("item.voidarsenal.dawnblade.lore.stalker", "Deals double damage to Hollow Stalkers");
		translationBuilder.add("item.voidarsenal.void_sword.lore.sentinel", "Deals double damage to Halo Sentinels");
		translationBuilder.add("item.voidarsenal.dawnblade.lore.sunburst", "Sunburst: hold 1s — sky pillar; purges void rifts in 4 blocks");
		translationBuilder.add("effect.voidarsenal.radiance", "Radiance");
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
		translationBuilder.add(ModEntityTypes.HALO_SENTINEL, "Halo Sentinel");
		translationBuilder.add(ModItems.HOLLOW_STALKER_SPAWN_EGG, "Hollow Stalker Spawn Egg");
		translationBuilder.add(ModItems.HALO_SENTINEL_SPAWN_EGG, "Halo Sentinel Spawn Egg");
		translationBuilder.add(ModBlocks.DAWNSTONE_ORE, "Dawnstone Ore");
		translationBuilder.add(ModItems.SUN_SHARD, "Sun Shard");
		translationBuilder.add(ModItems.DAWNSTEEL_INGOT, "Dawnsteel Ingot");
		translationBuilder.add(ModItems.DAWNSTEEL_HELMET, "Dawnsteel Helmet");
		translationBuilder.add(ModItems.DAWNSTEEL_CHESTPLATE, "Dawnsteel Chestplate");
		translationBuilder.add(ModItems.DAWNSTEEL_LEGGINGS, "Dawnsteel Leggings");
		translationBuilder.add(ModItems.DAWNSTEEL_BOOTS, "Dawnsteel Boots");
		translationBuilder.add(ModItems.SUNHEART_CORE, "Sunheart Core");
		translationBuilder.add(ModItems.SUNHEART_HELMET, "Sunheart Helmet");
		translationBuilder.add(ModItems.SUNHEART_CHESTPLATE, "Sunheart Chestplate");
		translationBuilder.add(ModItems.SUNHEART_LEGGINGS, "Sunheart Leggings");
		translationBuilder.add(ModItems.SUNHEART_BOOTS, "Sunheart Boots");

		translationBuilder.add("subtitles.voidarsenal.entity.hollow_stalker.ambient", "Hollow Stalker murmurs");
		translationBuilder.add("subtitles.voidarsenal.entity.hollow_stalker.hurt", "Hollow Stalker hurts");
		translationBuilder.add("subtitles.voidarsenal.entity.hollow_stalker.death", "Hollow Stalker dies");
		translationBuilder.add("subtitles.voidarsenal.entity.hollow_stalker.attack", "Hollow Stalker attacks");
		translationBuilder.add("subtitles.voidarsenal.entity.void_dash", "Void dashes");
		translationBuilder.add("subtitles.voidarsenal.item.void_sword.proc", "Void Sword hums");
		translationBuilder.add("subtitles.voidarsenal.item.dawnblade.sunburst", "Dawnblade sunburst");
		translationBuilder.add("subtitles.voidarsenal.item.dawnblade.aegis", "Dawnblade aegis flare");
		translationBuilder.add("subtitles.voidarsenal.item.armor.equip_voidsteel", "Voidsteel armor equips");
		translationBuilder.add("subtitles.voidarsenal.item.armor.equip_voidheart", "Voidheart armor equips");
		translationBuilder.add("subtitles.voidarsenal.item.armor.voidsteel_effect", "Voidsteel pulses");
		translationBuilder.add("subtitles.voidarsenal.item.armor.voidheart_effect", "Voidheart pulses");
		translationBuilder.add("subtitles.voidarsenal.item.armor.equip_dawnsteel", "Dawnsteel armor equips");
		translationBuilder.add("subtitles.voidarsenal.item.armor.equip_sunheart", "Sunheart armor equips");
		translationBuilder.add("subtitles.voidarsenal.item.armor.dawnsteel_effect", "Dawnsteel pulses");
		translationBuilder.add("subtitles.voidarsenal.item.armor.sunheart_effect", "Sunheart pulses");
		translationBuilder.add("key.voidarsenal.void_dash", "Void Dash");
		translationBuilder.add("key.category.voidarsenal.main", "Void Arsenal");
	}

	@Override
	public String getName() {
		return VoidArsenalMod.MOD_ID + " en_us";
	}
}