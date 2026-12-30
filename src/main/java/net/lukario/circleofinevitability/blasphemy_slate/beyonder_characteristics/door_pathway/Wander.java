package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import org.jspecify.annotations.Nullable;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.SpaceFx.Way;
import net.lukario.circleofinevitability.combat.AirSwings;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.NightSlept;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.Invulnerable;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.feature.EndPlatformFeature;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Wander: a Door to another world, one line in says(...) and one case in goes(...) for each. */
final class Wander {

    static final double WITH = 4, FREE = 1000, PANES = 64, DEAD = 16, ASLEEP = 48, BURNS = 4, SEES = 48, HOLDS = 10;
    static final int STARS = 400, MIRROR = 400, SLEEPS = 160, GREAT_SLEEPS = 60, HIGHER = 200, UP = 40;
    static final float BOSS = 80, LANDS = 60, FAST = .25f, WALKS = .05f;
    private static final String CHOSEN = "wander";

    private record Stars(ServerLevel level, Vec3 home, long until) {}
    private static final Map<UUID, Stars> ASTRAL = new HashMap<>();
    private static final Map<UUID, Long> MIRRORS = new HashMap<>(), HIGH = new HashMap<>();

    private Wander() {}

    static void init() { AirSwings.on(Wander::strikesThrough); }

    static int opens(Way way) { return switch (way) { case NETHER, END, OVERWORLD, ASTRAL -> 3; case MIRROR, UNDERWORLD, DREAM, COSMOS -> 2; case HIGHER -> 1; }; }

    static String says(Way way) {
        return switch (way) {
            case NETHER, END, OVERWORLD -> "You arrive at one of your Coordinates there, or at a safe spot. From Sequence 0 on: look at an enemy, and it goes alone.";
            case ASTRAL -> "For 20 seconds you fly above the world among the stars, nothing touches you, and you come down wherever you like within 1,000 blocks.";
            case MIRROR -> "Stand near glass, water or ice. For 20 seconds you walk behind every pane, unseen. Press again, looking at a pane within 64 blocks, and you come out of it.";
            case UNDERWORLD -> "The dead go home: the undead within 16 blocks sink away, bosses among them take 80 damage. What you dropped at your last death lies there for you.";
            case DREAM -> "Whoever you look at sleeps for 8 seconds, players 3, with the Position and Concealment locks open. With nobody in sight you and your friends sleep through the night.";
            case COSMOS -> "Two Doors: the enemy goes in at one and comes out of the other 40 blocks up, burning. 60 damage where it lands, to every enemy within 4 blocks.";
            case HIGHER -> "For 10 seconds you see everything within 48 blocks and strike through every wall. Whoever flees finds one Door after another in the way.";
        };
    }

    static void choose(ServerPlayer player) {
        String now = Kept.chosen(player, CHOSEN);
        AbilityList list = AbilityList.create("door_wander").title("Where does the Door lead?");
        for (Way way : Way.values()) list.row(DoorPathway.icon("wander_" + way.id), way.title, DoorPathway.isDoor(player, opens(way)) ? "" : "Sequence " + opens(way)).description(says(way)).locked(!DoorPathway.isDoor(player, opens(way))).marked(now.equals(way.id));
        boolean knows = history(player) != null;
        list.row(DoorPathway.icon("wander"), "The Historical Void", knows ? "a page of your book" : "shut").description("It is not yours to enter. It opens if you have recorded the power of somebody who can: the page is read, and there it is.").locked(!knows).marked(now.equals(HISTORY));
        list.onPick((you, picks) -> { if (!picks.isEmpty()) Kept.choose(you, CHOSEN, picks.getFirst() < Way.values().length ? Way.values()[picks.getFirst()].id : HISTORY); }).open(player);
    }

    private static final String HISTORY = "history", HISTORICAL = "Historical Void";

