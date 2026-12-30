package net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.EternalAeon;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathway;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.servant_of_concealment.ServantOfConcealment;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death.DeathPathway;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.duke_of_entropy.DukeOfEntropy;
import net.lukario.circleofinevitability.combat.Weighted;
import net.lukario.circleofinevitability.item.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Which mobs are Beyonders, how often, of which Pathway, of which Sequence, and how much stronger it makes them
 * (docs/BEYONDER_MOBS.md). Every number to rebalance is in this file. BeyonderMobs does the rest.
 *
 * A Rule is one kind of mob. Two are written below:
 *   HOSTILE  every hostile mob (anything that is an Enemy): 5% are Beyonders, Sequence 9 to 5.
 *   BOSS     the Wither, the Warden and the Ender Dragon: 50% are Beyonders, Sequence 4 to 0.
 * In each, the weight of a Sequence is how likely it is next to the others in that Rule (weight 60 against a total of
 * 100 = 60%). Stronger Sequences have smaller weights, so they are rarer.
 *
 * A custom mob later:
 *   - a hostile one (its class implements Enemy) is a HOSTILE Beyonder by itself, nothing to do;
 *   - to make it a boss, or give it its own odds, add a line to the static block at the bottom:
 *         register(ModEntities.MY_BOSS.get(), BOSS);
 *         register(ModEntities.MY_GHOUL.get(), Rule.chance(0.20).pathways("Justiciar")
 *                 .sequence(8, 70, 0.5, 0.3).sequence(7, 30, 1.0, 0.5));
 *   - to keep a hostile mob from ever being one: register(EntityTypes.SILVERFISH, Rule.NEVER);
 *   (register can also be called from anywhere else, any time before the mob spawns, e.g. in common setup.)
 */
public final class BeyonderMobRules {

    private BeyonderMobRules() {}

    // =========================
    // The Pathways mobs can have: every Pathway in SequenceCommands.PATHWAYS, each as likely as the next, so a new
    // Pathway spawns as mobs by itself once its name is there. To keep one out, add its name to NO_MOB_PATHWAYS.
    // (What a mob of it casts in a fight is its ...Mobs class, registered in MobAbilities. A Pathway without one still
    // spawns, carries its characteristic and can be grazed; it just fights with its claws.)
    // =========================
    public static final List<String> NO_MOB_PATHWAYS = List.of();

    public static final List<String> MOB_PATHWAYS = SequenceCommands.PATHWAYS.stream()
            .filter(pathway -> !NO_MOB_PATHWAYS.contains(pathway))
            .toList();

    // =========================
    // Every hostile mob
    //                                   Sequence  weight  extra health  extra damage   (0.5 = +50%)
    // =========================
    public static final Rule HOSTILE = Rule.chance(0.05)                           // 5% of hostile mobs
            .pathways(MOB_PATHWAYS)
            .sequence(9,        55,     1.25,         1.15)
            .sequence(8,        25,     1.50,         1.30)
            .sequence(7,        12,     2.00,         1.50)
            .sequence(6,         6,     2.50,         1.75)
            .sequence(5,         2,     3.00,         2.00);

    // =========================
    // Bosses: more likely to be Beyonders, and only they reach Sequence 4 and stronger.
    // Their health is already huge, so the extra is smaller.
    // =========================
    public static final Rule BOSS = Rule.chance(0.50)                              // 50% of bosses
            .pathways(MOB_PATHWAYS)
            .sequence(4,        55,     2.25,         3.15)
            .sequence(3,        25,     2.50,         3.30)
            .sequence(2,        12,     2.75,         3.50)
            .sequence(1,         6,     3.00,         3.75)
            .sequence(0,         2,     3.50,         4.00);

    // =========================
    // Pathways attract each other: a new Beyonder mob near a player with a Pathway often shares it
    // =========================

    /** How often (0.5 = half of them; 0 = never), and how far away that player may be, in blocks. */
    public static final double ATTRACTION_CHANCE = 0.5, ATTRACTION_RADIUS = 128;

    // =========================
    // Looks (BeyonderMobs)
    // =========================

