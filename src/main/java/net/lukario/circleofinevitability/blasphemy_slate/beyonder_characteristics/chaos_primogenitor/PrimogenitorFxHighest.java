package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Looks and sounds of key 7 of the Chaos Primogenitor Pathway (Reality, Life, Original Sin). The abilities only call these.
 */
final class PrimogenitorFxHighest {

    // =========================
    // Reality
    // =========================

    /** A broken pillar, as wide as a house, falls out of the sky and strikes the ground there after so many ticks. */
    static void pillarFalls(LivingEntity caster, ServerLevel sl, Vec3 at, int ticks) {}

    /** It stands there for that long, broken off high above, and the ground around it is real: a rim of hard light. */
    static void pillarStands(ServerLevel sl, Vec3 at, double radius, int ticks, UUID id) {}

    /** Something that is not real is refused near it: a step through space, a hiding place, an illusion. */
    static void onlyReal(LivingEntity target, ServerLevel sl) {}

    /** It crumbles. */
    static void pillarEnds(ServerLevel sl, Vec3 at, UUID id) {}

    /** Whatever was looked at opens its eyes. */
    static void spiritWakes(LivingEntity caster, ServerLevel sl, Vec3 at) {}

    /** A giant over a hidden mob, about 5 blocks tall, for that long: stone, earth, metal, ice, wood (a tree that walks). */
    static void giant(LivingEntity giant, ServerLevel sl, String matter, int ticks) {}

    /** It strikes. */
    static void giantStrikes(LivingEntity giant, LivingEntity target, ServerLevel sl, String matter) {}

    /** It falls apart. */
    static void giantFalls(ServerLevel sl, Vec3 at, String matter) {}

    /** The weapon leaves the hand and fights its owner for that long. */
    static void armsItself(LivingEntity caster, LivingEntity target, ServerLevel sl, int ticks) {}

    /** The armour closes around its wearer. */
    static void armourCloses(LivingEntity target, ServerLevel sl, int ticks) {}

    /** A friend's weapon hangs beside them and strikes by itself for that long. */
    static void weaponLearns(LivingEntity caster, ServerLevel sl, int ticks) {}

    /** It strikes. */
    static void weaponStrikes(LivingEntity caster, LivingEntity target, ServerLevel sl) {}

    /** The world takes the caster's side: weight ground distance air edges stone. */
    static void worldStrikesBack(LivingEntity caster, LivingEntity attacker, ServerLevel sl, String law) {}

    // =========================
    // Life
    // =========================

    /** Everything of theirs is there twice. */
    static void proliferates(LivingEntity caster, ServerLevel sl, double radius) {}

    /** One of them divides. */
    static void twin(LivingEntity one, LivingEntity twin, ServerLevel sl) {}

    /** An enemy grows where it should not for that long: bark, buds and roots all over it, more and more. */
    static void overgrows(LivingEntity target, ServerLevel sl, int ticks) {}

    /** What was given is taken back: the light goes out of one, and it withers to a husk of leaves. */
    static void revokes(LivingEntity caster, LivingEntity target, ServerLevel sl) {}

    /** It was too strong for that: only a part goes. */
    static void revokedPartly(LivingEntity caster, LivingEntity target, ServerLevel sl) {}

    /** Someone is back, whole and as they were. */
    static void trulyRises(LivingEntity one, ServerLevel sl) {}

    /** A new person wakes up in one. */
    static void anotherSelf(LivingEntity caster, LivingEntity target, ServerLevel sl) {}

    /** It goes back to sleep. */
    static void selfSleeps(LivingEntity target, ServerLevel sl) {}

    // =========================
    // Original Sin
    // =========================

    /** For that long every attack against them is born instead of landing. */
    static void attacksLive(LivingEntity caster, ServerLevel sl, int ticks) {}

    /** One is born: it stops in the air and opens an eye. */
    static void attackBorn(LivingEntity caster, ServerLevel sl, Vec3 at, int rgb) {}

    /** The small creature an attack became, over a hidden mob, for that long: fire lightning frost dark light force. */
    static void attackCreature(LivingEntity one, ServerLevel sl, String element, int ticks) {}

    /** A sword goes limp in the hand and bites it. */
    static void swordBites(LivingEntity attacker, ServerLevel sl) {}

    /** Original Sin wakes over everything around for that long. */
    static void originalSin(LivingEntity caster, ServerLevel sl, double radius, int ticks) {}

    /** The mark over a sinner, 1 to 7: sent whenever it changes and every 2 seconds. */
    static void sins(LivingEntity target, ServerLevel sl, int sins) {}

    /** It has done harm again, and something in it is corrupted: body (1, 2), mind (3, 4), spirit (5, 6), all of it (7). */
    static void sinTakes(LivingEntity target, ServerLevel sl, int sins) {}

    /** One begins to grow younger, for that long. */
    static void unborn(LivingEntity caster, LivingEntity target, ServerLevel sl, int ticks) {}

    /** A step younger, 1 to 5. */
    static void younger(LivingEntity target, ServerLevel sl, int step) {}

    /** And is an egg for that long. */
    static void unbornEgg(ServerLevel sl, Vec3 at, int ticks) {}

    /** It is interrupted: the years come back. */
    static void unbornBreaks(LivingEntity target, ServerLevel sl) {}

    /** The next universe over their head: sent every second, "grown" 0 to 1, "health" 0 to 1, bigger and brighter the more it was fed. Everybody within 64 blocks sees it, and stars in the daytime. */
    static void universe(LivingEntity caster, ServerLevel sl, float grown, float health, int fed) {}

    /** Something that died goes into it. */
    static void universeEats(LivingEntity caster, ServerLevel sl, Vec3 from) {}

    /** It was struck. */
    static void universeHurt(LivingEntity caster, ServerLevel sl) {}

    /** It is put out. */
    static void universeDies(LivingEntity caster, ServerLevel sl) {}

    /** It is born: everything is white, and then new. */
    static void universeBorn(LivingEntity caster, ServerLevel sl, double radius) {}

    /** A friend is newborn, and nothing of theirs can die for that long. */
    static void newborn(LivingEntity one, ServerLevel sl, int ticks) {}

    private PrimogenitorFxHighest() {}
}