    /** The page that opens the Historical Void, or null. */
    private static @Nullable String history(ServerPlayer player) {
        for (Book.Leaf leaf : Book.leaves(player)) if (Book.what(leaf.what()) instanceof Book.What what && what.name().contains(HISTORICAL)) return leaf.what();
        return null;
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (isInMirror(player)) return comesOut(player, sl);
        if (Kept.chosen(player, CHOSEN).equals(HISTORY) && history(player) instanceof String page) {
            Kept.chooseAll(player, "page", List.of(page));
            return Reading.cast(player, sl);
        }
        for (Way way : Way.values()) if (way.id.equals(Kept.chosen(player, CHOSEN)) && DoorPathway.isDoor(player, opens(way))) return goes(player, sl, way);
        choose(player);
        return AbilityWheel.Result.FREE;
    }

    static AbilityWheel.Result goes(ServerPlayer player, ServerLevel sl, Way way) {
        return switch (way) {
            case NETHER -> travels(player, sl, way, Level.NETHER);
            case END -> travels(player, sl, way, Level.END);
            case OVERWORLD -> travels(player, sl, way, Level.OVERWORLD);
            case ASTRAL -> astral(player, sl);
            case MIRROR -> mirror(player, sl);
            case UNDERWORLD -> underworld(player, sl);
            case DREAM -> dreams(player, sl);
            case COSMOS -> cosmos(player, sl);
            case HIGHER -> higher(player, sl);
        };
    }

    private static String tag(Entity who) { return Space.tag("wander", who); }

    /** The gate before you; what happens happens when it is open. */
    private static void gate(ServerPlayer player, ServerLevel sl, Way way, Runnable then) {
        Vec3 at = player.position().add(Spells.flatLook(player).scale(2));
        SpaceFx.wander(Eyes.all(sl), at, player.getYRot() + 180, way, 40, tag(player));
        Later.run(sl, SpaceFx.GATE_OPEN, () -> { if (Spells.casterStillHere(player, sl)) then.run(); });
        Later.run(sl, 40, () -> SpaceFx.wanderEnds(Eyes.all(sl), at, player.getYRot() + 180, way, tag(player)));
    }

    private static List<LivingEntity> company(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> all = new ArrayList<>(Spells.alliesAround(player, sl, player.position(), WITH));
        all.remove(player);
        all.add(player);                                                                    // you go last
        return all;
    }

    // ---------- the three worlds one can stand in ----------

    private static AbilityWheel.Result travels(ServerPlayer player, ServerLevel sl, Way way, ResourceKey<Level> world) {
        ServerLevel to = sl.getServer().getLevel(world);
        if (to == null) return DoorPathway.refuse(player, "There is no such world here.");
        LivingEntity sent = DoorPathway.isDoor(player, 0) ? Eye.of(player).enemy(player, 32) : null;
        if (to == sl) return DoorPathway.refuse(player, "You are there already.");
        if (sent != null && Spells.cannotBeMoved(sent)) return DoorPathway.refuse(player, "Nothing moves that one.");
        gate(player, sl, way, () -> {
            Vec3 there = arrival(player, sl, to);
            for (LivingEntity one : sent != null ? List.of(sent) : company(player, sl)) {
                Vec3 spot = Teleport.standNear(one, to, there, 4);
                if (sent != null) DoorLocks.open(player, one, Authority.SPACE);
                DoorLocks.takes(one, to, spot == null ? there : spot, sent != null ? 0 : 100);
            }
            DoorsFx.comesOut(Eyes.all(to), there);
        });
        return AbilityWheel.Result.DONE;
    }

