package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorLook.*;

/**
 * How the seven locks look and sound: the row of small stars over an enemy, a lock that springs open, all of them open, the Slam that bangs them shut,
 * and the Permission somebody would need. Visual only.
 *
 *   row(viewer, who, open)        again every ROW_EVERY ticks for as long as the viewer is to see it: only they do, and it always faces them
 *   opens(eyes, who, authority)   a lock springs open: its sign, large, before the body, and its own sound
 *   control(viewer, who)          with row, from three open locks on
 *   allOpen(eyes, who)            the seventh
 *   bangShut(eyes, who)           the Slam (or milk) shuts them
 *   onceBitten(viewer, who)       it is safe from what you just did: nobody falls for the same thing twice in a row
 *   permission(eyes, who, authority), permissionBegins(eyes, holder, authority), reach(viewer, radius)
 */
public final class LocksFx {

    /** Show the row again this often. */
    public static final int ROW_EVERY = 10;
    /** The locks hang this far over a head. */
    private static final double OVER = .42;

    private LocksFx() {}

    /** The seven stars over 'who', dark while shut and lit while open. Only 'viewer' sees them, turned towards them. */
    public static void row(ServerPlayer viewer, Entity who, Set<Authority> open) {
        Eyes eyes = Eyes.only(viewer);
        for (Authority authority : Authority.values()) {
            hang(eyes, SHELF.of("lock_" + authority.id).key(0, pose().frame(open.contains(authority) ? 2 : 0)), who, viewer);
        }
    }

    /** Three open locks: it is in your control. A small key stands over the row. Show it with the row. */
    public static void control(ServerPlayer viewer, Entity who) {
        hang(Eyes.only(viewer), SHELF.of("control").swings(ROW_EVERY), who, viewer);
    }

    /** It is safe from the hold that has just ended: a small shut lock with a star, for 'ticks'. */
    public static void onceBitten(ServerPlayer viewer, Entity who, int ticks) {
        Eyes.only(viewer).over(SHELF.still("once_bitten", 0, ticks), who, OVER + 1, viewer);
    }

    private static void hang(Eyes eyes, ModelFx fx, Entity who, ServerPlayer viewer) {
        eyes.over(fx.lifetime(ROW_EVERY + 1).scale(Math.clamp(who.getBbWidth() / .9f, .8f, 2.5f)), who, OVER, viewer);
    }

    /** A lock springs open: its sign before the body, its dust, its voice. 'viewer' is who opened it (the sign faces them); null: nobody. */
    public static void opens(Eyes eyes, Entity who, Authority authority, Entity viewer) {
        float size = .75f * bodySize(who);
        ModelFx sign = SHELF.run("opens_" + authority.id, 18).scale(size).during(0, 5, pose().scale(1f).forward(who.getBbWidth() * .5f + .35f), Ease.OUT_BACK);
        eyes.on(sign, who, new Vec3(0, who.getBbHeight() * .55, 0), Eyes.facingYaw(who, viewer));
        eyes.burst(stars(authority), chest(who), 8, .04, .14);
        eyes.burst(dust(authority), chest(who), 6, .02, .08);
        authority.sound(eyes, chest(who), 1f);
    }

    /** All seven are open: they fly together round the head, and light breaks out. */
    public static void allOpen(Eyes eyes, Entity who) {
        eyes.over(SHELF.run("all_open", 34).scale(bodySize(who) * .8f).spin(6f), who, -.1, null);
        for (Authority authority : Authority.values()) eyes.burst(stars(authority), top(who), 4, .08, .2);
        DoorSounds.play(eyes, top(who), "all_open", 1.4f, 1f);
    }

    /** They bang shut, all at once. */
    public static void bangShut(Eyes eyes, Entity who, Entity viewer) {
        eyes.over(SHELF.run("all_shut", 14).scale(bodySize(who) * .5f), who, OVER, viewer);
        eyes.burst(LINK, top(who).add(0, .4, 0), 8, .05, .14);
        DoorSounds.play(eyes, top(who), "locks_shut", 1f, 1f);
    }

    /** Whoever does what needs your Permission meets the sign of the authority. Give it Eyes.only(them) to let only them see it. */
    public static void permission(Eyes eyes, Entity who, Authority authority) {
        Vec3 spot = who.getEyePosition().add(who.getLookAngle().scale(1.6));
        eyes.facing(SHELF.comes("permission_" + authority.id, 6, 28).scale(.8f), spot, who.getLookAngle().scale(-1));
        eyes.burst(stars(authority), spot, 6, .03, .1);
        authority.sound(eyes, spot, 1f);
        DoorSounds.play(eyes, spot, "refused", 1f, 1f);
    }

    /** An authority is yours from now on: its seal closes round you. */
    public static void permissionBegins(Eyes eyes, Entity holder, Authority authority) {
        eyes.over(SHELF.comes("permission_" + authority.id, 14, 60).scale(1.4f), holder, .9, null);
        eyes.at(SHELF.still("permission_ground", 0, 60).key(6, pose().scale(1f)).key(40, pose().scale(12f), Ease.OUT).spin(1f), holder.position().add(0, .06, 0), 0);
        eyes.ring(stars(authority), holder.position().add(0, .3, 0), 1, 24, .12);
        DoorSounds.play(eyes, holder.position(), "permission", 1.4f, 1f);
        eyes.later(18, () -> authority.sound(eyes, holder.position(), 1f));
    }

    /** How far your Permissions reach, drawn on the ground round you, only for you. */
    public static void reach(ServerPlayer viewer, double radius, int ticks) {
        Eyes.only(viewer).at(SHELF.still("permission_ground", 0, ticks).scale((float) (2 * radius)).spin(.2f), viewer.position().add(0, .06, 0), 0);
    }
}
