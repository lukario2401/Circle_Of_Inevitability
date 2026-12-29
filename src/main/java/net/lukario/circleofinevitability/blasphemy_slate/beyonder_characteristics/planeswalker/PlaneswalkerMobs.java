package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.planeswalker;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.white_tower.StudyRules;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.Echo;
import net.lukario.circleofinevitability.combat.Enclosure;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Seal;
import net.lukario.circleofinevitability.status.Substitute;
import net.lukario.circleofinevitability.status.Toy;
import net.lukario.circleofinevitability.status.Unbound;
import net.lukario.circleofinevitability.status.Unreadable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.planeswalker.Planeswalker.*;

/**
 * Door abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobAbility, MobCasting).
 * The costs and effects are the player abilities' own (Planeswalker and its wheel classes); only the cooldowns and when
 * a mob uses them are a mob's. A mob has no wheels: every wheel entry is an ability of its own. To port another
 * ability: one more MobAbilities.register(...) in register(), and its cast method below.
 *
 * A mob's "Starlit" mark is kept here (marked/mark): it makes its target glow, and lets its Exile and Starlight Seal
 * take it, as a player's Starlit does.
 *
 *   1  Door Opening (9), Slip Free (9, sneak)
 *   2  Tricks (8): Flash, Black Screen, Loud Noise, Frost Ray, Gale, Tumble, Escape Trick
 *   3  Star Divination (7): its target is marked; Interference (7, sneak): it cannot be picked out from afar
 *   4  Record (6): the first power cast near it that a mob can cast is written down; Replay (6, sneak) casts it
 *   5  Travel (5): Traveler's Door (to its target from afar), Blink (behind its target, dodging the next hit),
 *      Invisible Hand (its target yanked to its feet)
 *   6  Secrets and Space (4): Space Concealment, Transfiguration, Exile, Space Tearing (3)
 *   6  Starlight (2, sneak): Toy Box, Space Fragmentation (1), Starlight Seal (1), Space-Time Labyrinth (1),
 *      Alternate World (0), Omnipresence (0: its afterimages take the hits; they repeat nothing), Close the Door (0)
 *   7  Replication (2): cast one of the powers it has fully studied
 *
 * Left out (no use to a mob): Star Anchor and Wandering (Travel), Pocket Space (an Ender Chest).
 */
public final class PlaneswalkerMobs {

    // ---------- mob cooldowns (ticks)
    private static final int DOOR_MOB_COOLDOWN = 100;
    private static final double DOOR_MOB_REACH = 16.0;         // its target no further than this...
    private static final double DOOR_MOB_FAR = 6.0;            // ...and further than this, or out of sight
    private static final int SLIP_MOB_COOLDOWN = 400;
    private static final int TRICK_MOB_COOLDOWN = 120;         // at least this, or the trick's own if longer
    private static final int DIVINATION_MOB_COOLDOWN = 400;
    private static final int RECORD_MOB_COOLDOWN = 600;
    private static final int TRAVEL_MOB_COOLDOWN = 200;
    private static final int SECRETS_MOB_COOLDOWN = 500;
    private static final int STARLIGHT_MOB_COOLDOWN = 900;

    // ---------- names
    private static final String TUMBLE_ZONE = "key_of_stars_mob_tumble";
    private static final String CONCEAL_DOME = "key_of_stars_mob_concealment";
    private static final String TOY_ZONE = "key_of_stars_mob_toy_box";
    private static final String FRAGMENTATION_ZONE = "key_of_stars_mob_fragmentation";
    private static final String LABYRINTH_ENCLOSURE = "key_of_stars_mob_labyrinth";
    private static final String WORLD_ENCLOSURE = "key_of_stars_mob_alternate_world";
    private static final String CLOSE_ZONE = "key_of_stars_mob_close_the_door";
    private static final String RECORDED = "circle_of_inevitability_mob_recorded";     // on the mob: the id written down
    private static final String LAST_TRICK = "circle_of_inevitability_mob_last_trick"; // on the mob: game time

    /** A mob's mark on a creature (its "Starlit"): whose, and until when. Not saved. */
    private record Mark(UUID mob, long until) {}
    private static final Map<UUID, Mark> MARKS = new HashMap<>();

    /** The mobs watching with Record, and until when. Not saved. */
    private static final Map<UUID, Long> WATCHING = new HashMap<>();

    private PlaneswalkerMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        Casts.addAnyCasterListener(PlaneswalkerMobs::studySeen);
        Casts.addAnyCasterListener(PlaneswalkerMobs::recordSeen);              // Record: a watching mob sees the cast

        // ---- key 1: Door Opening
        MobAbilities.register(MobAbility.of(PATHWAY, 1, MobAbility.NORMAL)
                .cost(DOOR_COST).cooldown(DOOR_MOB_COOLDOWN)
                .range(DOOR_MOB_REACH)
                .when((mob, target, sl) -> mob.distanceTo(target) > DOOR_MOB_FAR || !mob.hasLineOfSight(target))
                .cast(PlaneswalkerMobs::doorOpening));
        MobAbilities.register(MobAbility.of(PATHWAY, 1, MobAbility.SNEAK).named("Slip Free")
                .cost(SLIP_COST).cooldown(SLIP_MOB_COOLDOWN)
                .anyRange().weight(30)                                                // when it is needed, it comes first
                .when((mob, target, sl) -> needsFreeing(mob))
                .cast(PlaneswalkerMobs::slipFree));

        // ---- key 2: the Tricks wheel
        trick("flash", "Flash", PlaneswalkerTricks.FLASH_COST, PlaneswalkerTricks.FLASH_COOLDOWN, PlaneswalkerTricks.FLASH_RANGE, true,
                (mob, target, sl) -> !target.hasEffect(MobEffects.BLINDNESS), PlaneswalkerMobs::flash);
        trick("black_screen", "Black Screen", PlaneswalkerTricks.SCREEN_COST, PlaneswalkerTricks.SCREEN_COOLDOWN, 16.0, false,
                (mob, target, sl) -> !(target instanceof Player) && MobSpells.hurt(mob, 0.5f), PlaneswalkerMobs::blackScreen);
        trick("loud_noise", "Loud Noise", PlaneswalkerTricks.NOISE_COST, PlaneswalkerTricks.NOISE_COOLDOWN, PlaneswalkerTricks.NOISE_RANGE, true,
                null, PlaneswalkerMobs::loudNoise);
        trick("frost_ray", "Frost Ray", PlaneswalkerTricks.FROST_COST, PlaneswalkerTricks.FROST_COOLDOWN, PlaneswalkerTricks.FROST_RANGE, true,
                null, PlaneswalkerMobs::frostRay);
        trick("gale", "Gale", PlaneswalkerTricks.GALE_COST, PlaneswalkerTricks.GALE_COOLDOWN, 6.0, true,
                null, PlaneswalkerMobs::gale);
        trick("tumble", "Tumble", PlaneswalkerTricks.TUMBLE_COST, PlaneswalkerTricks.TUMBLE_COOLDOWN, PlaneswalkerTricks.TUMBLE_RANGE, true,
                (mob, target, sl) -> !Zone.isOpen(mob, TUMBLE_ZONE), PlaneswalkerMobs::tumble);
        trick("escape_trick", "Escape Trick", PlaneswalkerTricks.ESCAPE_COST, PlaneswalkerTricks.ESCAPE_COOLDOWN, 5.0, false,
                (mob, target, sl) -> MobSpells.hurt(mob, 0.4f) && Teleport.canGo(mob), PlaneswalkerMobs::escapeTrick);

