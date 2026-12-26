package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.EatenBlocks;
import net.lukario.circleofinevitability.combat.Executions;
import net.lukario.circleofinevitability.combat.Hatchery;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Wall;
import net.lukario.circleofinevitability.combat.Weathering;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Key 5 of the Chaos Primogenitor Pathway, Banshee (Sequence 5): Death Shriek, Weakening Curse, Wings, Feathers and Rebirth (combat/Hatchery).
 * What Evil Summoning calls is in PrimogenitorSummons. Rules and numbers: docs/pathways/chaos_primogenitor/CHAOS_PRIMOGENITOR.md.
 *
 * For mobs: drawBreath (the shriek with its warning), curse, unfold and fold, throwFeathers, layEgg. A mob with its wings open hovers by itself.
 */
final class PrimogenitorBanshee implements PrimogenitorPart {

    // Death Shriek
    static final double SHRIEK_REACH = 20, SHRIEK_ANGLE = 35;
    static final float SHRIEK = 16, PER_CURSE = 0.5f;
    static final int DAZES = 20;
    /** Three curses and less health than this: death. Players hold out longer, bosses always. */
    static final float DIES_BELOW = 0.3f, PLAYER_DIES_BELOW = 0.15f;
    /** Wards, domes and walls in the way lose this share of their whole time. Glass is back after so long. */
    static final float CRACKS = 0.5f;
    static final int GLASS_BACK = 600, GLASS_MOST = 40;
    private static final int GLASS_SHOWN = 12;
    /** A mob breathes in for so long first, and everybody can see and hear it. */
    static final int BREATH = 30;
    private static final double STEP = 0.25;

    // Weakening Curse
    static final double CURSE_REACH = 32, CURSE_RADIUS = 4;
    static final int CURSE_TICKS = 400, CURSES = 3;
    static final float WEAKENS = 0.12f;
    static final String WEAKENING = "chaos_primogenitor_weakening";
    private static final Identifier THIN_ARMOUR = Physique.id(WEAKENING);
    private static final int CURSE_LOOKS = 5, CURSE_COLOUR = 0x6E8F5A;

    // Wings
    static final double GUST = 3;
    private static final double GUST_PUSH = 1.0, GUST_LIFT = 0.35;             // about 4 blocks
    /** In a fight the first seconds are free, then each costs this much Life. */
    static final int FREE_SECONDS = 20, WINGS_LIFE = 1;
    private static final int LENT = 12000, LENT_AGAIN = 600, WINGS_SHOWN = 40;
    /** How a mob hovers: so high above whom it fights, so far from it, and how fast it gets there. */
    private static final double HOVERS = 5, KEEPS_AWAY = 9, KEEPS_NEAR = 14, MOB_SPEED = 0.35;

    // Feathers
    static final double FEATHERS_REACH = 32, FEATHER_SPEED = 2.2;
    static final int FEATHERS = 7, FEATHERS_EVERY = 2;
    static final float FEATHER = 5;
    /** Whoever is not cursed is hit when it is still this near to where it was. */
    static final double FEATHER_WIDTH = 0.8;

    // Rebirth
    static final double FRIEND_REACH = 24;
    static final float EGG_HEALTH = 40, REBORN_WITH = 0.5f;
    static final int EGG_TICKS = 12000, HATCHES_IN = 100;

    static final Hatchery EGG = Hatchery.of("chaos_primogenitor_egg")
            .health(EGG_HEALTH).lasts(EGG_TICKS).hatchesIn(HATCHES_IN).returnsWith(REBORN_WITH)
            .waits("Rebirth", 0xD9EE7A)
            .onShown(egg -> PrimogenitorFxHigher.egg(egg.level(), egg.position(), egg.cracked(), egg.id()))
            .onStirs(PrimogenitorBanshee::stirs)
            .onHatched((egg, who) -> PrimogenitorFxHigher.hatches(who, egg.level(), egg.position(), egg.id()))
            .onGone(egg -> PrimogenitorFxHigher.eggBreaks(egg.level(), egg.position(), egg.id()))
            .register();

    @Override public void setUp() {
        PrimogenitorCurses.addShed((one, by, sl) -> lift(one));
        PrimogenitorCradle.addPage(PrimogenitorBanshee::eggLines);
    }

    // =========================
    // Death Shriek
    // =========================

