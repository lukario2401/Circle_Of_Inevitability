package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.KingdomFx.Door;
import net.lukario.circleofinevitability.combat.BorrowedBlocks;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Rewind;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Seclusion;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Your kingdom: nine rooms high up in the fog, three doors in each, and you are in the middle one. The rooms are barriers that nobody has to clean up
 * (combat/BorrowedBlocks); the look is KingdomFx. Whoever is in there keeps in their own data where they came from, so nobody is lost, whatever happens.
 *
 * One more door: a value in KingdomFx.Door (its model, its icon) and one line in the static block below: what is behind it.
 */
final class Kingdom {

    static final int TICKS = 2400, ROOMS = 9, DOORS = 3, YOURS = 4, PITCH = 14, HIGH = 5, REST = 30, MOBS_TRY = 100, SILENT = 400;
    static double reach = 32;
    static final float FIRE = 40, LIKENESS = 40, FORCED = 80;
    private static final String BACK = "fool_kingdom_back", NAME = "fool_kingdom";

    interface Behind { void does(Palace palace, LivingEntity one, int door); }
    record Is(String says, Behind behind) {}
    static final Map<Door, Is> BEHIND = new EnumMap<>(Door.class);

    static {
        behind(Door.WET, "The middle of the sea, out there in the world.", (palace, one, door) -> {
            Vec3 sea = palace.sea();
            goesHome(palace, one);
            if (sea != null) {
                SafeSpots.load(palace.sl, sea, 8);
                Teleport.of(one).ignoringTeleportRoots().fallGuard(60).go(palace.sl, sea);
            }
        });
        behind(Door.LOW, "The same room, again.", (palace, one, door) -> palace.puts(one, palace.room(one)));
        behind(Door.WARM, "A room full of fire, " + (int) FIRE + " damage.", (palace, one, door) -> {
            FoolPathway.strikeFlat(palace.you, one, FIRE, FoolPathway.How.STILL);
            one.igniteForTicks(60);
        });
        behind(Door.GLASS, "Themselves. A likeness steps out and strikes first.", (palace, one, door) -> {
            KingdomFx.likeness(Eyes.all(palace.sl), palace.door(palace.room(one), door), 180, one.getBbHeight() / 1.8f);
            Later.run(palace.sl, KingdomFx.LIKENESS_STRIKES, () -> { if (palace.has(one)) FoolPathway.strikeFlat(palace.you, one, LIKENESS, FoolPathway.How.PLAIN); });
        });
        behind(Door.AJAR, "The moment they came in, and everything they have done since is undone.", (palace, one, door) -> {
            float health = one.getHealth();
            if (palace.came.get(one.getUUID()) instanceof Rewind.Moment then && !Rewind.isImmune(one)) Rewind.put(one, then);
            one.setHealth(Math.min(health, one.getHealth()));                                             // you have not healed them
            palace.puts(one, palace.first.getOrDefault(one.getUUID(), palace.room(one)));
        });
        behind(Door.SILENT, "A room in which their abilities don't work for 20 seconds.", (palace, one, door) -> AbilityLock.apply(one, SILENT));
        behind(Door.PAINTED, "A wall. It closes an eye.", (palace, one, door) -> FiveEyes.shut(palace.you, one, 1));
        behind(Door.RIGHT, "You.", (palace, one, door) -> {
            palace.puts(one, YOURS);
            Spells.tell(one, Component.literal("You have found the room with the throne."));
        });
    }

    static final class Palace {
        final LivingEntity you;
        final ServerLevel sl;
        final Vec3 at, base;
        final long until;
        final Map<UUID, Integer> rooms = new HashMap<>(), first = new HashMap<>();
        final Map<UUID, Rewind.Moment> came = new HashMap<>();
        final Map<UUID, Long> rests = new HashMap<>();
        final Door[][] doors = new Door[ROOMS][];
        final boolean[] drawn = new boolean[ROOMS];
        boolean stands, looked;
        @Nullable Vec3 sea;
        int age;

        Palace(LivingEntity you, ServerLevel sl, Vec3 base, int ticks) {
            this.you = you;
            this.sl = sl;
            this.at = you.position();
            this.base = base;
            this.until = sl.getGameTime() + ticks;
            for (int room = 0; room < ROOMS; room++) doors[room] = shuffled(null);
        }

        String tag() { return FoolPathway.tag("kingdom", you); }
        boolean has(@Nullable Entity one) { return one != null && one.level() == sl && one.isAlive() && rooms.containsKey(one.getUUID()); }
        int room(LivingEntity one) { return rooms.getOrDefault(one.getUUID(), YOURS); }
        Vec3 middle(int room) { return base.add((room % 3 - 1) * PITCH, 0, (room / 3 - 1) * PITCH); }
        Vec3 door(int room, int door) { return middle(room).add((door - 1) * 4, 0, 5.6); }
        int left() { return (int) Math.max(1, until - sl.getGameTime()); }

