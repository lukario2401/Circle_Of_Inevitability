package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sublunary_eye;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sublunary_eye.SublunaryEyeFx.Status;
import net.lukario.circleofinevitability.camera.DetachedCamera;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Echo;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Painting;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Marks;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Weight;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Key 3, the Canvas wheel (docs/pathways/sublunary_eye/SUBLUNARY_EYE.md, "Key 3: Canvas"). Every entry is a Painting
 * (combat/Painting): painted in the air where you aim (PAINT_RANGE, on the block face it meets or in the air), it hangs
 * and waits; an enemy that keeps it in view for the stare takes its effect. Golden Sun, Boat in a Storm and Self
 * Portrait are field Paintings that work from the moment they hang. Every number is a fresh canvas: a Painting fades to
 * two thirds over its life (Painting.power), and from Literature Enthusiast (6) Paintings are fully real (REAL_*).
 */
final class SublunaryEyeCanvas {

    private SublunaryEyeCanvas() {}

    // =========================
    // Every Painting
    // =========================
    static final double PAINT_RANGE = 20.0;
    static final double PAINT_IN_AIR = 8.0;                 // nothing in the way: it hangs this far ahead
    static final int HANG_TICKS = 900;                      // 45 seconds...
    static final int HANG_TICKS_REAL = 1800;                // ...90 from Literature Enthusiast (6)
    static final int STARE_TICKS = 60;                      // 3 seconds in view...
    static final int STARE_TICKS_REAL = 40;                 // ...2 from Literature Enthusiast (6)
    static final double STARE_RANGE = 20.0;
    static final double STARE_ANGLE = 55.0;
    static final float REAL_STRENGTH = 1.3f;                // effects 30% stronger from Literature Enthusiast (6)
    static final int MAX_EACH = 3;                          // of each kind at once; a fourth replaces the oldest

    // Riot of Colours (Painter 7): Nausea II, Falter, Madness; it keeps hanging, and every second a struck enemy keeps
    // looking adds a Madness; at its height (status/Madness, 10) the enemy collapses into Slumber
    static final int RIOT_SEQUENCE = SublunaryEye.PAINTER;
    static final int RIOT_COST = 1250;
    static final int RIOT_TICKS = 120;
    static final float RIOT_FALTER = 0.4f;
    static final int RIOT_MADNESS = 2;
    static final int RIOT_SLUMBER = 100;
    static final String RIOT = "observer_riot";            // status/Marks on the struck

    // Itching House (Painter 7): Enfeebled, Falter, Slowness I, no sprinting
    static final int ITCHING_SEQUENCE = SublunaryEye.PAINTER;
    static final int ITCHING_COST = 1250;
    static final int ITCHING_TICKS = 160;
    static final float ITCHING_ENFEEBLE = 0.4f;
    static final float ITCHING_FALTER = 0.25f;
    static final String ITCHING = "observer_itching";

    // Golden Sun (Painter 7), a field: allies warmed and cleansed, the evil and undead burned and unable to heal,
    // the summons and marionettes of enemies unmade once
    static final int SUN_SEQUENCE = SublunaryEye.PAINTER;
    static final int SUN_COST = 1250;
    static final double SUN_RADIUS = 7.0;
    static final int SUN_TICKS = 240;
    static final float SUN_BURN = 5f;

    // Boat in a Storm (Literature Enthusiast 6), a field: fire out, allies fire resistant, enemies slowed and shoved
    static final int STORM_SEQUENCE = SublunaryEye.LITERATURE_ENTHUSIAST;
    static final int STORM_COST = 2450;
    static final double STORM_RADIUS = 9.0;
    static final int STORM_TICKS = 200;
    static final double STORM_SHOVE = 0.8;

    // Self Portrait (Literature Enthusiast 6), a field, one at a time: cast again to look through it for PORTRAIT_LOOK;
    // while it hangs, what you cast is repeated from it at PORTRAIT_ECHO (combat/Echo)
    static final int PORTRAIT_SEQUENCE = SublunaryEye.LITERATURE_ENTHUSIAST;
    static final int PORTRAIT_COST = 2450;
    static final int PORTRAIT_TICKS = 1800;
    static final float PORTRAIT_ECHO = 0.5f;
    static final double PORTRAIT_REACH = 64.0;              // you echo from it only this close
    static final String PORTRAIT_VIEW = "observer_self_portrait";        // data/.../camera_presets
    // what the portrait does not repeat: your own sight and fiction, and the Paintings themselves
    static final Set<String> NOT_ECHOED = Set.of("totem_territory", "true_sight", "many_angles", "read_intent",
            "riot_of_colours", "itching_house", "golden_sun", "boat_in_a_storm", "self_portrait", "giants_fist",
            "painted_mark", "hide_in_painting", "painted_face", "manifest_knight", "manifest_archer");

