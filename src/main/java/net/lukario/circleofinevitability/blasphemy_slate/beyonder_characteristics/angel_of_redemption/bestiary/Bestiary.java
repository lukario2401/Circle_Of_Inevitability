package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.bestiary;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyterGrazing;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Casts;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Eternal Aeon Pathway's Bestiary (docs/pathways/angel_of_redemption/ANGEL_OF_REDEMPTION.md, "The Bestiary"): one declaration per
 * creature feeds both the Summoning Dance (a 25-second loan of its power) and Contracts (its power for good).
 *
 * To add a creature: one more Bestiary.creature(...) chain in the static block below, with its power written in
 * BestiaryPowers (or anywhere: it is any Creature.Cast). Reuse any SideEffect and ContractBurden, or add one there.
 * Every Beyonder mob is a creature too, without a line here: its spirit lends one of its own spells (beyonder(...)).
 */
public final class Bestiary {

    private static final Map<String, Creature> CREATURES = new LinkedHashMap<>();

    private Bestiary() {}

    /** Declares a creature of a vanilla kind (it answers for every mob of that kind). */
    public static Creature creature(EntityType<?> type, int status) {
        String key = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
        Creature creature = new Creature(key, type.getDescription().getString(), status, type);
        CREATURES.put(key, creature);
        return creature;
    }

    static {
        creature(EntityTypes.BAT, 9)
                .power("Echo Sense", 5, "Everything within 16 blocks glows through walls for 10 seconds.", BestiaryPowers::echoSense)
                .possession(SideEffect.DAYLIGHT_DAZZLES)
                .price(Price.blood(2))
                .burden(ContractBurden.NOCTURNAL);
        creature(EntityTypes.SPIDER, 9)
                .power("Wall Crawl", 5, "Climb any wall for 15 seconds.", BestiaryPowers::wallCrawl)
                .possession(SideEffect.HUNGRY)
                .price(Price.items(Items.SPIDER_EYE, 1).and(Price.blood(2)))
                .burden(ContractBurden.SKITTISH);
        creature(EntityTypes.SLIME, 9)
                .power("Elastic Body", 5, "For 20 seconds you take no fall damage: you bounce instead.", BestiaryPowers::elasticBody)
                .possession(SideEffect.SLUGGISH)
                .price(Price.items(Items.SLIME_BALL, 3))
                .burden(ContractBurden.STICKY);
        creature(EntityTypes.PHANTOM, 8)
                .power("Night Glide", 40, "Glide where you look for 15 seconds.", BestiaryPowers::nightGlide)
                .possession(SideEffect.SLOWED)
                .price(Price.items(Items.PHANTOM_MEMBRANE, 2).and(Price.blood(2)))
                .burden(ContractBurden.INSOMNIA);
        creature(EntityTypes.CREEPER, 8)
                .power("Self-Detonation", 60, "A blast around you: 8 damage to everything within 4 blocks, 1 to you.", BestiaryPowers::selfDetonation)
                .possession(SideEffect.NOTICED)
                .price(Price.items(Items.GUNPOWDER, 5))
                .burden(ContractBurden.SHORT_FUSE);
        creature(EntityTypes.ENDERMAN, 7)
                .power("Ender Step", 150, "Teleport up to 16 blocks where you look.", BestiaryPowers::enderStep)
                .possession(SideEffect.WATER_BURNS)
                .price(Price.items(Items.ENDER_PEARL, 2).and(Price.blood(3)))
                .burden(ContractBurden.WATER_SHY);
        creature(EntityTypes.BLAZE, 7)
                .power("Blaze Volley", 200, "Three fireballs where you look, 5 damage each, setting what they hit alight.", BestiaryPowers::blazeVolley)
                .possession(SideEffect.FIRE_BLOOD)
                .price(Price.items(Items.BLAZE_ROD, 3))
                .burden(ContractBurden.EMBER_HUNGER);
        creature(EntityTypes.GHAST, 7)
                .power("Weeping Fireball", 250, "One large fireball that bursts where it lands: 10 damage within 3 blocks.", BestiaryPowers::weepingFireball)
                .possession(SideEffect.SLOW_WHEN_HIT)
                .price(Price.items(Items.GHAST_TEAR, 1).and(Price.noLove()))
                .burden(ContractBurden.SORROW);
        creature(EntityTypes.WITCH, 7)
                .power("Hex Brew", 150, "Throw a random harmful splash potion.", BestiaryPowers::hexBrew)
                .possession(SideEffect.CACKLE)
                .price(Price.meat(13))
                .burden(ContractBurden.SHOW_OFF);
        creature(EntityTypes.BREEZE, 6)
                .power("Gale Leap", 600, "Launch 8 blocks up and forward with a burst that throws enemies within 4 blocks back.", BestiaryPowers::galeLeap)
                .possession(SideEffect.EXPOSED)
                .price(Price.items(Items.BREEZE_ROD, 4))
                .burden(ContractBurden.RESTLESS_WIND);
        creature(EntityTypes.EVOKER, 6)
                .power("Fang Line", 800, "A row of evoker fangs to the enemy you look at, up to 16 blocks.", BestiaryPowers::fangLine)
                .possession(SideEffect.VEX_TRAIL)
                .price(Price.items(Items.TOTEM_OF_UNDYING, 1))
                .burden(ContractBurden.SPIRITUALITY_DRAIN);
        creature(EntityTypes.WITHER_SKELETON, 6)
                .power("Withering Touch", 700, "For 10 seconds your melee hits wither what they strike (Wither II).", BestiaryPowers::witheringTouch)
                .possession(SideEffect.NO_REGEN)
                .price(Price.maxHearts(1))
                .burden(ContractBurden.BONE_DRY);
        creature(EntityTypes.ELDER_GUARDIAN, 5)
                .power("Ancient Curse", 2000, "A guardian beam at the enemy you look at: 8 damage and Mining Fatigue III for 30 seconds.", BestiaryPowers::ancientCurse)
                .possession(SideEffect.DRY_LAND)
                .price(Price.items(Items.HEART_OF_THE_SEA, 1))
                .burden(ContractBurden.LANDBOUND);
        creature(EntityTypes.WARDEN, 4)
                .power("Sonic Boom", 5000, "A sonic boom through walls and armor: 10 damage to everything in its line, growing with your Sequence.", BestiaryPowers::sonicBoom)
                .possession(SideEffect.DARKNESS)
                .price(Price.characteristic(5, null))
                .burden(ContractBurden.DEEP_LISTENS);
    }