    /** The name above its head ("Zombie (Justiciar, Sequence 7)"). False: no name is given at all. */
    public static boolean SHOW_NAME = true;
    /** True: the name shows always, like a player's. False: only when you look straight at the mob. */
    public static boolean NAME_ALWAYS_VISIBLE = true;
    /** The faint aura of its Pathway's color: a few motes this often (ticks; 0 = no aura). */
    public static int AURA_EVERY_TICKS = 10;
    /** How many motes each time. */
    public static int AURA_MOTES = 2;

    /** Mobs an ability called up (Marionette.summon: The Fallen, Zombie...) are never Beyonders and drop nothing. */
    public static boolean SUMMONS_NEVER = true;

    // =========================
    // A Pathway's Uniqueness (a tier VI sealed artifact, item/artifacts/): a Beyonder mob of that Pathway at one of the
    // strongest Sequences may drop it beside its characteristic, but only when a player kills it. Only bosses reach
    // Sequence 1 and 0 (BOSS), so this is the rarest drop there is. A new uniqueness: one line in UNIQUENESSES.
    // =========================

    /** Each Pathway's Uniqueness (the Pathway's name, as in SequenceCommands.PATHWAYS). Map.ofEntries: no limit. */
    public static final Map<String, Supplier<? extends Item>> UNIQUENESSES = Map.ofEntries(
            Map.entry("Red Priest", ModItems.RED_PRIEST),                     // the Red Priest, a war spear
            Map.entry(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.BlackEmperorPathway.PATHWAY,
                    ModItems.BLACK_EMPEROR),                                 // the Black Emperor, a crown (the Duke Of Entropy's until 2026-12-29)
            Map.entry(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessPathway.PATHWAY,
                    ModItems.UNLIT_ROAD),                                    // the Unlit Road, boots (the Servant Of Concealment's until 2026-12-30)
            Map.entry(EternalAeon.PATHWAY, ModItems.UNBROKEN_CIRCLE),  // the Unbroken Circle, a halo
            Map.entry(JusticiarPathway.PATHWAY, ModItems.JUSTICIAR),              // the Justiciar, a brass longsword
            Map.entry(DeathPathway.PATHWAY, ModItems.DEATH_LANTERN),          // the Death Lantern, a soul lantern
            Map.entry(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorPathway.PATHWAY,
                    ModItems.DOOR),                                          // the Key With No Door, a starlight key (the Planeswalker's until 2026-12-29)
            Map.entry("Fool", ModItems.FOOL),              // the Fool's Mask, a blank clown mask
            Map.entry(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man.HangedManPathway.PATHWAY,
                    ModItems.HANGED_MAN),                                    // the Hanged Man, a soul glove
            Map.entry(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.wheel_of_fortune.WheelOfFortunePathway.PATHWAY,
                    ModItems.WHEEL_OF_FORTUNE),                              // the Wheel of Fortune, a bone die
            Map.entry(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathway.PATHWAY,
                    ModItems.CHAOS_MIST),  // the Mist Sphere, glass and fog
            Map.entry(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLaw.PATHWAY,
                    ModItems.LAST_HOURGLASS),                                // the Last Hourglass, cracked glass and sand
            Map.entry(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdict.PATHWAY,
                    ModItems.FATE_SPINDLE));                                 // the Fate Spindle, shining threads and an eye

    /**
     * Uniquenesses of another Pathway, dropped by the bosses of Pathways near it, beside (not instead of) their own: the
     * Mist Sphere (the Chaos Mist Pathway's own, a Son of Chaos Pathway) also comes from Black
     * Emperor and Justiciar Sequence 0 and 1 bosses (luka 2026-12-21). Each one rolls by itself, at
     * BORROWED_DROP_CHANCE. A new one: one entry here per Pathway that may drop it.
     */
    public static final Map<String, List<Supplier<? extends Item>>> BORROWED_UNIQUENESSES = Map.ofEntries(
            Map.entry(DukeOfEntropy.PATHWAY, List.<Supplier<? extends Item>>of(ModItems.CHAOS_MIST)),
            Map.entry(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.BlackEmperorPathway.PATHWAY, List.<Supplier<? extends Item>>of(ModItems.CHAOS_MIST)),   // the Mist Sphere, glass and fog
            Map.entry(JusticiarPathway.PATHWAY, List.<Supplier<? extends Item>>of(ModItems.CHAOS_MIST)));