        /** Three doors, one of them the right one, never in the order they had. */
        Door[] shuffled(Door @Nullable [] before) {
            List<Door> others = new ArrayList<>(List.of(Door.values()));
            others.remove(Door.RIGHT);
            java.util.Collections.shuffle(others, new java.util.Random(sl.getRandom().nextLong()));
            Door[] now = {others.get(0), others.get(1), others.get(2)};
            now[sl.getRandom().nextInt(DOORS)] = Door.RIGHT;
            return now;
        }

        void puts(LivingEntity one, int room) {
            rooms.put(one.getUUID(), room);
            draws(room);
            Vec3 there = middle(room).add((sl.getRandom().nextDouble() - .5) * 4, 0, -2 - sl.getRandom().nextDouble() * 2);
            if (one == you) there = middle(room);
            one.stopRiding();
            Teleport.of(one).ignoringTeleportRoots().fallGuard(40).go(sl, there);
            one.setDeltaMovement(Vec3.ZERO);
        }

        void draws(int room) {
            if (drawn[room]) return;
            drawn[room] = true;
            Eyes eyes = Eyes.all(sl);
            KingdomFx.room(eyes, middle(room), 0, 3, left(), tag());
            if (room == YOURS) KingdomFx.throne(eyes, middle(room).add(0, 0, -4.4), 0, left(), tag());
            for (int door = 0; door < DOORS; door++) KingdomFx.door(eyes, door(room, door), 180, doors[room][door], left(), tag());
        }

        /** The nearest sea out there, looked for once. */
        @Nullable Vec3 sea() {
            if (!looked) {
                looked = true;
                var found = sl.findClosestBiome3d(biome -> biome.is(BiomeTags.IS_OCEAN), BlockPos.containing(at), 3200, 64, 64);
                if (found != null) sea = new Vec3(found.getFirst().getX() + .5, sl.getSeaLevel() - 1, found.getFirst().getZ() + .5);
            }
            return sea;
        }
    }

    private static final List<Palace> ALL = new ArrayList<>();

    private Kingdom() {}

    private static void behind(Door door, String says, Behind behind) { BEHIND.put(door, new Is(says, behind)); }

    static @Nullable Palace of(LivingEntity you) {
        for (Palace one : ALL) if (one.you == you) return one;
        return null;
    }

    private static @Nullable Palace holding(@Nullable Entity one) {
        if (one != null) for (Palace palace : ALL) if (palace.rooms.containsKey(one.getUUID())) return palace;
        return null;
    }

    static boolean inside(LivingEntity you, LivingEntity other) { return !ALL.isEmpty() && of(you) instanceof Palace palace && palace.has(other); }

    // ---------- it comes ----------

