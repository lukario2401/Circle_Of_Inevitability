package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.red_priest;

import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityGuide.Gesture;

import java.util.ArrayList;
import java.util.List;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.red_priest.RedPriestPathway.*;
import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.*;

public final class RedPriestPathwayGuide {
    private static final String ICON = "ability_menus/";
    private static final String BLAST = " Damage falls linearly from center to rim. Knocks enemies back and burns them for 4s.";
    private static final String FUSE = " The fuse requires you to stay alive in the same dimension.";
    private static final String TRAP = "Set on solid ground within 16 blocks. Arms after 1s and expires after 60s. "
            + "When sprung, deals 40 damage and roots enemies within 1.5 blocks for 3s.";

    private RedPriestPathwayGuide() {}

    public static AbilityGuide guide() {
        List<Card> cards = new ArrayList<>();

        // Every key is a wheel: a plain press fires the last pick, sneaking opens the wheel to choose
        wheelKey(cards, "Hunt", RedPriestPathwayWheels.HUNT, 1, TRAP_SEQUENCE, "Traps, charges, poison and herbs, and the Provoker's taunts.");
        wheelKey(cards, "Pyromancy", RedPriestPathwayWheels.PYROMANCY, 2, RAVENS_SEQUENCE, "The Pyromaniac's fire: ravens, fireballs, a ring of fire, a spear of white fire.");
        wheelKey(cards, "Conspiracy", RedPriestPathwayWheels.CONSPIRACY, 3, FLAME_SEQUENCE, "The Conspirer's flame travel and tricks, and the Reaper's Cull.");
        wheelKey(cards, "Iron and Blood", RedPriestPathwayWheels.IRON, 4, GALV_SEQUENCE, "The Iron-blooded Knight: iron skin, a charge and iron blood.");
        wheelKey(cards, "War", RedPriestPathwayWheels.WAR, 5, FOG_SEQUENCE, "The War Bishop's fog and banner.");
        wheelKey(cards, "Weather", RedPriestPathwayWheels.WEATHER, 6, 2, "The Weather Warlock's storms.");
        wheelKey(cards, "Conquest", RedPriestPathwayWheels.CONQUEST, 7, 1, "The Red Priest's and the Red Priest's authority.");
        String[] sections = {"Hunt", "Pyromancy", "Conspiracy", "Iron", "War", "Weather", "Conquest"};
        for (int i = 0; i < RedPriestPathwayWheels.KEYS.length; i++) {
            for (var entry : RedPriestPathwayWheels.KEYS[i].entries()) {
                cards.add(Card.wheel(sections[i], i + 1, SNEAK_WHEEL, entry, entry.description(null), details(entry.key())));
            }
        }

        for (var combo : RedPriestPathwayCombos.ALL) {
            var copy = switch (combo.key()) {
                case RedPriestPathwayCombos.RAVEN_TRAP -> new Copy("filthy_monarch/flame_cage", "Spring a trap and unleash three fire ravens.",
                        TRAP + " Keep up to three Raven Traps in addition to your Hunter's Traps. Launch three ravens "
                                + "0.1s apart at visible prey within 12 blocks, prioritizing the triggering enemy. Each deals 10 and burns for 4s.");
                case RedPriestPathwayCombos.ASHEN_BASTION -> new Copy("hand_of_god/dawn_armor", "Shelter allies under a dome of ash.",
                        "Stand on solid ground. The 5-block dome lasts 6s, stops incoming hostile or ownerless projectiles "
                                + "and wards you and allies inside against new harmful effects. Enemies can walk through.");
                case "conqueror_executioners_challenge" -> new Copy("nature_walker/reap", "Provoke your prey, then strike with Cull.",
                        "Use Cull's targeting within 20 blocks. Apply Provocation for 10s, then root for 0.8s and add a Cull mark. "
                                + "Deal 45 per mark before the 25% vulnerability. At 30% health or less, use Cull's execute damage "
                                + "(10× max health + 1,000). Survivors get Wither II for 5s.");
                case "conqueror_iron_quake" -> new Copy("nature_walker/earthquake", "Send a shockwave outward along the ground.",
                        "Cast while grounded. The wave reaches 8 blocks in 0.6s, catching enemies within 2 blocks vertically. "
                                + "Deal 70 once to each enemy, knock them back and apply Slowness II for 3s.");
                default -> throw new IllegalStateException("Missing Red Priest guide entry for " + combo.key());
            };
            cards.add(Card.combo("Combos", combo, ICON + copy.icon(), copy.summary(), copy.details()));
        }
        cards.add(new Card("Combos", "Five-hit Melee Chain", ICON + "filthy_monarch/sword_of_lava",
                "Chain melee attacks to cycle through five slash effects.",
                "Attack living targets with at least 80% attack strength. Cross-cut, ground rend, sweep, cleave and ring "
                        + "play in order, using ordinary melee damage. A gap longer than 2s resets the chain.",
                9, 0, 0, ATTACK, 0, 0));
        return new AbilityGuide(PATHWAY, cards);
    }