    /**
     * The chance a borrowed Uniqueness drops, by Sequence (index 0 is Sequence 0): half the Pathway's own (default), so
     * the boss's own Uniqueness stays the usual drop.
     */
    public static final double[] BORROWED_DROP_CHANCE = {0.5, 0.125};

    /** The chance a Beyonder mob of this Sequence drops a borrowed Uniqueness (0: never). */
    public static double borrowedDropChance(int sequence) {
        return sequence >= 0 && sequence < BORROWED_DROP_CHANCE.length ? BORROWED_DROP_CHANCE[sequence] : 0;
    }

    /** The borrowed Uniquenesses a Beyonder mob of this Pathway may drop beside its own (empty: none). */
    public static List<Item> borrowedUniquenessesOf(String pathway) {
        List<Supplier<? extends Item>> found = pathway == null ? null : BORROWED_UNIQUENESSES.get(pathway);
        if (found == null) return List.of();
        List<Item> items = new ArrayList<>();
        for (Supplier<? extends Item> item : found) if (item.get() != null) items.add(item.get());
        return items;
    }

    /** The chance it drops its Pathway's Uniqueness, by Sequence: index 0 is Sequence 0, 1 is Sequence 1. Weaker: never. */
    public static final double[] UNIQUENESS_DROP_CHANCE = {1.0, 0.25};

    /** The chance a Beyonder mob of this Sequence drops its Pathway's Uniqueness (0: never). */
    public static double uniquenessDropChance(int sequence) {
        return sequence >= 0 && sequence < UNIQUENESS_DROP_CHANCE.length ? UNIQUENESS_DROP_CHANCE[sequence] : 0;
    }

    /** The Uniqueness a Beyonder mob of this Pathway may drop, or null if the Pathway has none (yet). */
    public static Item uniquenessOf(String pathway) {
        Supplier<? extends Item> item = pathway == null ? null : UNIQUENESSES.get(pathway);
        return item == null ? null : item.get();
    }

    // =========================
    // Casting (MobCasting, MobSpirituality; which abilities: MobAbilities)
    // =========================

    /** False: Beyonder mobs never cast. */
    public static boolean MOBS_CAST = true;
    /** Its spirituality bar: this share of a player's of the same Sequence (Beyonder.maxSpirituality; 0.5 = half). */
    public static float SPIRITUALITY_SHARE = 0.5f;
    /** Spirituality it gets back: this share of a player's of the same Sequence (Beyonder.spiritualityRegenPerTick). */
    public static float REGEN_SHARE = 0.5f;
    /** It thinks about casting this often (ticks; 20 = once a second). */
    public static int THINK_EVERY = 20;
    /** Each time it thinks while in a fight, the chance it casts something (if it can). */
    public static double CAST_CHANCE = 0.35;
    /** After any cast, nothing else for this long (ticks), whatever the ability's own cooldown. */
    public static int CAST_PAUSE = 60;
    /** Every mob ability's own cooldown is multiplied by this (2 = mobs cast half as often). */
    public static float COOLDOWN_SCALE = 1.0f;
    /** A fight: its target is no further away than this (blocks). */
    public static double FIGHT_RANGE = 32.0;
    /** What its abilities deal to a player is multiplied by this (mob abilities use the player numbers, made for mobs). */
    public static float DAMAGE_TO_PLAYERS = 0.5f;
    /**
     * Its bar is never smaller than this many casts of the cheapest ability it knows (so a Sequence 9 or 8 mob, whose
     * share of a player's bar is tiny, can still cast now and then). 0 = no floor.
     */
    public static float SPIRITUALITY_FLOOR_CASTS = 2f;
    /** And a bar raised by that floor fills from empty in no more than this many ticks (1200 = a minute). */
    public static int FLOOR_REFILL_TICKS = 1200;
    /**
     * False: mobs' abilities never break, place or change blocks (the rest of each ability still happens). True: they
     * do, but only while the mobGriefing game rule is on (MobSpells.mayChangeBlocks).
     */
    public static boolean MOBS_CHANGE_BLOCKS = true;
    /** Mob abilities that call things up (summons, servants, beasts): how many of them one mob can have at once. */
    public static int MAX_SUMMONS = 4;

