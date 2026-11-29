# HexTale gear and Silent Gear: plan (pack, not implemented)

Goal (pack owner): HexTale gear that Silent Gear (SG) can make should become SG gear, but only if every bonus and
special effect survives; otherwise it stays HexTale gear, tuned to match SG gear of the same tier.

Sources: `GearConfig.java` (all tool/armour stats, STARTUP config `hextale-startup.toml`), `registry/ModItems.java`
(gear registration), `runework/*` (runes and gear abilities, now in `hextale-runes.toml`), `chem/ChemGear.java`.
SG side: the pack's SG fork (traits: `data/<ns>/silentgear_traits/*.json`, ~20 trait effect types such as
`attribute`, `number_property_modifier`, `wielder_effect`, `target_effect`, `extra_damage`, `negate_damage`,
`bonus_drops`, `block_filler`, `item_magnet`, `self_repair`, `durability`, `fireproof`, `enchantment`; materials:
`data/<ns>/silentgear_materials/*.json` with part types main/rod/tip/coating/...; Java mods may register their own
trait effect types in the `silentgear:trait_effect_type` registry). The pack's HardStart only strips vanilla gear from
loot and retargets recipes that consume vanilla gear; it has no SG trait or effect hooks of its own.

## Can runes go on SG tools?
No. Rune holders are found by Java class and exact item: `HextechPickaxeItem.is` (`instanceof HextechPickaxeItem`),
`RuneHolder.of` (`item == ModItems.HEXTECH_AXE.get()` ... , `instanceof TendrilDaggerItem / StrikeGauntletItem /
BulwarkArmorItem`), and every effect re-checks those (`PickaxeEffects.onBlockDrops`: `HextechPickaxeItem.is(tool)`).
Only the slot count is tag-driven (`RuneTier`: `hextale:refined_tier`, `radiant_tier`, `riftforged_tier`). An SG tool
is one item id per tool type (`silentgear:pickaxe`) with its materials in components, so a tag would make every SG
pickaxe rune-able at one tier. Making runes work on SG gear needs a fork patch: an item tag for rune holders plus a
slot count read from an SG trait (e.g. a `hextale:runic` trait whose level = slots), and replacing ~30 class checks.
Medium effort, couples the fork to SG's API; not recommended unless the owner wants runes on SG gear.

