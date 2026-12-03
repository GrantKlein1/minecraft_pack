package com.voidarsenal.sound;

import com.voidarsenal.VoidArsenalMod;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class ModSounds {
	public static final SoundEvent HOLLOW_STALKER_AMBIENT = register("entity.hollow_stalker.ambient");
	public static final SoundEvent HOLLOW_STALKER_HURT = register("entity.hollow_stalker.hurt");
	public static final SoundEvent HOLLOW_STALKER_DEATH = register("entity.hollow_stalker.death");
	public static final SoundEvent HOLLOW_STALKER_ATTACK = register("entity.hollow_stalker.attack");
	public static final SoundEvent VOID_DASH = register("entity.void_dash");
	public static final SoundEvent VOID_SWORD_PROC = register("item.void_sword.proc");
	public static final SoundEvent DAWNBLADE_SUNBURST = register("item.dawnblade.sunburst");
	public static final SoundEvent DAWNBLADE_AEGIS = register("item.dawnblade.aegis");
	public static final SoundEvent EQUIP_VOIDSTEEL = register("item.armor.equip_voidsteel");
	public static final SoundEvent EQUIP_VOIDHEART = register("item.armor.equip_voidheart");
	public static final SoundEvent VOIDSTEEL_EFFECT = register("item.armor.voidsteel_effect");
	public static final SoundEvent VOIDHEART_EFFECT = register("item.armor.voidheart_effect");
	public static final SoundEvent EQUIP_DAWNSTEEL = register("item.armor.equip_dawnsteel");
	public static final SoundEvent EQUIP_SUNHEART = register("item.armor.equip_sunheart");
	public static final SoundEvent DAWNSTEEL_EFFECT = register("item.armor.dawnsteel_effect");
	public static final SoundEvent SUNHEART_EFFECT = register("item.armor.sunheart_effect");

	public static final Holder<SoundEvent> EQUIP_VOIDSTEEL_HOLDER = holder(EQUIP_VOIDSTEEL);
	public static final Holder<SoundEvent> EQUIP_VOIDHEART_HOLDER = holder(EQUIP_VOIDHEART);
	public static final Holder<SoundEvent> EQUIP_DAWNSTEEL_HOLDER = holder(EQUIP_DAWNSTEEL);
	public static final Holder<SoundEvent> EQUIP_SUNHEART_HOLDER = holder(EQUIP_SUNHEART);

	private ModSounds() {
	}

	public static void register() {
		// Triggers static initializers.
	}

	private static SoundEvent register(String path) {
		Identifier id = Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, path);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	private static Holder<SoundEvent> holder(SoundEvent soundEvent) {
		return BuiltInRegistries.SOUND_EVENT.wrapAsHolder(soundEvent);
	}
}