package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Looks and sounds of keys 5 and 6 of the Chaos Primogenitor Pathway (Banshee, Madame, Divine Mother). The abilities only call these. The forms: PrimogenitorFxForms.
 */
final class PrimogenitorFxHigher {

    // =========================
    // Key 5: Banshee
    // =========================

    /** The deep breath before a shriek: the warning everybody can see and hear. */
    static void breathesIn(LivingEntity caster, ServerLevel sl, int ticks) {}

    /** Death Shriek: a cone (or, on their ground, a wave in every direction) of so many blocks. */
    static void shriek(LivingEntity caster, ServerLevel sl, double reach, boolean everywhere) {}

    /** It goes through one; "deadly": the soul is out. */
    static void shriekHits(LivingEntity target, ServerLevel sl, boolean deadly) {}

    /** Glass, a ward or a wall cracks there. */
    static void shriekCracks(ServerLevel sl, Vec3 at) {}

    /** Weakening Curse is laid on one, 1 to 3 times by now. */
    static void curseLaid(LivingEntity caster, LivingEntity target, ServerLevel sl, int stacks) {}

    /** What the cursed carries: sent every second, more of it the more stacks. Small. */
    static void cursed(LivingEntity target, ServerLevel sl, int stacks) {}

    /** Two chestnut wings unfold and throw a gust outward. */
    static void wingsOpen(LivingEntity caster, ServerLevel sl) {}

    /** The wings on their back, sent every 2 seconds while they are open; "beating" in the air, else half folded. */
    static void wings(LivingEntity caster, ServerLevel sl, boolean beating) {}

    /** They fold away. */
    static void wingsFold(LivingEntity caster, ServerLevel sl) {}

    /** One of seven feathers (number 0 to 6) flies from a wing to the target and arrives after "flight" ticks. */
    static void feathers(LivingEntity caster, LivingEntity target, ServerLevel sl, int number, int flight) {}

    /** It hits. */
    static void featherHits(LivingEntity target, ServerLevel sl) {}

    /** Something is called: devil, evil_spirit, wraith, star_spawn, demons. A different door for each. */
    static void summoned(LivingEntity caster, ServerLevel sl, Vec3 at, String kind) {}

    /** Its body, over a hidden mob, for that long (sent again before it ends, replaces the last): devil (horns, embers), evil_spirit (rags of smoke with a face), wraith (a torn shroud), star_spawn (a dark thing from the cosmos), demons (one of the black pair that pulls the carriage). */
    static void summonBody(LivingEntity one, ServerLevel sl, String kind, int ticks) {}

    /** It strikes. */
    static void summonStrikes(LivingEntity one, LivingEntity target, ServerLevel sl, String kind) {}

    /** The evil spirit has slipped into one. */
    static void possessed(LivingEntity target, ServerLevel sl, int ticks) {}

    /** The star spawn lifts one up and lets it fall. */
    static void starLifts(LivingEntity target, ServerLevel sl, int ticks) {}

    /** It goes back where it came from. */
    static void summonLeaves(ServerLevel sl, Vec3 at, String kind) {}

    /** An egg is laid for the caster or a friend. */
    static void eggLaid(LivingEntity caster, ServerLevel sl, LivingEntity whose, Vec3 at) {}

    /** It lies there, held by roots: sent every 5 seconds and whenever it was struck, under its id. "cracked" 0 to 1. */
    static void egg(ServerLevel sl, Vec3 at, float cracked, UUID id) {}

    /** It is broken or gone. */
    static void eggBreaks(ServerLevel sl, Vec3 at, UUID id) {}

    /** Its owner has died: it moves, light in the crack, for so long. */
    static void eggStirs(LivingEntity whose, ServerLevel sl, Vec3 at, int ticks, UUID id) {}

    /** And they step out of it. */
    static void hatches(LivingEntity whose, ServerLevel sl, Vec3 at, UUID id) {}

    // =========================
    // Key 6: Paramita
    // =========================

    /** Their wilderness unfolds from the caster outward: wilderness, orchard, underworld, black_lake, eyrie. */
    static void unfolds(LivingEntity caster, ServerLevel sl, Vec3 at, double radius, String kind) {}