    // =========================
    // Which Rule a mob follows
    // =========================

    private static final Map<EntityType<?>, Rule> BY_TYPE = new HashMap<>();

    /** This kind of mob follows 'rule' (instead of HOSTILE, or at all if it is not hostile). Rule.NEVER: never one. */
    public static void register(EntityType<?> type, Rule rule) {
        BY_TYPE.put(type, rule);
    }

    /** The Rule for this mob: its own if one was registered, else HOSTILE for a hostile mob, else null (never). */
    public static Rule ruleFor(LivingEntity entity) {
        if (entity instanceof Player) return null;                          // players have their own Pathway
        Rule own = BY_TYPE.get(entity.getType());
        if (own != null) return own == Rule.NEVER ? null : own;
        return entity instanceof Enemy ? HOSTILE : null;
    }

    /** True for a mob that has the BOSS rule (or one of its own registered as a boss with register(type, BOSS)). */
    public static boolean isBossType(LivingEntity entity) {
        return BY_TYPE.get(entity.getType()) == BOSS;
    }

    static {
        register(EntityTypes.WITHER, BOSS);
        register(EntityTypes.WARDEN, BOSS);
        register(EntityTypes.ENDER_DRAGON, BOSS);
    }

    // =========================
    // Rule
    // =========================

    /**
     * One kind of mob's odds. Build it with Rule.chance(...).pathways(...).sequence(...)...; each sequence(...) line is
     * one Sequence it can be: its weight, and how much more health and damage it gets (0.5 = +50%, 0 = none).
     */
    public static final class Rule {

        /** Never a Beyonder (register a mob type with it to keep it out). */
        public static final Rule NEVER = new Rule(0);

        /** What one Sequence of this Rule gives: how likely it is, and the extra health and damage. */
        public record Tier(int sequence, int weight, double extraHealth, double extraDamage) {}

        private final double chance;
        private final List<String> pathways = new ArrayList<>();
        private final List<Tier> tiers = new ArrayList<>();

        private Rule(double chance) {
            this.chance = Math.max(0, Math.min(1, chance));
        }

        /** 0..1: how many of these mobs are Beyonders (0.05 = 5%). */
        public static Rule chance(double chance) {
            return new Rule(chance);
        }

        /** Which Pathways (each as likely as the next). */
        public Rule pathways(List<String> names) {
            pathways.addAll(names);
            return this;
        }

        public Rule pathways(String... names) {
            return pathways(List.of(names));
        }

        /** One Sequence it can be (see the class comment). Writing the same Sequence twice replaces it. */
        public Rule sequence(int sequence, int weight, double extraHealth, double extraDamage) {
            int clamped = Math.max(Beyonder.STRONGEST_SEQUENCE, Math.min(Beyonder.WEAKEST_SEQUENCE, sequence));
            tiers.removeIf(tier -> tier.sequence() == clamped);
            tiers.add(new Tier(clamped, Math.max(0, weight), extraHealth, extraDamage));
            return this;
        }

        public double chance() {
            return chance;
        }

        public List<String> pathways() {
            return List.copyOf(pathways);
        }

        public List<Tier> tiers() {
            return List.copyOf(tiers);
        }

        /** The Tier of that Sequence in this Rule, or null if this Rule has none for it. */
        public Tier tier(int sequence) {
            for (Tier tier : tiers) {
                if (tier.sequence() == sequence) return tier;
            }
            return null;
        }

        /** A random Pathway of this Rule, or null if it has none. */
        public String rollPathway(RandomSource random) {
            return pathways.isEmpty() ? null : pathways.get(random.nextInt(pathways.size()));
        }

        /** A random Sequence by the weights, or -1 if this Rule has none (or all weights are 0). */
        public int rollSequence(RandomSource random) {
            Tier tier = Weighted.pick(tiers, Tier::weight, random::nextInt);
            return tier == null ? -1 : tier.sequence();
        }
    }
}
