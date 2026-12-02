package com.voidarsenal.client.datagen;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.entity.ModEntityTypeIds;
import com.voidarsenal.item.ModItems;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLootTableProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.predicates.LootItemKilledByPlayerCondition;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

public class ModLootTableProvider extends FabricLootTableProvider {
	public ModLootTableProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registryLookup) {
		super(output, registryLookup);
	}

	@Override
	public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> exporter) {
		exporter.accept(
			ModEntityTypeIds.HOLLOW_STALKER_LOOT,
			LootTable.lootTable()
				.withPool(
					LootPool.lootPool()
						.setRolls(1)
						.when(LootItemKilledByPlayerCondition.killedByPlayer())
						.add(
							LootItem.lootTableItem(ModItems.VOID_SHARD)
								.apply(SetItemCountFunction.setCount(UniformGenerator.between(0, 1)))
								.apply(EnchantedCountIncreaseFunction.lootingMultiplier(UniformGenerator.between(0, 1)))
						)
				)
				.withPool(
					LootPool.lootPool()
						.setRolls(1)
						.add(
							LootItem.lootTableItem(Items.BONE)
								.apply(SetItemCountFunction.setCount(UniformGenerator.between(0, 2)))
								.apply(EnchantedCountIncreaseFunction.lootingMultiplier(UniformGenerator.between(0, 1)))
						)
				)
		);
	}

	@Override
	public String getName() {
		return VoidArsenalMod.MOD_ID + " loot";
	}

	@Override
	public net.minecraft.world.level.storage.loot.parameters.LootContextParamSet getLootContextParamSet() {
		return LootContextParamSets.ENTITY;
	}
}