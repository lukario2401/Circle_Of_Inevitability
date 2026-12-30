package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Pocket;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.FallGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.ConcealmentFx.Building;

/**
 * Concealed World: a monastery under a huge crimson moon, in a place of its own (combat/Pocket), and another one every time. In it your Night is 10 and the
 * Tide does not fall. You take enemies there and go along if you like. Whoever stays there without you is sealed for a while. The moon is the exit: it is
 * reflected in the well, and whoever steps into that is free.
 */
final class ConcealedWorld {

    static final double REACH = 24, AROUND = 8, SEES = 48, WELL = 1.3, MOVES = 5;
    static final int ALONE = 6000, ALONE_GREAT = 1200, LONGEST = 12000, WIDE = 22, OUT = 15, LOOK = 200;
    private static final String NAME = "darkness_world/";
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE;
    private static final Block[] GROUND = {Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES, Blocks.COBBLED_DEEPSLATE, Blocks.GRAVEL, Blocks.DEEPSLATE_TILES};
    private static final Building[] PIECES = {Building.GATE, Building.TOWER, Building.HALL, Building.CLOISTER, Building.TREE, Building.GRAVES, Building.TREE, Building.WELL};

    private record Piece(Building building, Vec3 at, float yaw) {}

    /** Somebody in it: where they came from, and until when they are held (0: as long as you are there). */
    private static final class Guest {
        final ServerLevel from;
        final Vec3 back;
        final boolean great;
        long until;

        Guest(LivingEntity who) {
            this.from = (ServerLevel) who.level();
            this.back = who.position();
            this.great = DarknessPathway.great(who);
        }
    }

    private static final class World {
        final UUID owner;
        final ServerPlayer you;
        final int sequence;
        final ServerLevel sl;
        final BlockPos middle;
        final List<Piece> pieces = new ArrayList<>();
        final Map<UUID, Guest> guests = new LinkedHashMap<>();
        final long began;
        Vec3 well;
        boolean moved;

        World(ServerPlayer you, ServerLevel sl, BlockPos middle) {
            this.owner = you.getUUID();
            this.you = you;
            this.sequence = DarknessPathway.sequenceOf(you);
            this.sl = sl;
            this.middle = middle;
            this.began = sl.getGameTime();
        }

        Vec3 floor() { return Vec3.atBottomCenterOf(middle).add(0, 1, 0); }
        boolean ownerIn() { return guests.containsKey(owner); }
        String tag() { return "darkness_world_" + owner.hashCode(); }
    }

    private static final Map<UUID, World> WORLDS = new HashMap<>();

    private ConcealedWorld() {}

    /** The key takes you out again, and them if you stayed outside. */
    static boolean isOpen(ServerPlayer player) { return WORLDS.containsKey(player.getUUID()); }

    /** Whoever is in one: the Tide does not fall there. */
    static boolean holds(Entity who) {
        for (World world : WORLDS.values()) if (world.guests.containsKey(who.getUUID()) && world.sl == who.level()) return true;
        return false;
    }

    /** Where the moon is reflected in the world of this player. */
    static Vec3 well(ServerPlayer player) { return WORLDS.get(player.getUUID()).well; }