    static AbilityWheel.Result deathShriek(ServerPlayer player, ServerLevel sl) {
        return shriek(player, sl) ? AbilityWheel.Result.DONE : ChaosPrimogenitor.refuse(player, "Nobody is there to hear it.");
    }

    /** What a mob does: a deep breath that everybody hears, and then the shriek, at whom it fights by then. False: its breath is drawn already. */
    static boolean drawBreath(LivingEntity caster, ServerLevel sl) {
        if (!BREATHING.add(caster.getUUID())) return false;
        PrimogenitorFxHigher.breathesIn(caster, sl, BREATH);
        Later.run(sl, BREATH, () -> {
            BREATHING.remove(caster.getUUID());
            if (!Spells.casterStillHere(caster, sl) || Root.has(caster, RootRestriction.ABILITIES)) return;
            if (caster instanceof Mob mob && mob.getTarget() != null) MobSpells.face(mob, mob.getTarget());
            shriek(caster, sl);
        });
        return true;
    }

    private static final Set<UUID> BREATHING = new HashSet<>();

    static boolean isBreathingIn(LivingEntity one) { return BREATHING.contains(one.getUUID()); }

    /** Death Shriek, for anyone: a cone, or on their own ground every direction. A wall stops it, glass does not. False: nobody and nothing hears it. */
    static boolean shriek(LivingEntity caster, ServerLevel sl) {
        boolean everywhere = PrimogenitorLands.onGround(caster);
        Vec3 mouth = caster.getEyePosition();
        List<LivingEntity> near = everywhere ? Spells.enemiesAround(caster, sl, mouth, SHRIEK_REACH)
                : Spells.enemiesInCone(caster, sl, mouth, caster.getLookAngle(), SHRIEK_REACH, SHRIEK_ANGLE);
        Set<BlockPos> glass = new LinkedHashSet<>();
        for (Vec3 way : ways(caster, everywhere)) sounds(sl, mouth, mouth.add(way.scale(SHRIEK_REACH)), glass);
        near.removeIf(one -> !reaches(sl, mouth, one, glass));
        List<Vec3> barriers = crackBarriers(caster, sl, mouth, everywhere);
        if (near.isEmpty() && glass.isEmpty() && barriers.isEmpty()) return false;

        PrimogenitorFxHigher.shriek(caster, sl, SHRIEK_REACH, everywhere);
        crackGlass(caster, sl, glass);
        barriers.forEach(at -> PrimogenitorFxHigher.shriekCracks(sl, at));
        float strength = SHRIEK * ChaosPrimogenitor.might(caster, ChaosPrimogenitor.BANSHEE) * (everywhere ? PrimogenitorLands.ON_GROUND : 1);
        for (LivingEntity one : near) goesThrough(caster, one, strength, sl);
        return true;
    }

    private static void goesThrough(LivingEntity caster, LivingEntity one, float strength, ServerLevel sl) {
        int curses = stacks(one);
        pierce(caster, one, strength * (1 + PER_CURSE * curses));
        boolean dead = curses >= CURSES && Executions.finish(caster, one, one instanceof Player ? PLAYER_DIES_BELOW : DIES_BELOW, 0) == Executions.Outcome.ENDED;
        PrimogenitorFxHigher.shriekHits(one, sl, dead);
        if (one.isAlive()) Root.apply(one, Spells.holdLength(one, DAZES), RootRestriction.EVERYTHING);
    }

    /** A blow of this Pathway that no armour stops: a third of it is Life. What it came to. */
    static float pierce(LivingEntity caster, LivingEntity target, float damage) {
        float before = target.getHealth();
        Spells.strikeWhole(caster, target, damage);
        float done = Math.max(0, before - target.getHealth());
        PrimogenitorLife.taken(caster, target, done);
        return done;
    }

    /** The middle of the cone and its edge, or a ring in every direction: along these it looks for glass and walls. */
    private static List<Vec3> ways(LivingEntity caster, boolean everywhere) {
        List<Vec3> ways = new ArrayList<>();
        float yaw = caster.getYRot(), pitch = caster.getXRot();
        if (everywhere) {
            for (int up = -20; up <= 40; up += 20) for (int turn = 0; turn < 360; turn += 15) ways.add(Vec3.directionFromRotation(-up, yaw + turn));
            return ways;
        }
        Vec3 along = Vec3.directionFromRotation(pitch, yaw), side = Vec3.directionFromRotation(0, yaw + 90), above = side.cross(along).normalize();
        ways.add(along);
        for (double share : new double[]{0.3, 0.65, 1}) {
            double wide = Math.tan(Math.toRadians(SHRIEK_ANGLE * share));
            for (int turn = 0; turn < 360; turn += 30) {
                double angle = Math.toRadians(turn);
                ways.add(along.add(side.scale(Math.cos(angle) * wide)).add(above.scale(Math.sin(angle) * wide)).normalize());
            }
        }
        return ways;
    }