    /** False: there is no room for it up there. */
    static boolean comes(LivingEntity you, ServerLevel sl) {
        int x = you.getBlockX(), z = you.getBlockZ(), top = you.getBlockY();
        for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) top = Math.max(top, sl.getHeight(Heightmap.Types.WORLD_SURFACE, x + i * PITCH, z + k * PITCH));
        int y = Math.min(top + 40, sl.getMaxY() - HIGH - 3);
        if (y < top + 6) return false;
        BlockPos base = new BlockPos(x, y, z);
        int half = PITCH * 3 / 2;
        double radius = Math.sqrt(2.0 * half * half + HIGH * HIGH) + 1;
        int ticks = FoolPathway.grownTime(you, 0, TICKS) + KingdomFx.KINGDOM;
        int built = BorrowedBlocks.turn(you, sl, Vec3.atBottomCenterOf(base), radius, ticks + 100, (pos, was) -> {
            int dx = pos.getX() - x + half, dy = pos.getY() - y, dz = pos.getZ() - z + half;
            if (dx < 0 || dz < 0 || dx >= PITCH * 3 || dz >= PITCH * 3 || dy < -1 || dy > HIGH || !was.isAir()) return null;
            boolean wall = dx % PITCH == 0 || dx % PITCH == PITCH - 1 || dz % PITCH == 0 || dz % PITCH == PITCH - 1;
            return wall || dy == -1 || dy == HIGH ? Blocks.BARRIER.defaultBlockState() : null;
        });
        if (built == 0) return false;
        Palace palace = new Palace(you, sl, new Vec3(x, y, z), ticks);
        ALL.add(palace);
        KingdomFx.kingdomComes(Eyes.all(sl), you, reach, FoolPathway.tag("curtain", you));
        Later.run(sl, KingdomFx.KINGDOM, () -> { if (ALL.contains(palace)) begins(palace); });
        return true;
    }

    private static void begins(Palace palace) {
        LivingEntity you = palace.you;
        if (!you.isAlive() || you.level() != palace.sl) {
            ends(palace);
            return;
        }
        palace.stands = true;
        List<LivingEntity> enemies = FoolPathway.foes(you, palace.sl, palace.at, reach);
        for (LivingEntity one : Spells.alliesAround(you, palace.sl, palace.at, reach)) if (one != you) joins(palace, one, YOURS);
        joins(palace, you, YOURS);
        int at = palace.sl.getRandom().nextInt(ROOMS - 1);
        for (LivingEntity one : enemies) {
            int room = at++ % (ROOMS - 1);
            joins(palace, one, room >= YOURS ? room + 1 : room);
        }
        Seclusion.at(palace.base, PITCH * 3).lasts(palace.left()).silent().open(you, palace.sl, NAME);
    }

    private static void joins(Palace palace, LivingEntity one, int room) {
        CompoundTag back = new CompoundTag();
        back.putString("world", palace.sl.dimension().toString());
        back.putDouble("x", one.getX());
        back.putDouble("y", one.getY());
        back.putDouble("z", one.getZ());
        one.getPersistentData().put(BACK, back);
        palace.came.put(one.getUUID(), Rewind.now(one));
        palace.first.put(one.getUUID(), room);
        palace.puts(one, room);
        if (one != palace.you && one instanceof ServerPlayer player && room != YOURS) player.sendSystemMessage(Component.literal("Three doors. One of them throws no shadow."));
    }

    // ---------- while it stands ----------

    static void tick() {
        if (ALL.isEmpty()) return;
        for (Palace palace : List.copyOf(ALL)) {
            if (palace.sl.getGameTime() >= palace.until || !palace.you.isAlive() || palace.you.isRemoved() || palace.stands && palace.you.level() != palace.sl) {
                ends(palace);
                continue;
            }
            if (!palace.stands) continue;
            palace.age++;
            boolean any = false;
            for (UUID id : List.copyOf(palace.rooms.keySet())) {
                if (!(palace.sl.getEntity(id) instanceof LivingEntity one) || !one.isAlive()) {
                    palace.rooms.remove(id);
                    if (palace.sl.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer gone) gone.getPersistentData().remove(BACK);        // another way out of the world
                    continue;
                }
                boolean enemy = Spells.isEnemy(palace.you, one);
                any |= enemy;
                int room = palace.room(one);
                if (palace.age % 10 == 0) {
                    Vec3 off = one.position().subtract(palace.middle(room));
                    if (Math.abs(off.x) > 6.5 || Math.abs(off.z) > 6.5 || off.y < -1 || off.y > HIGH) palace.puts(one, room);           // there is no other way out
                    if (one instanceof ServerPlayer player) Spells.keepEffect(player, MobEffects.NIGHT_VISION, 0, 260);
                }
                if (!enemy || room == YOURS || palace.rests.getOrDefault(id, 0L) > palace.sl.getGameTime()) continue;
                if (one instanceof Mob mob) tries(palace, mob, room);
                else for (int door = 0; door < DOORS; door++) if (one.position().distanceTo(palace.door(room, door)) < 1.3) {
                    opens(palace, one, door, false);
                    break;
                }
            }
            if (!any && palace.age > 40) ends(palace);
        }
    }

    /** Creatures take any door, every few seconds; a great one now and then breaks it. */
    private static void tries(Palace palace, Mob mob, int room) {
        int when = palace.age + mob.getId() * 7;
        int door = Math.floorMod(mob.getId() + when / MOBS_TRY, DOORS);
        Vec3 at = palace.door(room, door);
        if (when % MOBS_TRY == MOBS_TRY / 2) mob.getNavigation().moveTo(at.x, at.y, at.z, 1.2);
        if (when % MOBS_TRY == 0) opens(palace, mob, door, Spells.isBoss(mob) && mob.getRandom().nextInt(4) == 0);
    }

    static void opens(Palace palace, LivingEntity one, int door, boolean force) {
        int room = palace.room(one);
        Door what = palace.doors[room][door];
        Eyes eyes = Eyes.all(palace.sl);
        Vec3 at = palace.door(room, door);
        palace.rests.put(one.getUUID(), palace.sl.getGameTime() + REST);
        if (force) {
            KingdomFx.doorBreaks(eyes, at, 180, palace.tag());
            FoolPathway.strikeFlat(palace.you, one, FORCED, FoolPathway.How.PLAIN);
            FiveEyes.shut(palace.you, one, 2);
        } else {
            KingdomFx.doorOpens(eyes, at, 180, what, KingdomFx.DOOR_OPEN + 8, palace.tag());
            Later.run(palace.sl, KingdomFx.DOOR_OPEN, () -> { if (ALL.contains(palace) && palace.has(one)) BEHIND.get(what).behind.does(palace, one, door); });
        }
        Later.run(palace.sl, KingdomFx.DOOR_OPEN + 2, () -> {                                             // they change their places every time
            if (!ALL.contains(palace)) return;
            palace.doors[room] = palace.shuffled(palace.doors[room]);
            for (int i = 0; i < DOORS; i++) KingdomFx.doorsChange(eyes, palace.door(room, i), 180, palace.doors[room][i], palace.left(), palace.tag());
        });
    }

    /** Somebody strikes the wall where a door is. */
    static boolean forces(LivingEntity one, BlockPos wall) {
        if (ALL.isEmpty() || !(holding(one) instanceof Palace palace) || !palace.stands) return false;
        int room = palace.room(one);
        if (room == YOURS || !Spells.isEnemy(palace.you, one) || palace.rests.getOrDefault(one.getUUID(), 0L) > palace.sl.getGameTime()) return true;
        for (int door = 0; door < DOORS; door++) {
            Vec3 off = Vec3.atBottomCenterOf(wall).subtract(palace.door(room, door));
            if (Math.abs(off.x) > 1.6 || Math.abs(off.z) > 1.6) continue;
            opens(palace, one, door, true);
            break;
        }
        return true;
    }

    // ---------- the way out ----------

    static void ends(Palace palace) {
        if (!ALL.remove(palace)) return;
        Eyes eyes = Eyes.all(palace.sl);
        KingdomFx.kingdomEnds(eyes, palace.at);
        for (int room = 0; room < ROOMS; room++) if (palace.drawn[room]) {
            eyes.clear(palace.middle(room), palace.tag());
            for (int door = 0; door < DOORS; door++) eyes.clear(palace.door(room, door), palace.tag());
        }
        boolean over = palace.sl.getGameTime() >= palace.until;
        for (UUID id : List.copyOf(palace.rooms.keySet())) if (palace.sl.getEntity(id) instanceof LivingEntity one && one.isAlive()) {
            boolean lost = palace.stands && over && palace.room(one) != YOURS && Spells.isEnemy(palace.you, one);
            goesHome(palace, one);
            if (lost) notFound(palace, one);
        }
        Seclusion.close(palace.you, NAME);
        BorrowedBlocks.giveBack(palace.sl, palace.base.add(.5, 0, .5));
    }

    /** They stand outside again, with one eye open. */
    private static void notFound(Palace palace, LivingEntity one) {
        KingdomFx.notFound(Eyes.all(palace.sl), one);
        int most = FiveEyes.most(palace.you, one), shut = FiveEyes.of(one);
        if (shut < most - 1) FiveEyes.shut(palace.you, one, most - 1 - shut);
        else if (shut == most && most > 1) FiveEyes.open(one, 1);
    }

    private static void goesHome(Palace palace, LivingEntity one) {
        palace.rooms.remove(one.getUUID());
        returns(one);
    }

    private static boolean returns(LivingEntity one) {
        CompoundTag back = one.getPersistentData().getCompoundOrEmpty(BACK);
        if (back.isEmpty()) return false;
        one.getPersistentData().remove(BACK);
        ServerLevel sl = Teleport.levelNamed(one.level().getServer(), back.getStringOr("world", ""));
        Vec3 at = new Vec3(back.getDoubleOr("x", 0), back.getDoubleOr("y", 0), back.getDoubleOr("z", 0));
        if (sl == null) return false;
        Teleport home = Teleport.of(one).ignoringTeleportRoots().fallGuard(60);
        if (!(sl == one.level() ? home.go(sl, at) : home.goTo(sl, at)) && sl == one.level()) one.teleportTo(at.x, at.y, at.z);
        return true;
    }

    /** Somebody who was in there when the world stopped: they are back where they came from. */
    static void joins(Entity one) {
        if (!(one instanceof LivingEntity who) || !who.getPersistentData().contains(BACK) || holding(one) != null) return;
        Later.run((ServerLevel) who.level(), 2, () -> { if (who.isAlive() && holding(who) == null) returns(who); });
    }

    static void forget(LivingEntity who) {
        if (ALL.isEmpty()) return;
        if (of(who) instanceof Palace palace) ends(palace);
        if (holding(who) instanceof Palace palace) goesHome(palace, who);
    }

    static void stops() { for (Palace palace : List.copyOf(ALL)) ends(palace); }
}
