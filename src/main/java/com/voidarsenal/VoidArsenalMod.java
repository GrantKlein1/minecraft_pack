package com.voidarsenal;

import com.voidarsenal.dawnblade.DawnbladeServerBootstrap;
import com.voidarsenal.effect.ModMobEffects;
import com.voidarsenal.entity.HaloSentinelEntity;
import com.voidarsenal.entity.HollowStalkerEntity;
import com.voidarsenal.entity.MobAttributeFixes;
import com.voidarsenal.entity.ModEntityTypes;
import com.voidarsenal.entity.ModSpawns;
import com.voidarsenal.block.ModBlocks;
import com.voidarsenal.item.ModItems;
import com.voidarsenal.armor.DawnArmorEffects;
import com.voidarsenal.armor.VoidArmorEffects;
import com.voidarsenal.worldgen.ModWorldGen;
import com.voidarsenal.network.ModPayloads;
import com.voidarsenal.network.ModServerPayloads;
import com.voidarsenal.particle.ModParticles;
import com.voidarsenal.sound.ModSounds;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VoidArsenalMod implements ModInitializer {
	public static final String MOD_ID = "voidarsenal";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModSounds.register();
		ModMobEffects.register();
		ModParticles.register();
		DawnbladeServerBootstrap.init();
		ModPayloads.register();
		ModServerPayloads.register();
		VoidArmorEffects.register();
		DawnArmorEffects.register();
		ModBlocks.register();
		ModWorldGen.register();
		ModEntityTypes.register();
		ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
			if (entity instanceof HaloSentinelEntity sentinel) {
				MobAttributeFixes.pinFollowRange(sentinel, 24.0D);
			} else if (entity instanceof HollowStalkerEntity stalker) {
				MobAttributeFixes.pinFollowRange(stalker, 24.0D);
			}
		});
		ModSpawns.register();
		ModItems.register(); // also registers creative tab
		LOGGER.info("Void Arsenal initialized");
	}
}