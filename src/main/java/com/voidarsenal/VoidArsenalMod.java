package com.voidarsenal;

import com.voidarsenal.entity.ModEntityTypes;
import com.voidarsenal.sword.VoidRiftRegistration;
import com.voidarsenal.entity.ModSpawns;
import com.voidarsenal.item.ModItems;
import com.voidarsenal.network.ModPayloads;
import com.voidarsenal.network.ModServerPayloads;
import com.voidarsenal.particle.ModParticles;
import com.voidarsenal.sound.ModSounds;

import net.fabricmc.api.ModInitializer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VoidArsenalMod implements ModInitializer {
	public static final String MOD_ID = "voidarsenal";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModSounds.register();
		ModParticles.register();
		ModPayloads.register();
		ModServerPayloads.register();
		ModEntityTypes.register();
		VoidRiftRegistration.register();
		ModSpawns.register();
		ModItems.register(); // also registers creative tab
		LOGGER.info("Void Arsenal initialized");
	}
}