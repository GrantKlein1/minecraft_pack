# PR A — sounds, particle, dash key, VFX payloads

Registration only. No dash movement, no proc/armor/stalker effect code, no packet sends, no particle spawns, no mixins, no new dependencies.

Procedural assets: run `python3 pipeline/tools/generate_void_audio_assets.py` (numpy + ffmpeg). Commits 10 original `.ogg` files, `sounds.json`, `textures/particle/void_mote.png`, and `art/void_mote_particle_contact_sheet.png`. No Mojang audio or textures.

APIs (26.3 Mojang / Fabric): `Identifier.fromNamespaceAndPath`, `Registry.register` + `BuiltInRegistries`, `SoundEvent.createVariableRangeEvent`, `FabricParticleTypes.simple()` (`net.fabricmc.fabric.api.particle.v1`), `CustomPacketPayload` + `StreamCodec` + `ByteBufCodecs` + `PayloadTypeRegistry.serverboundPlay()` / `clientboundPlay()`, `KeyMapping` + `KeyMappingHelper.registerKeyMapping` (`net.fabricmc.fabric.api.client.keymapping.v1`). Do not use GLFW, `InputConstants.Type.KEYSYM`, or `KeyBindingHelper`.

## Sound events

Class `com.voidarsenal.sound.ModSounds`. Static fields register on class init via `SoundEvent.createVariableRangeEvent`. Call `ModSounds.register()` first in `VoidArsenalMod.onInitialize` (class load). `assets/voidarsenal/sounds.json` points at paths under `assets/voidarsenal/sounds/`. Subtitle key = `subtitles.voidarsenal.<event id>`.

| Id | Java field | Play in PR A | sounds.json redirect |
|---|---|---|---|
| `voidarsenal:entity.hollow_stalker.ambient` | `HOLLOW_STALKER_AMBIENT` | `HollowStalkerEntity.getAmbientSound` | `sounds/entity/hollow_stalker/ambient.ogg` |
| `voidarsenal:entity.hollow_stalker.hurt` | `HOLLOW_STALKER_HURT` | `getHurtSound` | `.../hurt.ogg` |
| `voidarsenal:entity.hollow_stalker.death` | `HOLLOW_STALKER_DEATH` | `getDeathSound` | `.../death.ogg` |
| `voidarsenal:entity.hollow_stalker.attack` | `HOLLOW_STALKER_ATTACK` | no | `.../attack.ogg` |
| `voidarsenal:entity.void_dash` | `VOID_DASH` | no | `entity/void_dash.ogg` |
| `voidarsenal:item.void_sword.proc` | `VOID_SWORD_PROC` | no | `item/void_sword/proc.ogg` |
| `voidarsenal:item.armor.equip_voidsteel` | `EQUIP_VOIDSTEEL` | `ArmorMaterial` VOIDSTEEL | `item/armor/equip_voidsteel.ogg` |
| `voidarsenal:item.armor.equip_voidheart` | `EQUIP_VOIDHEART` | `ArmorMaterial` VOIDHEART | `item/armor/equip_voidheart.ogg` |
| `voidarsenal:item.armor.voidsteel_effect` | `VOIDSTEEL_EFFECT` | no | `item/armor/voidsteel_effect.ogg` |
| `voidarsenal:item.armor.voidheart_effect` | `VOIDHEART_EFFECT` | no | `item/armor/voidheart_effect.ogg` |

Drop `SoundEvents` imports from `HollowStalkerEntity` and `ModArmorMaterials`.

Spec ids (source of truth): `content/specs/mobs/hollow_stalker.yaml` `sounds:` ambient/hurt/death; `content/specs/armor/voidsteel.yaml` and `voidheart.yaml` `equip_sound:`. `check_specs.py --brief` still prints `SoundEvents.ARMOR_EQUIP_*` — ignore that line; pass `ModSounds` constants. Do not edit `check_specs.py`.

## Particle

`voidarsenal:void_mote` — one teal mote later shared by stalker attack, dash trail, sword proc, and voidsteel/voidheart pulses.

- `com.voidarsenal.particle.ModParticles`: `public static final SimpleParticleType VOID_MOTE = FabricParticleTypes.simple();` registered to `BuiltInRegistries.PARTICLE_TYPE` path `void_mote`. Call `ModParticles.register()` from `VoidArsenalMod.onInitialize`.
- Hand-written `src/main/resources/assets/voidarsenal/particles/void_mote.json`: `{ "textures": ["voidarsenal:void_mote"] }`.
- Procedural `textures/particle/void_mote.png` (8×8) from `generate_void_audio_assets.py`.
- Client `com.voidarsenal.client.particle.ModParticleFactories.register()` from `VoidArsenalClient`: `ParticleFactoryRegistry.getInstance().register(ModParticles.VOID_MOTE, EndRodParticle.Provider::new)` (`net.minecraft.client.particle.EndRodParticle`).