        // ---- key 3: Astrology
        MobAbilities.register(MobAbility.of(PATHWAY, 3, MobAbility.NORMAL)          // Star Divination
                .cost(DIVINATION_COST).cooldown(DIVINATION_MOB_COOLDOWN).weight(6)
                .range(DIVINATION_RANGE).sight()
                .when((mob, target, sl) -> !marked(mob, target))
                .cast(PlaneswalkerMobs::starDivination));
        MobAbilities.register(MobAbility.of(PATHWAY, 3, MobAbility.SNEAK).named("Interference")
                .cost(INTERFERENCE_COST).cooldown(INTERFERENCE_COOLDOWN).weight(6)
                .anyRange()
                .when((mob, target, sl) -> target instanceof Player && mob.distanceTo(target) > INTERFERENCE_RANGE
                        && !Unreadable.isUnreadable(mob))
                .cast(PlaneswalkerMobs::interference));

        // ---- key 4: Record
        MobAbilities.register(MobAbility.of(PATHWAY, 4, MobAbility.NORMAL)
                .cost(PlaneswalkerRecord.RECORD_COST).cooldown(RECORD_MOB_COOLDOWN).weight(6)
                .range(PlaneswalkerRecord.RECORD_RANGE)
                .when((mob, target, sl) -> recorded(mob) == null && !isWatching(mob, sl))
                .cast(PlaneswalkerMobs::record));
        MobAbilities.register(MobAbility.of(PATHWAY, 4, MobAbility.SNEAK).named("Replay")
                .cost(0).cooldown(PlaneswalkerRecord.REPLAY_COOLDOWN * 5).weight(20)
                .range(24.0)
                .when((mob, target, sl) -> recorded(mob) != null)
                .cast(PlaneswalkerMobs::replay));

        // ---- key 5: the Travel wheel
        MobAbilities.register(MobAbility.of(PATHWAY, 5, MobAbility.NORMAL).entry("travelers_door").named("Traveler's Door")
                .sequence(PlaneswalkerTravel.TRAVEL_SEQUENCE)
                .cost(PlaneswalkerTravel.DOOR_COST).cooldown(Math.max(TRAVEL_MOB_COOLDOWN, PlaneswalkerTravel.DOOR_COOLDOWN))
                .range(PlaneswalkerTravel.DOOR_RANGE)
                .when((mob, target, sl) -> mob.distanceTo(target) > DOOR_MOB_REACH && Teleport.canGo(mob))
                .cast(PlaneswalkerMobs::travelersDoor));
        MobAbilities.register(MobAbility.of(PATHWAY, 5, MobAbility.NORMAL).entry("blink").named("Blink")
                .sequence(PlaneswalkerTravel.TRAVEL_SEQUENCE)
                .cost(PlaneswalkerTravel.BLINK_COST).cooldown(TRAVEL_MOB_COOLDOWN)
                .range(PlaneswalkerTravel.BLINK_RANGE + 4.0)
                .when((mob, target, sl) -> Teleport.canGo(mob))
                .cast(PlaneswalkerMobs::blink));
        MobAbilities.register(MobAbility.of(PATHWAY, 5, MobAbility.NORMAL).entry("invisible_hand").named("Invisible Hand")
                .sequence(PlaneswalkerTravel.TRAVEL_SEQUENCE)
                .cost(PlaneswalkerTravel.HAND_COST).cooldown(TRAVEL_MOB_COOLDOWN)
                .range(PlaneswalkerTravel.HAND_RANGE).sight()
                .when((mob, target, sl) -> mob.distanceTo(target) > 5.0 && !Spells.isBoss(target) && !Spells.cannotBeMoved(target))
                .cast(PlaneswalkerMobs::invisibleHand));