    static void choose(ServerPlayer player) {
        boolean stays = Kept.chosen(player, "concealed_world", "").equals("stay");
        AbilityList.create("darkness_world").title("Do you go along?")
                .row(DarknessPathway.icon("concealed_world"), "Go along", "").description("You fight there. The key brings you back alone, and they stay sealed.").marked(!stays)
                .row(DarknessPathway.icon("shade"), "Stay here", "").description("They are sealed there from the first moment: 5 minutes, players and bosses 60 seconds.").marked(stays)
                .onPick((you, picks) -> { if (!picks.isEmpty()) Kept.choose(you, "concealed_world", picks.getFirst() == 1 ? "stay" : ""); }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        World old = WORLDS.get(player.getUUID());
        if (old != null) {
            if (old.ownerIn()) leaves(old, player);
            else ends(old);
            return AbilityWheel.Result.FREE;
        }
        if (Pocket.is(sl)) return DarknessPathway.refuse(player, "There is no world here to hide another one in.");
        int sequence = DarknessPathway.sequenceOf(player);
        LivingEntity aimed = Spells.aimEnemy(player, sl, REACH * 2);
        Vec3 spot = aimed != null ? aimed.position() : Spells.aimGround(player, sl, REACH);
        List<LivingEntity> all = new ArrayList<>(sequence == 0 ? Spells.enemiesInSight(player, sl, SEES, 60) : Spells.enemiesAround(player, sl, spot, AROUND));
        all.removeIf(one -> !Teleport.canGo(one) || Spells.isBoss(one) && Spells.cannotBeMoved(one));
        if (all.isEmpty()) return DarknessPathway.refuse(player, "There is nobody there to take along.");
        ServerLevel pocket = Pocket.level(sl.getServer());
        World world = new World(player, pocket, Pocket.of(sl.getServer(), NAME + player.getUUID()));
        WORLDS.put(player.getUUID(), world);
        ConcealmentFx.worldOpens(Eyes.all(sl), spot, AROUND);
        forced(world, true);
        builds(world);
        boolean goes = !Kept.chosen(player, "concealed_world", "").equals("stay");
        Later.run(sl, ConcealmentFx.WORLD_TAKES, () -> {
            if (WORLDS.get(player.getUUID()) != world) return;
            if (goes && player.isAlive() && player.level() == sl) enters(world, player, 0);
            for (int i = 0; i < all.size(); i++) if (all.get(i).isAlive() && all.get(i).level() == sl) enters(world, all.get(i), i + 1);
            if (!world.ownerIn()) seals(world);
            if (world.guests.isEmpty()) ends(world);
            shows(world);
        });
        return AbilityWheel.Result.DONE;
    }

    private static void enters(World world, LivingEntity who, int n) {
        Guest guest = new Guest(who);
        double angle = n * 2.4, far = n == 0 ? 0 : 3 + n % 4;
        Vec3 at = world.floor().add(Math.cos(angle) * far, 0, Math.sin(angle) * far);
        UUID id = who.getUUID();
        if (!Teleport.of(who).fallGuard(60).goTo(world.sl, at)) return;
        world.guests.put(id, guest);
        if (who instanceof ServerPlayer player && !id.equals(world.owner)) player.sendSystemMessage(Component.literal("You stand in the yard of a monastery that is not in the world. The moon is the exit. It hangs too high, but it is reflected somewhere."));
    }

    // ---------- the monastery ----------

    private static void builds(World world) {
        RandomSource dice = world.sl.getRandom();
        BlockPos middle = world.middle;
        for (int x = -WIDE - 1; x <= WIDE + 1; x++) for (int z = -WIDE - 1; z <= WIDE + 1; z++) {
            double far = Math.sqrt(x * x + z * z);
            BlockPos floor = middle.offset(x, 0, z);
            if (far <= WIDE + 1) world.sl.setBlock(floor, GROUND[dice.nextInt(GROUND.length)].defaultBlockState(), QUIETLY);
            boolean edge = far > WIDE && far <= WIDE + 1.5;
            for (int y = 1; y <= 7; y++) world.sl.setBlock(floor.above(y), (edge ? Blocks.BARRIER : Blocks.AIR).defaultBlockState(), QUIETLY);
        }
        List<Building> order = new ArrayList<>(List.of(PIECES));
        for (int i = order.size() - 1; i > 0; i--) Collections.swap(order, i, dice.nextInt(i + 1));
        float turn = dice.nextInt(45);
        for (int i = 0; i < order.size(); i++) {
            Building building = order.get(i);
            double angle = Math.toRadians(turn + i * 45);
            Vec3 at = Vec3.atBottomCenterOf(BlockPos.containing(world.floor().add(Math.cos(angle) * OUT, 0, Math.sin(angle) * OUT)));
            float yaw = dice.nextInt(4) * 90;
            world.pieces.add(new Piece(building, at, yaw));
            if (building == Building.WELL) world.well = at;
            int high = building == Building.HALL || building == Building.TOWER ? 6 : building == Building.TREE ? 4 : 0;
            if (high == 0) continue;
            boolean across = yaw % 180 != 0, trunk = building == Building.TREE;
            int wide = trunk ? 0 : (across ? building.depth : building.width) / 2, deep = trunk ? 0 : (across ? building.width : building.depth) / 2;
            BlockPos foot = BlockPos.containing(at);
            for (BlockPos pos : BlockPos.betweenClosed(foot.offset(-wide, 0, -deep), foot.offset(wide, high - 1, deep))) if (world.sl.getBlockState(pos).isAir()) world.sl.setBlock(pos, Blocks.BARRIER.defaultBlockState(), QUIETLY);
        }
        int walls = (int) (2 * Math.PI * WIDE / Building.WALL.width);
        for (int i = 0; i < walls; i++) {
            double angle = 2 * Math.PI * i / walls;
            world.pieces.add(new Piece(Building.WALL, world.floor().add(Math.cos(angle) * WIDE, 0, Math.sin(angle) * WIDE), (float) Math.toDegrees(angle) + 90));
        }
    }

    private static void shows(World world) {
        Eyes eyes = Eyes.all(world.sl);
        for (Piece piece : world.pieces) ConcealmentFx.builds(eyes, piece.building, piece.building == Building.WELL ? world.well : piece.at, piece.yaw, LOOK + 10, world.tag());
        NightFx.nightMoon(eyes, world.floor().add(30, 34, 14), world.floor(), LOOK + 40, world.tag());
    }

    private static void forced(World world, boolean on) {
        int cx = world.middle.getX() >> 4, cz = world.middle.getZ() >> 4;
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) world.sl.setChunkForced(cx + x, cz + z, on);
    }