    // Giant's Fist (Literature Enthusiast 6): the painted giant's fist smashes down on whoever saw it
    static final int FIST_SEQUENCE = SublunaryEye.LITERATURE_ENTHUSIAST;
    static final int FIST_COST = 3000;
    static final double FIST_RADIUS = 5.0;
    static final float FIST_DAMAGE = 90f;
    static final int FIST_HEAVY = 2;
    static final int FIST_HEAVY_TICKS = 80;
    static final int FIST_ROOT = 30;

    /** Where a canvas hangs: its middle, and which way its front looks. */
    record Spot(Vec3 at, Vec3 facing) {}

    // =========================
    // The Canvas entries: what each hangs and how (the Gallery folds and unfolds them through this)
    // =========================

    /**
     * Hangs one Painting now (no painting strokes): at 'spot', 'strength' times as strong, 'aged' ticks into a life of
     * 'lasts' ticks (0: the usual length for this painter). Null if it could not hang (no life left, the painter gone).
     */
    @FunctionalInterface
    interface Hanger {
        Painting.Hung hang(LivingEntity player, ServerLevel sl, Spot spot, float strength, int aged, int lasts);
    }

    /** A Canvas entry: its wheel key, name, canvas, Sequence, cost and wheel picture, and how it hangs. */
    record Kind(String key, String name, SublunaryEyeFx.Painting look, int sequence, int cost, String icon, Hanger hanger) {
        /** What its hung Paintings are called in combat/Painting. */
        String hungKind() {
            return "observer_" + key;
        }
    }

    static final Kind RIOT_KIND = new Kind("riot_of_colours", "Riot of Colours", SublunaryEyeFx.Painting.RIOT_OF_COLOURS,
            RIOT_SEQUENCE, RIOT_COST, SublunaryEyeFx.WHEEL_RIOT_OF_COLOURS, SublunaryEyeCanvas::hangRiot);
    static final Kind ITCHING_KIND = new Kind("itching_house", "Itching House", SublunaryEyeFx.Painting.ITCHING_HOUSE,
            ITCHING_SEQUENCE, ITCHING_COST, SublunaryEyeFx.WHEEL_ITCHING_HOUSE, SublunaryEyeCanvas::hangItching);
    static final Kind SUN_KIND = new Kind("golden_sun", "Golden Sun", SublunaryEyeFx.Painting.GOLDEN_SUN,
            SUN_SEQUENCE, SUN_COST, SublunaryEyeFx.WHEEL_GOLDEN_SUN, SublunaryEyeCanvas::hangGoldenSun);
    static final Kind STORM_KIND = new Kind("boat_in_a_storm", "Boat in a Storm", SublunaryEyeFx.Painting.BOAT_IN_A_STORM,
            STORM_SEQUENCE, STORM_COST, SublunaryEyeFx.WHEEL_BOAT_IN_A_STORM, SublunaryEyeCanvas::hangStorm);
    static final Kind PORTRAIT_KIND = new Kind("self_portrait", "Self Portrait", SublunaryEyeFx.Painting.SELF_PORTRAIT,
            PORTRAIT_SEQUENCE, PORTRAIT_COST, SublunaryEyeFx.WHEEL_SELF_PORTRAIT, SublunaryEyeCanvas::hangPortrait);
    static final Kind FIST_KIND = new Kind("giants_fist", "Giant's Fist", SublunaryEyeFx.Painting.GIANTS_FIST,
            FIST_SEQUENCE, FIST_COST, SublunaryEyeFx.WHEEL_GIANTS_FIST, SublunaryEyeCanvas::hangFist);