        // ---- key 6: the Secrets and Space wheel
        MobAbilities.register(MobAbility.of(PATHWAY, 6, MobAbility.NORMAL).entry("space_concealment").named("Space Concealment")
                .sequence(PlaneswalkerSecrets.SECRETS_SEQUENCE)
                .cost(PlaneswalkerSecrets.CONCEAL_COST).cooldown(Math.max(SECRETS_MOB_COOLDOWN, PlaneswalkerSecrets.CONCEAL_COOLDOWN))
                .range(PlaneswalkerSecrets.CONCEAL_RADIUS)
                .when((mob, target, sl) -> !Dome.isRaised(mob, CONCEAL_DOME))
                .cast(PlaneswalkerMobs::spaceConcealment));
        MobAbilities.register(MobAbility.of(PATHWAY, 6, MobAbility.NORMAL).entry("transfiguration").named("Transfiguration")
                .sequence(PlaneswalkerSecrets.SECRETS_SEQUENCE)
                .cost(PlaneswalkerSecrets.TRANSFIG_COST).cooldown(PlaneswalkerSecrets.TRANSFIG_COOLDOWN)
                .anyRange()
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.7f) && !Substitute.isArmed(mob))
                .cast(PlaneswalkerMobs::transfiguration));
        MobAbilities.register(MobAbility.of(PATHWAY, 6, MobAbility.NORMAL).entry("exile").named("Exile")
                .sequence(PlaneswalkerSecrets.SECRETS_SEQUENCE)
                .cost(PlaneswalkerSecrets.EXILE_COST).cooldown(PlaneswalkerSecrets.EXILE_COOLDOWN)
                .range(PlaneswalkerSecrets.EXILE_RANGE).sight()
                .when((mob, target, sl) -> caught(mob, target))
                .cast(PlaneswalkerMobs::exile));
        MobAbilities.register(MobAbility.of(PATHWAY, 6, MobAbility.NORMAL).entry("space_tearing").named("Space Tearing")
                .sequence(PlaneswalkerSecrets.TEARING_SEQUENCE)
                .cost(PlaneswalkerSecrets.TEARING_COST).cooldown(PlaneswalkerSecrets.TEARING_COOLDOWN)
                .range(PlaneswalkerSecrets.TEARING_WIDE_RANGE).sight()
                .when((mob, target, sl) -> mob.distanceTo(target) <= tearingRange(mob))
                .cast(PlaneswalkerMobs::spaceTearing));

        // ---- sneak + key 6: the Starlight wheel
        MobAbilities.register(starlight("toy_box").named("Toy Box")
                .sequence(PlaneswalkerStarlight.STARLIGHT_SEQUENCE)
                .cost(PlaneswalkerStarlight.TOY_COST).cooldown(Math.max(STARLIGHT_MOB_COOLDOWN, PlaneswalkerStarlight.TOY_COOLDOWN))
                .range(PlaneswalkerStarlight.TOY_RANGE).sight()
                .when((mob, target, sl) -> !Zone.isOpen(mob, TOY_ZONE))
                .cast(PlaneswalkerMobs::toyBox));
        MobAbilities.register(starlight("space_fragmentation").named("Space Fragmentation")
                .sequence(PlaneswalkerStarlight.KEY_OF_STARS_SEQUENCE)
                .cost(PlaneswalkerStarlight.FRAGMENTATION_COST).cooldown(PlaneswalkerStarlight.FRAGMENTATION_COOLDOWN)
                .range(PlaneswalkerStarlight.FRAGMENTATION_RANGE).sight()
                .when((mob, target, sl) -> !Zone.isOpen(mob, FRAGMENTATION_ZONE))
                .cast(PlaneswalkerMobs::spaceFragmentation));
        MobAbilities.register(starlight("starlight_seal").named("Starlight Seal")
                .sequence(PlaneswalkerStarlight.KEY_OF_STARS_SEQUENCE)
                .cost(PlaneswalkerStarlight.SEAL_COST).cooldown(PlaneswalkerStarlight.SEAL_COOLDOWN)
                .range(PlaneswalkerStarlight.SEAL_RANGE).sight()
                .when((mob, target, sl) -> caught(mob, target) && !Seal.isSealed(target))
                .cast(PlaneswalkerMobs::starlightSeal));
        MobAbilities.register(starlight("labyrinth").named("Space-Time Labyrinth")
                .sequence(PlaneswalkerStarlight.KEY_OF_STARS_SEQUENCE)
                .cost(PlaneswalkerStarlight.LABYRINTH_COST).cooldown(PlaneswalkerStarlight.LABYRINTH_COOLDOWN)
                .range(PlaneswalkerStarlight.LABYRINTH_RANGE).sight()
                .when((mob, target, sl) -> !Enclosure.isOpen(mob, LABYRINTH_ENCLOSURE))
                .cast(PlaneswalkerMobs::labyrinth));
        MobAbilities.register(starlight("alternate_world").named("Alternate World")
                .sequence(PlaneswalkerStarlight.DOOR_SEQUENCE)
                .cost(PlaneswalkerStarlight.WORLD_COST).cooldown(PlaneswalkerStarlight.WORLD_COOLDOWN)
                .range(PlaneswalkerStarlight.WORLD_RADIUS)
                .when((mob, target, sl) -> !Enclosure.isOpen(mob, WORLD_ENCLOSURE))
                .cast(PlaneswalkerMobs::alternateWorld));
        MobAbilities.register(starlight("omnipresence").named("Omnipresence")
                .sequence(PlaneswalkerStarlight.DOOR_SEQUENCE)
                .cost(PlaneswalkerStarlight.OMNI_COST).cooldown(PlaneswalkerStarlight.OMNI_COOLDOWN)
                .anyRange()
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.6f) && !Substitute.isArmed(mob))
                .cast(PlaneswalkerMobs::omnipresence));
        MobAbilities.register(starlight("close_the_door").named("Close the Door")
                .sequence(PlaneswalkerStarlight.DOOR_SEQUENCE)
                .cost(PlaneswalkerStarlight.CLOSE_COST).cooldown(PlaneswalkerStarlight.CLOSE_COOLDOWN)
                .range(PlaneswalkerStarlight.CLOSE_RADIUS)
                .when((mob, target, sl) -> !Zone.isOpen(mob, CLOSE_ZONE))
                .cast(PlaneswalkerMobs::closeTheDoor));

        MobAbilities.register(MobAbility.of(PATHWAY, 7, MobAbility.NORMAL).previously(PATHWAY + "/7/replication")
                .cost(PlaneswalkerReplication.COST).cooldown(Math.max(STARLIGHT_MOB_COOLDOWN / 2, PlaneswalkerReplication.COOLDOWN))
                .range(StudyRules.RANGE)
                .when((mob, target, sl) -> !remembered(mob, target, sl).isEmpty())
                .cast(PlaneswalkerMobs::replication));
    }

    private static MobAbility starlight(String entry) {
        return MobAbility.of(PATHWAY, 6, MobAbility.SNEAK).entry(entry).previously(PATHWAY + "/7/" + entry);
    }

    /** One trick of the Tricks wheel (Sequence 8): its cost, its cooldown (never under TRICK_MOB_COOLDOWN), its reach. */
    private static void trick(String entry, String name, int cost, int cooldown, double range, boolean sight,
                              MobAbility.When when, MobAbility.Cast cast) {
        MobAbility ability = MobAbility.of(PATHWAY, 2, MobAbility.NORMAL).entry(entry).named(name)
                .sequence(PlaneswalkerTricks.TRICKS_SEQUENCE)
                .cost(cost).cooldown(Math.max(TRICK_MOB_COOLDOWN, cooldown))
                .range(range)
                .cast((mob, target, sl) -> {
                    boolean went = cast.run(mob, target, sl);
                    if (went && !entry.equals("escape_trick")) mob.getPersistentData().putLong(LAST_TRICK, sl.getGameTime());
                    return went;
                });
        if (sight) ability.sight();
        if (when != null) ability.when(when);
        MobAbilities.register(ability);
    }

    // =========================
    // The mark (a mob's Starlit)
    // =========================

    /** 'mob' marks 'target' for 'ticks': it glows, and the mob's Exile and Starlight Seal can take it. */
    private static void mark(Mob mob, ServerLevel sl, LivingEntity target, int ticks) {
        MARKS.put(target.getUUID(), new Mark(mob.getUUID(), sl.getGameTime() + ticks));
        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, ticks, 0));
        String tag = "ks_mob_starlit_" + mob.getId() + "_" + target.getId();
        PlaneswalkerFx.starlitEnd(sl, target, tag);
        PlaneswalkerFx.starlit(sl, mob, target, ticks, tag);
    }

    private static boolean marked(Mob mob, LivingEntity target) {
        Mark mark = MARKS.get(target.getUUID());
        if (mark == null) return false;
        if (mark.until() <= target.level().getGameTime()) {
            MARKS.remove(target.getUUID());
            return false;
        }
        return mark.mob().equals(mob.getUUID());
    }

    /** Marked by it, or held (rooted, Sealed): what its Exile and Starlight Seal can take. */
    private static boolean caught(Mob mob, LivingEntity target) {
        return marked(mob, target) || Root.isRooted(target) || Seal.isSealed(target);
    }

    // =========================
    // Key 1: Door Opening, Slip Free
    // =========================

    private static boolean doorOpening(Mob mob, LivingEntity target, ServerLevel sl) {
        Vec3 exit = Teleport.standNear(mob, sl, target.position(), 2.0);
        if (exit == null || exit.distanceTo(mob.position()) < 2.0) return false;       // no room by it: nothing spent
        MobSpells.face(mob, target);
        Vec3 door = mob.position().add(Spells.flatLook(mob).scale(0.8));
        PlaneswalkerFx.doorOpening(sl, mob, door, exit);
        Later.run(sl, PlaneswalkerFx.DOOR_OPENED, () -> {
            if (!MobSpells.casterStillHere(mob, sl)) return;
            Teleport.of(mob).ignoringTeleportRoots().fallGuard(SAFE_LANDING_TICKS).go(sl, exit);
            if (target.isAlive() && target.level() == sl) MobSpells.face(mob, target);
        });
        return true;
    }

    private static boolean slipFree(Mob mob, LivingEntity target, ServerLevel sl) {
        Unbound.free(mob, SLIP_GUARD, MobSpells.hasSequence(mob, UNBAR_SEQUENCE));
        PlaneswalkerFx.slipFree(sl, mob, mob);
        return true;
    }

    /** Rooted, burning, or under a harmful effect. */
    private static boolean needsFreeing(Mob mob) {
        if (Root.isRooted(mob) || mob.isOnFire()) return true;
        for (MobEffectInstance effect : mob.getActiveEffects()) {
            if (!effect.getEffect().value().isBeneficial()) return true;
        }
        return false;
    }

    // =========================
    // Key 2: the Tricks wheel
    // =========================

    private static boolean flash(Mob mob, LivingEntity target, ServerLevel sl) {
        MobSpells.face(mob, target);
        PlaneswalkerFx.flash(sl, mob, PlaneswalkerTricks.FLASH_RANGE);
        for (LivingEntity enemy : Spells.enemiesInCone(mob, sl, mob.getEyePosition(), MobSpells.toward(mob, target),
                PlaneswalkerTricks.FLASH_RANGE, PlaneswalkerTricks.FLASH_ANGLE)) {
            enemy.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, PlaneswalkerTricks.FLASH_BLIND, 0));
            PlaneswalkerFx.blinded(sl, enemy, PlaneswalkerTricks.FLASH_BLIND);
            if (enemy instanceof Mob other) Forgotten.apply(other, mob, PlaneswalkerTricks.FLASH_FORGET);
        }
        return true;
    }

    private static boolean blackScreen(Mob mob, LivingEntity target, ServerLevel sl) {
        MobSpells.face(mob, target);
        float yaw = mob.getYRot();
        Vec3 normal = Spells.flatLook(mob);
        Vec3 center = Spells.groundAt(mob, sl, mob.position().add(normal.scale(PlaneswalkerTricks.SCREEN_AHEAD)).add(0, 1.0, 0));
        String tag = "ks_mob_screen_" + mob.getId() + "_" + sl.getGameTime();
        PlaneswalkerFx.blackScreen(sl, center, yaw, PlaneswalkerTricks.SCREEN_TICKS, tag);
        for (int t = 0; t < PlaneswalkerTricks.SCREEN_TICKS; t += PlaneswalkerTricks.SCREEN_CHECK) {
            Later.run(sl, t, () -> {                                             // those hunting it lose it behind the curtain
                if (!MobSpells.casterStillHere(mob, sl)) return;
                for (Mob hunter : Forgotten.huntersOf(sl, mob, PlaneswalkerTricks.SCREEN_HUNTERS)) {
                    Forgotten.apply(hunter, mob, PlaneswalkerTricks.SCREEN_CHECK * 2);
                }
            });
        }
        Later.run(sl, PlaneswalkerTricks.SCREEN_TICKS, () -> PlaneswalkerFx.blackScreenEnd(sl, center, tag));
        return true;
    }

    private static boolean loudNoise(Mob mob, LivingEntity target, ServerLevel sl) {
        Vec3 at = MobSpells.groundUnder(mob, sl, target);
        MobSpells.face(mob, target);
        PlaneswalkerFx.loudNoise(sl, mob, at);
        for (LivingEntity enemy : MobSpells.enemiesAround(mob, sl, at, PlaneswalkerTricks.NOISE_RADIUS)) {
            enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, PlaneswalkerTricks.NOISE_SLOW, 0));
            PlaneswalkerFx.deafened(sl, enemy, PlaneswalkerTricks.NOISE_SLOW);
            if (enemy instanceof Mob other) Forgotten.apply(other, mob, PlaneswalkerTricks.NOISE_FORGET);
        }
        return true;
    }

    private static boolean frostRay(Mob mob, LivingEntity target, ServerLevel sl) {
        MobSpells.face(mob, target);
        Vec3 hand = SpellFx.handOf(mob, sl);
        if (hand == null) hand = mob.getEyePosition();
        Vec3 way = MobSpells.chestOf(target).subtract(hand).normalize();
        Vec3 stop = MobSpells.lineEnd(mob, sl, hand, way, PlaneswalkerTricks.FROST_RANGE);
        LivingEntity hit = Spells.firstEnemyOnLine(mob, sl, hand, stop, 0.4);
        Vec3 reach = hit == null ? stop : hit.getBoundingBox().getCenter();
        PlaneswalkerFx.frostRay(sl, mob, hand, reach);
        if (hit == null) return true;
        int flight = Math.max(1, (int) Math.ceil(hand.distanceTo(reach) / PlaneswalkerTricks.FROST_SPEED));
        Later.run(sl, flight, () -> {
            if (!hit.isAlive() || hit.level() != sl) return;
            Spells.strike(mob, hit, PlaneswalkerTricks.FROST_DAMAGE);
            hit.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, PlaneswalkerTricks.FROST_SLOW, 2));
            hit.setTicksFrozen(Math.max(hit.getTicksFrozen(), PlaneswalkerTricks.FROST_FROZEN));
            hit.clearFire();
            PlaneswalkerFx.frosted(sl, hit, PlaneswalkerTricks.FROST_SLOW, "ks_frost_" + hit.getId());
        });
        return true;
    }

    private static boolean gale(Mob mob, LivingEntity target, ServerLevel sl) {
        MobSpells.face(mob, target);
        Vec3 chest = mob.getEyePosition().add(0, -0.4, 0);
        Vec3 look = MobSpells.toward(mob, target);
        PlaneswalkerFx.gale(sl, mob, PlaneswalkerTricks.GALE_RANGE);
        for (LivingEntity enemy : Spells.enemiesInCone(mob, sl, chest, look, PlaneswalkerTricks.GALE_RANGE, PlaneswalkerTricks.GALE_ANGLE)) {
            Spells.push(enemy, mob.position(), PlaneswalkerTricks.GALE_PUSH, PlaneswalkerTricks.GALE_LIFT);
            enemy.clearFire();
            PlaneswalkerFx.galeHit(sl, enemy);
        }
        Vec3 aside = new Vec3(-look.z, 0, look.x);
        double narrowest = Math.cos(Math.toRadians(PlaneswalkerTricks.GALE_ANGLE));
        for (Projectile shot : Spells.hostileShotsAround(mob, sl, chest, PlaneswalkerTricks.GALE_RANGE)) {
            Vec3 toIt = shot.position().subtract(chest);
            if (toIt.lengthSqr() > 1.0 && toIt.normalize().dot(look) < narrowest) continue;
            double side = toIt.dot(aside) >= 0 ? 1.0 : -1.0;
            shot.setDeltaMovement(shot.getDeltaMovement().scale(0.3).add(aside.scale(side * PlaneswalkerTricks.GALE_SHOTS)).add(look.scale(0.6)));
            shot.hurtMarked = true;
        }
        return true;
    }

    private static boolean tumble(Mob mob, LivingEntity target, ServerLevel sl) {
        Vec3 center = MobSpells.groundUnder(mob, sl, target);
        double radius = PlaneswalkerTricks.TUMBLE_RADIUS;
        String tag = "ks_mob_tumble_" + mob.getId() + "_" + sl.getGameTime();
        MobSpells.face(mob, target);
        Zone.at(center, radius)
                .height(3.0)
                .lasts(PlaneswalkerTricks.TUMBLE_TICKS)
                .every(10)
                .onInside((enemy, ticksInside) -> {
                    if (enemy instanceof Player other && Planeswalker.isPlaneswalker(other, PlaneswalkerTricks.TRICKS_SEQUENCE)) return;
                    Spells.keepEffect(enemy, MobEffects.SLOWNESS, 1, 20);
                    double a = enemy.getRandom().nextDouble() * Math.PI * 2;
                    Spells.push(enemy, enemy.position().add(Math.cos(a), 0, Math.sin(a)), PlaneswalkerTricks.TUMBLE_SHOVE, 0.05);
                    if (ticksInside > 0 && ticksInside % PlaneswalkerTricks.TUMBLE_STAGGER_EVERY == 0) {
                        Root.apply(enemy, PlaneswalkerTricks.TUMBLE_STAGGER, RootRestriction.MOVE, RootRestriction.ATTACK);
                        PlaneswalkerFx.slipped(sl, enemy, PlaneswalkerTricks.TUMBLE_STAGGER);
                    }
                })
                .onPulse(ticksLeft -> PlaneswalkerFx.tumbleTick(sl, center, radius))
                .onEnd(() -> PlaneswalkerFx.tumbleEnd(sl, center, tag))
                .open(mob, sl, TUMBLE_ZONE);
        PlaneswalkerFx.tumble(sl, mob, center, radius, PlaneswalkerTricks.TUMBLE_TICKS, tag);
        return true;
    }

    private static boolean escapeTrick(Mob mob, LivingEntity target, ServerLevel sl) {
        long last = mob.getPersistentData().getLongOr(LAST_TRICK, -1000L);
        boolean diversion = sl.getGameTime() - last <= PlaneswalkerTricks.DIVERSION_TICKS;
        double distance = !diversion ? PlaneswalkerTricks.ESCAPE_HOP
                : MobSpells.hasSequence(mob, PlaneswalkerTricks.ESCAPE_FARTHER_SEQUENCE) ? PlaneswalkerTricks.ESCAPE_FARTHER
                : PlaneswalkerTricks.ESCAPE_FAR;
        Vec3 from = mob.position();
        Vec3 away = from.subtract(target.position());                          // away from what it fights
        Vec3 to = Spells.freeSpotNear(mob, sl, from, new Vec3(away.x, 0, away.z), distance);
        if (to == null) return false;
        PlaneswalkerFx.escapeTrick(sl, mob, from, to, diversion);
        if (!MobSpells.stepTo(mob, sl, to)) return false;
        mob.getPersistentData().remove(LAST_TRICK);
        return true;
    }

    // =========================
    // Key 3: Star Divination, Interference
    // =========================

    private static boolean starDivination(Mob mob, LivingEntity target, ServerLevel sl) {
        MobSpells.face(mob, target);
        PlaneswalkerFx.starDivination(sl, mob, target);
        Later.run(sl, PlaneswalkerFx.DIVINED, () -> {
            if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || target.level() != sl) return;
            mark(mob, sl, target, STARLIT_TICKS);
        });
        return true;
    }

    private static boolean interference(Mob mob, LivingEntity target, ServerLevel sl) {
        Unreadable.apply(mob, INTERFERENCE_TICKS, INTERFERENCE_RANGE);
        String tag = "ks_mob_interference_" + mob.getId();
        PlaneswalkerFx.interferenceEnd(sl, mob, tag);
        PlaneswalkerFx.interference(sl, mob, INTERFERENCE_TICKS, tag);
        Later.run(sl, INTERFERENCE_TICKS, () -> PlaneswalkerFx.interferenceEnd(sl, mob, tag));
        return true;
    }

    // =========================
    // Key 4: Record, Replay
    // =========================

    private static boolean record(Mob mob, LivingEntity target, ServerLevel sl) {
        int ticks = PlaneswalkerRecord.RECORD_TICKS;
        WATCHING.put(mob.getUUID(), sl.getGameTime() + ticks);
        String tag = "ks_mob_record_" + mob.getId();
        PlaneswalkerFx.record(sl, mob, ticks, tag);
        Later.run(sl, ticks, () -> {
            WATCHING.remove(mob.getUUID());
            PlaneswalkerFx.recordEnd(sl, mob, tag);
        });
        return true;
    }

    private static boolean isWatching(Mob mob, ServerLevel sl) {
        Long until = WATCHING.get(mob.getUUID());
        return until != null && until > sl.getGameTime();
    }

    /** Every cast anyone made: a mob watching near it, in sight, writes it down if it can cast it (one page). */
    private static void recordSeen(LivingEntity caster, ServerLevel sl, Casts.Cast cast) {
        if (WATCHING.isEmpty() || !cast.copyable()) return;
        MobAbility copy = MobAbilities.forCast(cast);
        if (copy == null) return;
        double range = PlaneswalkerRecord.RECORD_RANGE;
        AABB area = caster.getBoundingBox().inflate(range);
        for (Mob watcher : sl.getEntitiesOfClass(Mob.class, area, one -> WATCHING.containsKey(one.getUUID()))) {
            if (watcher == caster || !isWatching(watcher, sl) || watcher.distanceTo(caster) > range || !watcher.hasLineOfSight(caster)) continue;
            WATCHING.remove(watcher.getUUID());
            watcher.getPersistentData().putString(RECORDED, copy.id());
            PlaneswalkerFx.recordEnd(sl, watcher, "ks_mob_record_" + watcher.getId());
        }
    }

    /** The mob ability it has written down, or null. */
    private static MobAbility recorded(Mob mob) {
        String id = mob.getPersistentData().getStringOr(RECORDED, "");
        return id.isEmpty() ? null : MobAbilities.byId(id);
    }

    private static boolean replay(Mob mob, LivingEntity target, ServerLevel sl) {
        MobAbility page = recorded(mob);
        mob.getPersistentData().remove(RECORDED);                                // the page is used up either way
        if (page == null) return false;
        MobSpells.face(mob, target);
        PlaneswalkerFx.replay(sl, mob);
        float strength = Math.max(PlaneswalkerRecord.STRENGTH_MIN, Math.min(1f, PlaneswalkerRecord.STRENGTH
                + PlaneswalkerRecord.STRENGTH_PER_GAP * (page.sequence() - BeyonderMobs.sequence(mob))));
        return Echo.weaker(mob, strength, () -> page.cast().run(mob, target, sl));
    }

    // =========================
    // Key 5: the Travel wheel
    // =========================

    private static boolean travelersDoor(Mob mob, LivingEntity target, ServerLevel sl) {
        Vec3 there = Teleport.standNear(mob, sl, target.position(), 3.0);
        if (there == null) return false;
        Vec3 from = mob.position();
        int wait = MobSpells.hasSequence(mob, PlaneswalkerTravel.DOOR_SIGHT_SEQUENCE) ? 0
                : (int) Math.round(from.distanceTo(there) * PlaneswalkerTravel.DOOR_WAIT_PER_BLOCK);
        MobSpells.face(mob, target);
        PlaneswalkerFx.travelersDoor(sl, mob, from);
        Later.run(sl, PlaneswalkerFx.TRAVEL_ENTERED, () -> {
            if (!MobSpells.casterStillHere(mob, sl)) return;
            Concealment.hide(mob, wait + 4);
            Later.run(sl, wait, () -> {
                if (!MobSpells.casterStillHere(mob, sl)) return;
                Concealment.reveal(mob);
                if (MobSpells.stepTo(mob, sl, there)) PlaneswalkerFx.travelersArrive(sl, there, mob.getYRot());
            });
        });
        return true;
    }

    private static boolean blink(Mob mob, LivingEntity target, ServerLevel sl) {
        Vec3 behind = Spells.flatLook(target).scale(-1);                       // round to its back
        Vec3 to = Spells.freeSpotNear(mob, sl, target.position(), behind, target.getBbWidth() * 0.5 + 1.5);
        if (to == null || to.distanceTo(mob.position()) > PlaneswalkerTravel.BLINK_RANGE * 1.5) return false;
        Vec3 from = mob.position();
        PlaneswalkerFx.blink(sl, mob, from, to, 0);
        if (!MobSpells.stepTo(mob, sl, to)) return false;
        MobSpells.face(mob, target);
        Substitute.arm(mob, PlaneswalkerTravel.BLINK_DODGE, 1, (saved, source, amount, level) -> PlaneswalkerFx.blinkDodge(level, mob));
        if (MobSpells.hasSequence(mob, PlaneswalkerTravel.QUICK_SEQUENCE)) Unbound.breakControl(mob);
        return true;
    }

    private static boolean invisibleHand(Mob mob, LivingEntity target, ServerLevel sl) {
        MobSpells.face(mob, target);
        PlaneswalkerFx.invisibleHand(sl, mob, target);
        Later.run(sl, PlaneswalkerFx.HAND_GRABS, () -> {
            if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || target.level() != sl) return;
            mark(mob, sl, target, STARLIT_TICKS);
            if (Spells.isBoss(target) || Spells.cannotBeMoved(target)) return;
            Vec3 feet = Teleport.standNear(target, sl, mob.position().add(Spells.flatLook(mob).scale(1.3)), 2.0);
            if (feet == null || !Teleport.of(target).ignoringTeleportRoots().go(sl, feet)) return;
            Root.apply(target, PlaneswalkerTravel.HAND_STAGGER, RootRestriction.MOVE, RootRestriction.ATTACK);
            PlaneswalkerFx.yanked(sl, target);
        });
        return true;
    }

    // =========================
    // Key 6: the Secrets and Space wheel
    // =========================

    private static boolean spaceConcealment(Mob mob, LivingEntity target, ServerLevel sl) {
        boolean hostel = MobSpells.hasSequence(mob, PlaneswalkerSecrets.HOSTEL_SEQUENCE);
        double radius = hostel ? PlaneswalkerSecrets.HOSTEL_RADIUS : PlaneswalkerSecrets.CONCEAL_RADIUS;
        int ticks = hostel ? PlaneswalkerSecrets.HOSTEL_TICKS : PlaneswalkerSecrets.CONCEAL_TICKS;
        Vec3 center = mob.position();
        float doorYaw = mob.getYRot() - 180f;
        String tag = "ks_mob_conceal_" + mob.getId() + "_" + sl.getGameTime();
        PlaneswalkerFx.spaceConcealment(sl, mob, center, radius, ticks, doorYaw, true, tag);
        Later.run(sl, 2, () -> {                                                   // a Spatial Cage: closed at once
            if (!MobSpells.casterStillHere(mob, sl)) return;
            for (LivingEntity enemy : MobSpells.enemiesAround(mob, sl, center, radius)) mark(mob, sl, enemy, STARLIT_TICKS);
            Dome.at(center, radius)
                    .lasts(ticks - 2)
                    .keepsEnemiesIn()
                    .stopsProjectiles()
                    .onEnd(() -> PlaneswalkerFx.concealmentEnd(sl, center, radius, tag))
                    .raise(mob, sl, CONCEAL_DOME);
        });
        for (int t = 10; t < ticks; t += 10) {                                     // it and its friends inside: hidden, healed
            boolean heal = t % 20 == 0;
            Later.run(sl, t, () -> {
                if (!MobSpells.casterStillHere(mob, sl) || !Dome.isRaised(mob, CONCEAL_DOME)) return;
                for (LivingEntity friend : MobSpells.friendsAround(mob, sl, center, radius)) {
                    if (net.lukario.circleofinevitability.combat.Support.blocked(mob, friend)) continue;
                    Concealment.hide(friend, 15);
                    if (heal && friend.getHealth() < friend.getMaxHealth()) {
                        friend.heal(PlaneswalkerSecrets.CONCEAL_HEAL);
                        PlaneswalkerFx.concealedHeal(sl, friend);
                    }
                }
            });
        }
        return true;
    }

    private static boolean transfiguration(Mob mob, LivingEntity target, ServerLevel sl) {
        int layers = MobSpells.hasSequence(mob, PlaneswalkerSecrets.MORE_LAYERS_SEQUENCE) ? PlaneswalkerSecrets.MORE_LAYERS : PlaneswalkerSecrets.LAYERS;
        int ticks = PlaneswalkerSecrets.TRANSFIG_TICKS;
        String tag = "ks_mob_transfig_" + mob.getId();
        PlaneswalkerFx.transfiguration(sl, mob, layers, ticks, tag);
        Substitute.arm(mob, ticks, layers, (saved, source, amount, level) -> {
            Vec3 from = mob.position();
            Vec3 side = Spells.rightOf(mob).scale(mob.getRandom().nextBoolean() ? 1 : -1);
            Vec3 to = Teleport.canGo(mob) ? Spells.freeSpotNear(mob, level, from, side, PlaneswalkerSecrets.LAYER_STEP) : null;
            if (to != null) MobSpells.stepTo(mob, level, to);
            int left = Substitute.charges(mob);
            PlaneswalkerFx.layerTorn(level, mob, from, to != null ? to : from, left);
            if (left <= 0) PlaneswalkerFx.transfigurationEnd(level, mob, tag);
        });
        Later.run(sl, ticks, () -> PlaneswalkerFx.transfigurationEnd(sl, mob, tag));
        return true;
    }

    private static boolean exile(Mob mob, LivingEntity target, ServerLevel sl) {
        int ticks = MobSpells.hasSequence(mob, PlaneswalkerSecrets.EXILE_LONGEST_SEQUENCE) ? PlaneswalkerSecrets.EXILE_LONGEST
                : MobSpells.hasSequence(mob, PlaneswalkerSecrets.EXILE_LONGER_SEQUENCE) ? PlaneswalkerSecrets.EXILE_LONGER
                : PlaneswalkerSecrets.EXILE_TICKS;
        Set<LivingEntity> exiled = new LinkedHashSet<>();
        exiled.add(target);
        if (MobSpells.hasSequence(mob, PlaneswalkerSecrets.EXILE_LONGEST_SEQUENCE)) {
            for (LivingEntity other : MobSpells.enemiesAround(mob, sl, mob.position(), PlaneswalkerSecrets.EXILE_RANGE)) {
                if (exiled.size() >= PlaneswalkerSecrets.EXILE_MANY) break;
                if (marked(mob, other)) exiled.add(other);
            }
        }
        MobSpells.face(mob, target);
        for (LivingEntity one : exiled) {
            MARKS.remove(one.getUUID());                                         // the mark is used up
            int time = Spells.isBoss(one) ? PlaneswalkerSecrets.EXILE_BOSS : ticks;
            PlaneswalkerFx.exile(sl, mob, one);
            Later.run(sl, PlaneswalkerFx.EXILE_SWALLOWED, () -> {
                if (!one.isAlive() || one.level() != sl) return;
                Vec3 at = one.position();
                String tag = "ks_mob_exile_" + one.getId();
                if (!Exile.banish(one, time, at, (who, level) -> {
                    PlaneswalkerFx.exileReturn(level, at, tag);
                    if (mob.isAlive() && mob.level() == level) Spells.strike(mob, who, PlaneswalkerSecrets.EXILE_DAMAGE);
                    else who.hurt(who.damageSources().magic(), PlaneswalkerSecrets.EXILE_DAMAGE);
                })) return;
                PlaneswalkerFx.exiled(sl, one, at, time, tag);
            });
        }
        return true;
    }

    private static double tearingRange(Mob mob) {
        return MobSpells.hasSequence(mob, PlaneswalkerSecrets.TEARING_WIDE_SEQUENCE) ? PlaneswalkerSecrets.TEARING_WIDE_RANGE
                : PlaneswalkerSecrets.TEARING_RANGE;
    }

    private static boolean spaceTearing(Mob mob, LivingEntity target, ServerLevel sl) {
        boolean wide = MobSpells.hasSequence(mob, PlaneswalkerSecrets.TEARING_WIDE_SEQUENCE);
        double radius = wide ? PlaneswalkerSecrets.TEARING_WIDE_RADIUS : PlaneswalkerSecrets.TEARING_RADIUS;
        MobSpells.face(mob, target);
        PlaneswalkerFx.spaceTearing(sl, mob, target, radius);
        if (wide) PlaneswalkerFx.spaceTearing(sl, mob, mob, radius);
        Later.run(sl, PlaneswalkerFx.TEAR_LANDS, () -> {
            if (!MobSpells.casterStillHere(mob, sl)) return;
            Set<LivingEntity> torn = new LinkedHashSet<>();
            if (target.isAlive() && target.level() == sl) {
                if (Spells.isEnemy(mob, target)) torn.add(target);
                torn.addAll(MobSpells.enemiesAround(mob, sl, target.position(), radius));
            }
            if (wide) torn.addAll(MobSpells.enemiesAround(mob, sl, mob.position(), radius));
            for (LivingEntity one : torn) {
                Spells.strike(mob, one, PlaneswalkerSecrets.TEARING_DAMAGE);
                storm(mob, sl, one);
            }
        });
        return true;
    }

    /** The space-time storm: STORM_DAMAGE and Slowness II each second for STORM_SECONDS. */
    private static void storm(Mob mob, ServerLevel sl, LivingEntity target) {
        if (!target.isAlive()) return;
        int seconds = PlaneswalkerSecrets.STORM_SECONDS;
        PlaneswalkerFx.storm(sl, target, seconds * 20, "ks_mob_storm_" + target.getId());
        for (int s = 1; s <= seconds; s++) {
            Later.run(sl, s * 20, () -> {
                if (!target.isAlive() || target.level() != sl) return;
                PlaneswalkerFx.stormTick(sl, target);
                Spells.keepEffect(target, MobEffects.SLOWNESS, 1, 25);
                if (MobSpells.casterStillHere(mob, sl)) Spells.strike(mob, target, PlaneswalkerSecrets.STORM_DAMAGE);
            });
        }
    }

    // =========================
    // Starlight and Replication
    // =========================

    private static boolean toyBox(Mob mob, LivingEntity target, ServerLevel sl) {
        Vec3 center = MobSpells.groundUnder(mob, sl, target);
        double radius = PlaneswalkerStarlight.TOY_RADIUS;
        int ticks = PlaneswalkerStarlight.TOY_TICKS;
        String tag = "ks_mob_toy_" + mob.getId() + "_" + sl.getGameTime();
        List<LivingEntity> toys = new ArrayList<>();
        MobSpells.face(mob, target);
        Zone.at(center, radius)
                .height(4.0)
                .lasts(ticks)
                .every(10)
                .onEnter(enemy -> {
                    if (Toy.isToy(enemy)) return;
                    if (enemy instanceof Player || enemy.getMaxHealth() > PlaneswalkerStarlight.TOY_MAX_HEALTH) {
                        enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, PlaneswalkerStarlight.TOY_SLOWED, 2));
                        PlaneswalkerFx.toySlowed(sl, enemy, PlaneswalkerStarlight.TOY_SLOWED);
                        return;
                    }
                    int left = Math.max(20, Zone.ticksLeft(mob, TOY_ZONE));
                    PlaneswalkerFx.toyed(sl, enemy, left, tag);
                    Later.run(sl, PlaneswalkerFx.TOY_SHRUNK, () -> {
                        if (enemy.isAlive() && Zone.isOpen(mob, TOY_ZONE) && Toy.make(enemy, Math.max(20, Zone.ticksLeft(mob, TOY_ZONE)))) toys.add(enemy);
                    });
                })
                .onInside((enemy, ticksInside) -> {
                    if (Toy.isToy(enemy) && ticksInside % 20 == 0) PlaneswalkerFx.toyTick(sl, enemy);
                })
                .onEnd(() -> {
                    for (LivingEntity toy : toys) {
                        if (!Toy.isToy(toy)) continue;
                        Toy.release(toy);
                        PlaneswalkerFx.toyReleased(sl, toy, tag);
                    }
                    toys.clear();
                    PlaneswalkerFx.toyBoxEnd(sl, center, tag);
                })
                .open(mob, sl, TOY_ZONE);
        PlaneswalkerFx.toyBox(sl, mob, center, radius, ticks, tag);
        return true;
    }

    private static void studySeen(LivingEntity caster, ServerLevel sl, Casts.Cast cast) {
        if (!cast.copyable()) return;
        MobAbility power = MobAbilities.forCast(cast);
        if (power == null) return;
        for (Mob mob : sl.getEntitiesOfClass(Mob.class, caster.getBoundingBox().inflate(StudyRules.RANGE),
                one -> Planeswalker.isPlaneswalker(one, PlaneswalkerReplication.SEQUENCE))) {
            int sequence = BeyonderMobs.sequence(mob);
            double gain = StudyRules.gain(sequence, cast.sequence());
            if (gain > 0 && power.sequence() >= sequence && StudyRules.witnesses(mob, caster)) {
                PlaneswalkerReplication.MEMORY.add(mob, power.storageId(), gain);
            }
        }
    }

    private static List<MobAbility> remembered(Mob mob, LivingEntity target, ServerLevel sl) {
        List<MobAbility> usable = new ArrayList<>();
        var memory = PlaneswalkerReplication.MEMORY;
        for (String id : memory.data(mob).keySet()) {
            if (!memory.complete(mob, id)) continue;
            MobAbility power = MobAbilities.byId(id);
            if (power != null && power.sequence() >= BeyonderMobs.sequence(mob) && MobCasting.inReach(mob, power, target)
                    && (power.when() == null || power.when().test(mob, target, sl))) usable.add(power);
        }
        return usable;
    }

    private static boolean replication(Mob mob, LivingEntity target, ServerLevel sl) {
        List<MobAbility> powers = remembered(mob, target, sl);
        if (powers.isEmpty()) return false;
        MobAbility copy = powers.get(mob.getRandom().nextInt(powers.size()));
        MobSpells.face(mob, target);
        boolean cast = Echo.weaker(mob, PlaneswalkerReplication.STRENGTH, () -> copy.cast().run(mob, target, sl));
        if (cast) PlaneswalkerFx.replication(sl, mob);
        return cast;
    }

    private static boolean spaceFragmentation(Mob mob, LivingEntity target, ServerLevel sl) {
        boolean annihilation = MobSpells.hasSequence(mob, PlaneswalkerStarlight.DOOR_SEQUENCE);
        double radius = annihilation ? PlaneswalkerStarlight.ANNIHILATION_RADIUS : PlaneswalkerStarlight.FRAGMENTATION_RADIUS;
        float dps = annihilation ? PlaneswalkerStarlight.ANNIHILATION_DPS : PlaneswalkerStarlight.FRAGMENTATION_DPS;
        float collapse = annihilation ? PlaneswalkerStarlight.ANNIHILATION_COLLAPSE : PlaneswalkerStarlight.FRAGMENTATION_COLLAPSE;
        Vec3 center = MobSpells.groundUnder(mob, sl, target);
        Vec3 middle = center.add(0, 1.5, 0);
        int ticks = PlaneswalkerStarlight.FRAGMENTATION_TICKS;
        String tag = "ks_mob_fragment_" + mob.getId() + "_" + sl.getGameTime();
        MobSpells.face(mob, target);
        Zone.at(center, radius)
                .height(8.0)
                .lasts(ticks)
                .every(5)
                .onInside((enemy, ticksInside) -> {
                    Spells.pull(enemy, middle, PlaneswalkerStarlight.FRAGMENTATION_PULL, 0.02);
                    if (ticksInside % 20 != 0) return;
                    Spells.keepEffect(enemy, MobEffects.SLOWNESS, 1, 30);
                    Spells.keepEffect(enemy, MobEffects.MINING_FATIGUE, 1, 30);
                    Spells.strike(mob, enemy, dps);
                })
                .onPulse(ticksLeft -> {
                    PlaneswalkerFx.fragmentationTick(sl, center, radius);
                    for (Projectile shot : Spells.hostileShotsAround(mob, sl, middle, radius)) {
                        Vec3 away = shot.position().subtract(middle);
                        if (away.lengthSqr() < 1.0E-4) continue;
                        shot.setDeltaMovement(shot.getDeltaMovement().add(away.normalize().scale(PlaneswalkerStarlight.FRAGMENTATION_BEND)));
                        shot.hurtMarked = true;
                    }
                })
                .onEnd(() -> {
                    PlaneswalkerFx.fragmentationCollapse(sl, center, radius, tag);
                    if (!MobSpells.casterStillHere(mob, sl)) return;
                    for (LivingEntity enemy : MobSpells.enemiesAround(mob, sl, middle, radius)) Spells.strike(mob, enemy, collapse);
                })
                .open(mob, sl, FRAGMENTATION_ZONE);
        PlaneswalkerFx.spaceFragmentation(sl, mob, center, radius, ticks, tag);
        return true;
    }

    private static boolean starlightSeal(Mob mob, LivingEntity target, ServerLevel sl) {
        int sealed = Spells.isBoss(target) ? PlaneswalkerStarlight.SEAL_BOSS : PlaneswalkerStarlight.SEAL_TICKS;
        String tag = "ks_mob_seal_" + target.getId();
        MobSpells.face(mob, target);
        PlaneswalkerFx.starlightSeal(sl, mob, target, sealed, tag);
        Later.run(sl, PlaneswalkerFx.SEALED_AT, () -> {
            if (target.isAlive()) Seal.apply(target, sealed);
        });
        Later.run(sl, PlaneswalkerFx.SEALED_AT + sealed, () -> {
            if (!Seal.isSealed(target)) PlaneswalkerFx.sealEnd(sl, target, tag);
        });
        return true;
    }

    private static boolean labyrinth(Mob mob, LivingEntity target, ServerLevel sl) {
        Vec3 center = MobSpells.groundUnder(mob, sl, target);
        double radius = PlaneswalkerStarlight.LABYRINTH_RADIUS;
        int ticks = PlaneswalkerStarlight.LABYRINTH_TICKS;
        String tag = "ks_mob_labyrinth_" + mob.getId() + "_" + sl.getGameTime();
        MobSpells.face(mob, target);
        PlaneswalkerFx.labyrinth(sl, mob, center, radius, ticks, tag);
        int risen = PlaneswalkerFx.LABYRINTH_RISEN;
        Later.run(sl, risen, () -> {
            if (!MobSpells.casterStillHere(mob, sl)) return;
            Enclosure.at(center, radius)
                    .height(8.0)
                    .lasts(ticks - risen)
                    .every(20)
                    .onInside(enemy -> {
                        Spells.keepEffect(enemy, MobEffects.SLOWNESS, 2, 30);
                        Root.apply(enemy, 30, RootRestriction.TELEPORT);
                        PlaneswalkerFx.lost(sl, enemy, 30);
                    })
                    .onLoop((enemy, from, to) -> PlaneswalkerFx.labyrinthLoop(sl, from, to))
                    .onEnd(() -> PlaneswalkerFx.labyrinthEnd(sl, center, radius, tag))
                    .open(mob, sl, LABYRINTH_ENCLOSURE);
        });
        return true;
    }

    private static boolean alternateWorld(Mob mob, LivingEntity target, ServerLevel sl) {
        Vec3 center = mob.position();
        double radius = PlaneswalkerStarlight.WORLD_RADIUS;
        int ticks = PlaneswalkerStarlight.WORLD_TICKS;
        String tag = "ks_mob_world_" + mob.getId() + "_" + sl.getGameTime();
        PlaneswalkerFx.alternateWorld(sl, mob, center, radius, ticks, tag);
        int unfolded = PlaneswalkerFx.WORLD_UNFOLDED;
        Later.run(sl, unfolded, () -> {
            if (!MobSpells.casterStillHere(mob, sl)) return;
            Enclosure.at(center, radius)
                    .height(24.0)
                    .lasts(ticks - unfolded)
                    .every(20)
                    .onInside(enemy -> Root.apply(enemy, 30, RootRestriction.TELEPORT))
                    .onLoop((enemy, from, to) -> PlaneswalkerFx.labyrinthLoop(sl, from, to))
                    .onPulse(ticksLeft -> PlaneswalkerFx.alternateWorldTick(sl, center, radius))
                    .onEnd(() -> PlaneswalkerFx.alternateWorldEnd(sl, center, radius, tag))
                    .open(mob, sl, WORLD_ENCLOSURE);
        });
        return true;
    }

    /** A mob's Omnipresence: its afterimages stand round it and take the hits meant for it (they repeat nothing). */
    private static boolean omnipresence(Mob mob, LivingEntity target, ServerLevel sl) {
        int ticks = PlaneswalkerStarlight.OMNI_TICKS;
        String tag = "ks_mob_omni_" + mob.getId();
        int[] index = {0};
        PlaneswalkerFx.omnipresence(sl, mob, ticks, tag);
        Substitute.arm(mob, ticks, PlaneswalkerStarlight.AFTERIMAGES, (saved, source, amount, level) ->
                PlaneswalkerFx.afterimageStruck(level, mob, tag, Math.min(PlaneswalkerStarlight.AFTERIMAGES - 1, index[0]++)));
        Later.run(sl, ticks, () -> PlaneswalkerFx.omnipresenceEnd(sl, mob, tag));
        return true;
    }

    private static boolean closeTheDoor(Mob mob, LivingEntity target, ServerLevel sl) {
        Vec3 center = mob.position();
        double radius = PlaneswalkerStarlight.CLOSE_RADIUS;
        int ticks = PlaneswalkerStarlight.CLOSE_TICKS;
        String tag = "ks_mob_close_" + mob.getId() + "_" + sl.getGameTime();
        PlaneswalkerFx.closeTheDoor(sl, mob, center, radius, ticks, tag);
        Later.run(sl, PlaneswalkerFx.DOORS_SHUT, () -> {
            if (!MobSpells.casterStillHere(mob, sl)) return;
            forceOut(mob, sl, center, radius);
            for (LivingEntity enemy : MobSpells.enemiesAround(mob, sl, center, radius)) doubleHolds(mob, sl, enemy);
            Zone.at(center, radius)
                    .height(24.0)
                    .lasts(ticks)
                    .every(10)
                    .onEnter(enemy -> PlaneswalkerFx.doorsClosed(sl, enemy, Zone.ticksLeft(mob, CLOSE_ZONE), tag))
                    .onInside((enemy, ticksInside) -> Root.apply(enemy, 15, RootRestriction.TELEPORT))
                    .onPulse(ticksLeft -> forceOut(mob, sl, center, radius))
                    .open(mob, sl, CLOSE_ZONE);
        });
        return true;
    }

    /** The hidden that are not its friends come out of hiding. */
    private static void forceOut(Mob mob, ServerLevel sl, Vec3 center, double radius) {
        AABB area = new AABB(center, center).inflate(radius);
        for (LivingEntity hidden : sl.getEntitiesOfClass(LivingEntity.class, area,
                one -> one.isAlive() && Concealment.isHidden(one) && !Spells.isFriend(mob, one)
                        && one.position().distanceTo(center) <= radius)) {
            Concealment.reveal(hidden);
            PlaneswalkerFx.forcedOut(sl, hidden);
        }
    }

    /** Every Seal, root and mark on this enemy starts over CLOSE_LONGER as long as it had left. */
    private static void doubleHolds(Mob mob, ServerLevel sl, LivingEntity enemy) {
        float longer = PlaneswalkerStarlight.CLOSE_LONGER;
        if (Seal.isSealed(enemy)) Seal.apply(enemy, Math.round(Seal.ticksLeft(enemy) * longer));
        for (RootRestriction restriction : RootRestriction.values()) {
            int left = Root.ticksLeft(enemy, restriction);
            if (left > 0) Root.apply(enemy, Math.round(left * longer), restriction);
        }
        Mark mark = MARKS.get(enemy.getUUID());
        if (mark != null && mark.mob().equals(mob.getUUID())) {
            long left = mark.until() - sl.getGameTime();
            if (left > 0) mark(mob, sl, enemy, Math.round(left * longer));
        }
    }
}
