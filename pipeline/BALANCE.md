# Balance reference (Java Edition 26.3)

Use this when you write or check a spec. `tools/check_specs.py` has the same numbers built in.
All vanilla values below come from minecraft.wiki pages fetched Dec 1 2026, plus the Fabric 26.3 docs. Anything marked **[UNVERIFIED]** must be checked in game or with `genSources` before you rely on it.

Sources:
- Swords: https://minecraft.wiki/w/Sword · Axes: https://minecraft.wiki/w/Axe · Spears: https://minecraft.wiki/w/Spear · Mace: https://minecraft.wiki/w/Mace
- Armor: https://minecraft.wiki/w/Armor (statistics + damage reduction formula) · Armor materials: https://minecraft.wiki/w/Armor_materials
- Mobs: https://minecraft.wiki/w/Zombie · /Skeleton · /Enderman · /Iron_Golem
- Components: https://minecraft.wiki/w/Data_component_format · Equipment assets: https://minecraft.wiki/w/Equipment
- Fabric 26.3: https://docs.fabricmc.net/develop/items/custom-tools · /items/custom-armor · /entities/first-entity · /entities/attributes · /entities/damage-types
- Release notes: https://minecraft.wiki/w/Java_Edition_26.3 (26.3 removed `swing_animation`, replaced by `attack_animation` + `interact_animation`; data pack format 121.0)

## 1. Melee weapons

### Swords (attack speed 1.6 for every tier)
| Tier | Damage | Crit (x1.5) | DPS | Crit DPS | Durability | Enchantability |
|---|---|---|---|---|---|---|
| Wood | 4 | 6 | 6.4 | 9.6 | 59 | 15 |
| Gold | 4 | 6 | 6.4 | 9.6 | 32 | 22 |
| Stone | 5 | 7.5 | 8.0 | 12.0 | 131 | 5 |
| Copper | 5 | 7.5 | 8.0 | 12.0 | 190 | 13 |
| Iron | 6 | 9 | 9.6 | 14.4 | 250 | 14 |
| **Diamond** | **7** | 10.5 | **11.2** | 16.8 | **1561** | 10 |
| **Netherite** | **8** | 12 | **12.8** | 19.2 | **2031** | 15 |

Sweep attack: 1 damage to nearby mobs (Sweeping Edge raises it). Netherite gear is also fire-resistant as an item.

### Axes (more damage per hit, slower)
| Tier | Damage | Speed | DPS | Durability |
|---|---|---|---|---|
| Wood | 7 | 0.8 | 5.6 | 59 |
| Stone | 9 | 0.8 | 7.2 | 131 |
| Copper | 9 | 0.8 | 7.2 | 190 |
| Iron | 9 | 0.9 | 8.1 | 250 |
| Diamond | 9 | 1.0 | 9.0 | 1561 |
| Netherite | 10 | 1.0 | 10.0 | 2031 |
Axes lose 2 durability per hit as a weapon, and they disable shields.

### Other vanilla weapons for reference
- **Spear** (added 1.21.11): jab damage diamond 4 / netherite 5, speed about 0.95 / 0.87, plus a charged `kinetic_weapon` attack. Reach is 2-4.5 blocks. Compare spear-like weapons to these, not to swords.
- **Mace:** 6 base damage, speed 0.6, durability 500, and smash damage grows with fall distance.
- **Trident** and **bow** are ranged. Leave ranged weapons out of v1 unless you plan projectile code.

