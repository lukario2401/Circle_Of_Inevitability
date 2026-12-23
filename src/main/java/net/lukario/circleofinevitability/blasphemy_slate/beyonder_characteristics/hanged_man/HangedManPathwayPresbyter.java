package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyter;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyterCombos;
import net.lukario.circleofinevitability.combat.AbilityCombos.Combo;
import net.lukario.circleofinevitability.menu.AbilityWheel;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyter.*;

/**
 * Every Profane Presbyter ability, held by the Hanged Man too (luka asked, 2026-12-07). Profane Presbyter's key N
 * (its normal and its sneak form) sits in Hanged Man's key N wheel, and each combo sits in the wheel of its second key.
 * The casts are Profane Presbyter's own (ProfanePresbyter.castFor / ProfanePresbyterCombos.castFor): they pay their
 * own cost and check their own Sequence, so the entries here only show the price.
 *
 * To hold another pathway's abilities the same way: give that pathway a castFor(player, level, key, sneak) and add
 * its entries to the wheels like add(...) does.
 */
final class HangedManPathwayPresbyter {
    private HangedManPathwayPresbyter() {}

    static final String ICON = "hanged_man/";
    static final String PREFIX = "presbyter_";

    /** Adds Profane Presbyter's key 'key' (both forms) and the combos that finish on it to 'wheel'. */
    static AbilityWheel add(AbilityWheel wheel, int key) {
        switch (key) {
            case 1 -> {
                form(wheel, 1, false, "divination", "divination", "Divination", DIVINATION_SEQUENCE, DIVINATION_COST,
                        "After a moment every enemy within 24 blocks glows for 10 seconds, and the strongest takes 25% more damage.");
                form(wheel, 1, true, "ritual_circle", "ritual", "Ritual Circle", DIVINATION_SEQUENCE, 0,
                        "Pay 4 health for a circle at your feet for 10 seconds: inside it you regain spirituality and gain Strength II and Resistance II.");
            }
            case 2 -> {
                form(wheel, 2, false, "whispers", "whispers", "Whispers", WHISPERS_SEQUENCE, WHISPERS_COST,
                        "Whisper to the enemy you look at: 4 damage a second for 8 seconds with Weakness and Slowness, and a mob loses track of you.");
                form(wheel, 2, true, "listen", "listen", "Listen", WHISPERS_SEQUENCE, LISTEN_COST,
                        "For 15 seconds, enemies within 16 blocks glow through walls every 2 seconds, and mobs hunting you are marked.");
            }
            case 3 -> {
                form(wheel, 3, false, "shadow_binding", "shadow_lurking", "Shadow Binding", BINDING_SEQUENCE, BINDING_COST,
                        "Shadows grip enemies in a small circle where you look: 14 damage and they cannot move for 2.3 seconds. While lurking, it brings you out instead.");
                form(wheel, 3, true, "shadow_lurking", "shadow_lurking", "Shadow Lurking", BINDING_SEQUENCE, LURK_COST,
                        "Hide in the shadow with Speed II for up to 8 seconds. Your first hit from it does 25 more damage and roots the target.");
                combo(wheel, "profane_presbyter_hangmans_snare", "shadow_lurking",
                        "Bind the strongest enemy within 24 blocks: it is revealed, then cannot move for 3 seconds.");
                combo(wheel, "profane_presbyter_carrion_bell", "listen",
                        "Plant a bell on the ground for 20 seconds. An enemy that comes near rings it, pulling every enemy within 6 blocks to it.");
            }
            case 4 -> {
                form(wheel, 4, false, "flesh_bomb", "flesh_cloak", "Flesh Bomb", BOMB_SEQUENCE, BOMB_COST,
                        "Throw a sticky bomb of flesh (uncharged from the wheel): 36 damage at its center, Wither, and a stuck target bursts after 2 seconds.");
                form(wheel, 4, true, "flesh_cloak", "flesh_cloak", "Flesh Cloak", BOMB_SEQUENCE, CLOAK_COST,
                        "Wrap yourself in flesh for 15 seconds: take 40% less damage and heal every half second. Pick it again to take it off.");
                combo(wheel, "profane_presbyter_choir_of_flesh", "whispers",
                        "The enemy you look at becomes a voice: it and every enemy within 6 blocks of it get Weakness II.");
                combo(wheel, "profane_presbyter_crimson_tithe", "ritual",
                        "Mark an enemy: your next Flesh Bomb that hurts it within 5 seconds heals you for a quarter of the damage.");
            }
            case 5 -> {
                form(wheel, 5, false, "grazing", "soul", "Grazing", GRAZING_SEQUENCE, 0,
                        "Unleash every ready grazed ability at once, at its own cost. Kill a Beyonder to graze its whole soul.");
                form(wheel, 5, true, "grazing_wheel", "replace", "Grazed Souls", GRAZING_SEQUENCE, 0,
                        "Your grazed souls, with your favorite powers beside them. Pick a soul to ready its powers (one, or three from Sequence 3); right-click a power to favorite it, or a soul to discard it.");
                combo(wheel, "profane_presbyter_shepherds_passage", "shadow_lurking",
                        "Step through the shadow of the enemy you look at and come out behind it.");
            }
            case 6 -> {
                form(wheel, 6, false, "cull", "replace", "Cull of Spiritual Flesh", CULL_SEQUENCE, CULL_COST,
                        "Sweep through enemies in front of you for 50 damage each. Survivors get Weakness and take 30% more damage for 8 seconds.");
                form(wheel, 6, true, "black_armor", "black_armor", "Black Armor", CULL_SEQUENCE, ARMOR_COST,
                        "For 20 seconds take 65% less damage, grow larger, resist knockback and gain Strength II. Pick it again to take it off.");
                combo(wheel, "profane_presbyter_black_procession", "black_armor",
                        "Three ribs rise from the ground in front of you, launching enemies for 32 damage.");
            }
            case 7 -> {
                form(wheel, 7, false, "degeneration", "whispers", "Presbyter's Degeneration", DEGENERATION_SEQUENCE, DEGENERATION_COST,
                        "Rot the enemy you look at: 20 damage, its good effects removed, no healing for 8 seconds and Wither. A mob turns on another mob.");
                form(wheel, 7, true, "trinity_body", "trinity", "Trinity Body", DEGENERATION_SEQUENCE, TRINITY_COST,
                        "For 20 seconds deal 65% more damage, and two extra bodies each take one killing blow for you.");
                combo(wheel, "profane_presbyter_trinity_refrain", "trinity",
                        "Your next Whispers, Shadow Binding or Flesh Bomb within 5 seconds repeats itself for half damage.");
            }
            default -> throw new IllegalArgumentException("Profane Presbyter has keys 1 to 7, not " + key);
        }
        return wheel;
    }

    /** One form of a Profane Presbyter key. It pays for itself, so the wheel takes nothing more. */
    private static void form(AbilityWheel wheel, int key, boolean sneak, String id, String icon, String name,
                             int sequence, int cost, String description) {
        wheel.entry(PREFIX + id, ICON + icon, name, sequence, cost, 0, (player, sl) -> {
                    ProfanePresbyter.castFor(player, sl, key, sneak);
                    return AbilityWheel.Result.FREE;
                })
                .description(description)
                .notCopyable();
    }

    /** A Profane Presbyter combo as one entry: the wheel takes its cost (Hanged Man wheels have no cooldowns). */
    private static void combo(AbilityWheel wheel, String comboKey, String icon, String description) {
        Combo combo = ProfanePresbyterCombos.combo(comboKey);
        wheel.entry(PREFIX + comboKey.replace("profane_presbyter_", ""), ICON + icon, combo.name(), combo.sequence(),
                        Math.round(combo.cost()), combo.cooldown(),
                        (player, sl) -> ProfanePresbyterCombos.castFor(player, sl, comboKey)
                                ? AbilityWheel.Result.DONE : AbilityWheel.Result.REFUSED)
                .description(description)
                .notCopyable();
    }
}