    /** Its body or its head is enough. */
    private static boolean reaches(ServerLevel sl, Vec3 mouth, LivingEntity one, Set<BlockPos> glass) {
        return sounds(sl, mouth, one.getBoundingBox().getCenter(), glass) || sounds(sl, mouth, one.getEyePosition(), glass);
    }

    /** Does it get from here to there? Glass on the way is noted and does not stop it. */
    private static boolean sounds(ServerLevel sl, Vec3 from, Vec3 to, Set<BlockPos> glass) {
        Vec3 way = to.subtract(from);
        int steps = (int) Math.ceil(way.length() / STEP);
        BlockPos last = null;
        for (int step = 1; step <= steps; step++) {
            Vec3 at = from.add(way.scale(step / (double) steps));
            BlockPos pos = BlockPos.containing(at);
            if (!sl.isLoaded(pos)) return false;
            BlockState state = sl.getBlockState(pos);
            if (state.isAir()) continue;
            if (isGlass(state)) {
                if (!pos.equals(last) && glass.size() < GLASS_MOST) glass.add(pos);
                last = pos;
                continue;
            }
            for (AABB box : state.getCollisionShape(sl, pos).toAabbs()) if (box.move(pos).contains(at)) return false;
        }
        return true;
    }

    private static boolean isGlass(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().contains("glass");
    }

    private static void crackGlass(LivingEntity caster, ServerLevel sl, Set<BlockPos> glass) {
        int shown = 0;
        for (BlockPos pos : glass) if (EatenBlocks.eat(caster, sl, pos, GLASS_BACK) && shown++ < GLASS_SHOWN) PrimogenitorFxHigher.shriekCracks(sl, Vec3.atCenterOf(pos));
    }

    /** Every ward, dome and wall of an enemy in its way: half of its time is gone. Struck by a second shriek it breaks. Where they stand. */
    private static List<Vec3> crackBarriers(LivingEntity caster, ServerLevel sl, Vec3 mouth, boolean everywhere) {
        List<Vec3> where = new ArrayList<>();
        Set<Object> cracked = new HashSet<>();
        for (Vec3 way : ways(caster, everywhere)) {
            Vec3 end = mouth.add(way.scale(SHRIEK_REACH));
            for (Dome.Raised dome : Dome.crossedBy(sl, mouth, end)) {
                if (!Spells.isEnemy(caster, dome.owner()) || !cracked.add(Dome.snapshot(dome.owner(), dome.name()))) continue;
                Dome.weaken(dome.owner(), dome.name(), DAZES);
                where.add(dome.center().add(mouth.subtract(dome.center()).normalize().scale(dome.radius())));
            }
            for (Wall.Raised wall : Wall.crossedBy(sl, mouth, end)) {
                if (!Spells.isEnemy(caster, wall.owner()) || !cracked.add(wall.token())) continue;
                Wall.weaken(wall.owner(), wall.name(), DAZES);
                where.add(crossing(sl, wall, mouth, end));
            }
        }
        Vec3 middle = everywhere ? mouth : mouth.add(caster.getLookAngle().scale(SHRIEK_REACH / 2));
        Weathering.wear(sl, middle, everywhere ? SHRIEK_REACH : SHRIEK_REACH * 0.6, owner -> owner != caster && Spells.isEnemy(caster, owner), CRACKS);
        return where;
    }

    /** Where that line goes through that wall. */
    private static Vec3 crossing(ServerLevel sl, Wall.Raised wall, Vec3 from, Vec3 to) {
        double before = 0, behind = 1;
        for (int i = 0; i < 6; i++) {
            double half = (before + behind) / 2;
            boolean crossed = Wall.crossedBy(sl, from, from.lerp(to, half)).stream().anyMatch(one -> one.token() == wall.token());
            if (crossed) behind = half;
            else before = half;
        }
        return from.lerp(to, behind);
    }

    // =========================
    // Weakening Curse
    // =========================