### Tool materials (the `ToolMaterial` you pass to `.sword(...)` / `.axe(...)`)
| Material | Durability | Mining speed | Attack damage bonus | Enchantability |
|---|---|---|---|---|
| Wood | 59 | 2 | 0 | 15 |
| Stone | 131 | 4 | 1 | 5 |
| Copper | 190 | 5 | 1 | 13 |
| Iron | 250 | 6 | 2 | 14 |
| Diamond | 1561 | 8 | 3 | 10 |
| Gold | 32 | 12 | 0 | 22 |
| Netherite | 2031 | 9 | 4 | 15 |
The durability, mining speed (from the axe page's mining efficiency) and enchantability columns match the wiki tables. The attack bonus is derived from sword damage, since sword = 1 + bonus + 3. **[UNVERIFIED as source constants. Confirm `ToolMaterial.DIAMOND` etc. in genSources once.]**

### Formulas (what `check_specs.py` uses)
- **DPS = attack damage × attack speed.** Crit DPS = DPS × 1.5 (jump crit).
- **Tooltip damage** = 1 (player base) + material `attack_damage_bonus` + the weapon's damage argument.
  So `new Item.Properties().sword(MAT, X, Y)` shows **1 + bonus + X** damage and **4 + Y** speed. Vanilla diamond sword is `sword(DIAMOND, 3, -2.4)`, which gives 7 damage and 1.6 speed. Fabric docs: "The float parameters refer to the attack damage and attack speed respectively."
- **Lifetime damage** ≈ durability × damage per hit (axes: durability / 2 × damage).
- **Attack speed must stay between 0 and 4.** Speeds above about 2 make the cooldown nearly irrelevant, and the weapon feels like spam clicking.

## 2. Armor

### Full sets
| Set | Armor points | Toughness | Knockback resistance |
|---|---|---|---|
| Leather | 7 | 0 | 0 |
| Copper | 10 | 0 | 0 |
| Gold | 11 | 0 | 0 |
| Chainmail | 12 | 0 | 0 |
| Iron | 15 | 0 | 0 |
| **Diamond** | **20** | **8** | 0 |
| **Netherite** | **20** | **12** | 0.4 (40%) |

### Per piece (armor / toughness / durability / enchantability)
| Piece | Iron | Diamond | Netherite |
|---|---|---|---|
| Helmet | 2 / 0 / 165 / 9 | 3 / 2 / 363 / 10 | 3 / 3 / 407 / 15 |
| Chestplate | 6 / 0 / 240 / 9 | 8 / 2 / 528 / 10 | 8 / 3 / 592 / 15 |
| Leggings | 5 / 0 / 225 / 9 | 6 / 2 / 495 / 10 | 6 / 3 / 555 / 15 |
| Boots | 2 / 0 / 195 / 9 | 3 / 2 / 429 / 10 | 3 / 3 / 481 / 15 |
Netherite pieces also give 0.1 knockback resistance each.

### Durability formula
Piece durability = **base durability × slot multiplier**: helmet 11, chestplate 16, leggings 15, boots 13.
Vanilla base values: iron 15, diamond 33, netherite 37. Check: 15 × 11 = 165, 33 × 11 = 363 and 37 × 16 = 592, which all match the table. In Fabric 26.3: `.durability(ArmorType.HELMET.getDurability(BASE))`.

### Damage reduction (from the wiki)
`reduction % = min(20, max(armor / 5, armor − 4 × damage / (min(toughness, 20) + 8))) / 25 × 100`
- Armor is capped at 30, and toughness counts up to 20.
- Reduction drops as hits get bigger. Toughness is what keeps armor useful against big hits.
- Example from the wiki: full diamond cuts a zombie hit by 77% but a piglin brute hit by only 67%.

## 3. Mobs (Normal difficulty base values)
| Mob | Health | Attack | Armor | Speed attr | Size (W×H) | Notes |
|---|---|---|---|---|---|---|
| Zombie | 20 | 3 (easy 2.5, hard 4.5) | 2 | 0.23 | 0.6 × 1.95 | follow range 35, spawns at light 0 |
| Skeleton | 20 | bow: 3-5 (normal) | 0 | 0.25 | 0.6 × 1.99 | ranged |
| Enderman | 40 | 7 (easy 4.5, hard 10.5) | 0 | 0.3 | 0.6 × 2.9 | neutral |
| Iron golem | 100 | 7.5-21.5 (normal) | 0 | 0.25 | 1.4 × 2.7 | 100% knockback resistance |
Hostile mobs drop **5 XP** by default.

- **Difficulty scaling** (matches the zombie and enderman numbers above): Easy = min(base / 2 + 1, base), Normal = base, Hard = base × 1.5.
- **Follow range:** zombie 35 (wiki). Skeleton and enderman follow range **[UNVERIFIED]**, so read `createAttributes()` in genSources.
- **Spawn weights** in a typical overworld biome (zombie 95, skeleton 100, spider 100, creeper 100, enderman 10, witch 5) are **[UNVERIFIED, from memory]**. Check `BiomeDefaultFeatures` in genSources. A new hostile mob at weight 10-20 is "occasional". 100 means as common as a zombie.

### Implementation facts (Fabric 26.3, verified in docs or API source)
- Attributes: `Monster.createMonsterAttributes()` / `PathfinderMob.createMobAttributes()` `.add(Attributes.MAX_HEALTH, x)` etc. Register them with `FabricDefaultAttributeRegistry.register(type, builder)`, or with `FabricEntityType.Builder.createMob(..., b -> b.defaultAttributes(...).spawnPlacement(...))`.
- Natural spawns: `BiomeModifications.addSpawn(BiomeSelectors..., MobCategory.MONSTER, type, weight, min, max)`. It rejects `MobCategory.MISC`.
- Spawn rules: `SpawnPlacements.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules)`. Fabric's class tweaker makes it accessible, or use the builder's `spawnPlacement(...)`. **[Verify `SpawnPlacementTypes` name in genSources.]**
- Goals: `registerGoals()` with `goalSelector.addGoal(priority, goal)` and `targetSelector`. A lower number means a higher priority.
- Damage types are data-driven (`data/<modid>/damage_type/*.json`), with tags like `minecraft:bypasses_armor`. Use them only for new damage sources; normal melee doesn't need one.

## 4. Data components you will touch (26.3)
`attribute_modifiers` (damage, speed, armor, toughness, kb, any attribute) · `max_damage` (durability) · `enchantable` (value) · `repairable` (items or tag) · `weapon` (`item_damage_per_attack`, `disable_blocking_for_seconds`) · `tool` (mining rules) · `equippable` (slot, `asset_id`, equip sound) · `damage_resistant` (for example `#minecraft:is_fire`) · `rarity` · `lore` · `use_cooldown` · `attack_range` · `minimum_attack_charge` · `kinetic_weapon` / `piercing_weapon` (spear-style) · `attack_animation` / `interact_animation` (new in 26.3, replacing `swing_animation`).
Most of these get set for you by `Item.Properties().sword(...)`, `.axe(...)`, `.humanoidArmor(...)`, `.durability(...)`, `.fireResistant()` and `.stacksTo(...)`. Set a component directly only for what the helpers don't cover.

## 5. Tier rules (Grant's mod)
Tiers: **wood < stone < iron < diamond < netherite < beyond**. Add `_plus` for "between this tier and the next" (for example `diamond_plus`).

**Weapons**
1. DPS must sit inside the tier band: `X` = within ±5% of vanilla X, and `X_plus` = between X and the next tier. Diamond_plus sword: DPS 11.2-12.8.
2. **One upside, one cost.** If it beats the vanilla tier on one axis (DPS, durability, enchantability, reach, an effect), it should lose on another (durability, speed, cost, not fire-proof).
3. A special effect counts as about +0.8 DPS. A 25% chance of Slowness I is fine at diamond_plus. Anything that stuns, chains or does true damage is `beyond` only.
4. `beyond` soft cap: sword damage ≤ 9 and DPS ≤ 14.4, and it needs a boss or rare drop plus a real downside.
5. Durability bands: iron 250, diamond 1561, netherite 2031 (±20% is fine).

**Armor**
1. Total armor ≤ 20 for anything below `beyond`, and toughness ≤ 12. Toughness is the main dial between diamond (8) and netherite (12).
2. Knockback resistance is netherite's perk. Give it to custom sets only at netherite or above, or as their one upside.
3. Set bonuses (full-set effects) need code and are a balance risk. Leave them for v2 and keep them to one effect.
4. Base durability: iron 15, diamond 33, netherite 37. Keep yours between its tier's neighbors.

**Recipes and cost**
- Price matches power. A full diamond set is 24 diamonds. A diamond_plus set should cost more (the Voidsteel example is 24 diamonds plus 96 shards from a diamond-tier mob). Netherite costs ancient debris and a smithing template.
- Drops from a new mob must be gated: `killed_by_player` plus a low base count (0-1) with a looting bonus.

**Mobs** (threat score = health × (1 + 0.04 × armor) × attack; this is Grant's own heuristic, not vanilla)
| Tier | Threat band | Reference |
|---|---|---|
| wood / stone | 30-90 | zombie ≈ 65 |
| iron | 50-160 | |
| diamond | 120-400 | enderman ≈ 280 |
| netherite | 300-900 | |
| beyond (boss) | 800+ | iron golem ≈ 100 × 15 = 1500 |
- Speed ≤ 0.3 unless speed is the mob's whole idea. The mob speed attribute isn't on the same scale as the player's (0.1). In practice a sprinting player outruns a zombie (0.23), and an enderman (0.3) is about the most a melee mob should have. **[UNVERIFIED feel, so test it]**
- Use health or armor *or* damage as the spike, not all three.
- Every new hostile mob should be beatable by a player one tier below its drops, with effort.

## 6. Quick checklist before Cursor
- [ ] `check_specs.py` prints OK, and every WARN is either fixed or explained in `notes`.
- [ ] Ids are lower_snake_case and match the texture file names.
- [ ] Tooltip numbers in the spec (not Java args).
- [ ] Tags listed: `#minecraft:swords` / `axes`, and the armor slot tags. Tags drive enchantments and sweeping.
- [ ] Recipe cost fits the tier, and the loot is gated.