## Lang (beyond existing item / entity / itemGroup keys)

Add in `ModEnglishLangProvider.generateTranslations` only:

- `subtitles.voidarsenal.entity.hollow_stalker.ambient` = Hollow Stalker murmurs
- `subtitles.voidarsenal.entity.hollow_stalker.hurt` = Hollow Stalker hurts
- `subtitles.voidarsenal.entity.hollow_stalker.death` = Hollow Stalker dies
- `subtitles.voidarsenal.entity.hollow_stalker.attack` = Hollow Stalker attacks
- `subtitles.voidarsenal.entity.void_dash` = Void dashes
- `subtitles.voidarsenal.item.void_sword.proc` = Void Sword hums
- `subtitles.voidarsenal.item.armor.equip_voidsteel` = Voidsteel armor equips
- `subtitles.voidarsenal.item.armor.equip_voidheart` = Voidheart armor equips
- `subtitles.voidarsenal.item.armor.voidsteel_effect` = Voidsteel pulses
- `subtitles.voidarsenal.item.armor.voidheart_effect` = Voidheart pulses
- `key.voidarsenal.void_dash` = Void Dash
- `key.category.voidarsenal.main` = Void Arsenal

## Dash keybind

`com.voidarsenal.client.ModKeyMappings`, called from `VoidArsenalClient.onInitializeClient`. No tick listener.

- Category: `KeyMapping.Category.register(Identifier.fromNamespaceAndPath("voidarsenal", "main"))`
- Id (translation key): `key.voidarsenal.void_dash`
- Default: `InputConstants.KEY_R` (letter R), `InputConstants.Type.KEYBOARD`
- `KeyMappingHelper.registerKeyMapping(new KeyMapping(...))`
- Do not call `consumeClick` or send a payload

VERIFY in genSources if compile fails: `InputConstants.KEY_R` and `Type.KEYBOARD` (`com.mojang.blaze3d.platform.InputConstants`); `KeyMapping.Category.register`. If `register` is missing, use the `Category` constructor that takes the same `Identifier`. Do not fall back to GLFW.

## Payloads

Records in `src/main/java/com/voidarsenal/network/`. Each: `public static final CustomPacketPayload.Type<X> TYPE = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("voidarsenal", "<path>"))`, `StreamCodec<RegistryFriendlyByteBuf, X> CODEC`, `type()` returns `TYPE`. Codecs: `ByteBufCodecs.VAR_INT`, `DOUBLE`, `stringUtf8(32)`.

| Record | Direction | Type id | Fields |
|---|---|---|---|
| `DashRequestC2SPayload` | C2S | `voidarsenal:dash_request` | none (`StreamCodec.unit`) |
| `StalkerVfxS2CPayload` | S2C | `voidarsenal:stalker_vfx` | `int entityId` |
| `ArmorVfxS2CPayload` | S2C | `voidarsenal:armor_vfx` | `int entityId`, `String material` (`voidsteel` or `voidheart` only) |
| `SwordProcS2CPayload` | S2C | `voidarsenal:sword_proc` | `int attackerId`, `int targetId` |
| `DashVfxS2CPayload` | S2C | `voidarsenal:dash_vfx` | `int entityId`, `double x`, `double y`, `double z` |

`ModPayloads.register()` from `VoidArsenalMod.onInitialize`: `PayloadTypeRegistry.playC2S()` for the C2S type, `playS2C()` for the four S2C types (VERIFY method names in Fabric API if compile fails).

Empty receivers (required so a later send does not disconnect; body stays empty):

- `com.voidarsenal.network.ModServerPayloads` — `ServerPlayNetworking.registerGlobalReceiver(DashRequestC2SPayload.TYPE, (payload, context) -> { })`
- `com.voidarsenal.client.network.ModClientPayloads` — `ClientPlayNetworking.registerGlobalReceiver` for the four S2C types, same empty lambda, from `VoidArsenalClient`

`ClientPlayNetworking`, `KeyMapping`, and `ParticleFactoryRegistry` stay in `src/client`.

## Files

Create: `ModSounds.java`, `ModParticles.java`, the five payload records, `ModPayloads.java`, `ModServerPayloads.java`, `sounds.json`, `particles/void_mote.json`, `ModKeyMappings.java`, `ModParticleFactories.java`, `ModClientPayloads.java`.

Edit: `VoidArsenalMod.java`, `VoidArsenalClient.java`, `HollowStalkerEntity.java`, `ModArmorMaterials.java`, `ModEnglishLangProvider.java`, the three spec yaml files above. After a green build, append only confirmed rows to `docs/API_NOTES.md`.

## Acceptance

`./gradlew build` passes (Grant's PC: `.\gradlew.bat build`). Existing `HollowStalkerGameTest` still passes. No `SoundEvents.ENDERMAN_*` or `SoundEvents.ARMOR_EQUIP_NETHERITE` left in those two classes. No client-only type referenced from `src/main`.
