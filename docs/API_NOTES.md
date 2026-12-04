# Verified Minecraft 26.3 / Fabric API notes

Add a row only after checking Fabric docs, Fabric API source, or `.\gradlew.bat genSources` / https://mcsrc.dev. No guesses. Agents must read this before re-researching a name.

| Topic | Don't use | Use (Mojang / Fabric 26.3) | Confirmed |
|---|---|---|---|
| Identifiers | Yarn `Identifier.of`, old Mojmap `ResourceLocation` | `Identifier.fromNamespaceAndPath(namespace, path)` | Fabric docs / unobfuscated 26.x |
| Creative tabs | `ItemGroupEvents`, `FabricItemGroup` | `CreativeModeTabEvents`, `FabricCreativeModeTab` (`net.fabricmc.fabric.api.creativetab.v1`) | Fabric docs 26.3 |
| Armor | `net.minecraft.world.item.ArmorMaterial` | `net.minecraft.world.item.equipment.ArmorMaterial` + `ArmorType` | Fabric custom-armor 26.3 |
| Datagen output | `FabricDataOutput` | `FabricPackOutput` (`net.fabricmc.fabric.api.datagen.v1`) | Fabric docs 26.3 |
| Datagen tags | `FabricTagProvider`, `configure` | `FabricTagsProvider`, `addTags`, `builder()` | Fabric docs 26.3 |
| Datagen models | `datagen.v1.provider.FabricModelProvider` | `client.datagen.v1.provider.FabricModelProvider` | Fabric docs 26.3 |
| HUD | `HudRenderCallback` (removed) | `HudElementRegistry` | Fabric 26.1 blog |
| Screens | `Minecraft.getInstance().setScreen(...)` | `Minecraft.getInstance().gui.setScreen(...)` | Fabric 26.2 blog |
| GUI drawing | `GuiGraphics` (renamed) | `GuiGraphicsExtractor` | NeoForge 26.1 primer / Fabric notes |
| Item data | `ItemStack` NBT (`getTag`, `getOrCreateNbt`) | `DataComponents`, `stack.get` / `stack.set`; `ItemStackTemplate` before a world exists | 1.20.5+ components; 26.1 ItemStackTemplate |
| Fuel / compost / brewing | `FuelRegistry`, `CompostingChanceRegistry`, `FabricPotionBrewingBuilder` | `DataComponents.COOKING_FUEL`, `COMPOSTABLE`, `BREWING_FUEL`; brewing recipes in data | https://fabricmc.net/2026/09/15/263.html |
| Mod dependency id | `"fabric"` | `"fabric-api"` | Fabric 26.1 blog |
| Networking | Custom raw byte packets / old register APIs | `CustomPacketPayload` + `StreamCodec` + `PayloadTypeRegistry` | https://docs.fabricmc.net/develop/networking |
| Sounds | — | `SoundEvent.createVariableRangeEvent` + `BuiltInRegistries.SOUND_EVENT`; `assets/<modid>/sounds.json` + `sounds/**/*.ogg` | PR A `ModSounds` |
| Particles | `ParticleFactoryRegistry` (removed) | `FabricParticleTypes.simple(true)` + `BuiltInRegistries.PARTICLE_TYPE`; client `ParticleProviderRegistry.getInstance().register` | PR A `ModParticles` |
| Key maps (client) | GLFW `KeyBindingHelper` | `KeyMapping` + `KeyMapping.Category.register(Identifier)` + `KeyMappingHelper.registerKeyMapping`; `InputConstants.KEY_*` | Fabric key-mapping example |
| Payload registry | `playC2S`/`playS2C` names (older samples) | `PayloadTypeRegistry.serverboundPlay()` / `clientboundPlay()` + `CustomPacketPayload` records | https://docs.fabricmc.net/develop/networking |
| GeckoLib (5.5.7 Fabric 26.3) | `software.bernie.geckolib` Maven coords, `AnimationController.ControllerRegistrar` | `com.geckolib:geckolib-fabric-26.3:5.5.7` (Cloudsmith), `AnimatableManager.ControllerRegistrar` | CI resolve + geckolib sources |
| Spawn placement (26.3) | `SpawnPlacementType.ON_GROUND` | `SpawnPlacementTypes.ON_GROUND` | `compileJava` 26.3 |
| Entity loot on builder | `EntityType.Builder.lootTable(...)` | Datapack `data/<modid>/loot_table/entities/<mob>.json` (vanilla entity loot path) | `compileJava` 26.3 |
| Attack swing (item) | `swing_animation` NBT / old single component | `DataComponents.ATTACK_ANIMATION` + `net.minecraft.world.item.component.SwingAnimation` + `SwingAnimationType` (`WHACK`, `STAB`, `NONE`) | Minecraft wiki / 26.3 snapshot |
| First-person held item | `ItemInHandRenderer`, `MultiBufferSource` (pre-26.3) | `net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer.submitArmWithItem` + `SubmitNodeCollector` | pajicadvance/rearm + Blexyel/simple-camera-tweaks 26.3 |
| Equipment emissive mixin | `@WrapOperation` on ambiguous `renderLayers` (8-arg overload) | Target 11-arg `renderLayers(..., Identifier playerTextureOverride, int outlineColor, int order)`; wrap `RenderTypes.armorCutoutNoCull` / `armorCutoutNoCullGlint`; `require = 0` | mc-packet-reference 26.3 `EquipmentLayerRenderer` |
| Humanoid armor emissive | `@Shadow equipmentLayerRenderer`, separate head/inner/outer/feet models | 26.3: `equipmentRenderer`, `ArmorModelSet` `modelSet`/`babyModelSet`; inject private `renderArmorPiece` (trim pulse via `VoidArmorWornEmissiveRenderer` — **not** covered by `EquipmentLayerRendererEmissiveMixin`, which only swaps RenderType for `_emissive` paths); `require = 0` | mc-packet-reference 26.3 `HumanoidArmorLayer` |
| Client gametest CI | — | `scripts/verify-client-gametest-log.sh` + Gradle `doLast`; fail on mixin/resource-pack strings; require title-screen marker; production run includes Sodium `mc26.3-0.9.3-fabric` | `build.gradle`, `.github/workflows/build.yml` |
| Overworld day time (26.3) | `getGameTime() % 24000` | `Level.getOverworldClockTime()` | playtest sentinel day/night |
| Dash velocity sync | — | `ServerPlayer.syncVelocity = true` after `setDeltaMovement` / `push` | playtest void dash |
| Spawn eggs (26.3) | `new Item(props.spawnEgg(...))` | `new SpawnEggItem(props.spawnEgg(type).setId(id))` | playtest spawn eggs |
| PoseStack rotation (26.3) | `mulPose(Quaternionf)` from `Axis.*.rotationDegrees` | `mulPose(Transformation)` (`com.mojang.math.Transformation` + `org.joml.Quaternionf`) | CI `compileClientJava` 26.3 |
