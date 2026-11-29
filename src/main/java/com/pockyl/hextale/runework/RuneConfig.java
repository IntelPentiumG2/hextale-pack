package com.pockyl.hextale.runework;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Every number behind the runes (and the gear abilities that work like them), a SYNCED server config
 * ({@code hextale-runes.toml}): a modpack can retune them without patches, and the server's values reach the clients,
 * so the book, JEI and the tooltips show what the server uses. The defaults are the tables as written in the code.
 *
 * <p>The code keeps reading its own tables ({@code PickaxeEffects.RICH}, {@code FurnaceRune.MORE_INGOTS}, ...): when the
 * config loads or changes, its values are copied into them; when it unloads (leaving a server), the defaults come back.
 * Each list keeps its length; a wrong length or a negative number resets that entry to its default.
 */
public final class RuneConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    private static final List<Runnable> APPLY = new ArrayList<>();
    private static final List<Runnable> RESET = new ArrayList<>();
    /** What the entries of a four-long table stand for in the section being built; null: a rune's strength. */
    private static String index;

    static {
        BUILDER.comment("Rune burning").push("burning");
        ints("essencePerStar", "mB of a rune's own essence per star when it is burned in or written, by the rune's chapter I, II, III.",
                HolderRune.MB_PER_STAR);
        BUILDER.pop();
        BUILDER.comment("Hextech pickaxe runes.").push("pickaxe");
        ints("fortune", "Fertility rune: Fortune level ore and other drops are rerolled with (0 = off).", PickaxeEffects.FORTUNE);
        floats("smeltBonus", "Smelting rune: chance per smelted ore drop of one extra piece (index 0 = 1 star gives none).", PickaxeEffects.SMELT_BONUS);
        floats("smeltXp", "Smelting rune: share of the furnace experience the smelted drops give.", PickaxeEffects.SMELT_XP);
        floats("temper", "Tempering rune: chance a mined block costs no durability.", PickaxeEffects.TEMPER);
        floats("hardSpeed", "Tempering rune: mining speed factor on blocks harder than hardStone (deepslate, ores).", PickaxeEffects.HARD_SPEED);
        ints("vein", "Erosion rune: most ore blocks one vein break takes.", PickaxeEffects.VEIN);
        ints("revealRadius", "Insight rune (right click): radius in blocks in which ores glow.", PickaxeEffects.REVEAL_RADIUS);
        ints("revealSeconds", "Insight rune: seconds the ores glow.", PickaxeEffects.REVEAL_SECONDS);
        ints("revealCooldown", "Insight rune: cooldown in ticks.", PickaxeEffects.REVEAL_COOLDOWN);
        ints("areaRadius", "Drill rune: radius of the dug area (1 = 3x3, 2 = 5x5).", PickaxeEffects.AREA_RADIUS);
        ints("areaDepth", "Drill rune: depth of the dug area in blocks.", PickaxeEffects.AREA_DEPTH);
        floats("rich", "Forge rune: chance per drop of an ore block to drop twice (raw ore, gems; stacks with Fertility and Smelting).", PickaxeEffects.RICH);
        floats("gems", "Gemstone rune: chance a broken Overworld stone block drops a gem (which gem: gemTable).", PickaxeEffects.GEMS);
        floats("motor", "Motor rune: mining speed factor.", PickaxeEffects.MOTOR);
        ints("magnet", "Magnet rune: blocks around the holder that drops and orbs fly in from.", PickaxeEffects.MAGNET);
        ints("tunnelDepth", "Passage rune (right click): length of the 3x3 tunnel.", PickaxeEffects.TUNNEL_DEPTH);
        ints("tunnelCooldown", "Passage rune: cooldown in ticks.", PickaxeEffects.TUNNEL_COOLDOWN);
        ints("quakeRadius", "Quake rune (right click): radius of the stone broken.", PickaxeEffects.QUAKE_RADIUS);
        ints("quakeCooldown", "Quake rune: cooldown in ticks.", PickaxeEffects.QUAKE_COOLDOWN);
        floats("radianceOre", "Radiance rune: ore experience is multiplied by 1 + this.", PickaxeEffects.RADIANCE_ORE);
        floats("radianceStone", "Radiance rune: chance stone gives 1-2 experience.", PickaxeEffects.RADIANCE_STONE);
        floats("feed", "Breath rune: chance a mined block restores 2 hunger.", PickaxeEffects.FEED);
        ints("breathAir", "Breath rune: air ticks given back under water per block.", PickaxeEffects.BREATH_AIR);
        ints("nightSight", "Banishing rune: ticks of Night Vision kept up while digging in the dark.", PickaxeEffects.NIGHT_SIGHT);
        ints("fireShield", "Fireproofing rune: ticks of Fire Resistance when a block next to lava is broken.", PickaxeEffects.FIRE_SHIELD);
        floats("wisp", "Eternal Flame rune: chance a block dug in the dark leaves a hex wisp light.", PickaxeEffects.WISP);
        ints("gemTable1", "Gemstone rune at strength 1: weights of amethyst, lapis, emerald, diamond (0 = never).", PickaxeEffects.GEM_TABLE[0]);
        ints("gemTable2", "Gemstone rune at strength 2: weights of amethyst, lapis, emerald, diamond (0 = never).", PickaxeEffects.GEM_TABLE[1]);
        ints("gemTable3", "Gemstone rune at strength 3: weights of amethyst, lapis, emerald, diamond (0 = never).", PickaxeEffects.GEM_TABLE[2]);
        ints("gemTable4", "Gemstone rune at strength 4: weights of amethyst, lapis, emerald, diamond (0 = never).", PickaxeEffects.GEM_TABLE[3]);
        BUILDER.pop();
        BUILDER.comment("Hex Furnace runes (an awakened furnace).").push("furnace");
        floats("moreIngots", "Forge rune: chance per raw ore or ore block melted to give one ingot more (stacks with the pickaxe's Forge and Fertility).", FurnaceRune.MORE_INGOTS);
        floats("experience", "Radiance rune: experience multiplier of every melt.", FurnaceRune.EXPERIENCE);
        floats("freeFuel", "Eternal Flame rune: chance a melt burns no fuel.", FurnaceRune.FREE_FUEL);
        floats("topSpeed", "Bellows rune: Smelts faster the longer it works without a break. Top speed once fully heated.", FurnaceRune.TOP_SPEED);
        ints("ingotsBack", "Reforging rune: Iron, gold and copper tools and armor smelt into ingots instead of nuggets. Ingots an old tool or armour piece melts into.", FurnaceRune.INGOTS_BACK);
        BUILDER.pop();
        BUILDER.comment("Hex Foundry runes (the multiblock smelter).").push("foundry");
        floats("moreIngots", "Forge rune: chance per raw ore or ore block melted to give one ingot more (stacks with the pickaxe's Forge and Fertility).", FoundryRune.MORE_INGOTS);
        floats("experience", "Radiance rune: experience multiplier of every melt.", FoundryRune.EXPERIENCE);
        floats("freeFire", "Eternal Flame rune: Sometimes it works without using fuel. Chance of a burning tick to cost no fire.", FoundryRune.FREE_FIRE);
        floats("heating", "Bellows rune: The foundry heats up faster. How many times faster the kiln heats.", FoundryRune.HEATING);
        floats("topSpeed", "Tempering rune: Smelts faster at high heat. Melting speed at full heat.", FoundryRune.TOP_SPEED);
        floats("nugget", "Smelting rune: Smelting stone, cobblestone, sand or netherrack sometimes gives an iron, copper or gold nugget. Chance of a stone-like melt to leave a nugget.", FoundryRune.NUGGET);
        BUILDER.pop();
        BUILDER.comment("Runes of hextech axes, shovels, swords and tendril daggers.").push("tool");
        floats("hasteChance", "Haste rune: Chopping and digging sometimes give you Haste for a few seconds. Chance of Haste per block (shared with the pickaxe's).", ToolRune.HASTE_CHANCE);
        floats("mend", "Mending rune: chance a use costs no durability and mends a point (tools and pickaxe).", ToolRune.MEND);
        ints("tree", "Gravity rune (axe): most logs one tree felling takes.", ToolRune.TREE);
        floats("freeSapling", "Growth rune (axe): chance a felled tree replants for free.", ToolRune.FREE_SAPLING);
        ints("leafFortune", "Pollen rune: Fortune level leaves fall with.", ToolRune.LEAF_FORTUNE);
        floats("corrode", "Corrosion rune: chance a blow corrodes the target's armour.", ToolRune.CORRODE);
        floats("treasure", "Cache rune (shovel): chance soil drops a treasure.", ToolRune.TREASURE);
        floats("seeds", "Fertility rune (shovel/hoe): chance soil drops seeds.", ToolRune.SEEDS);
        floats("healChance", "Withering rune: chance a blow heals the wielder.", ToolRune.HEAL_CHANCE);
        ints("heal", "Withering rune: health healed.", ToolRune.HEAL);
        floats("arcChance", "Chain Lightning rune: chance a blow arcs.", ToolRune.ARC_CHANCE);
        ints("arcTargets", "Chain Lightning rune: creatures one arc strikes.", ToolRune.ARC_TARGETS);
        floats("arcDamage", "Chain Lightning rune: damage of an arc.", ToolRune.ARC_DAMAGE);
        ints("looting", "Spoils rune: Looting level of kills.", ToolRune.LOOTING);
        floats("experience", "Radiance rune: experience multiplier of kills and blocks.", ToolRune.EXPERIENCE);
        floats("rage", "Bellows rune: chance a blow gives Strength.", ToolRune.RAGE);
        ints("rageTicks", "Bellows rune: ticks of Strength I.", ToolRune.RAGE_TICKS);
        floats("firstStrike", "Flash rune: extra damage share of a blow on a creature at full health.", ToolRune.FIRST_STRIKE);
        floats("backBonus", "Backstab rune: Hits from behind deal more damage. Backstab: extra damage of a blow from behind.", ToolRune.BACK_BONUS);
        floats("anatomyStep", "Anatomy rune: The more of one creature kind this sword has killed, the harder it hits that kind, up to +30%. Anatomy: what every ANATOMY_KILLS kills of a kind add to blows against that kind, and where it stops.", ToolRune.ANATOMY_STEP);
        floats("bleedChance", "Bleeding rune: Hits sometimes open a wound that keeps hurting the target for a few seconds. Bleeding: chance a blow opens a wound, and how long it bleeds (ticks).", ToolRune.BLEED_CHANCE);
        ints("bleedTicks", "Bleeding rune: ticks of Wither the wound lasts.", ToolRune.BLEED_TICKS);
        floats("head", "Engraving rune: chance a kill drops the head.", ToolRune.HEAD);
        ints("waveLength", "Shockwave rune: Sends a wave along the ground that hurts and tosses mobs in its path. (Full-strength swing at the ground). Shockwave: blocks it runs, damage, half width (0 = one block wide), ticks the weapon rests after it.", ToolRune.WAVE_LENGTH);
        floats("waveDamage", "Shockwave rune: damage.", ToolRune.WAVE_DAMAGE);
        ints("waveHalfWidth", "Shockwave rune: half width (0 = one block wide).", ToolRune.WAVE_HALF_WIDTH);
        ints("waveRest", "Shockwave rune: cooldown ticks.", ToolRune.WAVE_REST);
        ints("blinkRange", "Blink rune: Moves you behind the creature you look at and hits it with extra damage. (Right click at a creature). Blink: reach in blocks, the blow's bonus, rest ticks.", ToolRune.BLINK_RANGE);
        floats("blinkBonus", "Blink rune: extra damage share of the blink blow.", ToolRune.BLINK_BONUS);
        ints("blinkRest", "Blink rune: cooldown ticks.", ToolRune.BLINK_REST);
        floats("blastRadius", "Detonator rune: Mobs killed with this weapon burst and hurt the creatures around them. Players, villagers and pets are safe. Detonator: blast radius and damage.", ToolRune.BLAST_RADIUS);
        floats("blastDamage", "Detonator rune: blast damage.", ToolRune.BLAST_DAMAGE);
        floats("vortexChance", "Whirlpool rune: Hits sometimes open a whirlpool at the target that pulls nearby mobs in and slows them. Whirlpool: chance per blow, pull radius, ticks it lasts.", ToolRune.VORTEX_CHANCE);
        floats("vortexRadius", "Whirlpool rune: pull radius.", ToolRune.VORTEX_RADIUS);
        ints("vortexTicks", "Whirlpool rune: ticks it lasts.", ToolRune.VORTEX_TICKS);
        floats("sweepRadius", "Whirlwind rune: Every third hit in a quick series also hits all creatures around you and pushes them back. Whirlwind: the sweep's reach and damage.", ToolRune.SWEEP_RADIUS);
        floats("sweepDamage", "Whirlwind rune: sweep damage.", ToolRune.SWEEP_DAMAGE);
        BUILDER.pop();
        BUILDER.comment("Runes of the researcher clothes (hood, robe, trousers, boots).").push("clothes");
        ints("nightSight", "Hood Banishing rune: Gives Night Vision in the dark. Night Vision kept up in the dark, ticks by strength.", ClothesRune.NIGHT_SIGHT);
        floats("moreXp", "Hood Radiance rune: Experience orbs you pick up give more experience. Extra share of picked-up experience.", ClothesRune.MORE_XP);
        floats("keepAir", "Hood Breath rune: Your air lasts longer under water. Chance a tick under water costs no air.", ClothesRune.KEEP_AIR);
        ints("mend", "Robe Mending rune: Slowly repairs all the Researcher's clothes you wear. Durability mended on every worn piece each MEND_TICKS.", ClothesRune.MEND);
        floats("regenChance", "Robe Healing rune: When you take damage, you sometimes get Regeneration. Chance a blow starts Regeneration.", ClothesRune.REGEN_CHANCE);
        ints("fireShield", "Robe Fireproofing rune: When fire hurts you, you get Fire Resistance. Fire Resistance given when fire touches the robe, ticks.", ClothesRune.FIRE_SHIELD);
        floats("speed", "Trousers Haste rune: Increases movement speed. Movement speed bonus (share of the base).", ClothesRune.SPEED);
        floats("jump", "Trousers Windmill rune: Increases jump height. Jump strength added (the base is 0.42).", ClothesRune.JUMP);
        floats("steady", "Trousers Gravity rune: Hits knock you back less. Knockback resistance added.", ClothesRune.STEADY);
        floats("cushion", "Boots Lift rune: Reduces fall damage. Share of fall damage taken away.", ClothesRune.CUSHION);
        floats("swim", "Water movement efficiency added (Wavewalk, under the water).", ClothesRune.SWIM);
        floats("waveSpeed", "Boots Wavewalk rune: You can walk on water, with extra speed there, and move more easily under water. (Sneak: sink). Movement speed bonus while walking on water (share of the base).", ClothesRune.WAVE_SPEED);
        floats("staticChance", "Robe Static rune: Sometimes shocks a close attacker: it takes damage and is slowed for a moment. Chance a close blow sparks back, the spark's damage and the ticks it numbs the attacker (Slowness IV).", ClothesRune.STATIC_CHANCE);
        floats("staticDamage", "Robe Static rune: damage of the spark.", ClothesRune.STATIC_DAMAGE);
        ints("staticStun", "Robe Static rune: ticks of Slowness IV on the attacker.", ClothesRune.STATIC_STUN);
        ints("mirageTicks", "Hood Mirage rune: Below 40% health after a hit, you turn invisible and mobs lose you until you attack. Then the hood recharges. Mirage: ticks unseen, and the ticks before it can happen again.", ClothesRune.MIRAGE_TICKS);
        ints("mirageCooldown", "Hood Mirage rune: cooldown ticks before Mirage can happen again.", ClothesRune.MIRAGE_COOLDOWN);
        floats("pollen", "Boots Pollen rune: While you walk, nearby crops and saplings sometimes grow as with bone meal. Chance, every POLLEN_TICKS of walking, that a plant nearby gets bone meal.", ClothesRune.POLLEN);
        floats("purify", "Hood Purification rune: Sometimes removes Poison, Hunger, Weakness, Nausea or Slowness. Chance, each second, that one bad effect washes off.", ClothesRune.PURIFY);
        floats("mirrorChance", "Robe Mirror rune: Sometimes deals damage back to whoever hit you. Chance a blow glances back, and the damage it does to the attacker.", ClothesRune.MIRROR_CHANCE);
        floats("mirrorDamage", "Robe Mirror rune: damage a glanced blow does to the attacker.", ClothesRune.MIRROR_DAMAGE);
        ints("pullRadius", "Trousers Magnet rune: Pulls dropped items and experience orbs toward you. (Sneak: stop pulling). Blocks around me that Magnet draws loose things from.", ClothesRune.PULL_RADIUS);
        floats("step", "Trousers Shift rune: You step up onto blocks without jumping. Step height added.", ClothesRune.STEP);
        floats("coolFeet", "Boots Quenching rune: Reduces damage from magma blocks and other hot floors. Share of hot floor damage taken away.", ClothesRune.COOL_FEET);
        BUILDER.pop();
        BUILDER.comment("Bulwark armour heart (by armour level 1-4, not a rune).").push("bulwark");
        index = "by armour level 1, 2, 3, 4";
        floats("soak", "Share of a blow the heart soaks, by level (1-4).", BulwarkHeart.SOAK);
        floats("maxSoak", "The most one blow can lose to the heart, by level (1-4): a buffer against blows, never a wall against the worst.", BulwarkHeart.MAX_SOAK);
        BUILDER.pop();
        BUILDER.comment("Tendril dagger off-hand gap (by level 1-4, not a rune).").push("tendrilDagger");
        index = "by dagger level 1, 2, 3, 4";
        floats("offHand", "Damage the off-hand dagger adds when it finds a gap beside a main-hand blow, by level (1-4).", TendrilDaggerItem.OFF_HAND);
        floats("offHandChance", "Chance that the off-hand dagger finds that gap, by level (1-4): a felt proc, never a flat bonus on every blow.", TendrilDaggerItem.OFF_HAND_CHANCE);
        BUILDER.pop();
        BUILDER.comment("Strike gauntlet charge (by charge stage 1-3, not a rune).").push("strikeGauntlet");
        ints("ticks", "Ticks of flight by charge stage: about 11, 20 and 29 blocks.", StrikeDash.TICKS);
        floats("pathDamage", "Damage to each creature on the path by charge stage.", StrikeDash.PATH_DAMAGE);
        floats("waveDamage", "Damage of the shockwave by stage.", StrikeGauntletItem.WAVE_DAMAGE);
        doubles("waveReach", "How far the shockwave reaches by stage, and its push.", StrikeGauntletItem.WAVE_REACH);
        doubles("wavePush", "Shockwave push by charge stage.", StrikeGauntletItem.WAVE_PUSH);
        BUILDER.pop();
        BUILDER.comment("Hextech Skypack runes.").push("skypack");
        index = null;
        floats("thrust", "Speed (blocks a tick) the jets drive towards, by strength; a firework rocket drives towards 1.5.", SkypackRune.THRUST);
        floats("kick", "The kick when the jets catch, blocks a tick along the look, by strength (index 0 = without the rune).", SkypackRune.KICK);
        floats("thrift", "Dam rune: chance a launch spends no air.", SkypackRune.THRIFT);
        floats("cushion", "Breath rune: Less damage from hitting walls and from falling while flying and right after landing. Share of the damage of a wall or a landing taken away.", SkypackRune.CUSHION);
        ints("fireTicks", "Fireproofing rune: Gives Fire Resistance while you fly and for a few seconds after landing. Ticks of Fire Resistance kept up while flying (what is left after landing).", SkypackRune.FIRE_TICKS);
        ints("flameReach", "Flamethrower rune: While the jets fire, mobs in the flame behind you catch fire. Blocks do not burn. Flamethrower: blocks the flame reaches behind the jets, and the ticks a creature it touches burns.", SkypackRune.FLAME_REACH);
        ints("burnTicks", "Flamethrower rune: ticks a creature in the flame burns.", SkypackRune.BURN_TICKS);
        BUILDER.pop();
        BUILDER.comment("Grapple gauntlet runes.").push("grapple");
        floats("pull", "Gravity rune: The claw also hits mobs and yanks them toward you. Speed a hooked creature is yanked towards the wearer with (Gravity), by strength.", GrappleRune.PULL);
        floats("cut", "Blades rune: The claw also hits mobs and damages them. Damage the claw deals to the creature it bites (Blades), by strength.", GrappleRune.CUT);
        ints("reaches", "Shift rune: blocks the tendril reaches (without Shift: reach).", GrappleRune.REACHES);
        floats("reels", "Motor rune: blocks a tick the rope reels in (without Motor: reel).", GrappleRune.REELS);
        BUILDER.pop();
        BUILDER.comment("Anchor runes.").push("anchor");
        floats("thrift", "Dam rune: The crystal clouds more slowly while the anchor holds a breach. Share of the clouding it saves.", AnchorRune.THRIFT);
        floats("arc", "Chain Lightning rune: Lightning from the crystal hits Voidlings and Void Mites near the anchor. Damage of one arc.", AnchorRune.ARC);
        BUILDER.pop();
        BUILDER.comment("Battery runes.").push("battery");
        floats("room", "Cache rune: The battery holds more charge. Share of capacity added, by strength.", BatteryRune.ROOM);
        ints("reach", "Chain Lightning rune: Charges Awakened Workbenches from farther away. Blocks of reach added, by strength.", BatteryRune.REACH);
        floats("bonus", "Dam rune: chance a charge gives one point more.", BatteryRune.BONUS);
        ints("sunTicks", "Sunlight Cell rune: Under open sky the battery slowly charges itself in daylight. It stops at night and in rain. Sunlight Cell: ticks of open daylight per point of charge.", BatteryRune.SUN_TICKS);
        BUILDER.pop();
        BUILDER.comment("Boiler runes.").push("boiler");
        floats("faster", "Steam rune: Pressure builds faster, so batches are split more often. How much faster the pressure rises.", BoilerRune.FASTER);
        floats("fumesKept", "Dam rune: Less of each batch escapes as fumes. Share of the fumes kept in.", BoilerRune.FUMES_KEPT);
        floats("unknownSaved", "Purification rune: Less of each batch burns down into unknown essence. Share of the burnt part saved from turning unknown.", BoilerRune.UNKNOWN_SAVED);
        floats("cleanBatch", "Purifying Fire rune: Sometimes a batch is split whole, with nothing lost to fumes or unknown essence. Chance that a batch comes through clean.", BoilerRune.CLEAN_BATCH);
        BUILDER.pop();
        BUILDER.comment("Brazier runes.").push("brazier");
        ints("radius", "Shift rune: Its light covers a larger area. Radius of the light, index 0 = without Shift.", BrazierRune.RADIUS);
        floats("bloom", "Pollen rune: chance a plant in the light gets bone meal.", BrazierRune.BLOOM);
        ints("healingTicks", "Healing rune: Players in its light get Regeneration. Regeneration kept on players in the light, in ticks.", BrazierRune.HEALING_TICKS);
        floats("longerBurn", "Eternal Flame rune: chance a burn tick costs no fuel.", BrazierRune.LONGER_BURN);
        BUILDER.pop();
        BUILDER.comment("Burner runes.").push("burner");
        floats("longerBurn", "Eternal Flame rune: chance a burn tick costs no fuel.", BurnerRune.LONGER_BURN);
        floats("moreDoses", "Steam rune: chance a crucible brew gives one dose more.", BurnerRune.MORE_DOSES);
        ints("experience", "Radiance rune: Every brew made on the burner gives some experience. Experience a brew gives.", BurnerRune.EXPERIENCE);
        ints("warmthTicks", "Fireproofing rune: Players near the lit burner get Fire Resistance. Fire Resistance kept on players within WARMTH_RADIUS blocks, in ticks.", BurnerRune.WARMTH_TICKS);
        BUILDER.pop();
        BUILDER.comment("Disintegrator runes.").push("disintegrator");
        ints("paces", "Motor rune: ticks to unmake one thing (without Motor: pace).", DisintegratorRune.PACES);
        floats("yield", "Dam rune: Each item gives more unknown essence. Extra essence out of every thing, by Dam's strength.", DisintegratorRune.YIELD);
        floats("experience", "Radiance rune: Sometimes an item gives a little experience. Chance of an experience orb per thing, by Radiance's strength.", DisintegratorRune.EXPERIENCE);
        floats("quiet", "Hush rune: Breaking items down makes the land less sick. Share of the leak Hush holds back, by strength.", DisintegratorRune.QUIET);
        BUILDER.pop();
        BUILDER.comment("Fork runes.").push("fork");
        ints("extraReach", "Blocks Shift adds, by strength.", ForkRune.EXTRA_REACH);
        ints("glowTicks", "Insight rune: Blocks it finds glow through walls for a while. Ticks what it heard glows, by strength.", ForkRune.GLOW_TICKS);
        ints("voices", "Signal rune: Finds several blocks at once, with a thread of light to each. How many things it hears at once, by strength (one without Signal).", ForkRune.VOICES);
        floats("oreShare", "Gemstone rune: When not tuned to a block, it also finds ores within part of its range. Share of the reach within which an untuned fork hears ores, by strength.", ForkRune.ORE_SHARE);
        BUILDER.pop();
        BUILDER.comment("Funnel runes.").push("funnel");
        ints("radius", "Blocks around the funnel it swallows deaths in, by strength.", FunnelRune.RADIUS);
        floats("experience", "Radiance rune: experience multiplier of swallowed deaths.", FunnelRune.EXPERIENCE);
        floats("more", "Spoils rune: Stackable drops sometimes come with one extra item. Chance of each stackable drop to come one more.", FunnelRune.MORE);
        floats("head", "Engraving rune: chance a death drops its head.", FunnelRune.HEAD);
        floats("thrift", "Dam rune: chance a death costs no essence.", FunnelRune.THRIFT);
        floats("soak", "Sponge rune: Sometimes the essences of the drops also flow into a jar next to the funnel. The drops stay. Chance a death soaks its essence into a jar.", FunnelRune.SOAK);
        BUILDER.pop();
        BUILDER.comment("Herdkeeper runes.").push("herdkeeper");
        ints("radius", "Blocks around the Herdkeeper it reaches, by strength.", HerdkeeperRune.RADIUS);
        ints("interval", "Ticks between two tended animals, by strength.", HerdkeeperRune.INTERVAL);
        ints("rest", "Ticks an animal rests after it was tended, by strength.", HerdkeeperRune.REST);
        floats("more", "Pollen rune: chance a tended animal gives one more.", HerdkeeperRune.MORE);
        floats("experience", "Radiance rune: chance a tending gives experience.", HerdkeeperRune.EXPERIENCE);
        floats("thrift", "Dam rune: chance a tending costs no essence.", HerdkeeperRune.THRIFT);
        BUILDER.pop();
        BUILDER.comment("Impulse runes.").push("impulse");
        ints("hasteTicks", "Haste rune: Whoever it throws gets Speed for a while. Ticks of Speed after a throw (Haste), by strength; Speed II from three stars.", ImpulseRune.HASTE_TICKS);
        doubles("banishUp", "Banishing rune: Hostile mobs that step on the plate are thrown back and high up, with no soft landing. Upward speed a hostile creature is flung with (Banishing), by strength.", ImpulseRune.BANISH_UP);
        doubles("up", "Upward speed of a throw, blocks a tick, by Shift's strength (index 0 = without it).", ImpulseRune.UP);
        doubles("forward", "Speed along the arrow, by Motor's strength.", ImpulseRune.FORWARD);
        ints("range", "How far (sideways) an aimed plate throws, by Shift's strength.", ImpulseRune.RANGE);
        BUILDER.pop();
        BUILDER.comment("Lab runes.").push("lab");
        floats("freeDrop", "Dam rune: chance a reagent drop is free.", LabRune.FREE_DROP);
        floats("calmer", "Tempering rune: Pressure in the flask builds more slowly. Pressure gain as a share of the usual.", LabRune.CALMER);
        floats("faster", "Haste rune: Reactions in the flask run faster. Reaction speed as a factor.", LabRune.FASTER);
        ints("experience", "Radiance rune: experience points per finished experiment.", LabRune.EXPERIENCE);
        floats("caught", "Heat Eater rune: chance a runaway reaction is caught.", LabRune.CAUGHT);
        BUILDER.pop();
        BUILDER.comment("Lamppost runes.").push("lamppost");
        ints("reach", "Reach of the light in blocks every way, index 0 = without Shift.", LamppostRune.REACH);
        floats("share", "Share of every gain of the Thinning in its light it burns off, index 0 = without Purification.", LamppostRune.SHARE);
        floats("free", "Dam rune: chance a burn-off costs no charge.", LamppostRune.FREE);
        ints("healingTicks", "Healing rune: Players in its light get Regeneration. Regeneration kept on the players in its light, in ticks.", LamppostRune.HEALING_TICKS);
        ints("glowTicks", "Insight rune: Hostile mobs in its light glow and can be seen through walls. Glowing kept on the hostiles in its light, in ticks.", LamppostRune.GLOW_TICKS);
        BUILDER.pop();
        BUILDER.comment("Null Lantern runes.").push("nullLantern");
        ints("extraRadius", "Shift rune: blocks of quiet added to radius.", NullRune.EXTRA_RADIUS);
        floats("hushed", "Silence rune: Sounds within the lantern's range are quieter. From 3 stars, no vibration inside reaches sculk. How much of a sound is left inside, by Silence's strength.", NullRune.HUSHED);
        ints("burnTicks", "Banishing rune: Hostile mobs within the lantern's range take a little damage every few seconds. Ticks between two bites of Banishing, by strength.", NullRune.BURN_TICKS);
        BUILDER.pop();
        BUILDER.comment("Planter runes.").push("planter");
        floats("sooner", "Growth rune: The planter feeds its plant more often. Share of the feeding time left, by strength.", PlanterRune.SOONER);
        floats("doubleHarvest", "Fertility rune: chance a harvest comes double.", PlanterRune.DOUBLE_HARVEST);
        floats("spread", "Pollen rune: chance a dose spreads to a neighbour.", PlanterRune.SPREAD);
        floats("thrift", "Dam rune: chance a dose costs nothing.", PlanterRune.THRIFT);
        BUILDER.pop();
        BUILDER.comment("Plate runes.").push("plate");
        ints("cacheEvery", "Cache rune: Items at the top of the column go into the chest, barrel or other container above it. Ticks between two puttings away at the top (Cache), by strength.", PlateRune.CACHE_EVERY);
        ints("slumberTicks", "Slumber rune: Mobs in the column fall asleep and cannot attack. They wake up a few seconds after leaving it. Ticks a creature stays dazed after the column (Slumber), by strength.", PlateRune.SLUMBER_TICKS);
        ints("extraHeight", "Shift rune: blocks the column reaches higher (without Shift: height).", PlateRune.EXTRA_HEIGHT);
        floats("speed", "Rising speed, blocks a tick, by Motor's strength (index 0 = without it).", PlateRune.SPEED);
        ints("floatTicks", "Breath rune: Players and mobs that leave the column get Slow Falling for a few seconds. Ticks of Slow Falling after leaving the column, by strength.", PlateRune.FLOAT_TICKS);
        BUILDER.pop();
        BUILDER.comment("Purifier runes.").push("purifier");
        floats("free", "Dam rune: Sometimes drawing sickness out of the land costs no light essence. Chance a draw costs no light (Dam), by strength.", PurifierRune.FREE);
        ints("radius", "Chunks every way it draws on, by strength.", PurifierRune.RADIUS);
        ints("interval", "Ticks between two draws, by strength.", PurifierRune.INTERVAL);
        floats("room", "Purification rune: The crystal holds more sickness before it clouds over. Share the crystal holds more.", PurifierRune.ROOM);
        BUILDER.pop();
        BUILDER.comment("Pylon runes.").push("pylon");
        floats("smeltChance", "Smelting rune: Carried items that a furnace can smelt sometimes arrive smelted. Chance each carried item that a furnace would smelt arrives smelted (Smelting), by strength.", PylonRune.SMELT_CHANCE);
        floats("grindChance", "Erosion rune: Carried stone sometimes arrives ground down: cobblestone to gravel, gravel to sand. Chance each carried stone arrives ground down (Erosion), by strength.", PylonRune.GRIND_CHANCE);
        floats("experienceChance", "Radiance rune: Deliveries sometimes leave a little experience at the target. Chance a delivery leaves experience by the target (Radiance), by strength.", PylonRune.EXPERIENCE_CHANCE);
        ints("radius", "Blocks around the pylon it gathers from, by strength.", PylonRune.RADIUS);
        ints("range", "Blocks a link may span, gem to gem, by strength.", PylonRune.RANGE);
        ints("interval", "Ticks between moves, by strength.", PylonRune.INTERVAL);
        ints("amount", "Items per move, by strength.", PylonRune.AMOUNT);
        BUILDER.pop();
        BUILDER.comment("Reaper runes.").push("reaper");
        ints("radius", "Blocks around the reaper it reaps, by strength.", ReaperRune.RADIUS);
        ints("interval", "Ticks between two whirls, by strength.", ReaperRune.INTERVAL);
        floats("bonemeal", "Fertility rune: chance a reaped plant gets bone meal.", ReaperRune.BONEMEAL);
        floats("more", "Pollen rune: chance a harvest gives one more.", ReaperRune.MORE);
        floats("golden", "Photosynthesis rune: chance a harvest adds a golden crop.", ReaperRune.GOLDEN);
        floats("quicken", "Spring rune: Every harvest fully wets the farmland around, and plants next to it may grow a step. Chance of a neighbouring plant to grow a step with a wetting harvest.", ReaperRune.QUICKEN);
        floats("experience", "Radiance rune: A harvest sometimes gives a point of experience at the reaper. Chance of a harvest to give a point of experience.", ReaperRune.EXPERIENCE);
        floats("thrift", "Dam rune: chance a whirl costs no essence.", ReaperRune.THRIFT);
        BUILDER.pop();
        BUILDER.comment("Recall runes.").push("recall");
        ints("fireTicks", "Fireproofing rune: A recall puts out fire on you and gives Fire Resistance for a few seconds. Ticks of Fire Resistance after a return (Fireproofing), by strength.", RecallRune.FIRE_TICKS);
        floats("free", "Dam rune: Sometimes a recall uses no winding. Chance a return spends no winding (Dam), by strength.", RecallRune.FREE);
        ints("moreSeconds", "Shift rune: seconds back added (without Shift: seconds).", RecallRune.MORE_SECONDS);
        ints("rest", "Rest between recalls in ticks, by Haste's strength (index 0 = without it).", RecallRune.REST);
        floats("mend", "Mending rune: A recall heals you a little. Health mended on a recall, by strength.", RecallRune.MEND);
        BUILDER.pop();
        BUILDER.comment("Sawmill runes.").push("sawmill");
        ints("radius", "Blocks around the sawmill it fells, by strength.", SawmillRune.RADIUS);
        ints("interval", "Ticks between two saws, by strength.", SawmillRune.INTERVAL);
        floats("grow", "Growth rune: chance a sapling gets bone meal.", SawmillRune.GROW);
        ints("leafFortune", "Pollen rune: Leaves drop as with Fortune: more saplings, sticks and apples. Fortune level the leaves fall with.", SawmillRune.LEAF_FORTUNE);
        floats("moreLogs", "Blades rune: chance per log of one more.", SawmillRune.MORE_LOGS);
        floats("golden", "Photosynthesis rune: chance a felled tree drops a golden apple.", SawmillRune.GOLDEN);
        floats("thrift", "Dam rune: chance a saw costs no essence.", SawmillRune.THRIFT);
        BUILDER.pop();
        BUILDER.comment("Soul runes.").push("soul");
        ints("slumberTicks", "Ticks a hostile creature stays dazed, by Slumber's strength.", SoulRune.SLUMBER_TICKS);
        BUILDER.pop();
        BUILDER.comment("Spire runes.").push("spire");
        ints("radius", "Shift rune: blocks around the spire it strikes in (index 0 = without the rune).", SpireRune.RADIUS);
        ints("interval", "Ticks between two arcs, by strength.", SpireRune.INTERVAL);
        ints("forks", "Chain Lightning rune: Each arc hits more mobs at once. More creatures struck by one arc.", SpireRune.FORKS);
        floats("bright", "Flash rune: Arcs deal more damage to mobs at full health. Extra damage on a creature at full health.", SpireRune.BRIGHT);
        floats("thrift", "Dam rune: chance an arc costs no charge.", SpireRune.THRIFT);
        ints("fireTicks", "Beam rune: The arc becomes a hot beam that sets its targets on fire. Mobs it kills drop cooked meat. Beam: ticks a struck creature burns.", SpireRune.FIRE_TICKS);
        BUILDER.pop();
        BUILDER.comment("Sprinkler runes.").push("sprinkler");
        ints("radius", "Shift rune: The spray reaches farther. Radius of the spray, index 0 = without Shift.", SprinklerRune.RADIUS);
        floats("thrift", "Dam rune: chance a spray costs no essence.", SprinklerRune.THRIFT);
        floats("quicken", "Fertility rune: chance a plant in the spray grows a step.", SprinklerRune.QUICKEN);
        ints("healingTicks", "Healing rune: Players in the spray get Regeneration. Regeneration kept on players in the spray, in ticks.", SprinklerRune.HEALING_TICKS);
        BUILDER.pop();
        BUILDER.comment("Still runes.").push("still");
        floats("secondVial", "Steam rune: chance of a second vial.", StillRune.SECOND_VIAL);
        floats("faster", "Haste rune: The still refines faster. Refining time as a share of the usual.", StillRune.FASTER);
        ints("experience", "Radiance rune: experience points per refined vial.", StillRune.EXPERIENCE);
        floats("crystal", "Purification rune: chance of a crystal.", StillRune.CRYSTAL);
        BUILDER.pop();
        BUILDER.comment("Tank runes.").push("tank");
        floats("moreSlime", "Spring rune: chance a shedding gives one more.", TankRune.MORE_SLIME);
        floats("sooner", "Haste rune: The axolotl sheds slime more often. The time between sheddings, as a share of the usual.", TankRune.SOONER);
        floats("mealSpared", "Dam rune: chance a feeding is spared.", TankRune.MEAL_SPARED);
        ints("healingTicks", "Healing rune: Players near a fed tank get Regeneration. Regeneration kept on players within HEALING_RADIUS blocks, in ticks.", TankRune.HEALING_TICKS);
        ints("experience", "Radiance rune: experience points per shedding.", TankRune.EXPERIENCE);
        BUILDER.pop();
        BUILDER.comment("Tap runes.").push("tap");
        floats("faster", "Haste rune: The sap drips faster. Share of the drip time that is left, by strength.", TapRune.FASTER);
        floats("doubleDrop", "Spring rune: chance a drip comes double.", TapRune.DOUBLE_DROP);
        floats("sunDrop", "Photosynthesis rune: chance of an extra drip in sunlight.", TapRune.SUN_DROP);
        BUILDER.pop();
        BUILDER.comment("Vault runes.").push("vault");
        floats("room", "Cache rune: The vault holds more. Share of room added, by strength.", VaultRune.ROOM);
        floats("freeTake", "Thrift rune: A take through a terminal may cost nothing. Chance of a free take, by strength.", VaultRune.FREE_TAKE);
        ints("mendPoints", "Mending rune: Worn tools inside slowly mend. Durability back per round (5 s), by strength.", VaultRune.MEND_POINTS);
        ints("pointsPerXp", "Radiance rune: Gives experience when the vault holds more than ever before. Points of new height per point of experience, by strength.", VaultRune.POINTS_PER_XP);
        BUILDER.pop();
        BUILDER.comment("Workbench runes.").push("workbench");
        ints("pool", "Cache rune: The bench holds more charge. Charge the bench holds, by strength.", WorkbenchRune.POOL);
        ints("reach", "Chain Lightning rune: Shares charge with benches in reach. Reaches further and feeds faster. Blocks of reach added, by strength.", WorkbenchRune.REACH);
        ints("feed", "Workbench: charge handed to each bench or heart per feed.", WorkbenchRune.FEED);
        floats("bonus", "Thrift rune: chance a craft costs no charge.", WorkbenchRune.BONUS);
        ints("sunTicks", "Sunlight Cell rune: Under open sky or glass the bench slowly charges itself in daylight. It stops at night and in rain. Sunlight Cell: ticks of daylight per point of charge.", WorkbenchRune.SUN_TICKS);
        BUILDER.pop();
        BUILDER.comment("World Anchor runes.").push("worldAnchor");
        floats("free", "Dam rune: Sometimes a minute of holding costs no earth essence. Chance a minute of holding is free (Dam), by strength.", AnchorWorldRune.FREE);
        ints("extraTicks", "Haste rune: The held chunks get extra random ticks, so crops grow and blocks change faster. Extra random ticks per section a tick, by Haste's strength.", AnchorWorldRune.EXTRA_TICKS);
        ints("growths", "Fertility rune: Every few seconds, some plants in the held chunks grow a little. Plants given growth every few seconds, by Fertility's strength.", AnchorWorldRune.GROWTHS);
        BUILDER.pop();
        BUILDER.comment("Single numbers of a few runes").push("misc");
        intNumber("tool.hasteTicks", "Haste rune (tools and pickaxe): ticks of Haste a proc gives (Haste II from three stars).",
                ToolRune.HASTE_TICKS, 1, 12000, v -> ToolRune.HASTE_TICKS = v);
        intNumber("tool.anatomyKills", "Anatomy rune: kills of one kind per step of extra damage against that kind.",
                ToolRune.ANATOMY_KILLS, 1, 10000, v -> ToolRune.ANATOMY_KILLS = v);
        number("tool.anatomyCap", "Anatomy rune: the most extra damage share it reaches against one kind.",
                ToolRune.ANATOMY_CAP, 0, 100, v -> ToolRune.ANATOMY_CAP = (float) v);
        number("tool.arcReach", "Chain Lightning rune: blocks an arc jumps to the next creature.",
                ToolEffects.ARC_REACH, 0, 64, v -> ToolEffects.ARC_REACH = v);
        number("pickaxe.hardStone", "Tempering rune: blocks harder than this count as hard stone (deepslate is 3).",
                PickaxeEffects.HARD, 0, 100, v -> PickaxeEffects.HARD = (float) v);
        number("pickaxe.tunnelHardness", "Passage rune: the tunnel takes blocks up to this hardness (obsidian is 50).",
                PickaxeEffects.TUNNEL_HARDNESS, 0, 100, v -> PickaxeEffects.TUNNEL_HARDNESS = (float) v);
        number("clothes.mirageHealth", "Hood Mirage rune: wakes when a blow leaves less than this share of health.",
                ClothesRune.MIRAGE_HEALTH, 0, 1, v -> ClothesRune.MIRAGE_HEALTH = (float) v);
        intNumber("clothes.mirageReach", "Hood Mirage rune: blocks round the wearer in which hunters lose the trail.",
                ClothesEffects.MIRAGE_REACH, 0, 128, v -> ClothesEffects.MIRAGE_REACH = v);
        intNumber("clothes.mendTicks", "Robe Mending rune: ticks between two mendings.",
                ClothesEffects.MEND_TICKS, 1, 72000, v -> ClothesEffects.MEND_TICKS = v);
        intNumber("clothes.pollenTicks", "Boots Pollen rune: ticks of walking between two tries.",
                ClothesEffects.POLLEN_TICKS, 1, 72000, v -> ClothesEffects.POLLEN_TICKS = v);
        number("skypack.flameBurn", "Flamethrower rune: damage of one scorch.",
                SkypackFlames.BURN, 0, 100, v -> SkypackFlames.BURN = (float) v);
        number("strikeGauntlet.areaDamage", "Strike gauntlet: damage of a full swing to the creatures round the target.",
                StrikeGauntletItem.AREA_DAMAGE, 0, 1000, v -> StrikeGauntletItem.AREA_DAMAGE = (float) v);
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    private RuneConfig() {
    }

    /** Copies the values into the tables whenever this config loads or changes, and puts the defaults back when it unloads. */
    public static void register(IEventBus modBus) {
        modBus.addListener((ModConfigEvent.Loading event) -> {
            if (event.getConfig().getSpec() == SPEC) {
                APPLY.forEach(Runnable::run);
            }
        });
        modBus.addListener((ModConfigEvent.Reloading event) -> {
            if (event.getConfig().getSpec() == SPEC) {
                APPLY.forEach(Runnable::run);
            }
        });
        modBus.addListener((ModConfigEvent.Unloading event) -> {
            if (event.getConfig().getSpec() == SPEC) {
                RESET.forEach(Runnable::run);
            }
        });
    }

    /** Copies the loaded values into the tables again (tests, after setting a value). */
    public static void apply() {
        APPLY.forEach(Runnable::run);
    }

    /** How many values the config holds: one per table (or gem table row) and per single number. */
    public static int size() {
        return APPLY.size();
    }

    private static void floats(String key, String comment, float[] table) {
        float[] defaults = table.clone();
        List<Number> list = new ArrayList<>();
        for (float value : defaults) {
            list.add(Double.parseDouble(Float.toString(value))); // 0.2, not 0.20000000298
        }
        ModConfigSpec.ConfigValue<List<? extends Number>> value = list(key, comment, list);
        APPLY.add(() -> {
            List<? extends Number> values = value.get();
            for (int i = 0; i < table.length && i < values.size(); i++) {
                table[i] = values.get(i).floatValue();
            }
        });
        RESET.add(() -> System.arraycopy(defaults, 0, table, 0, table.length));
    }

    private static void doubles(String key, String comment, double[] table) {
        double[] defaults = table.clone();
        List<Number> list = new ArrayList<>();
        for (double value : defaults) {
            list.add(value);
        }
        ModConfigSpec.ConfigValue<List<? extends Number>> value = list(key, comment, list);
        APPLY.add(() -> {
            List<? extends Number> values = value.get();
            for (int i = 0; i < table.length && i < values.size(); i++) {
                table[i] = values.get(i).doubleValue();
            }
        });
        RESET.add(() -> System.arraycopy(defaults, 0, table, 0, table.length));
    }

    private static void ints(String key, String comment, int[] table) {
        int[] defaults = table.clone();
        List<Number> list = new ArrayList<>();
        for (int value : defaults) {
            list.add(value);
        }
        ModConfigSpec.ConfigValue<List<? extends Number>> value = list(key, comment, list);
        APPLY.add(() -> {
            List<? extends Number> values = value.get();
            for (int i = 0; i < table.length && i < values.size(); i++) {
                table[i] = values.get(i).intValue();
            }
        });
        RESET.add(() -> System.arraycopy(defaults, 0, table, 0, table.length));
    }

    /** A list of exactly as many non-negative numbers as the table holds (whole numbers for an int table). */
    private static ModConfigSpec.ConfigValue<List<? extends Number>> list(String key, String comment, List<Number> defaults) {
        boolean whole = defaults.stream().allMatch(n -> n instanceof Integer);
        int size = defaults.size();
        String by = switch (size) {
            case 5 -> "Index 0 = without the rune, then strength 1, 2, 3, 4.";
            case 4 -> index != null ? "Entries " + index + "." : "Entries by strength 1, 2, 3 stars (the 4th: strength 4, which no rune reaches now).";
            case 3 -> key.equals("essencePerStar") ? "" : "Entries by charge stage 1, 2, 3.";
            default -> "";
        };
        if (key.startsWith("gemTable")) {
            by = "";
        }
        return BUILDER.comment(by.isEmpty() ? comment : comment + " " + by).defineList(List.of(key), () -> defaults,
                () -> whole ? 0 : 0.0,
                o -> whole ? (o instanceof Integer i && i >= 0) : (o instanceof Number n && n.doubleValue() >= 0),
                ModConfigSpec.Range.of(size, size));
    }

    private static void number(String path, String comment, double current, double min, double max, DoubleConsumer set) {
        // A float field's value as written in the code (0.3, not 0.30000001192).
        double shown = (float) current == current ? Double.parseDouble(Float.toString((float) current)) : current;
        ModConfigSpec.DoubleValue value = BUILDER.comment(comment).defineInRange(path, shown, min, max);
        APPLY.add(() -> set.accept(value.get()));
        RESET.add(() -> set.accept(current));
    }

    private static void intNumber(String path, String comment, int current, int min, int max, IntConsumer set) {
        ModConfigSpec.IntValue value = BUILDER.comment(comment).defineInRange(path, current, min, max);
        APPLY.add(() -> set.accept(value.get()));
        RESET.add(() -> set.accept(current));
    }
}