    /** An enemy from outside is dragged in. */
    static void pulledIn(LivingEntity target, ServerLevel sl) {}

    /** Once a second while it stands: what hangs in its air and its edge. The ground itself is changed by the landscape helper. */
    static void paramita(ServerLevel sl, Vec3 at, double radius, String kind, int ticksLeft) {}

    /** It folds up into the caster hand again. */
    static void folds(ServerLevel sl, Vec3 at, double radius, String kind) {}

    /** Wilderness: one of the old battle gets up. */
    static void deadRise(ServerLevel sl, Vec3 at) {}

    /** The Death Knight, over a hidden mob, for that long. */
    static void deathKnight(LivingEntity knight, ServerLevel sl, int ticks) {}

    /** Orchard: an egg falls out of a tree and a small beast stands there. */
    static void orchardEgg(ServerLevel sl, Vec3 from, Vec3 to, int ticks) {}

    /** Underworld: whoever died there gets up on the other side. */
    static void underworldTakes(LivingEntity target, ServerLevel sl) {}

    /** Black Lake: something pulls one under. */
    static void dragged(LivingEntity target, ServerLevel sl) {}

    /** Eyrie: a feather falls on an enemy. */
    static void eyrieFeather(ServerLevel sl, Vec3 from, LivingEntity target) {}

    // =========================
    // Key 6: Madame
    // =========================

    /** The black carriage (lamps, curtains, room for four) drawn by two demons, over a hidden body, for that long. Its wheels turn by speed. */
    static void carriage(net.minecraft.world.entity.Entity carriage, ServerLevel sl, int ticks, double speed) {}

    /** It drives out of nowhere. */
    static void carriageComes(LivingEntity caster, ServerLevel sl, Vec3 at) {}

    /** It runs over one. */
    static void carriageRunsOver(LivingEntity target, ServerLevel sl) {}

    /** And it is gone. */
    static void carriageLeaves(ServerLevel sl, Vec3 at) {}

    /** The oak branch wreathed in mistletoe is shaken: dew falls over so many blocks for so long. */
    static void pomelo(LivingEntity caster, ServerLevel sl, double radius, int ticks) {}

    /** It falls on a friend, and what is foul runs off. */
    static void dew(LivingEntity one, ServerLevel sl) {}

    /** Resurrection: the ground gives one back. */
    static void gravesOpen(ServerLevel sl, Vec3 at) {}

    /** What one sees on a servant that is part corpse, part monster, for that long: roots and pale moss, one glowing eye. */
    static void revenant(LivingEntity one, ServerLevel sl, int ticks) {}

    /** A friend stands again where they fell. */
    static void friendRises(LivingEntity one, ServerLevel sl) {}

    // =========================
    // Key 6: Divine Mother
    // =========================

    /** Two arms of light and branches before the caster, waiting, for that long. */
    static void conceives(LivingEntity caster, ServerLevel sl, int ticks) {}

    /** Something that should have struck goes into the light; "full" 0 to 1, in the colour of what it was. */
    static void eats(LivingEntity caster, ServerLevel sl, Vec3 from, float full, int rgb) {}

    /** It has a nature (sun storm winter night grave war stars fate mind): the light in the arms looks like that god now, for that long. */
    static void littleGod(LivingEntity caster, ServerLevel sl, String nature, int ticks) {}

    /** Nothing fed it. */
    static void goesOut(LivingEntity caster, ServerLevel sl) {}

    /** What the nature does by itself, to one: burns, blows a shot aside, freezes, heals, a step through stars, a blow that misses. */
    static void natureWorks(LivingEntity caster, LivingEntity target, ServerLevel sl, String nature) {}

    /** The little god cries, once. */
    static void firstCry(LivingEntity caster, ServerLevel sl, String nature, double radius) {}

    /** And the world does as it says, to one. */
    static void cryTakes(LivingEntity caster, LivingEntity target, ServerLevel sl, String nature) {}

    // =========================
    // Passives
    // =========================

    /** A curse is shed like a skin. */
    static void shed(LivingEntity one, ServerLevel sl) {}

    /** A killing blow took the child instead: they stand where it stood. */
    static void carriedOn(LivingEntity one, ServerLevel sl, Vec3 fell, Vec3 child) {}

    private PrimogenitorFxHigher() {}
}