    private record Copy(String icon, String summary, String details) {}

    private static final String WHEEL_RULE = " No cooldowns: you pay only the entry's cost.";

    private static void wheelKey(List<Card> cards, String name, net.lukario.circleofinevitability.menu.AbilityWheel wheel, int key,
                                 int sequence, String summary) {
        String icon = wheel.entries().getFirst().icon();
        cards.add(new Card("Abilities", name, icon, "Fire your last " + name + " pick.",
                "Fire your last pick from this wheel without opening it. With no pick yet, the wheel opens.",
                sequence, Card.VARIABLE_COST, 0, PRESS, key, 0));
        cards.add(new Card("Sneak", name + " Wheel", icon, summary,
                wheel.entries().size() + " entries. Opening is free; pay the picked entry's cost." + WHEEL_RULE,
                sequence, 0, 0, SNEAK, key, 0));
    }

    /** The numbers of a wheel entry (its summary is its hover text). A new entry with no line here still gets a card. */
    static String details(String key) {
        return switch (key) {
            case "hunters_trap" -> TRAP + " A fourth replaces your oldest Hunter's Trap.";
            case "explosive_charge" -> "Aim at solid ground within 16 blocks. After 2s, blast a 4-block radius for 48–24 damage." + BLAST + FUSE;
            case "poisoned_edge" -> "Lasts " + RedPriestPathwayHunt.POISON_HITS[9] + " hits at Seq 9, up to " + RedPriestPathwayHunt.POISON_HITS[0]
                    + " at Seq 0, or " + AbilityGuide.seconds(RedPriestPathwayHunt.POISON_LASTS) + "s. Each hit: Poison (I at Seq 9-8, II at 7-5, III at 4-2, IV at 1-0) for "
                    + AbilityGuide.seconds(RedPriestPathwayHunt.POISON_TICKS) + "s, Slowness I, and +" + b(RedPriestPathwayHunt.POISON_EXTRA[9]) + " to +"
                    + b(RedPriestPathwayHunt.POISON_EXTRA[0]) + " damage. From Seq 5 it also withers.";
            case "field_dressing" -> "Heals " + pct(RedPriestPathwayHunt.DRESSING_SHARE[9]) + " of your max health at Seq 9, 5% more each Sequence, "
                    + pct(RedPriestPathwayHunt.DRESSING_SHARE[0]) + " at Seq 0 (at least " + b(RedPriestPathwayHunt.DRESSING_LEAST) + "). Removes Poison, Wither and bleeding. "
                    + "Seq 7: Regeneration for " + AbilityGuide.seconds(RedPriestPathwayHunt.DRESSING_REGEN_TICKS) + "s. Seq 4: puts out fire. Seq 3: allies within "
                    + b(RedPriestPathwayHunt.DRESSING_ALLY_RANGE) + " blocks are healed for half as much.";
            case "provocation" -> "Aim within 24 blocks. The target takes 25% more damage for 10s. Mobs also turn on you. "
                    + "Players take the vulnerability. Recasting refreshes it.";
            case "repugnant_aura" -> "Requires at least two enemy mobs within 10 blocks. Up to the nearest 12 fight one another for 10s. "
                    + "Marionettes are excluded. With too few targets you spend nothing.";
            case "fire_ravens" -> "Six ravens launch 0.1s apart at visible enemies within 24 blocks, nearest first. "
                    + "Each hunts for up to 4s, deals 10 damage on contact and burns its victim for 4s.";
            case "dash" -> "Launch along your look; protects your next landing for up to 3s. The fire trail is cosmetic.";
            case "fireball" -> "1.4 blocks/tick. At the first enemy, block or end of its 48-block range, "
                    + "blast a 3.5-block radius for 40–20 damage." + BLAST;
            case "compressed_fireball" -> "First press starts compressing (and pays); the second press throws it for free. Full after "
                    + AbilityGuide.seconds(RedPriestPathwayPyromancy.COMPRESS_FULL) + "s; after " + AbilityGuide.seconds(RedPriestPathwayPyromancy.COMPRESS_MOST)
                    + "s it throws itself. Blast radius " + b(RedPriestPathwayPyromancy.COMPRESS_RADIUS_LEAST) + "–" + b(RedPriestPathwayPyromancy.COMPRESS_RADIUS_MOST)
                    + " blocks, damage " + b(RedPriestPathwayPyromancy.COMPRESS_DAMAGE_LEAST) + "–" + b(RedPriestPathwayPyromancy.COMPRESS_DAMAGE_MOST) + "." + BLAST;
            case "fire_infusion" -> "For " + AbilityGuide.seconds(RedPriestPathwayPyromancy.INFUSION_TICKS) + "s each melee hit adds a flame (up to "
                    + RedPriestPathwayPyromancy.INFUSION_MOST + " per enemy). The second press, free, sets off every infused enemy within "
                    + b(RedPriestPathwayPyromancy.INFUSION_REACH) + " blocks for " + b(RedPriestPathwayPyromancy.INFUSION_PER_FLAME)
                    + " per flame. Left alone, they go off when the time is up.";
            case "wall_of_fire" -> "Around the enemy you aim at (or the ground) within " + b(RedPriestPathwayPyromancy.WALL_RANGE) + " blocks: a ring "
                    + b(RedPriestPathwayPyromancy.WALL_RADIUS) + " blocks wide for " + AbilityGuide.seconds(RedPriestPathwayPyromancy.WALL_TICKS)
                    + "s. Enemies at its rim take " + b(RedPriestPathwayPyromancy.WALL_DAMAGE) + " every 0.2s, burn, and are thrown back to the side they came from.";
            case "blazing_spear" -> b(RedPriestPathwayPyromancy.SPEAR_DAMAGE) + " damage, then rooted for " + AbilityGuide.seconds(RedPriestPathwayPyromancy.SPEAR_PIN_TICKS)
                    + "s and " + RedPriestPathwayPyromancy.SPEAR_INNER_BURSTS + " inner bursts of " + b(RedPriestPathwayPyromancy.SPEAR_INNER_DAMAGE) + ". Range "
                    + b(RedPriestPathwayPyromancy.SPEAR_RANGE) + " blocks.";
            case "giant_fireball" -> "Flies " + b(RedPriestPathwayPyromancy.GIANT_SPEED) + " blocks/tick up to " + b(RedPriestPathwayPyromancy.GIANT_RANGE)
                    + " blocks. Blast radius " + b(RedPriestPathwayPyromancy.GIANT_RADIUS) + ", " + b(RedPriestPathwayPyromancy.GIANT_DAMAGE) + " damage in the middle." + BLAST;
            case "fire_enchant" -> RedPriestPathwayPyromancy.ENCHANT_HITS + " hits or " + AbilityGuide.seconds(RedPriestPathwayPyromancy.ENCHANT_TICKS)
                    + "s. Each hit +" + b(RedPriestPathwayPyromancy.ENCHANT_EXTRA) + " damage and 4s of fire; the undead and spirits take +"
                    + b(RedPriestPathwayPyromancy.ENCHANT_SPIRIT_EXTRA) + ".";
            case "flame_bomb" -> "Sticks to the first enemy or block. After " + AbilityGuide.seconds(RedPriestPathwayPyromancy.BOMB_FUSE) + "s it blasts "
                    + b(RedPriestPathwayPyromancy.BOMB_RADIUS) + " blocks for " + b(RedPriestPathwayPyromancy.BOMB_DAMAGE) + "." + BLAST;
            case "flame_transformation" -> "Fly at 1.2 blocks/tick, turning up to 15°/tick. Stop on collision, root or sneak. "
                    + "Enemy impact deals 30. Departure and arrival each blast for 16–8 damage within 2.5 blocks."
                    + " From 0–100% digestion, range grows linearly: Seq 6, 10–120 blocks. Seq 5, 120–360. "
                    + "Seq 4, 360–3,600. Seq 3–0 have unlimited range.";
            case "misdirection" -> "Concealment and Speed III for 5s. After 2s the double blasts a 3.5-block radius for 36–18 damage." + BLAST + FUSE;
            case "cull" -> "Aim within 20 blocks (or the nearest visible enemy within 30°). Root for 0.8s, then add one of your marks. Deal "
                    + b(CULL_DAMAGE * CULL_WHEEL_MULTIPLIER) + " per mark. At 30% health or less, it kills outright (more on a found weak point: see Weakness Investigation). "
                    + "Survivors get Wither II for 5s.";
            case "flame_parry" -> "The guard is up for " + AbilityGuide.seconds(RedPriestPathwayConspiracy.PARRY_TICKS) + "s and catches one melee hit or shot. "
                    + "An attacker within " + b(RedPriestPathwayConspiracy.PARRY_REACH) + " blocks takes " + b(RedPriestPathwayConspiracy.PARRY_COUNTER)
                    + ", is set on fire and is thrown back.";
            case "weakness_investigation" -> "Aim within " + b(RedPriestPathwayConspiracy.WEAK_RANGE) + " blocks. Your damage to it rises by "
                    + seqTable(RedPriestPathwayConspiracy.WEAK_BONUS, true) + "; it lasts " + seqTable(RedPriestPathwayConspiracy.WEAK_SECONDS) + "s. "
                    + "Seq 6-4 read one enemy, Seq 3 three, Seq 2-0 every enemy in sight. Cull kills it outright under "
                    + seqTable(RedPriestPathwayConspiracy.WEAK_EXECUTE, true) + " health.";
            case "splitting_fireball" -> "Flies up to " + b(RedPriestPathwayConspiracy.SPLIT_RANGE) + " blocks, then splits into "
                    + seqTable(RedPriestPathwayConspiracy.SPLIT_SHARDS) + " shards. Each flies at a different enemy within "
                    + b(RedPriestPathwayConspiracy.SPLIT_REACH) + " blocks for " + b(RedPriestPathwayConspiracy.SHARD_DAMAGE) + " and fire; spare shards burst on the ground.";
            case "remote_bombardment" -> "Reach " + seqTable(RedPriestPathwayIron.BOMBARD_RANGE) + " blocks. After "
                    + AbilityGuide.seconds(RedPriestPathwayIron.BOMBARD_WARNING) + "s, a " + b(RedPriestPathwayIron.BOMBARD_RADIUS) + "-block blast of "
                    + b(RedPriestPathwayIron.BOMBARD_DAMAGE) + "." + BLAST;
            case "flame_sword" -> "Rings at " + b(RedPriestPathwayIron.SWORD_RINGS[0]) + ", " + b(RedPriestPathwayIron.SWORD_RINGS[1]) + ", "
                    + b(RedPriestPathwayIron.SWORD_RINGS[2]) + " and " + b(RedPriestPathwayIron.SWORD_RINGS[3]) + " blocks, "
                    + AbilityGuide.seconds(RedPriestPathwayIron.SWORD_RING_EVERY) + "s apart. Each enemy is hit once for "
                    + b(RedPriestPathwayIron.SWORD_DAMAGE) + ", set on fire and thrown out.";
            case "sacrifice_of_war" -> "Costs " + RedPriestPathwayWar.SACRIFICE_LEVELS + " experience levels (none in creative). For "
                    + AbilityGuide.seconds(RedPriestPathwayWar.SACRIFICE_TICKS) + "s: Strength II and Resistance I; allies within "
                    + b(RedPriestPathwayWar.SACRIFICE_ALLY_RANGE) + " blocks get Strength I and Speed I; the Weather wheel (Seq 2) opens. Once every "
                    + RedPriestPathwayWar.SACRIFICE_WAIT / 1200 + " minutes.";
            case "galvanization" -> "For 20s, gain Strength II and Fire Resistance. Take 50% less damage. A direct living attacker "
                    + "within 6 blocks takes 30% of the blow. Recast to remove the mantle for free.";
            case "iron_charge" -> "Charge for 8 ticks at 1.8 blocks/tick. Deal 80 once to each enemy within 1.8 blocks and knock them away.";
            case "iron_blood" -> "Heals a third of your max health and puts out fire. Works even when other healing is stopped.";
            case "fog_of_war" -> "A 16-block field for 20s. Mobs see only 4 blocks. Enemies gain Slowness I, Weakness I and 25% vulnerability. "
                    + "You gain Speed I inside. Recast to lift it for free.";
            case "war_banner" -> "One banner for 30s. Within 10 blocks you and allies gain Strength II, Resistance I and Regeneration I; "
                    + "enemies get Weakness II. A new banner replaces yours.";
            case "storm_of_war" -> "Within " + b(RedPriestPathwayHigher.STORM_RANGE) + " blocks; a " + b(RedPriestPathwayHigher.STORM_RADIUS) + "-block storm. "
                    + RedPriestPathwayHigher.STORM_BOLTS + " lightning strikes of " + b(RedPriestPathwayHigher.STORM_BOLT_DAMAGE) + ", then a gale of "
                    + b(RedPriestPathwayHigher.STORM_GALE_DAMAGE) + ".";
            case "hailstorm" -> "Within " + b(RedPriestPathwayHigher.HAIL_RANGE) + " blocks; a " + b(RedPriestPathwayHigher.HAIL_RADIUS) + "-block storm, "
                    + RedPriestPathwayHigher.HAIL_WAVES + " waves of " + b(RedPriestPathwayHigher.HAIL_DAMAGE) + " every " + AbilityGuide.seconds(RedPriestPathwayHigher.HAIL_EVERY) + "s.";
            case "war_cyclone" -> "Within " + b(RedPriestPathwayHigher.CYCLONE_RANGE) + " blocks; " + b(RedPriestPathwayHigher.CYCLONE_RADIUS) + " blocks wide for "
                    + AbilityGuide.seconds(RedPriestPathwayHigher.CYCLONE_TICKS) + "s, " + b(RedPriestPathwayHigher.CYCLONE_GRIND) + " a pull, "
                    + b(RedPriestPathwayHigher.CYCLONE_FLING) + " when flung.";
            case "conquest" -> "Enemies in sight within " + b(RedPriestPathwayHigher.CONQUEST_RANGE) + " blocks kneel " + AbilityGuide.seconds(RedPriestPathwayHigher.CONQUEST_KNEEL_TICKS)
                    + "s and lose " + pct(RedPriestPathwayHigher.CONQUEST_SHARE) + " (a boss " + pct(RedPriestPathwayHigher.CONQUEST_BOSS_SHARE) + "). Up to "
                    + RedPriestPathwayHigher.CONQUEST_MOST + " mobs under " + pct(RedPriestPathwayHigher.CONQUEST_BREAKS_BELOW) + " serve you.";
            case "banner_of_conquest" -> RedPriestPathwayHigher.BANNER_SECONDS + "s, " + b(RedPriestPathwayHigher.BANNER_RADIUS) + " blocks round the banner.";
            case "subjugation" -> "Within " + b(RedPriestPathwayHigher.SUBJUGATE_RANGE) + " blocks: " + pct(RedPriestPathwayHigher.SUBJUGATE_SHARE) + " of its health ("
                    + pct(RedPriestPathwayHigher.SUBJUGATE_BOSS_SHARE) + " for a boss). Up to " + RedPriestPathwayHigher.SUBJUGATE_MOST + " servants.";
            case "crimson_dominion" -> RedPriestPathwayHigher.DOMINION_SPEARS + " spears of " + b(RedPriestPathwayHigher.DOMINION_SPEAR_DAMAGE) + " within "
                    + b(RedPriestPathwayHigher.DOMINION_RADIUS) + " blocks, and " + RedPriestPathwayHigher.DOMINION_LEGION + " shadow soldiers for "
                    + AbilityGuide.seconds(RedPriestPathwayHigher.DOMINION_LEGION_TICKS) + "s.";
            case "spear_of_judgement" -> b(RedPriestPathwayHigher.JUDGEMENT_DAMAGE) + " to everything on a " + b(RedPriestPathwayHigher.JUDGEMENT_RANGE)
                    + "-block line, then a " + b(RedPriestPathwayHigher.JUDGEMENT_BURST) + "-block burst of " + b(RedPriestPathwayHigher.JUDGEMENT_BURST_DAMAGE) + ".";
            case "endless_war" -> AbilityGuide.seconds(RedPriestPathwayHigher.ENDLESS_WAR_TICKS) + "s, up to " + RedPriestPathwayHigher.ENDLESS_WAR_MOST
                    + " soldiers, each for " + AbilityGuide.seconds(RedPriestPathwayHigher.ENDLESS_WAR_SOLDIER_TICKS) + "s.";
            case "lightning_tree" -> "Within " + b(RedPriestPathwayWeather.TREE_RANGE) + " blocks. The trunk deals " + b(RedPriestPathwayWeather.TREE_TRUNK_DAMAGE)
                    + " within " + b(RedPriestPathwayWeather.TREE_TRUNK_RADIUS) + " blocks; up to " + RedPriestPathwayWeather.TREE_BRANCHES + " branches deal "
                    + b(RedPriestPathwayWeather.TREE_BRANCH_DAMAGE) + " to enemies within " + b(RedPriestPathwayWeather.TREE_REACH) + " blocks and stun them briefly.";
            case "meteor_shower" -> "Within " + b(RedPriestPathwayWeather.METEOR_RANGE) + " blocks; " + RedPriestPathwayWeather.METEORS + " meteors over "
                    + AbilityGuide.seconds(RedPriestPathwayWeather.METEORS * RedPriestPathwayWeather.METEOR_EVERY) + "s on a " + b(RedPriestPathwayWeather.METEOR_AREA)
                    + "-block area, every other one at an enemy. Each blasts " + b(RedPriestPathwayWeather.METEOR_RADIUS) + " blocks for "
                    + b(RedPriestPathwayWeather.METEOR_DAMAGE) + "." + BLAST;
            case "tidal_hurricane" -> "A wave " + b(RedPriestPathwayWeather.TIDE_HALF_WIDTH * 2) + " blocks wide rolls " + b(RedPriestPathwayWeather.TIDE_LENGTH)
                    + " blocks. Each enemy takes " + b(RedPriestPathwayWeather.TIDE_DAMAGE) + " once, is put out, slowed (Slowness II, "
                    + AbilityGuide.seconds(RedPriestPathwayWeather.TIDE_SLOW_TICKS) + "s) and carried along.";
            case "puppets_into_soldiers" -> "Up to " + RedPriestPathwayConquest.PUPPETS_MOST + " items within " + b(RedPriestPathwayConquest.PUPPETS_REACH)
                    + " blocks become loyal shadow soldiers for " + AbilityGuide.seconds(RedPriestPathwayConquest.PUPPETS_TICKS)
                    + "s (netherite: Warlord, iron, gold, copper and diamond: Centurion, anything else: Legionary). With fewer than "
                    + RedPriestPathwayConquest.PUPPETS_LEAST + ", earth puppets make up the rest.";
            case "spear_of_destruction" -> b(RedPriestPathwayConquest.DESTRUCTION_DAMAGE) + " to the enemy hit, then a "
                    + b(RedPriestPathwayConquest.DESTRUCTION_RADIUS) + "-block blast of " + b(RedPriestPathwayConquest.DESTRUCTION_BLAST)
                    + ". On a weak point found with Weakness Investigation it kills outright (a boss takes "
                    + b(RedPriestPathwayConquest.DESTRUCTION_BOSS_WEAK) + " times the damage)." + BLAST;
            case "heaven_piercing_sword" -> "Within " + b(RedPriestPathwayConquest.HEAVEN_RANGE) + " blocks. After "
                    + AbilityGuide.seconds(RedPriestPathwayConquest.HEAVEN_VORTEX + RedPriestPathwayConquest.HEAVEN_FALL) + "s: "
                    + b(RedPriestPathwayConquest.HEAVEN_DAMAGE) + " within " + b(RedPriestPathwayConquest.HEAVEN_INNER) + " blocks, "
                    + b(RedPriestPathwayConquest.HEAVEN_EDGE_DAMAGE) + " out to " + b(RedPriestPathwayConquest.HEAVEN_OUTER) + ", set on fire and thrown back.";
            case "self_sacrifice" -> "Costs " + pct(RedPriestPathwayConquest.SELF_BLOOD) + " of your current health. For "
                    + AbilityGuide.seconds(RedPriestPathwayConquest.SELF_TICKS) + "s: +" + pct(RedPriestPathwayConquest.SELF_DAMAGE - 1f)
                    + " damage, Strength IV, Resistance II, Speed II, Fire Resistance. Then Weakness II and Slowness II for "
                    + AbilityGuide.seconds(RedPriestPathwayConquest.SELF_SPENT_TICKS) + "s. Once every " + RedPriestPathwayConquest.SELF_WAIT / 1200 + " minutes.";
            case "conquer_the_sealed" -> "You and allies within " + b(RedPriestPathwayConquest.SEALED_ALLY_RANGE)
                    + " blocks who carry a sealed artifact: no artifact downsides for " + AbilityGuide.seconds(RedPriestPathwayConquest.SEALED_TICKS)
                    + "s. Corruption and the powers work as usual.";
            default -> "";
        };
    }

    private static String b(double value) {
        return value == Math.rint(value) ? Long.toString(Math.round(value)) : Double.toString(value);
    }

    /** "Seq 6: 20%, 5: 25%, ... 0: 80%" for the Sequences an array fills (non-zero), strongest last. */
    private static String seqTable(float[] bySequence, boolean percent) {
        StringBuilder out = new StringBuilder();
        for (int s = bySequence.length - 1; s >= 0; s--) {
            if (bySequence[s] == 0f) continue;
            out.append(out.isEmpty() ? "Seq " : ", ").append(s).append(": ").append(percent ? pct(bySequence[s]) : b(bySequence[s]));
        }
        return out.toString();
    }

    private static String seqTable(int[] bySequence) {
        float[] f = new float[bySequence.length];
        for (int i = 0; i < f.length; i++) f[i] = bySequence[i];
        return seqTable(f, false);
    }

    private static String pct(float share) {
        return Math.round(share * 100f) + "%";
    }

}