    // =========================
    // Looking creatures up
    // =========================

    /** Every declared vanilla creature, in declaration order. */
    public static List<Creature> all() {
        return List.copyOf(CREATURES.values());
    }

    /** The creature this living thing is, or null if it is none: a declared kind, or any Beyonder mob. */
    public static Creature of(LivingEntity entity, RandomSource random) {
        if (BeyonderMobs.isBeyonder(entity)) {
            Creature spirit = beyonder(entity, random);
            if (spirit != null) return spirit;
        }
        return CREATURES.get(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString());
    }

    /** A creature by its key (as saved in a Contract), or null if it no longer exists. */
    public static Creature byKey(String key) {
        if (key.startsWith(BEYONDER)) {
            String[] parts = key.split("\\|", 4);
            if (parts.length < 4) return null;
            AbilityCatalog.Power spell = AbilityCatalog.all().get(parts[3]);
            if (spell == null) return null;
            int sequence;
            try { sequence = Integer.parseInt(parts[2]); } catch (NumberFormatException e) { return null; }
            return beyonderCreature(parts[1], sequence, spell, parts[1] + " spirit");
        }
        return CREATURES.get(key);
    }

    // =========================
    // Beyonder mobs
    // =========================

    static final String BEYONDER = "beyonder|";

    /** The spells a Beyonder mob's spirit can lend (its soul's abilities, as Grazing sees them). */
    public static List<AbilityCatalog.Power> spellsOf(LivingEntity mob) {
        Map<String, AbilityCatalog.Power> all = AbilityCatalog.all();
        List<AbilityCatalog.Power> spells = new ArrayList<>();
        for (String id : ProfanePresbyterGrazing.soulOf(mob).abilities()) {
            AbilityCatalog.Power power = all.get(id);
            if (power != null && power.cast().copyable()) spells.add(power);
        }
        return spells;
    }

    /** A Beyonder mob's spirit, lending one of its spells at random (null if it has none to lend). */
    public static Creature beyonder(LivingEntity mob, RandomSource random) {
        List<AbilityCatalog.Power> spells = spellsOf(mob);
        if (spells.isEmpty()) return null;
        return beyonder(mob, spells.get(random.nextInt(spells.size())));
    }

    /** A Beyonder mob's spirit lending this spell. */
    public static Creature beyonder(LivingEntity mob, AbilityCatalog.Power spell) {
        return beyonderCreature(Beyonders.pathwayOf(mob), Beyonders.sequenceOf(mob), spell, mob.getType().getDescription().getString());
    }

    private static Creature beyonderCreature(String pathway, int sequence, AbilityCatalog.Power spell, String name) {
        Casts.Cast cast = spell.cast();
        Creature creature = new Creature(BEYONDER + pathway + "|" + sequence + "|" + spell.id(),
                name + " (" + pathway + " " + sequence + ")", sequence, null);
        creature.power(spell.name(), -1, "One of its spells, as a Sequence " + sequence + " " + pathway + " casts it.",
                (player, sl, status) -> Beyonder.castAs(player, status, () -> Casts.recastPaid(player, cast, 1f)));
        creature.possession(SideEffect.MADNESS);
        creature.price(sequence >= 7 ? Price.blood(3) : sequence >= 5 ? Price.levels(10) : Price.characteristic(sequence, pathway));
        ContractBurden[] burdens = ContractBurden.values();
        creature.burden(burdens[Math.floorMod((pathway + spell.id()).hashCode(), burdens.length - 1)]);   // never Loveless
        return creature;
    }
}
