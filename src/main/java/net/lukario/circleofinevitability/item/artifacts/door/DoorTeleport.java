package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.key_of_stars.KeyOfStarsFx;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.item.artifacts.door.DoorTeleportPlaces.Place;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityTextPrompt;
import net.lukario.circleofinevitability.status.Anchors;
import net.lukario.circleofinevitability.status.Concealment;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * The Door Uniqueness: "teleport wherever you want". One R entry ("Open a Door") does all of it by where the bearer
 * looks, because a Door needs nothing more than knowing where it opens:
 *
 *   Aim at a spot           a Door opens before you and you step out of another wherever the crosshair is, up to
 *                           AIM_REACH blocks (as far as the world around you is loaded). Aimed at the open sky, you come
 *                           out on the ground under the point far out where you look.
 *   Aim at a creature       (up to CREATURE_REACH) you step out right behind it, facing its back.
 *   Aim at a marked place   (within MARK_AIM degrees, any distance) the Door opens there. A gold star hangs before you
 *                           while you aim at one, and the marks near you glimmer; only you see either.
 *   Look straight up        the Door list (menu/AbilityList): Back (where you last stepped through a Door from),
 *                           every place you marked in every dimension, your bed, the world spawn, where you last died
 *                           and every other player. Click one to go; right-click a marked place to forget it. Beside
 *                           it: Mark this place, Mark where you look (name it in a small text box) and Go to
 *                           coordinates ("x y z", "x z" for the top of the ground there, "~" for your own, "nether 0 70
 *                           0", "the end", or the name of a place or a person).
 *
 * Every Door you open: a Teleport root stops it (before it opens, or while you are inside: you step back out where you
 * went in); the landing is checked (room to stand, not in lava, fire, magma, cactus, powder snow, not over the void);
 * allies touching you (COMPANY) come along; the place you left becomes Back; the Door rests a moment after, longer the
 * further you went (REST_*), unless you are in creative. It goes through DoorLostCoordinates.skew (the Lost Coordinates
 * downside) and through combat/Teleport, so everything that listens to teleports hears it. While you walk the Spirit
 * World (DoorHidden) nobody else sees the Doors.
 *
 * For the other Door tasks:
 *   DoorTeleport.cast(player)                                // the R entry "Open a Door"
 *   DoorTeleport.to(player, level, target, false)            // put them there through a Door at once: no ground snap,
 *                                                            // no danger check, no roots (the stillness void drop)
 *   DoorTeleport.choose(player, level, done)                 // the Door list as a UniquePower.choosing chooser
 *
 * Every number is right below. The looks are DoorTeleportFx's; the saved places DoorTeleportPlaces'; typed
 * coordinates DoorTeleportCoordinates'.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class DoorTeleport {

    private DoorTeleport() {}

    // =========================
    // Settings (ticks: 20 = 1 second, distances in blocks)
    // =========================

    public static final double AIM_REACH = 640.0;          // a Door opens this far where you aim (loaded world only)
    public static final double CREATURE_REACH = 96.0;      // aimed at a creature this close: you step out behind it
    public static final double MARK_AIM = 5.0;             // aimed this close (degrees) at a marked place: you go there
    public static final float LIST_PITCH = -70f;           // looking at least this far up opens the Door list
    public static final double MIN_TRIP = 1.5;             // nearer than this is "you are already there"
    public static final double SEARCH = 5.0;               // a landing is looked for this far round the spot

    public static final int REST_MIN = 20;                 // the Door rests at least this long after a trip...
    public static final double REST_BLOCKS_PER_TICK = 16.0;// ...one tick more for every this many blocks of the way...
    public static final int REST_MAX = 200;                // ...but no longer than this
    public static final int REST_WORLDS = 200;             // a Door into another dimension rests this long

    public static final double INSIDE_BLOCKS_PER_TICK = 64.0;  // the time you spend inside the Door: a tick per this way...
    public static final int INSIDE_MAX = 30;               // ...at most this long
    public static final int INSIDE_WORLDS = 20;            // into another dimension, this long

    public static final double COMPANY = 2.0;              // allies this close come along
    public static final int FALL_GUARD = 60;               // no fall damage this long after you step out
    public static final double GLIMMER_RANGE = 64.0;       // marked places this close glimmer for their owner
    public static final double HINT_FROM = 16.0;           // the aim star shows for marked places further than this

    static final String REST_UNTIL = "circle_of_inevitability_door_rest_until";
    static final String TRIP_UNTIL = "circle_of_inevitability_door_trip_until";

    /** Somewhere a Door can open to, as the Door list shows it. */
    record Destination(String name, String dimension, Vec3 at, float yaw, boolean marked, String detail,
                       java.util.UUID person) {}

    // =========================
    // The R entry: Open a Door
    // =========================

    /** "Open a Door": by where the bearer looks (see the class comment). True if a Door opened or the list opened. */
    public static boolean cast(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel sl)) return false;
        if (player.getXRot() <= LIST_PITCH) {
            openList(player, () -> {});
            return true;
        }
        if (!canOpen(player)) return false;

        Place mark = DoorTeleportPlaces.aimed(player, MARK_AIM);
        if (mark != null) return go(player, sl, mark.at(), mark.yaw(), mark.name());

        LivingEntity creature = Spells.aimLiving(player, sl, CREATURE_REACH, false, e -> !(e instanceof Player p && p.isSpectator()));
        if (creature != null) {
            Vec3 back = Spells.flatLook(creature).scale(-(creature.getBbWidth() / 2 + 0.9));
            if (back.lengthSqr() < 1.0E-4) back = Spells.flatLook(player).scale(creature.getBbWidth() / 2 + 0.9);
            return go(player, sl, creature.position().add(back), creature.getYRot(), creature.getName().getString());
        }

        Vec3 spot = aimSpot(player, sl);
        if (spot == null) {
            refuse(player, "The Door finds nothing to open onto where you look.");
            return false;
        }
        return go(player, sl, spot, player.getYRot(), null);
    }

    /** The Door list as a chooser (UniquePower.choosing): done.run() once a Door opened from it. */
    public static void choose(ServerPlayer player, ServerLevel level, Runnable done) {
        openList(player, done);
    }

    /** May a Door open for them now? Tells them why not. */
    private static boolean canOpen(ServerPlayer player) {
        int rest = restLeft(player);
        if (rest > 0) {
            refuse(player, "The Door rests for " + (rest + 19) / 20 + " s more.");
            return false;
        }
        if (inside(player)) return false;                                   // already stepping through one
        if (!Teleport.canGo(player)) {
            refuse(player, "Something holds you where you are: the Door will not open.");
            return false;
        }
        return true;
    }

    // =========================
    // A trip through a Door the bearer opened
    // =========================

    /**
     * Opens a Door for the bearer to 'wanted' in 'to' (any dimension): checks they may go, finds a safe landing near
     * the spot, opens the Door before them, hides them inside a moment and lets them out there (skewed by Lost
     * Coordinates). 'name' is what they are going to ("Home", a creature), null for an aimed spot. True if the Door
     * opened (the arrival can still be stopped by a Teleport root put on them while inside).
     */
    public static boolean go(ServerPlayer player, ServerLevel to, Vec3 wanted, float yaw, String name) {
        if (!(player.level() instanceof ServerLevel here) || to == null || wanted == null) return false;
        if (!canOpen(player)) return false;
        Vec3 landing = safeLanding(player, to, wanted, true);
        if (landing == null) {
            refuse(player, "The Door finds no safe place to open " + (name == null ? "there" : "at " + name) + ".");
            return false;
        }
        boolean otherWorld = here != to;
        Vec3 from = player.position();
        double way = otherWorld ? 0 : from.distanceTo(landing);
        if (!otherWorld && way < MIN_TRIP) {
            refuse(player, "You are already there.");
            return false;
        }

        int inside = otherWorld ? INSIDE_WORLDS : Math.min(INSIDE_MAX, (int) (way / INSIDE_BLOCKS_PER_TICK));
        long now = here.getGameTime();
        if (!player.isCreative()) player.getPersistentData().putLong(REST_UNTIL, now + restFor(otherWorld, way));
        player.getPersistentData().putLong(TRIP_UNTIL, now + DoorTeleportFx.ENTERED + inside + 2);
        DoorTeleportPlaces.setBack(player, here, from, player.getYRot());

        boolean seen = !hidden(player);
        List<LivingEntity> company = seen ? Spells.alliesAround(player, here, from, COMPANY) : List.of();
        DoorTeleportFx.departure(here, player, from, seen);
        Later.run(here, DoorTeleportFx.ENTERED, () -> {
            if (!Spells.casterStillHere(player, here)) return;
            if (seen) {
                Concealment.hide(player, inside + 4);
                for (LivingEntity ally : company) Concealment.hide(ally, inside + 4);
            }
            Later.run(here, Math.max(1, inside), () -> {
                if (seen) for (LivingEntity ally : company) Concealment.reveal(ally);
                if (!Spells.casterStillHere(player, here)) return;
                if (seen) Concealment.reveal(player);
                if (!Teleport.canGo(player)) {                              // rooted while inside
                    refuse(player, "Something shut the Door: you step back out where you went in.");
                    return;
                }
                if (!arrive(player, to, landing, yaw, true, !hidden(player))) {
                    refuse(player, "The Door would not open there after all.");
                    return;
                }
                Vec3 out = player.position();
                for (LivingEntity ally : company) {
                    if (!ally.isAlive() || ally.level() != here || ally == player) continue;
                    Vec3 spot = Teleport.standNear(ally, to, out, 2.0);
                    if (spot != null) Teleport.of(ally).fallGuard(FALL_GUARD).goTo(to, spot);
                }
            });
        });
        return true;
    }

    /** How long the Door rests after a trip this long. */
    static int restFor(boolean otherWorld, double way) {
        if (otherWorld) return REST_WORLDS;
        return Math.min(REST_MAX, REST_MIN + (int) (way / REST_BLOCKS_PER_TICK));
    }

    public static int restLeft(Player player) {
        long until = player.getPersistentData().getLongOr(REST_UNTIL, 0L);
        return (int) Math.max(0, until - player.level().getGameTime());
    }

    /** They are inside a Door right now (between stepping in and out). */
    public static boolean inside(Player player) {
        return player.getPersistentData().getLongOr(TRIP_UNTIL, 0L) > player.level().getGameTime();
    }

    /** Lets the Door open again at once (tests, an admin). */
    public static void rested(Player player) {
        player.getPersistentData().remove(REST_UNTIL);
        player.getPersistentData().remove(TRIP_UNTIL);
    }

    // =========================
    // The shared helper: put them there through a Door, now
    // =========================

    /**
     * Puts the bearer at 'target' in 'level' (any dimension) through a Door, at once: a Door opens under them and they
     * come out of another there. Only makes sure their body fits (the nearest spot with room, SEARCH blocks round):
     * no ground snap and no danger check, so a drop below bedrock stays below bedrock. Ignores Teleport roots (the
     * Door takes them; it is not them walking). With useLostCoordinates the target first goes through
     * DoorLostCoordinates.skew. False, and nothing happens, when there is no room anywhere near.
     */
    public static boolean to(ServerPlayer player, ServerLevel level, Vec3 target, boolean useLostCoordinates) {
        if (player == null || level == null || target == null || !player.isAlive()) return false;
        if (!(player.level() instanceof ServerLevel from)) return false;
        boolean seen = !hidden(player);
        Vec3 start = player.position();
        if (!arrive(player, level, target, player.getYRot(), useLostCoordinates, seen)) return false;
        DoorTeleportFx.pulled(from, player, start, seen);
        return true;
    }

    /** The way out: Lost Coordinates, room to stand, the teleport itself and the Door they step out of. */
    private static boolean arrive(ServerPlayer player, ServerLevel level, Vec3 feet, float yaw, boolean useLostCoordinates,
                                  boolean seen) {
        Vec3 goal = feet;
        if (useLostCoordinates) {
            Vec3 skewed = null;
            try {
                skewed = DoorLostCoordinates.skew(player, feet);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("Lost Coordinates failed; the Door opens where it was meant to", e);
            }
            if (skewed != null && !skewed.equals(feet)) {
                load(level, skewed);
                Vec3 fit = Teleport.fits(player, level, skewed) ? skewed : Teleport.standNear(player, level, skewed, SEARCH);
                if (fit != null) goal = fit;
            }
        }
        load(level, goal);
        if (!Teleport.fits(player, level, goal)) {
            Vec3 near = Teleport.standNear(player, level, goal, SEARCH);
            if (near == null) return false;
            goal = near;
        }
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
        boolean went = Teleport.of(player).ignoringTeleportRoots().fallGuard(FALL_GUARD).goTo(level, goal);
        if (went) DoorTeleportFx.arrival(level, player, player.position(), yaw, seen);
        return went;
    }

    private static boolean hidden(ServerPlayer player) {
        try {
            return DoorHidden.isHidden(player);
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    // =========================
    // Where the crosshair says
    // =========================

    /**
     * Where the bearer's aim opens a Door: the first block the crosshair meets within AIM_REACH (a water surface
     * counts), stopping where the loaded world ends. Its top if it is a floor, in front of it if it is a wall, under
     * it if it is a ceiling. Aimed at the open sky (or past the loaded world), the top of the ground under the point
     * where the aim ends. Null when there is nothing to stand on there (the void, the End's emptiness).
     */
    public static Vec3 aimSpot(ServerPlayer player, ServerLevel sl) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(AIM_REACH));
        double step = 16.0;
        for (double d = 0; d < AIM_REACH; d += step) {
            Vec3 a = eye.add(look.scale(d));
            Vec3 b = eye.add(look.scale(Math.min(AIM_REACH, d + step)));
            if (!sl.hasChunkAt(BlockPos.containing(b))) {
                end = a;
                break;
            }
            BlockHitResult hit = sl.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.SOURCE_ONLY, player));
            if (hit.getType() != HitResult.Type.MISS) return spotAt(player, hit);
        }
        if (look.y < -0.5) return null;                                    // straight down into nothing
        if (sl.dimensionType().hasCeiling()) {                             // the Nether: under the roof, not on it
            Vec3 under = new Vec3(end.x, Math.min(end.y, sl.getMaxY() - 8), end.z);
            load(sl, under);
            return surfaceBelow(player, sl, under);
        }
        load(sl, end);
        int top = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(end.x), (int) Math.floor(end.z));
        if (top <= sl.getMinY()) return null;
        return new Vec3(Math.floor(end.x) + 0.5, top, Math.floor(end.z) + 0.5);
    }

    private static Vec3 spotAt(Entity who, BlockHitResult hit) {
        Vec3 at = hit.getLocation();
        Direction face = hit.getDirection();
        return switch (face) {
            case UP -> at;
            case DOWN -> at.subtract(0, who.getBbHeight() + 0.05, 0);
            default -> at.add(face.getStepX() * (who.getBbWidth() / 2 + 0.1), 0, face.getStepZ() * (who.getBbWidth() / 2 + 0.1));
        };
    }

    /** The first spot going down from 'from' with room to stand and something under it; null if none (to the void). */
    static Vec3 surfaceBelow(LivingEntity who, ServerLevel sl, Vec3 from) {
        for (int y = (int) Math.floor(from.y); y > sl.getMinY(); y--) {
            Vec3 feet = new Vec3(from.x, y, from.z);
            BlockPos below = BlockPos.containing(feet).below();
            if (!sl.getBlockState(below).isAir() && Teleport.fits(who, sl, feet)) return feet;
        }
        return null;
    }

    // =========================
    // A safe landing
    // =========================

    /**
     * The nearest spot to 'wanted' (SEARCH blocks round, a few up and down) where the entity fits and stands safely:
     * not in lava, fire, magma, cactus, berry bushes, powder snow or a wither rose, and not over the void. With
     * 'snapToGround' a spot in the air drops to the ground under it (no more than 24 blocks). Null if none.
     */
    public static Vec3 safeLanding(LivingEntity who, ServerLevel sl, Vec3 wanted, boolean snapToGround) {
        Vec3 clamped = new Vec3(wanted.x, Math.max(sl.getMinY() + 1, Math.min(sl.getMaxY() - 2, wanted.y)), wanted.z);
        load(sl, clamped);
        double[] heights = {0.0, 1.0, -1.0, 2.0, -2.0, 3.0};
        for (double r = 0; r <= SEARCH; r += 1.0) {
            int steps = r == 0 ? 1 : Math.max(8, (int) (r * 8));
            for (int i = 0; i < steps; i++) {
                double angle = Math.PI * 2 * i / steps;
                for (double up : heights) {
                    Vec3 spot = clamped.add(Math.cos(angle) * r, up, Math.sin(angle) * r);
                    if (!sl.hasChunkAt(BlockPos.containing(spot))) continue;
                    Vec3 feet = spot;
                    if (snapToGround) {
                        Vec3 ground = groundUnder(sl, spot, 24);
                        if (ground != null) feet = ground;
                    }
                    if (Teleport.fits(who, sl, feet) && safe(sl, feet)) return feet;
                }
            }
        }
        return null;
    }

    /**
     * The first thing under 'spot' (no more than 'reach' blocks) to stand on or in: the top of a block, or the top of
     * water (a Door aimed at a lake opens on its surface, not on its bed). Null if there is nothing that close.
     */
    static Vec3 groundUnder(ServerLevel sl, Vec3 spot, int reach) {
        BlockPos start = BlockPos.containing(spot);
        for (int d = 0; d <= reach; d++) {
            BlockPos pos = start.below(d);
            if (pos.getY() < sl.getMinY()) return null;
            if (!sl.getFluidState(pos).isEmpty()) return d == 0 ? spot : new Vec3(spot.x, pos.getY() + 1.0, spot.z);
            VoxelShape shape = sl.getBlockState(pos).getCollisionShape(sl, pos);
            if (!shape.isEmpty()) return new Vec3(spot.x, pos.getY() + shape.max(Direction.Axis.Y), spot.z);
        }
        return null;
    }

    /** Nothing at the feet, the head or underfoot that hurts, and ground somewhere under it. */
    static boolean safe(ServerLevel sl, Vec3 feet) {
        BlockPos at = BlockPos.containing(feet);
        for (BlockPos pos : new BlockPos[]{at, at.above(), at.below()}) {
            if (hurts(sl.getBlockState(pos)) || sl.getFluidState(pos).is(FluidTags.LAVA)) return false;
        }
        for (int down = 1; down <= 64; down++) {                            // the void under it: not a landing
            BlockPos pos = at.below(down);
            if (pos.getY() <= sl.getMinY()) return false;
            BlockState state = sl.getBlockState(pos);
            if (!state.isAir()) return !sl.getFluidState(pos).is(FluidTags.LAVA) || down > 3;
        }
        return true;                                                        // ground somewhere far below: a fall guard
    }

    private static boolean hurts(BlockState state) {
        return state.is(BlockTags.FIRE) || state.is(Blocks.LAVA) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS)
                || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.WITHER_ROSE)
                || state.is(BlockTags.CAMPFIRES) || state.is(Blocks.POINTED_DRIPSTONE);
    }

    /** Loads the chunk at a spot (a far marked place, another dimension), so the checks see its blocks. */
    private static void load(ServerLevel sl, Vec3 at) {
        sl.getChunk(BlockPos.containing(at).getX() >> 4, BlockPos.containing(at).getZ() >> 4);
    }

    // =========================
    // The Door list
    // =========================

    /** Opens the Door list (see the class comment). 'done' runs once a Door opened from it. */
    public static void openList(ServerPlayer player, Runnable done) {
        if (!(player.level() instanceof ServerLevel sl)) return;
        List<Destination> places = destinations(player, sl);
        AbilityList list = AbilityList.create("door_destinations")
                .title("Open a Door")
                .hint("Click a place to open a Door there. Right-click a marked place to forget it.");
        int rest = restLeft(player);
        if (rest > 0) list.title("Open a Door (rests " + (rest + 19) / 20 + " s)");
        for (Destination place : places) {
            String icon = place.marked() ? KeyOfStarsFx.WHEEL_STAR_ANCHOR
                    : place.person() != null ? KeyOfStarsFx.WHEEL_WANDERING : KeyOfStarsFx.WHEEL_TRAVELERS_DOOR;
            list.row(icon, place.name(), place.detail());
        }
        list.side("The Door")
                .sideRow(KeyOfStarsFx.WHEEL_STAR_ANCHOR, "Mark this place", "Name where you stand")
                .sideDescription("Save where you stand, with a name, to open a Door to it later from anywhere.")
                .sideRow(KeyOfStarsFx.WHEEL_STAR_ANCHOR, "Mark where you look", "Name the spot you aim at")
                .sideDescription("Save the spot your crosshair is on without going there.")
                .sideRow(KeyOfStarsFx.WHEEL_TRAVELERS_DOOR, "Go to coordinates", "x y z, x z, a dimension or a name")
                .sideDescription("Type where the Door should open: \"120 64 -300\", \"120 -300\" (top of the ground), \"~ ~20 ~\", \"nether 0 70 0\", \"the end\", or the name of a marked place or a player.");
        list.onPick((p, picks) -> {
            if (picks.isEmpty() || picks.get(0) >= places.size()) return;
            if (goTo(p, places.get(picks.get(0)))) done.run();
        });
        list.onAltPick((p, index) -> {
            if (index < 0 || index >= places.size()) return;
            Destination place = places.get(index);
            if (!place.marked()) {
                p.sendSystemMessage(Component.literal("Only places you marked can be forgotten."));
            } else if (DoorTeleportPlaces.forget(p, place.name()) != null) {
                DoorTeleportFx.forgotten(p, place.at());
                p.sendSystemMessage(Component.literal("You forget \"" + place.name() + "\"."));
            }
            openList(p, done);
        });
        list.onSidePick((p, index) -> {
            if (!(p.level() instanceof ServerLevel level)) return;
            switch (index) {
                case 0 -> askName(p, level, p.position(), p.getYRot());
                case 1 -> {
                    Vec3 spot = aimSpot(p, level);
                    Vec3 landing = spot == null ? null : safeLanding(p, level, spot, true);
                    if (landing == null) refuse(p, "There is nowhere to mark where you look.");
                    else askName(p, level, landing, p.getYRot());
                }
                default -> askWhere(p, done);
            }
        });
        list.open(player);
    }

    /** Everything the Door list offers, in its order. */
    static List<Destination> destinations(ServerPlayer player, ServerLevel sl) {
        List<Destination> result = new ArrayList<>();
        MinecraftServer server = sl.getServer();
        String here = Anchors.dimensionOf(sl);

        Place back = DoorTeleportPlaces.back(player);
        if (back != null)
            result.add(new Destination("Back", back.dimension(), back.at(), back.yaw(), false,
                    DoorTeleportPlaces.describe(player, back.dimension(), back.at()), null));

        List<Place> marks = new ArrayList<>(DoorTeleportPlaces.list(player));
        marks.sort(Comparator.<Place>comparingInt(p -> p.dimension().equals(here) ? 0 : 1)
                .thenComparingDouble(p -> p.dimension().equals(here) ? p.at().distanceToSqr(player.position()) : 0)
                .thenComparing(p -> p.name().toLowerCase(Locale.ROOT)));
        for (Place mark : marks)
            result.add(new Destination(mark.name(), mark.dimension(), mark.at(), mark.yaw(), true,
                    DoorTeleportPlaces.describe(player, mark.dimension(), mark.at()), null));

        var respawn = player.getRespawnConfig();
        if (respawn != null) {
            String dim = respawn.respawnData().dimension().toString();
            Vec3 bed = Vec3.atBottomCenterOf(respawn.respawnData().pos()).add(0, 0.6, 0);
            result.add(new Destination("Your bed", dim, bed, player.getYRot(), false,
                    DoorTeleportPlaces.describe(player, dim, bed), null));
        }

        ServerLevel overworld = server.overworld();
        BlockPos spawn = overworld.getRespawnData().pos();
        Vec3 spawnAt = Vec3.atBottomCenterOf(spawn);
        result.add(new Destination("World spawn", Anchors.dimensionOf(overworld), spawnAt, player.getYRot(), false,
                DoorTeleportPlaces.describe(player, Anchors.dimensionOf(overworld), spawnAt), null));

        player.getLastDeathLocation().ifPresent(death -> {
            String dim = death.dimension().toString();
            Vec3 at = Vec3.atBottomCenterOf(death.pos());
            result.add(new Destination("Where you last died", dim, at, player.getYRot(), false,
                    DoorTeleportPlaces.describe(player, dim, at), null));
        });

        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (other == player || other.isSpectator() || !other.isAlive()) continue;
            String dim = Anchors.dimensionOf(other.level());
            result.add(new Destination(other.getName().getString(), dim, other.position(), other.getYRot(), false,
                    DoorTeleportPlaces.describe(player, dim, other.position()), other.getUUID()));
        }
        return result;
    }

    /** Opens a Door to a place from the list. A person is followed to where they stand now. */
    private static boolean goTo(ServerPlayer player, Destination place) {
        MinecraftServer server = player.level().getServer();
        if (server == null) return false;
        String dimension = place.dimension();
        Vec3 at = place.at();
        if (place.person() != null) {
            ServerPlayer person = server.getPlayerList().getPlayer(place.person());
            if (person == null || !person.isAlive()) {
                refuse(player, place.name() + " is no longer anywhere a Door can reach.");
                return false;
            }
            dimension = Anchors.dimensionOf(person.level());
            at = person.position().add(Spells.flatLook(person).scale(1.5));        // a step in front of them
        }
        ServerLevel level = Teleport.levelNamed(server, dimension);
        if (level == null) {
            refuse(player, "The Door cannot reach that world.");
            return false;
        }
        return go(player, level, at, place.yaw(), place.name());
    }

    // =========================
    // Marking a place and typing where to go
    // =========================

    private static void askName(ServerPlayer player, ServerLevel level, Vec3 at, float yaw) {
        AbilityTextPrompt.create("door_mark_name")
                .title("Name this place")
                .hint(DoorTeleportPlaces.freeName(player))
                .otherwise((p, l, text) -> mark(p, level, at, yaw, text))
                .open(player);
    }

    /** Marks a place for the bearer and tells them. False when they have DoorTeleportPlaces.MAX already. */
    public static boolean mark(ServerPlayer player, ServerLevel level, Vec3 at, float yaw, String name) {
        String clean = DoorTeleportPlaces.cleanName(name);
        if (clean.isEmpty()) clean = DoorTeleportPlaces.freeName(player);
        boolean replaced = DoorTeleportPlaces.named(player, clean) != null;
        if (!DoorTeleportPlaces.mark(player, clean, level, at, yaw)) {
            refuse(player, "You remember " + DoorTeleportPlaces.MAX + " places already: forget one first (right-click it in the list).");
            return false;
        }
        DoorTeleportFx.marked(level, player, at, !hidden(player));
        player.sendSystemMessage(Component.literal((replaced ? "\"" + clean + "\" is now here." : "Marked \"" + clean + "\".")
                + " Aim at it or pick it from the list to open a Door to it."));
        return true;
    }

    private static void askWhere(ServerPlayer player, Runnable done) {
        AbilityTextPrompt.create("door_where")
                .title("Where should the Door open?")
                .hint("x y z, x z, nether 0 70 0, or a name")
                .otherwise((p, level, text) -> {
                    if (goTyped(p, text)) done.run();
                })
                .open(player);
    }

    /** Opens a Door to what the bearer typed (DoorTeleportCoordinates, or a place's or a person's name). */
    public static boolean goTyped(ServerPlayer player, String text) {
        if (!(player.level() instanceof ServerLevel sl)) return false;
        MinecraftServer server = sl.getServer();
        String typed = text == null ? "" : text.trim();

        Place mark = DoorTeleportPlaces.named(player, typed);                   // a marked place's name first
        if (mark != null) return goTo(player, new Destination(mark.name(), mark.dimension(), mark.at(), mark.yaw(), true, "", null));
        for (Destination place : destinations(player, sl)) {                    // "Back", "Your bed", a player...
            if (matches(typed, place.name())) return goTo(player, place);
        }

        DoorTeleportCoordinates.Wanted wanted = DoorTeleportCoordinates.parse(typed, player.position());
        if (wanted.isError()) {
            refuse(player, wanted.error());
            return false;
        }
        if (wanted.isName()) {
            refuse(player, "No place or person is called \"" + wanted.name() + "\".");
            return false;
        }
        ServerLevel level = wanted.dimension() == null ? sl : levelById(server, wanted.dimension());
        if (level == null) {
            refuse(player, "There is no world called " + wanted.dimension() + ".");
            return false;
        }
        Vec3 at;
        if (wanted.sameSpotElsewhere()) {
            Vec3 scaled = DoorTeleportCoordinates.scaled(player.position(), Anchors.dimensionOf(sl), Anchors.dimensionOf(level));
            at = column(player, level, scaled.x, scaled.z, scaled.y);
        } else if (wanted.surface()) {
            at = column(player, level, wanted.x(), wanted.z(), player.getY());
        } else {
            at = new Vec3(wanted.x(), wanted.y(), wanted.z());
        }
        if (at == null) {
            refuse(player, "There is no ground to stand on there.");
            return false;
        }
        return go(player, level, at, player.getYRot(), null);
    }

    private static boolean matches(String typed, String name) {
        String a = typed.toLowerCase(Locale.ROOT).trim();
        String b = name.toLowerCase(Locale.ROOT).trim();
        return a.equals(b) || ("your " + a).equals(b) || (a.equals("home") && b.equals("your bed"))
                || (a.equals("spawn") && b.equals("world spawn")) || (a.equals("death") && b.equals("where you last died"));
    }

    /** The ground to stand on at a column: the top in open worlds; under the roof, from 'nearY' down, in the Nether. */
    private static Vec3 column(LivingEntity who, ServerLevel level, double x, double z, double nearY) {
        Vec3 top = new Vec3(Math.floor(x) + 0.5, 0, Math.floor(z) + 0.5);
        load(level, top);
        if (level.dimensionType().hasCeiling()) {
            double start = Math.min(level.getMaxY() - 8, Math.max(level.getMinY() + 2, nearY + 8));
            Vec3 found = surfaceBelow(who, level, new Vec3(top.x, start, top.z));
            return found != null ? found : surfaceBelow(who, level, new Vec3(top.x, level.getMaxY() - 8, top.z));
        }
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
        return y <= level.getMinY() ? null : new Vec3(top.x, y, top.z);
    }

    /** The level with this id ("minecraft:the_nether"), or null. */
    static ServerLevel levelById(MinecraftServer server, String id) {
        for (ServerLevel level : server.getAllLevels()) {
            String dim = Anchors.dimensionOf(level);
            if (dim.endsWith(" / " + id + "]") || dim.equals(id)) return level;
        }
        return null;
    }

    private static void refuse(ServerPlayer player, String why) {
        player.sendSystemMessage(Component.literal(why));
        DoorTeleportFx.refused(player);
    }

    // =========================
    // Marked places glimmer for their owner
    // =========================

    @SubscribeEvent
    public static void onDoorTeleportPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || player.tickCount % 10 != 0) return;
        if (!(player.level() instanceof ServerLevel)) return;
        try {
            if (!DoorUniqueness.carried(player)) return;
        } catch (RuntimeException | LinkageError e) {
            return;
        }
        List<Place> places = DoorTeleportPlaces.list(player);
        if (places.isEmpty()) return;
        if (player.tickCount % 20 == 0) {
            for (Place place : places) {
                if (place.isIn(player.level()) && place.at().distanceTo(player.position()) <= GLIMMER_RANGE)
                    DoorTeleportFx.glimmer(player, place.at());
            }
        }
        Place aimed = DoorTeleportPlaces.aimed(player, MARK_AIM);
        if (aimed != null && aimed.at().distanceTo(player.position()) > HINT_FROM) DoorTeleportFx.aimHint(player, aimed.at());
    }
}