    // ---------- the way out ----------

    private static void seals(World world) {
        long now = world.sl.getGameTime();
        for (Guest guest : world.guests.values()) if (guest.until == 0) guest.until = now + (guest.great ? ALONE_GREAT : ALONE) * (world.sequence <= 1 ? 2L : 1);
    }

    /** You go, and they are alone there. */
    private static void leaves(World world, ServerPlayer player) {
        goesBack(world, player.getUUID());
        seals(world);
        if (world.guests.isEmpty()) ends(world);
    }

    private static void goesBack(World world, UUID id) {
        Guest guest = world.guests.remove(id);
        if (guest == null || !(world.sl.getEntity(id) instanceof LivingEntity who) || !who.isAlive()) return;
        SafeSpots.load(guest.from, guest.back);
        Teleport.of(who).ignoringTeleportRoots().fallGuard(60).goTo(guest.from, guest.back);
        FallGuard.protect(who, 60);
    }

    private static void ends(World world) {
        WORLDS.remove(world.owner);
        ConcealmentFx.worldEnds(Eyes.all(world.sl), world.floor(), world.tag());
        for (UUID id : List.copyOf(world.guests.keySet())) goesBack(world, id);
        forced(world, false);
    }

    static void tick(MinecraftServer server) {
        if (WORLDS.isEmpty()) return;
        for (World world : List.copyOf(WORLDS.values())) {
            long now = world.sl.getGameTime(), age = now - world.began;
            if (age < ConcealmentFx.WORLD_TAKES + 2) continue;
            if (age % LOOK == 0) shows(world);
            if (age % 20 == 0) Night.deepAt(world.sl, world.floor(), WIDE + 4, 30, world.you);
            if (age % 5 != 0) continue;
            for (UUID id : List.copyOf(world.guests.keySet())) {
                Guest guest = world.guests.get(id);
                Entity who = world.sl.getEntity(id);
                if (!(who instanceof LivingEntity one) || !one.isAlive()) {
                    if (who != null || age > 100) world.guests.remove(id);                                               // dead, or gone some other way
                    continue;
                }
                if (guest.until > 0 && now >= guest.until) {
                    goesBack(world, id);
                    continue;
                }
                double toWell = one.position().subtract(world.well).horizontalDistance();
                if (!(one instanceof Player player && player.isSpectator()) && toWell < WELL && one.getY() < world.well.y + 2) {
                    ConcealmentFx.intoTheWell(Eyes.all(world.sl), world.well);
                    goesBack(world, id);
                    if (id.equals(world.owner)) seals(world);
                    continue;
                }
                if (toWell < MOVES && world.sequence <= 1 && !world.moved && !id.equals(world.owner)) moves(world);
                if (one.position().subtract(world.floor()).horizontalDistance() > WIDE + 2 || one.getY() < world.middle.getY() - 4 || one.getY() > world.middle.getY() + 40) one.teleportTo(world.floor().x, world.floor().y, world.floor().z);
            }
            if (world.guests.isEmpty() || world.guests.size() == 1 && world.ownerIn() && age % 100 == 0 && world.guests.keySet().stream().noneMatch(id -> !id.equals(world.owner)) || age > LONGEST * 3L) ends(world);
            else if (world.ownerIn() && age > LONGEST) leaves(world, world.you);
        }
    }

    /** From Sequence 1 on the well moves once, when somebody has found it. */
    private static void moves(World world) {
        world.moved = true;
        Vec3 old = world.well;
        for (Piece piece : world.pieces) if (piece.building == Building.GRAVES || piece.building == Building.CLOISTER) if (piece.at.distanceTo(old) > 14) world.well = piece.at.add(0, 0, 3);
        if (world.well == old) world.well = world.floor().subtract(old.subtract(world.floor()).scale(.55));
        Eyes.all(world.sl).clear(world.floor(), world.tag());
        shows(world);
    }

    static void forget(ServerPlayer player) {
        for (World world : List.copyOf(WORLDS.values())) {
            if (world.guests.containsKey(player.getUUID())) goesBack(world, player.getUUID());
            if (world.owner.equals(player.getUUID())) ends(world);
        }
    }

    /** Before the server saves: everybody is where they belong. */
    static void stopping() { for (World world : List.copyOf(WORLDS.values())) ends(world); }

    static void stops() { WORLDS.clear(); }
}