    private static final class Weakened {
        final LivingEntity target;
        LivingEntity caster;
        int stacks;
        long until;

        Weakened(LivingEntity target) {
            this.target = target;
        }

        boolean isOver() { return target.isRemoved() || !target.isAlive() || target.level().getGameTime() >= until; }
    }

    private static final Map<UUID, Weakened> CURSED = new HashMap<>();

    static AbilityWheel.Result weakeningCurse(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, CURSE_REACH);
        if (target == null) return ChaosPrimogenitor.refuse(player, "There is nobody there to curse.");
        curse(player, target, sl);
        return AbilityWheel.Result.DONE;
    }

    /** Weakening Curse on that one and every enemy beside it, for anyone. */
    static void curse(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        Set<LivingEntity> all = new LinkedHashSet<>();
        all.add(target);
        all.addAll(Spells.enemiesAround(caster, sl, target.getBoundingBox().getCenter(), CURSE_RADIUS));
        for (LivingEntity one : all) weaken(caster, one, sl);
    }

    /** One more on this one, three at most. All of them last their full time again. */
    static void weaken(LivingEntity caster, LivingEntity one, ServerLevel sl) {
        Weakened curse = CURSED.get(one.getUUID());
        if (curse == null || curse.target != one || curse.isOver()) CURSED.put(one.getUUID(), curse = new Weakened(one));
        curse.caster = caster;
        curse.stacks = Math.min(CURSES, curse.stacks + 1);
        curse.until = sl.getGameTime() + CURSE_TICKS;
        float share = WEAKENS * curse.stacks;
        Enfeebled.apply(one, WEAKENING, share, CURSE_TICKS);
        Physique.keep(one, Attributes.ARMOR, THIN_ARMOUR, -share, Operation.ADD_MULTIPLIED_TOTAL, true);
        PrimogenitorFxHigher.curseLaid(caster, one, sl, curse.stacks);
        if (one instanceof Player player) HudCounter.show(player, WEAKENING, PrimogenitorFx.SMALL + "weakening_" + curse.stacks, "Weakened", curse.stacks, CURSES, CURSE_COLOUR);
    }

    /** How many Weakening Curses are on it: 0 to 3. */
    static int stacks(LivingEntity one) {
        Weakened curse = CURSED.isEmpty() ? null : CURSED.get(one.getUUID());
        return curse == null || curse.isOver() ? 0 : curse.stacks;
    }

    /** Who laid the last one on it, or null. */
    static @Nullable LivingEntity cursedBy(LivingEntity one) { return stacks(one) == 0 ? null : CURSED.get(one.getUUID()).caster; }

    /** They come off. */
    static void lift(LivingEntity one) {
        if (CURSED.remove(one.getUUID()) == null) return;
        Enfeebled.remove(one, WEAKENING);
        Physique.remove(one, Attributes.ARMOR, THIN_ARMOUR);
        if (one instanceof Player player) HudCounter.hide(player, WEAKENING);
    }

    private static void tendCurses(long time) {
        for (Weakened curse : List.copyOf(CURSED.values())) {
            if (curse.isOver()) lift(curse.target);
            else if (time % 20 == 0 && curse.target.level() instanceof ServerLevel sl) PrimogenitorFxHigher.cursed(curse.target, sl, curse.stacks);
        }
    }

    // =========================
    // Wings
    // =========================

    private static final class Wings {
        final LivingEntity who;
        int age, fought;

        Wings(LivingEntity who) {
            this.who = who;
        }
    }

    private static final Map<UUID, Wings> OPEN = new HashMap<>();

    /** Folding them costs nothing. */
    static AbilityWheel.Result wings(ServerPlayer player, ServerLevel sl) {
        if (hasWings(player)) {
            fold(player);
            return AbilityWheel.Result.FREE;
        }
        unfold(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static boolean hasWings(LivingEntity one) { return OPEN.containsKey(one.getUUID()); }

    /** The wings open, and the gust throws back every enemy that stands close. For anyone: a mob hovers over whom it fights. */
    static void unfold(LivingEntity caster, ServerLevel sl) {
        if (OPEN.putIfAbsent(caster.getUUID(), new Wings(caster)) != null) return;
        PrimogenitorFxHigher.wingsOpen(caster, sl);
        PrimogenitorFxHigher.wings(caster, sl, true);
        for (LivingEntity one : Spells.enemiesAround(caster, sl, caster.position(), GUST)) Spells.push(one, caster.position(), GUST_PUSH, GUST_LIFT);
        if (caster instanceof Player player) Flight.grant(player, LENT);
    }

    static void fold(LivingEntity one) {
        if (OPEN.remove(one.getUUID()) == null) return;
        if (one.level() instanceof ServerLevel sl) PrimogenitorFxHigher.wingsFold(one, sl);
        if (!(one instanceof Player player)) FallGuard.protect(one, Flight.FALL_GUARD_TICKS);
        else if (PrimogenitorForms.current(player) < 0) Flight.end(player);                      // a form that flies keeps its own
    }

    private static void tendWings() {
        for (Wings wings : List.copyOf(OPEN.values())) {
            LivingEntity who = wings.who;
            if (!who.isAlive() || who.isRemoved()) {
                OPEN.remove(who.getUUID(), wings);
                continue;
            }
            if (!(who.level() instanceof ServerLevel sl)) continue;
            wings.age++;
            if (who instanceof ServerPlayer player && !carries(player, wings)) continue;
            if (who instanceof Mob mob) hover(mob, sl);
            if (wings.age % WINGS_SHOWN == 0) PrimogenitorFxHigher.wings(who, sl, !who.onGround());
        }
    }

    /** The flight goes on, and in a fight it is paid. False: they have folded. */
    private static boolean carries(ServerPlayer player, Wings wings) {
        if (wings.age % 20 != 0) return true;
        if (!Flight.has(player)) {                                                              // something took the air from under them
            fold(player);
            return false;
        }
        if (Flight.ticksLeft(player) < LENT_AGAIN && (player.getAbilities().flying || Flight.ticksLeft(player) <= 40)) Flight.grant(player, LENT);
        wings.fought = PrimogenitorLife.inFight(player) ? wings.fought + 1 : 0;
        if (wings.fought <= FREE_SECONDS || player.getAbilities().instabuild) return true;
        if (PrimogenitorLife.lacks(player, WINGS_LIFE).isEmpty()) {
            PrimogenitorLife.pay(player, WINGS_LIFE);
            return true;
        }
        Spells.tell(player, Component.literal("You have no Life left to beat your wings with."));
        fold(player);
        return false;
    }

    /** A mob has no hands on its flight: it stays above whom it fights, neither near nor far. */
    private static void hover(Mob mob, ServerLevel sl) {
        mob.resetFallDistance();
        if (mob.isNoAi() || Root.has(mob, RootRestriction.MOVE)) return;
        LivingEntity foe = mob.getTarget();
        Vec3 way = foe == null ? Vec3.ZERO : foe.position().subtract(mob.position()).multiply(1, 0, 1);
        double far = way.length(), go = far > KEEPS_NEAR ? MOB_SPEED : far < KEEPS_AWAY && far > 0.1 ? -MOB_SPEED : 0;
        double height = foe == null ? Spells.groundAt(mob, sl, mob.position()).y + HOVERS / 2 : foe.getY() + HOVERS;
        double lift = Math.clamp((height - mob.getY()) * 0.15, -MOB_SPEED, MOB_SPEED);
        Vec3 wanted = (far < 0.1 ? Vec3.ZERO : way.scale(go / far)).add(0, lift + mob.getGravity(), 0);
        mob.setDeltaMovement(mob.getDeltaMovement().lerp(wanted, 0.3));
        mob.hurtMarked = true;
    }

    // =========================
    // Feathers
    // =========================

    static AbilityWheel.Result feathers(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, FEATHERS_REACH);
        if (target == null) return ChaosPrimogenitor.refuse(player, "There is nobody there to throw them at.");
        throwFeathers(player, target, sl);
        return AbilityWheel.Result.DONE;
    }

    /** Seven feathers, one after another, for anyone. */
    static void throwFeathers(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        Later.times(sl, 0, FEATHERS_EVERY, FEATHERS, number -> {
            if (!Spells.casterStillHere(caster, sl) || !target.isAlive() || target.level() != sl) return;
            Vec3 from = caster.getEyePosition(), aimed = target.getBoundingBox().getCenter();
            int flight = Math.max(2, (int) Math.ceil(from.distanceTo(aimed) / FEATHER_SPEED));
            PrimogenitorFxHigher.feathers(caster, target, sl, number, flight);
            Later.run(sl, flight, () -> arrives(caster, target, from, aimed, sl));
        });
    }

    /** It cuts whoever is still about where it was. The cursed it finds wherever they are. */
    private static void arrives(LivingEntity caster, LivingEntity target, Vec3 from, Vec3 aimed, ServerLevel sl) {
        if (!Spells.casterStillHere(caster, sl) || !target.isAlive() || target.level() != sl) return;
        if (stacks(target) == 0 && (Spells.distanceToBody(target, aimed) > FEATHER_WIDTH || !Spells.clearLine(caster, sl, from, aimed))) return;
        PrimogenitorFxHigher.featherHits(target, sl);
        Vec3 way = target.getDeltaMovement();
        ChaosPrimogenitor.strike(caster, target, FEATHER * ChaosPrimogenitor.might(caster, ChaosPrimogenitor.BANSHEE));
        target.setDeltaMovement(way);                                                           // a feather cuts and does not push: else the first ones would throw it out of the way of the rest
    }

    // =========================
    // Rebirth
    // =========================

    static AbilityWheel.Result rebirth(ServerPlayer player, ServerLevel sl) {
        LivingEntity friend = Spells.aimAlly(player, sl, FRIEND_REACH);
        LivingEntity whose = friend == null || Marionette.isMarionette(friend) || Hatchery.isEgg(friend) ? player : friend;     // whoever is only here for a while has no use for one
        if (!layEgg(player, whose, sl)) return ChaosPrimogenitor.refuse(player, "An egg cannot lie here.");
        Spells.tell(player, Component.literal(whose == player ? "It waits for you." : "It waits for " + whose.getName().getString() + "."));
        return AbilityWheel.Result.DONE;
    }

    /** Lays an egg where the caster stands, for that one, for anyone. False: it cannot lie there. */
    static boolean layEgg(LivingEntity caster, LivingEntity whose, ServerLevel sl) {
        Vec3 at = Spells.groundAt(caster, sl, caster.position());
        Hatchery.Egg egg = EGG.lay(caster, whose, sl, at);
        if (egg == null) return false;
        PrimogenitorFxHigher.eggLaid(caster, sl, whose, at);
        if (whose != caster) Spells.tell(whose, Component.literal("An egg waits for you, should you die."));
        return true;
    }

    private static void stirs(Hatchery.Egg egg, LivingEntity who) {
        fold(who);
        lift(who);
        PrimogenitorFxHigher.eggStirs(who, egg.level(), egg.position(), HATCHES_IN, egg.id());
        Spells.tell(who, Component.literal("You are on your way to the egg. If it breaks before you are there, you are gone."));
    }

    /** Eggs they have laid, and one that somebody has laid for them. */
    private static List<PrimogenitorCradle.Line> eggLines(ServerPlayer player) {
        List<Hatchery.Egg> eggs = new ArrayList<>(EGG.laidBy(player));
        Hatchery.Egg own = EGG.of(player);
        if (own != null && !eggs.contains(own)) eggs.add(own);
        return eggs.stream().map(egg -> PrimogenitorCradle.line("egg", egg.whose().equals(player.getUUID()) ? "Your egg" : "Egg of " + egg.whoseName(),
                (int) Math.ceil(egg.health()) + "/" + (int) egg.maxHealth() + " health, " + PrimogenitorCradle.time(egg.ticksLeft()) + " left, "
                        + PrimogenitorCradle.away(player, egg.level(), egg.position()), "Whoever it is for hatches from it when they die.")).toList();
    }

    /** The last answer to a killing blow: a second heart and a child have been asked before. */
    @Override public boolean dying(LivingDeathEvent event) {
        return EGG.takes(event.getEntity(), event.getSource());
    }

    // =========================
    // Moments
    // =========================

    @Override public void serverTick(long time) {
        if (!OPEN.isEmpty()) tendWings();
        if (!CURSED.isEmpty() && time % CURSE_LOOKS == 0) tendCurses(time);
    }

    @Override public void died(LivingDeathEvent event) {
        lift(event.getEntity());
        fold(event.getEntity());
    }

    @Override public void clearState(Player player) {
        fold(player);
        lift(player);
    }

    @Override public void leaves(ServerPlayer player) {
        clearState(player);
        for (Weakened curse : List.copyOf(CURSED.values())) if (curse.caster == player) lift(curse.target);
    }

    @Override public void stops() {
        OPEN.clear();
        CURSED.clear();
        BREATHING.clear();
    }
}
