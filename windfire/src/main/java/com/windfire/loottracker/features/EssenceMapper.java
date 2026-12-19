package com.windfire.loottracker.features;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public class EssenceMapper {
    private static final Pattern TIER_SUFFIX =
            Pattern.compile("\\s+(I{1,3}|IV|VI{0,3}|IX|X)$", Pattern.CASE_INSENSITIVE);

    private final Map<String, String> normToKey = new HashMap<>();

    private final Map<String, List<String>> poolByKey = new LinkedHashMap<>();

    public EssenceMapper() {
        loadBuiltIn();
    }

    public String getKeyForEssence(String rawName) {
        return normToKey.get(normalise(rawName));
    }

    public List<String> getPoolForKey(String keyType) {
        return Collections.unmodifiableList(
                poolByKey.getOrDefault(keyType, Collections.emptyList()));
    }

    private void loadBuiltIn() {
        add(KeyTypes.TEMPEST,
                "Curse Of Living Flames", "Explosive Webbing", "Vampire Strike",
                "Fertile Strike", "Groundbreak Crit", "Fairy Barrier", "Web Eater",
                "Gravity Resistance", "Blood Walker", "Ghost Block", "Poseidon Block",
                "Railgun", "Mass Levitation", "Swap Gate", "Entangling Roots",
                "Living Wings", "Condensed Lightning"
        );

        add(KeyTypes.PARADOX,
                "Cake On Kill", "Repeating Arrow", "Fang Strike", "Slayer Of The Blind",
                "Absorption On Teleport", "Ice Pedestal", "Rain Healing", "Back Claymore",
                "Nausea Immunity", "Weakness Resistance", "Proximity Blind",
                "Slow Resistance", "Photosynthesis", "Heal On Teleport",
                "Fatigue Resistance", "Skeleton On Teleport", "Curse Of Fangs",
                "Force Field", "Goatfather", "Lava Eater", "Spontaneous Combustion"
        );

        add(KeyTypes.DIMENSIONAL,
                "Arrow Strike", "Fatal Strike", "Ice Coffin Strike", "Soul Break",
                "Healthy Strike", "Untouchable", "Reflect On Melee Block", "Shadowmeld",
                "Heightened Senses", "Stability Field",
                "Decreased Infinity Block Cooldown", "Frost Armor",
                "Increased Infinity Blocks Placed", "Static Field", "Life Swap",
                "Summon Dimension Anomaly", "Water Eater", "Ender Pearl Dispenser",
                "Ender Pearl Dispencer",
                "Mass Polymorph"
        );

        add(KeyTypes.INFERNO,
                "Aquatic Explosion", "Death Claw Critical", "High Gravity Critical",
                "Magma Critical", "Water Shot", "Darkseed Explosion",
                "Volcanic Explosion", "Flower Healing", "Backstab Resistance",
                "Explosion Resistance", "Headshot Resistance", "Poison Resistance",
                "Wither Resistance", "Meteor Storm", "Soul Chain", "Gravity Well",
                "Sonic Slash", "Flower Field", "Summon Woods", "Parrot Form",
                "Deep Freeze"
        );

        add(KeyTypes.ORIGIN,
                "Backtrack", "Cooldown Reduction on Crit", "Dimension Lock",
                "Dye Pack Armor", "Ender Displacement", "Eye of Zeus", "Flame Eater",
                "Frosty Sprites", "Grug Stomp", "Ice Cube", "Immortal Technique",
                "Invisibility Cloak", "Limp String Curse", "Nature Spikes",
                "Parry Projectile", "Reflect Projectiles on Block", "Solar Winds",
                "Soul Backtracer", "Wing Eater"
        );

        add(KeyTypes.CHAOS,
                "Nausea", "Blind", "Wither", "Poison", "Slow", "Bind", "Cripple",
                "Feed Blocker", "Marker", "Magic Disrupt", "Starve", "Reduce Heal",
                "Life Steal", "Bloodlust", "Mounted Damage", "Lightning Strike",
                "Freezing Strike", "Recover Undead Strike", "Recover Shadow Strike",
                "Backstab", "Sage Slayer", "Critical Plus", "Elder Branch",
                "Satan Sweep", "Instant Mining", "Increased Melee Damage",
                "Increased Lightning Damage", "Increased Magic Damage",
                "Increased Arrow Damage",
                "Arrow Damage",
                "Chaos Curse", "Levitation Shot", "Frost Arrow", "Love Strike",
                "Sticky Explosive",
                "Headshot",
                "Lava Shot", "Spectre Shot", "Santa Rage", "Molotov",
                "Crouching Web Shot", "Rabbit Shot", "Falken",
                "Heart Extractor",
                "Decapitation",
                "Decapication",
                "Unholy Strength", "Chain Shot", "Death Absorption",
                "Regeneration", "Jump", "Speed", "Strength", "Damage Resistance",
                "Haste", "Absorption", "Water Breathing", "Night Vision",
                "Blindness Immunity", "Knockback Immunity",
                "Anti Mage",
                "Anti-Mage",
                "Sacred Absorption", "Sacred Regen", "Sacred Strength",
                "Grass Nourishment", "Exp Gain Boost",
                "Increased Heal Power", "Increased Potion Duration",
                "Improved Heal & Harm Potions",
                "Increased Heal & Harm Potion",
                "Fast Potion Recharge",
                "Increase Dagger Replenish",
                "Increased Dagger Replenish",
                "Increased Throw Damage",
                "Increased Max Daggers",
                "Increased Maximum Daggers",
                "Increased Summon Damage",
                "Increased Max Bees",
                "Increased Maximum Bees",
                "Increased Bee Aggression",
                "Nature Free Cast",
                "Bite Back", "Spongebob", "Heal On Shield Block", "Lava Walker",
                "Ice Growth", "Blood Soup",
                "Baby Horde",
                "Rabid Rabbits",
                "Rabbid Rabbits",
                "Blood Heal", "Web Spinner", "Polymorph", "Centipede", "Bone Path",
                "Ignoble Steed", "Water Ball", "Ice Shinto", "Ninja Foxes",
                "Fire Blast", "Vexers", "Elder Phantom", "Dragon Switch",
                "Fire Hand", "Ice Bomb", "Skeleton Horse", "Fire Soulmass",
                "Aegis", "Ghast Chan", "Fire Spiral", "Flame Aegis",
                "Shadow Fangs", "Dragon Fireball", "Telekinesis", "Mana Spirit",
                "Honey Cannon", "Flying Turtle", "Skeleton Assassin", "War Bees",
                "Ice Prison", "Icengard", "Levitation", "Ball Lightning",
                "Multiflame", "Bone Spirit", "Invisible Sneak", "Night Goggles",
                "Jump Rod", "Shoot Web", "Teleport", "Blizzard", "Ice Domain",
                "Lava Shotgun", "Shadow Swarm", "Magma Orb",
                "Rage Of Zeus", "Rage of Zeus",
                "Woofers", "Web Step", "Black Hole", "Snowmage", "Shadow Form",
                "Nature Heal", "Flying Panda",
                "Brown Flying Panda",
                "Flying Brown Panda",
                "Lava Bolt", "Dragon Leap", "Grug Charge", "Blood Drain",
                "Blessed Snow", "Dimension Steed", "Morbin Time",
                "Escape Skeleton", "Giant Snowball", "Exploding Chickens",
                "Fire Soul", "Increased Fire Recharge",
                "Ice Soul", "Nature Soul", "Increased Elemental Recharge",
                "Shadow Soul", "Blood Soul", "Fast Blood Recharge",
                "Blood Ground Siphon", "Undead Soul", "Orc Soul", "Dragon Soul",
                "Increased Dark Recharge", "Increased Dragon Recharge",
                "Beast Soul", "Dimension Soul",
                "Ice Path", "Shadow Saw", "Skeleton Archer", "Curse Skull",
                "Zombie Horse", "Bat Blink",
                "Sneak Fortification",
                "Sneak Fortitication",
                "Tornado", "Quickstep", "Dragon Spawn",
                "Teleport Behind", "Vanishing Teleport",
                "Safe Teleport",
                "Increased Velocity",
                "Berry Bush", "Puchita",
                "Fire Shotgun",
                "Sneak Fortification"
        );
    }

    private void add(String keyType, String... baseNames) {
        List<String> pool = poolByKey.computeIfAbsent(keyType, k -> new ArrayList<>());
        for (String name : baseNames) {
            String norm = normalise(name);
            if (normToKey.putIfAbsent(norm, keyType) == null) {
                pool.add(name);
            } else {
                normToKey.put(norm, keyType);
            }
        }
    }

    public String normalise(String raw) {
        if (raw == null) return "";
        String s = raw.trim();
        if (s.startsWith("Essence of ")) s = s.substring(11);
        s = TIER_SUFFIX.matcher(s).replaceAll("");
        return s.replace("-", " ").replaceAll("\\s+", " ").trim().toLowerCase();
    }
}