    /** Every Canvas entry, in wheel order. A new Painting entry: a Kind here, and the Gallery folds it too. */
    static final List<Kind> KINDS = List.of(RIOT_KIND, ITCHING_KIND, SUN_KIND, STORM_KIND, PORTRAIT_KIND, FIST_KIND);

    /** The Canvas entry with this wheel key, or null. */
    static Kind kind(String key) {
        for (Kind kind : KINDS) {
            if (kind.key().equals(key)) return kind;
        }
        return null;
    }

    /** The Canvas entry a hung Painting belongs to (by its kind in combat/Painting), or null for any other Painting. */
    static Kind kindOfHung(String hungKind) {
        for (Kind kind : KINDS) {
            if (kind.hungKind().equals(hungKind)) return kind;
        }
        return null;
    }

    /** A hung canvas of these entries: which entry, and the tag its model was drawn under (to take it away). */
    record Hanging(Kind kind, String tag) {}

    private static final Map<String, Hanging> HANGING = new HashMap<>();

    /** What a hung Painting of these entries is, or null (someone else's kind, or already down). */
    static Hanging hanging(Painting.Hung hung) {
        return HANGING.get(hung.id());
    }

    // =========================
    // Painting and hanging
    // =========================

    /** Where 'player' is aiming a canvas: on the block face it meets (a floor: standing on it), else in the air. */
    static Spot spotFor(LivingEntity player, ServerLevel sl) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 flat = Spells.flatLook(player);
        BlockHitResult hit = sl.clip(new ClipContext(eye, eye.add(look.scale(PAINT_RANGE)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        if (hit.getType() == HitResult.Type.MISS) return new Spot(eye.add(look.scale(PAINT_IN_AIR)), flat.scale(-1));
        Direction face = hit.getDirection();
        Vec3 normal = new Vec3(face.getStepX(), face.getStepY(), face.getStepZ());
        if (face.getAxis().isVertical()) {
            // a floor or a ceiling: the canvas stands upright on it, facing you
            Vec3 at = hit.getLocation().add(0, face == Direction.UP ? 1.2 : -1.2, 0).subtract(flat.scale(0.2));
            return new Spot(at, flat.scale(-1));
        }
        return new Spot(hit.getLocation().add(normal.scale(0.06)), normal);
    }

    static int paintTicks(LivingEntity player) {
        if (SublunaryEye.grown(player, SublunaryEye.DIMENSIONAL_SHADOW)) return 0;
        return SublunaryEye.grown(player, SublunaryEye.PIXIE) ? SublunaryEyeFx.PAINT_TICKS_PIXIE : SublunaryEyeFx.PAINT_TICKS;
    }

    static float strength(LivingEntity player) {
        return SublunaryEye.grown(player, SublunaryEye.LITERATURE_ENTHUSIAST) ? REAL_STRENGTH : 1f;
    }

    static int hangTicks(LivingEntity player) {
        return SublunaryEye.grown(player, SublunaryEye.LITERATURE_ENTHUSIAST) ? HANG_TICKS_REAL : HANG_TICKS;
    }

    static int stareTicks(LivingEntity player) {
        return SublunaryEye.grown(player, SublunaryEye.LITERATURE_ENTHUSIAST) ? STARE_TICKS_REAL : STARE_TICKS;
    }

    /** Paints 'look' at the spot (the strokes in the air), then runs 'hang' once the painting is done. */
    private static void paintThen(LivingEntity player, ServerLevel sl, SublunaryEyeFx.Painting look, Spot spot, Runnable hang) {
        int ticks = paintTicks(player);
        SublunaryEyeFx.paint(sl, player, spot.at(), look, ticks);
        if (ticks <= 0) {
            hang.run();
            return;
        }
        Later.run(sl, ticks, () -> {
            if (Spells.casterStillHere(player, sl)) hang.run();
        });
    }

    /**
     * A Painting that has to be seen: hangs (aged ticks into a life of 'lasts', 0 for this painter's usual), waits for the
     * stare, then 'seen' (with the canvas's power by then).
     */
    private static Painting.Hung hangSeen(LivingEntity player, ServerLevel sl, Spot spot, Kind kind, int aged, int lasts,
                                          Painting.Seen seen, Painting.Seen keepLooking) {
        int life = lasts > 0 ? lasts : hangTicks(player);
        if (aged >= life) return null;
        String tag = SublunaryEyeFx.tagFor(kind.hungKind());
        SublunaryEyeFx.Painting look = kind.look();
        Painting painting = Painting.of(kind.hungKind())
                .lasts(life).aged(aged).stare(stareTicks(player)).range(STARE_RANGE).halfAngle(STARE_ANGLE)
                .onStare((hung, viewer, progress) -> SublunaryEyeFx.paintingStare(sl, look, hung.spot(), viewer, progress))
                .onSeen((hung, viewer) -> {
                    SublunaryEyeFx.paintingSeen(sl, look, hung.spot(), viewer);
                    seen.run(hung, viewer);
                })
                .onEnd((hung, spent) -> ended(sl, kind, hung, tag, spent, null));
        if (keepLooking != null) painting.keeps().onKeepLooking(keepLooking);
        return onWall(sl, kind, spot, tag, painting.hang(player, sl, spot.at(), spot.facing(), MAX_EACH));
    }

    /** A field Painting: hangs for 'lasts' (aged ticks into it), and 'field' every second from the moment it hangs. */
    private static Painting.Hung hangField(LivingEntity player, ServerLevel sl, Spot spot, Kind kind, int lasts, int aged,
                                           int max, Painting.Field field, Runnable ended) {
        if (aged >= lasts) return null;
        String tag = SublunaryEyeFx.tagFor(kind.hungKind());
        Painting painting = Painting.of(kind.hungKind())
                .lasts(lasts).aged(aged)
                .onField(20, field)
                .onEnd((hung, spent) -> ended(sl, kind, hung, tag, spent, ended));
        return onWall(sl, kind, spot, tag, painting.hang(player, sl, spot.at(), spot.facing(), max));
    }

    /** It hangs: the canvas is drawn (as dim as it has faded) and remembered until it comes down. */
    private static Painting.Hung onWall(ServerLevel sl, Kind kind, Spot spot, String tag, Painting.Hung hung) {
        if (hung == null) return null;
        SublunaryEyeFx.hang(sl, kind.look(), spot.at(), spot.facing(), hung.ticksLeft(), tag, hung.power());
        HANGING.put(hung.id(), new Hanging(kind, tag));
        return hung;
    }

    /** It came down. Taken down whole (folded into a Gallery), the fold is the look: no fading. */
    private static void ended(ServerLevel sl, Kind kind, Painting.Hung hung, String tag, boolean spent, Runnable also) {
        HANGING.remove(hung.id());
        if (!hung.wasTakenDown()) SublunaryEyeFx.paintingEnd(sl, kind.look(), hung.spot(), tag, spent);
        if (also != null) also.run();
    }

    /**
     * Every Canvas entry: the Gallery first (the canvas aimed at folds, or one of this kind unfolds, both free), else a
     * new one is painted where you aim and hung when the painting is done.
     */
    private static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl, Kind kind) {
        AbilityWheel.Result gallery = SublunaryEyeGallery.first(player, sl, kind);
        if (gallery != null) return gallery;
        Spot spot = spotFor(player, sl);
        float strength = strength(player);
        paintThen(player, sl, kind.look(), spot, () -> kind.hanger().hang(player, sl, spot, strength, 0, 0));
        return AbilityWheel.Result.DONE;
    }

    /** One line on what a hung Painting is: who made it, what it does, how long it has left (Read Intent, Painter's Eye). */
    static String describe(Painting.Hung hung) {
        String what = switch (hung.kind()) {
            case "observer_riot_of_colours" -> "Riot of Colours: whoever keeps it in view is struck by nausea and madness";
            case "observer_itching_house" -> "Itching House: whoever keeps it in view itches, weak and slow";
            case "observer_golden_sun" -> "Golden Sun: it warms its maker's side and burns the evil";
            case "observer_boat_in_a_storm" -> "Boat in a Storm: its waves slow and shove its maker's enemies";
            case "observer_self_portrait" -> "a Self Portrait: its maker sees through it, and what they cast is cast again from it";
            case "observer_giants_fist" -> "Giant's Fist: whoever keeps it in view is smashed by the painted giant";
            default -> "a Painting (" + hung.kind() + ")";
        };
        return "Painted by " + hung.owner().getName().getString() + ". " + what + ". "
                + Math.max(1, hung.ticksLeft() / 20) + " s left, " + Math.round(hung.power() * 100) + "% of its power.";
    }

    // =========================
    // Riot of Colours
    // =========================

    static AbilityWheel.Result riotOfColours(ServerPlayer player, ServerLevel sl) {
        return cast(player, sl, RIOT_KIND);
    }

    static Painting.Hung hangRiot(LivingEntity player, ServerLevel sl, Spot spot, float strength, int aged, int lasts) {
        return hangSeen(player, sl, spot, RIOT_KIND, aged, lasts,
                (hung, victim) -> {
                    float power = hung.power() * strength;
                    String tag = SublunaryEyeFx.tagFor("riot");
                    victim.addEffect(new MobEffectInstance(MobEffects.NAUSEA, RIOT_TICKS, 1));
                    Falter.apply(victim, RIOT, Math.min(0.9f, RIOT_FALTER * power), RIOT_TICKS);
                    Marks.add(victim, RIOT, 1, RIOT_TICKS);
                    Madness.add(player, victim, Math.max(1, Math.round(RIOT_MADNESS * power)));
                    SublunaryEyeFx.riot(sl, victim, RIOT_TICKS, tag);
                    SublunaryEyeFx.status(victim, Status.RIOT, RIOT_TICKS);
                    Later.run(sl, RIOT_TICKS, () -> SublunaryEyeFx.riotEnd(sl, victim, tag));
                },
                (hung, victim) -> {
                    if (Marks.count(victim, RIOT) <= 0) return;                  // the riot has passed
                    int madness = Madness.add(player, victim, 1);
                    SublunaryEyeFx.madness(sl, victim, madness);
                });
    }

    /** Madness at its height (status/Madness) on one struck by the Riot: it collapses into Slumber. */
    static void riotBreaks(LivingEntity source, LivingEntity target) {
        if (Marks.count(target, RIOT) <= 0 || !(target.level() instanceof ServerLevel sl)) return;
        Marks.clear(target, RIOT);
        Slumber.put(target, RIOT_SLUMBER, Slumber.Kind.SLEEP);
        SublunaryEyeFx.madnessCollapse(sl, target, SublunaryEyeFx.tagFor("riot_collapse"));
    }

    // =========================
    // Itching House
    // =========================

    static AbilityWheel.Result itchingHouse(ServerPlayer player, ServerLevel sl) {
        return cast(player, sl, ITCHING_KIND);
    }

    static Painting.Hung hangItching(LivingEntity player, ServerLevel sl, Spot spot, float strength, int aged, int lasts) {
        return hangSeen(player, sl, spot, ITCHING_KIND, aged, lasts,
                (hung, victim) -> {
                    float power = hung.power() * strength;
                    String tag = SublunaryEyeFx.tagFor("itching");
                    Enfeebled.apply(victim, ITCHING, Math.min(0.8f, ITCHING_ENFEEBLE * power), ITCHING_TICKS);
                    Falter.apply(victim, ITCHING, Math.min(0.9f, ITCHING_FALTER * power), ITCHING_TICKS);
                    victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ITCHING_TICKS, 0));
                    Marks.add(victim, ITCHING, 1, ITCHING_TICKS);
                    victim.setSprinting(false);
                    SublunaryEyeFx.itching(sl, victim, ITCHING_TICKS, tag);
                    SublunaryEyeFx.status(victim, Status.ITCHING, ITCHING_TICKS);
                    Later.run(sl, ITCHING_TICKS, () -> SublunaryEyeFx.itchingEnd(sl, victim, tag));
                }, null);
    }

    /** Every tick, for every player: one who itches cannot sprint. */
    static void itchTick(Player player) {
        if (player.isSprinting() && Marks.count(player, ITCHING) > 0) player.setSprinting(false);
    }

    // =========================
    // Golden Sun
    // =========================

    static AbilityWheel.Result goldenSun(ServerPlayer player, ServerLevel sl) {
        return cast(player, sl, SUN_KIND);
    }

    static Painting.Hung hangGoldenSun(LivingEntity player, ServerLevel sl, Spot spot, float strength, int aged, int lasts) {
        int life = lasts > 0 ? lasts : SUN_TICKS;
        if (aged >= life) return null;
        Vec3 ground = Spells.groundAt(player, sl, spot.at());
        String tag = SublunaryEyeFx.tagFor("golden_sun_field");
        Set<UUID> unmade = new HashSet<>();
        Painting.Hung hung = hangField(player, sl, spot, SUN_KIND, life, aged, MAX_EACH,
                h -> sunPulse(player, sl, ground, h.power() * strength, unmade),
                () -> SublunaryEyeFx.goldenSunEnd(sl, ground, tag));
        if (hung != null) SublunaryEyeFx.goldenSun(sl, ground, SUN_RADIUS, hung.ticksLeft(), tag);
        return hung;
    }

    private static void sunPulse(LivingEntity player, ServerLevel sl, Vec3 ground, float power, Set<UUID> unmade) {
        List<LivingEntity> allies = Spells.alliesAround(player, sl, ground, SUN_RADIUS);
        if (player.position().distanceTo(ground) <= SUN_RADIUS) allies.add(player);
        for (LivingEntity ally : allies) {
            ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 50, 0));
            Spells.cleanse(ally);
            SublunaryEyeFx.sunWarm(sl, ally);
        }
        for (LivingEntity one : Spells.livingAround(player, sl, ground, SUN_RADIUS)) {
            if (unmade.contains(one.getUUID())) continue;
            LivingEntity master = masterOf(sl, one);
            if (master == null || !Spells.isEnemy(player, master)) continue;
            unmade.add(one.getUUID());                                            // the simple exorcism: once each
            SublunaryEyeFx.exorcise(sl, one.position());
            if (Marionette.isSummoned(one) || Construct.isBuilt(one)) Dispel.unmake(one);
            else if (one instanceof Mob mob) Marionette.release(mob);
        }
        for (LivingEntity enemy : Spells.enemiesAround(player, sl, ground, SUN_RADIUS)) {
            if (!Spells.isEvil(enemy)) continue;                             // the evil: undead and monsters
            Spells.strike(player, enemy, SUN_BURN * power);
            NoHeal.apply(enemy, 30);
            SublunaryEyeFx.sunBurn(sl, enemy);
        }
    }

    /** Who holds a summon, a construct or a marionette, or null for a free creature. */
    private static LivingEntity masterOf(ServerLevel sl, LivingEntity one) {
        UUID id = Marionette.isMarionette(one) || Marionette.isSummoned(one) ? Marionette.masterId(one)
                : Construct.isBuilt(one) ? Construct.ownerOf(one) : null;
        Entity master = id == null ? null : sl.getEntity(id);
        return master instanceof LivingEntity living ? living : null;
    }

    // =========================
    // Boat in a Storm
    // =========================

    static AbilityWheel.Result boatInAStorm(ServerPlayer player, ServerLevel sl) {
        return cast(player, sl, STORM_KIND);
    }

    static Painting.Hung hangStorm(LivingEntity player, ServerLevel sl, Spot spot, float strength, int aged, int lasts) {
        int life = lasts > 0 ? lasts : STORM_TICKS;
        if (aged >= life) return null;
        Vec3 ground = Spells.groundAt(player, sl, spot.at());
        String tag = SublunaryEyeFx.tagFor("storm_field");
        int[] wave = {0};
        Painting.Hung hung = hangField(player, sl, spot, STORM_KIND, life, aged, MAX_EACH,
                h -> {
                    SublunaryEyeFx.stormWave(sl, ground, STORM_RADIUS, wave[0]++ * 90f);
                    float power = h.power() * strength;
                    for (LivingEntity one : Spells.livingAround(player, sl, ground, STORM_RADIUS)) one.clearFire();
                    if (player.position().distanceTo(ground) <= STORM_RADIUS) {
                        player.clearFire();
                        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 50, 0));
                    }
                    for (LivingEntity ally : Spells.alliesAround(player, sl, ground, STORM_RADIUS)) {
                        ally.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 50, 0));
                    }
                    for (LivingEntity enemy : Spells.enemiesAround(player, sl, ground, STORM_RADIUS)) {
                        enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 1));
                        Spells.push(enemy, ground, STORM_SHOVE * power, 0.25);
                    }
                },
                () -> SublunaryEyeFx.boatInAStormEnd(sl, ground, tag));
        if (hung != null) SublunaryEyeFx.boatInAStorm(sl, ground, STORM_RADIUS, hung.ticksLeft(), tag);
        return hung;
    }

    // =========================
    // Self Portrait
    // =========================

    static boolean hasPortrait(Player player) {
        return !Painting.of(player, "observer_self_portrait").isEmpty();
    }

    static AbilityWheel.Result selfPortrait(ServerPlayer player, ServerLevel sl) {
        Painting.Hung aimed = SublunaryEyeGallery.foldTarget(player);
        if (aimed != null) return SublunaryEyeGallery.fold(player, sl, aimed);              // folding comes first, close up
        List<Painting.Hung> mine = Painting.of(player, "observer_self_portrait");
        if (!mine.isEmpty()) {
            Painting.Hung portrait = mine.getFirst();
            if (portrait.level() != sl || DetachedCamera.active(player)) return AbilityWheel.Result.REFUSED;
            Vec3 eye = portrait.spot().add(portrait.facing().scale(0.7));
            if (!DetachedCamera.at(player, PORTRAIT_VIEW, eye)) {
                Spells.tell(player, Component.literal("Your portrait cannot be looked through from here."));
                return AbilityWheel.Result.REFUSED;
            }
            SublunaryEyeFx.selfPortraitLook(sl, portrait.spot(), portrait.facing());
            return AbilityWheel.Result.FREE;
        }
        return cast(player, sl, PORTRAIT_KIND);
    }

    static Painting.Hung hangPortrait(LivingEntity player, ServerLevel sl, Spot spot, float strength, int aged, int lasts) {
        int life = lasts > 0 ? lasts : PORTRAIT_TICKS;
        Painting.Hung hung = hangField(player, sl, spot, PORTRAIT_KIND, life, aged, 1,
                h -> { },
                () -> SublunaryEyeFx.statusEnd(player, Status.SELF_PORTRAIT));
        if (hung != null) SublunaryEyeFx.status(player, Status.SELF_PORTRAIT, hung.ticksLeft());
        return hung;
    }

    /** After every cast of a player with a Self Portrait hung near: it is cast again from the portrait, at half. */
    static void portraitEcho(ServerPlayer caster, ServerLevel sl, Casts.Cast cast) {
        if (!SoulCore.getPathway(caster).equals(SublunaryEye.PATHWAY) || cast.entry() != null && NOT_ECHOED.contains(cast.entry().key())) return;
        List<Painting.Hung> mine = Painting.of(caster, "observer_self_portrait");
        if (mine.isEmpty()) return;
        Painting.Hung portrait = mine.getFirst();
        if (portrait.level() != sl || portrait.spot().distanceTo(caster.position()) > PORTRAIT_REACH) return;
        Vec3 feet = Spells.groundAt(caster, sl, portrait.spot().add(portrait.facing().scale(1.0)));
        Vec3 aim = Spells.aimPoint(caster, sl, 32);
        Echo.repeat(caster, cast, List.of(feet), PORTRAIT_ECHO, i -> SublunaryEyeFx.portraitEcho(sl, portrait.spot(), aim));
    }

    // =========================
    // Giant's Fist
    // =========================

    static AbilityWheel.Result giantsFist(ServerPlayer player, ServerLevel sl) {
        return cast(player, sl, FIST_KIND);
    }

    static Painting.Hung hangFist(LivingEntity player, ServerLevel sl, Spot spot, float strength, int aged, int lasts) {
        return hangSeen(player, sl, spot, FIST_KIND, aged, lasts,
                (hung, victim) -> {
                    float power = hung.power() * strength;
                    Vec3 ground = Spells.groundAt(player, sl, victim.position().add(0, 0.5, 0));
                    SublunaryEyeFx.giantsFist(sl, ground, FIST_RADIUS - 1);
                    Later.run(sl, SublunaryEyeFx.GIANT_FIST_LANDS, () -> {
                        if (!Spells.casterStillHere(player, sl)) return;
                        for (LivingEntity enemy : Spells.enemiesAround(player, sl, ground, FIST_RADIUS)) {
                            Spells.strike(player, enemy, FIST_DAMAGE * power);
                            Weight.put(enemy, FIST_HEAVY, FIST_HEAVY_TICKS);
                            Root.apply(enemy, FIST_ROOT, RootRestriction.MOVE);
                        }
                    });
                }, null);
    }
}