    /** The nearest Coordinate one has there, or a safe spot. */
    private static Vec3 arrival(ServerPlayer player, ServerLevel from, ServerLevel to) {
        double scale = DimensionType.getTeleportationScale(from.dimensionType(), to.dimensionType());
        Vec3 wanted = new Vec3(player.getX() * scale, player.getY(), player.getZ() * scale), best = null;
        for (Coordinates.Coordinate one : Coordinates.all(player)) if (one.isIn(to) && (best == null || one.at().distanceToSqr(wanted) < best.distanceToSqr(wanted))) best = one.at();
        if (best != null) {
            SafeSpots.load(to, best);
            return best;
        }
        if (to.dimension() == Level.END) {
            BlockPos platform = ServerLevel.END_SPAWN_POINT;
            EndPlatformFeature.createEndPlatform(to, platform.below(), true);
            return Vec3.atBottomCenterOf(platform);
        }
        SafeSpots.load(to, wanted, 24);
        if (to.dimension() == Level.NETHER) {
            for (int y = 96; y > 32; y -= 6) if (SafeSpots.closest(player, to, new Vec3(wanted.x, y, wanted.z), 6, true) instanceof Vec3 spot) return spot;
            Vec3 room = new Vec3(wanted.x, 64, wanted.z);                                   // nothing but stone or lava: a small room
            for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(room).offset(-1, -1, -1), BlockPos.containing(room).offset(1, 2, 1)))
                to.setBlockAndUpdate(pos, pos.getY() < 64 || pos.getY() > 65 ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.AIR.defaultBlockState());
            return room;
        }
        BlockPos top = to.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(wanted));
        Vec3 spot = SafeSpots.landing(player, to, Vec3.atBottomCenterOf(top), 24, true);
        return spot == null ? Vec3.atBottomCenterOf(top) : spot;
    }

    // ---------- the Astral World ----------

    private static AbilityWheel.Result astral(ServerPlayer player, ServerLevel sl) {
        gate(player, sl, Way.ASTRAL, () -> {
            for (LivingEntity one : company(player, sl)) if (one instanceof ServerPlayer you) {
                ASTRAL.put(you.getUUID(), new Stars(sl, you.position(), sl.getGameTime() + STARS));
                Invulnerable.grant(you, STARS);
                Flight.grant(you, STARS);
                you.getAbilities().setFlyingSpeed(FAST);
                you.onUpdateAbilities();
                SpaceFx.astralSelf(Eyes.all(sl), you, STARS, tag(you));
            }
        });
        return AbilityWheel.Result.DONE;
    }

    static boolean isAmongStars(LivingEntity one) { return !ASTRAL.isEmpty() && ASTRAL.containsKey(one.getUUID()); }

    /** Back to the ground: the time is up, or they have struck somebody. */
    static void lands(ServerPlayer player) {
        if (ASTRAL.remove(player.getUUID()) == null) return;
        player.getAbilities().setFlyingSpeed(WALKS);
        player.onUpdateAbilities();
        Flight.end(player);
        Invulnerable.end(player);
        FallGuard.protect(player, 400);
        SpaceFx.wanderEnds(Eyes.all(player.level()), player.position(), player.getYRot(), Way.ASTRAL, tag(player));
    }

    // ---------- the Mirror World ----------

    private static AbilityWheel.Result mirror(ServerPlayer player, ServerLevel sl) {
        List<BlockPos> panes = Spells.reflectionNear(sl, player.position(), 6);
        if (panes.isEmpty()) return DoorPathway.refuse(player, "There is no glass, water or ice within 6 blocks.");
        Vec3 pane = Vec3.atCenterOf(panes.getFirst());
        SpaceFx.mirrorPane(Eyes.all(sl), pane, Spells.yawOf(player.position().subtract(pane)), 30, tag(player));
        gate(player, sl, Way.MIRROR, () -> {
            for (LivingEntity one : company(player, sl)) {
                Concealment.hide(one, MIRROR);
                MIRRORS.put(one.getUUID(), sl.getGameTime() + MIRROR);
            }
        });
        return AbilityWheel.Result.DONE;
    }

    static boolean isInMirror(Player player) { return !MIRRORS.isEmpty() && MIRRORS.getOrDefault(player.getUUID(), 0L) > player.level().getGameTime() && Concealment.isHidden(player); }

    private static AbilityWheel.Result comesOut(ServerPlayer player, ServerLevel sl) {
        BlockPos pane = Spells.reflectionAimed(player, sl, PANES, 3);
        if (pane == null) return DoorPathway.refuse(player, "Look at glass, water or ice within 64 blocks.");
        Vec3 at = Vec3.atCenterOf(pane), spot = Teleport.standNear(player, sl, at.add(player.position().subtract(at).normalize()), 3);
        if (spot == null) return DoorPathway.refuse(player, "There is no room before that pane.");
        MIRRORS.remove(player.getUUID());
        SpaceFx.mirrorPane(Eyes.all(sl), at, Spells.yawOf(player.position().subtract(at)), 30, tag(player));
        Blink.blinks(player, sl, spot);
        Concealment.reveal(player);
        return AbilityWheel.Result.DONE;
    }

    // ---------- the Underworld ----------

    private static AbilityWheel.Result underworld(ServerPlayer player, ServerLevel sl) {
        gate(player, sl, Way.UNDERWORLD, () -> {
            double radius = DoorPathway.grownReach(player, 2, DEAD);
            SpaceFx.underworld(Eyes.all(sl), player.position(), radius, 80, tag(player));
            for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), radius)) {
                if (!one.is(EntityTypeTags.UNDEAD)) continue;
                DoorLocks.open(player, one, Authority.SPACE);
                if (DoorLocks.great(one) || Beyonders.isBeyonder(one)) DoorPathway.strike(player, one, Space.grown(player, 2, BOSS), true);
                else {
                    SpaceFx.sinksAway(Eyes.all(sl), one);
                    Spells.execute(player, one);
                }
            }
            player.getLastDeathLocation().ifPresent(death -> {
                ServerLevel there = sl.getServer().getLevel(death.dimension());
                if (there == null) return;
                Vec3 at = Vec3.atCenterOf(death.pos());
                SafeSpots.load(there, at, 16);
                Later.run(sl, 30, () -> {                                                   // what lies there needs a moment to be there
                    for (ItemEntity item : there.getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(12))) {
                        ItemEntity found = new ItemEntity(sl, player.getX(), player.getY() + .3, player.getZ(), item.getItem().copy());
                        found.setNoPickUpDelay();
                        found.setTarget(player.getUUID());
                        if (player.isAlive() && player.level() == sl && sl.addFreshEntity(found)) item.discard();
                    }
                });
            });
        });
        return AbilityWheel.Result.DONE;
    }

    // ---------- Dreams ----------

    private static AbilityWheel.Result dreams(ServerPlayer player, ServerLevel level) {
        Eye eye = Eye.of(player);
        ServerLevel sl = eye.level();
        LivingEntity target = eye.enemy(player, ASLEEP);
        if (target != null) {
            int ticks = DoorPathway.holdFor(player, target, "dream", DoorPathway.grownTime(player, 2, DoorLocks.great(target) ? GREAT_SLEEPS : SLEEPS));
            if (ticks == 0 || !Slumber.put(target, ticks, Slumber.Kind.DEEP)) return DoorPathway.refuse(player, "It does not sleep.");
            SpaceFx.dream(Eyes.all(sl), target, ticks, tag(target));
            DoorLocks.open(player, target, Authority.POSITION);
            DoorLocks.open(player, target, Authority.CONCEALMENT);
            return AbilityWheel.Result.DONE;
        }
        if (level.dimensionType().defaultClock().isEmpty() || !level.isDarkOutside()) return DoorPathway.refuse(player, "Nobody is in sight, and it is not night.");
        gate(player, level, Way.DREAM, () -> {
            level.dimensionType().defaultClock().ifPresent(clock -> level.clockManager().moveToTimeMarker(clock, ClockTimeMarkers.WAKE_UP_FROM_SLEEP));
            for (LivingEntity one : company(player, level)) if (one instanceof ServerPlayer you) {
                NightSlept.slept(you);
                SpaceFx.dream(Eyes.all(level), you, 40, tag(you));
            }
        });
        return AbilityWheel.Result.DONE;
    }

    // ---------- the Cosmos ----------

    private static AbilityWheel.Result cosmos(ServerPlayer player, ServerLevel level) {
        Eye eye = Eye.of(player);
        ServerLevel sl = eye.level();
        LivingEntity target = eye.enemy(player, 32);
        if (target == null) return DoorPathway.refuse(player, "Look at an enemy.");
        Vec3 at = target.position(), high = at.add(0, UP, 0);
        SpaceFx.wander(Eyes.all(sl), at, player.getYRot() + 180, Way.COSMOS, 30, tag(target));
        DoorLocks.open(player, target, Authority.SPACE);
        Later.run(sl, SpaceFx.GATE_OPEN, () -> {
            if (!target.isAlive() || target.level() != sl) return;
            boolean goes = !Spells.cannotBeMoved(target) && Teleport.fits(target, sl, high) && DoorLocks.takes(target, sl, high, 0);
            target.igniteForSeconds(5);
            if (goes) FallGuard.protect(target, 200);
            Later.repeat(sl, 1, 200, tick -> {
                if (!target.isAlive() || target.level() != sl) return false;
                if (goes && (tick < 5 || !target.onGround() && !target.isInWater() && tick < 190)) return true;
                SpaceFx.cosmosLands(Eyes.all(sl), target.position());
                for (LivingEntity one : Spells.enemiesAround(player, sl, target.position(), BURNS)) DoorPathway.strike(player, one, Space.grown(player, 2, LANDS), true);
                return false;
            });
        });
        return AbilityWheel.Result.DONE;
    }

    // ---------- a higher dimension ----------

    private static AbilityWheel.Result higher(ServerPlayer player, ServerLevel sl) {
        SpaceFx.wander(Eyes.all(sl), player.position().add(Spells.flatLook(player).scale(2)), player.getYRot() + 180, Way.HIGHER, 40, tag(player));
        HIGH.put(player.getUUID(), sl.getGameTime() + HIGHER);
        Map<UUID, Double> far = new HashMap<>();
        Later.repeat(sl, 10, HIGHER, tick -> {
            if (!Spells.casterStillHere(player, sl)) return false;
            for (LivingEntity one : Spells.livingAround(player, sl, player.position(), SEES)) EntitySight.extend(player, one, 20);
            for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), SEES)) {
                double now = one.distanceTo(player), before = far.getOrDefault(one.getUUID(), now);
                far.put(one.getUUID(), now);
                if (now < HOLDS || now - before < 1.2 || Spells.cannotBeMoved(one)) continue;
                Vec3 nearer = player.position().add(one.position().subtract(player.position()).normalize().scale(HOLDS - 4)), spot = Teleport.standNear(one, sl, nearer, 4), from = one.position();
                if (spot == null || !DoorLocks.takes(one, sl, spot, 40)) continue;
                DoorsFx.opening(Eyes.all(sl), DoorsFx.standing(1, one.getId() + tick), from, spot, one.getYRot());
                DoorLocks.open(player, one, Authority.SPACE);
                far.put(one.getUUID(), one.distanceTo(player) + 0.0);
            }
            return true;
        });
        return AbilityWheel.Result.DONE;
    }

    /** A swing at the air reaches whoever stands behind the wall. */
    private static void strikesThrough(ServerPlayer player) {
        if (HIGH.isEmpty() || HIGH.getOrDefault(player.getUUID(), 0L) <= player.level().getGameTime()) return;
        Eye.of(player).near(player, SEES, 5, true).stream().findFirst().ifPresent(one -> DoorPathway.strike(player, one, (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE), true));
    }

    // ---------- the end ----------

    /** Every tick for whoever is among the stars. */
    static void tick(ServerPlayer player, ServerLevel sl) {
        Stars stars = ASTRAL.isEmpty() ? null : ASTRAL.get(player.getUUID());
        if (stars == null) {
            if (player.tickCount % 20 == 0 && player.getAbilities().getFlyingSpeed() == FAST) {   // a crash left them fast
                player.getAbilities().setFlyingSpeed(WALKS);
                player.onUpdateAbilities();
            }
            return;
        }
        if (stars.level != sl || stars.until <= sl.getGameTime() || !player.isAlive()) {
            lands(player);
            return;
        }
        Vec3 off = player.position().subtract(stars.home).multiply(1, 0, 1);
        if (off.length() > FREE) {
            Vec3 back = stars.home.add(off.normalize().scale(FREE - 2));
            player.teleportTo(back.x, player.getY(), back.z);
        }
    }

    static void forget(ServerPlayer player) {
        lands(player);
        MIRRORS.remove(player.getUUID());
        HIGH.remove(player.getUUID());
    }

    static void stops() {
        ASTRAL.clear();
        MIRRORS.clear();
        HIGH.clear();
    }
}