Consequence: converting hextech tools to SG would delete the rune system (the core of HexTale's magic). So only
rune-less gear is converted.

## Inventory and decision

Tool stats are speed / attack bonus / durability (sword hit = 1 + bonus + sword damage). SG reference (fork data):
diamond main = speed 8, attack 3, durability 1561; netherite is only a coating (x1.125 speed, x1.333 damage,
x1.3 durability, +4 toughness, +1 knockback res., fireproof). The tuned targets below are vanilla-equivalent numbers
(iron/diamond/netherite); assembled SG tool stats (rod/tip/binding) were not compared.

| Item | Stats (defaults) | Special effects | SG can reproduce? | Decision |
|---|---|---|---|---|
| Hexsteel sword/pickaxe/axe/shovel/hoe | 8.5 / 3.5 / 2000, sword +3, diamond mining level, ench 10 | none, no runes | yes: plain material stats | **Convert**: SG material `hexsteel` (main, rod, tip) at about diamond (speed 8.5, attack 3, 1700, harvest tier diamond); remove the five HexTale recipes and hide the items after checking that no HexTale recipe, quest or research consumes hexsteel gear (not checked) |
| Hexsteel helmet/chest/legs/boots | 3/8/6/3, toughness 2.5, durability x35, ench 10 | none | yes | **Convert**: same SG `hexsteel` material, armour = diamond (toughness a bit above) |
| Hextech pickaxe (runed / refined / radiant / riftforged) | L1 8.5/3/1600 iron level; L2 11/4/2400 diamond; L3 14/5/3200 netherite; L4 20/6/6000; L3+ fireproof | 1-4 rune slots (pickaxe runes: Smelting, Forge, Gemstone, Fertility, Drill, Erosion, Motor, Magnet, Insight, Passage, Quake...), Tempering/Mending in `damageItem`, right-click power runes, cooldowns | partly (Drill ~ `multi_break`, Magnet ~ `item_magnet`, Fertility ~ Fortune, Mending ~ `self_repair`), but not the rune slots, stars, right-click powers or the altar ladder | **Keep, tune**: L1 6.5/2/900 (iron), L2 8/3/1561 (diamond), L3 9/4/2031 (netherite), L4 10/5/2600; rune numbers per `hextale-runes.toml` proposal |
| Hextech axe / shovel / sword (4 levels) | same levels; sword hit L1 7.5, L2 9, L3 10.5, L4 14 | tool runes (Gravity felling, Growth replant, Cache, Fertility, Chain Lightning, Spoils looting, Bleeding, Shockwave, Blink, Detonator, Whirlpool, Whirlwind, Anatomy...) | no (rune slots) | **Keep, tune** with the same `hextechTools.levelN` values; `swordDamage` L1 3, L2 3, L3 3.5, L4 4 (hits 6/7/8.5/10) |
| Tendril dagger (4 levels) | sword(level, 1.5, -1.6); off-hand gap 3-6 dmg at 30-45 % | thrown and returns on a tendril, off-hand proc, sword runes, Blink | SG has `dagger`/`knife` types, a proc could be an `extra_damage` trait, but not the throw-and-return or runes | **Keep, tune**: off-hand gap `tendrilDagger.offHand` [2, 2.5, 3, 3.5], chance [0.2, 0.25, 0.3, 0.35] |
| Strike gauntlet (radiant level) | fist 12 dmg at 1.2/s, 1800 durability, fireproof | charge 3 stages, dash with path damage 8/12/16, punch breaks 1x1 / 3x3 / 3x3x2, shockwave 5/8/12, area 7 on a full swing, two gauntlets double every blow, sword runes | no | **Keep, tune**: area 5, wave [4, 6, 9], dash path [5, 8, 11] (all in `hextale-runes.toml`); fist damage is registered at startup (attribute), needs a small patch or a startup key to reach 9 |
| Bulwark armour (4 levels) | L1 3/6/7/2 t1; L2 3/6/8/3 t3 kb .1; L3 3/8/10/3 t4 kb .15 (24); L4 4/10/12/4 t5 kb .25 (30) | crystal heart in the chestplate soaks 30-60 % of a blow (max 4-10), charged by raw hextech or a workbench, cracks with a knock-back flash; clothes runes per slot (1-4) | no (heart charge item interaction, soak buffer, rune slots); `negate_damage` is not a soak buffer | **Keep, tune**: L1 2/5/6/2 t0 (iron), L2 3/6/8/3 t2 (diamond), L3 3/6/8/3 t3 kb .1 (netherite), L4 3/7/9/3 t3.5 kb .1 (22, below SG late gear); heart `bulwark.soak` [0.2, 0.25, 0.3, 0.35], `maxSoak` [2, 3, 4, 5] |
| Researcher hood / robe / trousers / boots | 1/4/3/1, durability x12, ench 18 | 1 rune each (Night Vision, +XP, air, Mending, Regeneration, speed +10-25 %, jump, knockback res., Static, Mirror, Mirage invisibility, Magnet, step height, Wavewalk...) | no (runes) | **Keep**; armour is leather-level already. Tune strong runes: trousers speed [0.05, 0.08, 0.12, 0.15], Mirage cooldown [2400, 1800, 1200, 900] |
| Chem-steel pickaxe/axe/shovel/sword and helmet/chest/legs/boots (+ tank and jet-tank chestplates) | registered at level 4; real strength by fuel: Ember Oil = L2, raw shimmer = L3, refined shimmer = L4, empty = L4/8; unbreakable | fuel per action, respirator helmet, pneumatic boots (fall), jets (flight), tooltips show live strength | no (fuel-scaled stats) | **Keep, tune**: follows the tuned `hextechTools`/`bulwark` levels automatically; set `chemtech.emptyDivisor` 8 (as is) |
| Hextech Skypack, grapple gauntlet, researcher's goggles | utility | flight / grapple / sight, runes | no | **Keep** (already gated: Skypack M3) |

## Extra SG materials (optional, keeps HexTale metals useful for SG players)
- `charged_hexsteel` main: ~diamond+ (speed 9, attack 3.5, 1900), trait `lustrous` or a pack trait.
- `radiant_alloy` coating: netherite twin (copy SG netherite coating, M4 Hex Foundry is the pack's magic netherite).
- `riftmetal` coating: one step above, Void only.
These are datapack JSON in the pack (`kubejs/data/<ns>/silentgear_materials/`), no Java.

## Pack fixes this needs (instance, not the fork)
- 17 HexTale recipes consume vanilla iron/golden gear (`hex_crafting/hextech_{pickaxe,axe,shovel,sword}` 4,
  `hex_crafting/bulwark_*` 4, `infusion/refined_bulwark_*` 4, `infusion/radiant_bulwark_*` 4 (golden),
  `infusion/hex_sawmill` 1); HardStart removes vanilla gear recipes and none of these is in `gear_retargets.js`, so by
  inspection (not run in game) the hextech tool and Bulwark lines are not craftable in the pack now. Retarget them to `#minecraft:pickaxes` etc. (an SG tool is consumed) or to an SG
  part. Verify with HardStart's `tools/scan_vanilla_gear.py --verify`.
- Stats above go into `config/hextale-startup.toml` (needs a restart, same file on clients) and
  `config/hextale-runes.toml` (server, synced).
