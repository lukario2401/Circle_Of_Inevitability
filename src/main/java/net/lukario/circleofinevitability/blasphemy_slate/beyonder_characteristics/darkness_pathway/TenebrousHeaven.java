package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.LightsOut;
import net.lukario.circleofinevitability.combat.OwnerNotes;
import net.lukario.circleofinevitability.combat.Pocket;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Scenery;
import net.lukario.circleofinevitability.combat.Seclusion;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Tenebrous Heaven: the Divine Kingdom. You name a place in the world, and it is not in the world any more: from outside there is nothing, no map shows it,
 * and whoever walks into it by chance comes out on its other side. You and your friends walk in, or come through any dark doorway. Whoever you throw in stays.
 * The place is saved (OwnerNotes); while its owner is away it lies open.
 */
final class TenebrousHeaven {

    static final double WIDE = 64, THROWS = 32, EDGE = 1.5;
    static final int TAKES = 78000, THROW = 39000, SEALED = 6000, DOORWAY = 20, LOOK = 200;
    private static final String BOOK = "darkness_heaven", HIDDEN = "darkness_heaven", BACK = "darkness_heaven_back";
    private static final Scenery.Look NOTHING = Scenery.look().nothing();

    /** What the key does next. */
    private enum What {
        TAKE("take", "Take this place", "78000", "128 blocks around you are not in the world any more. The place you had before is given back."),
        HOME("home", "Go there, or back", "free", "You step into your Kingdom from anywhere. In it, you step back to where you came from."),
        THROW("throw", "Throw somebody in", "39000", "The enemy you look at, up to 32 blocks away. Creatures stay until you let them go, players and bosses for 5 minutes."),
        FREE("free", "Let them all go", "free", "Everybody who is sealed in your Kingdom may leave it."),
        GIVE("give", "Give the place back", "free", "It is in the world again, as it was.");

        final String id, title, price, does;

        What(String id, String title, String price, String does) {
            this.id = id;
            this.title = title;
            this.price = price;
            this.does = does;
        }
    }

    private static final class Kingdom {
        final UUID owner;
        final ServerLevel sl;
        final Vec3 at;
        final Map<UUID, Long> sealed = new HashMap<>();
        @Nullable Seclusion edge;
        LivingEntity you;

        Kingdom(ServerPlayer you, ServerLevel sl, Vec3 at) {
            this.owner = you.getUUID();
            this.you = you;
            this.sl = sl;
            this.at = at;
        }

        boolean covers(Vec3 spot, double more) {
            double x = spot.x - at.x, z = spot.z - at.z;
            return x * x + z * z <= (WIDE + more) * (WIDE + more) && Math.abs(spot.y - at.y) <= WIDE;
        }
        boolean invited(LivingEntity one) { return one.getUUID().equals(owner) || Spells.isFriend(you, one); }
        String tag() { return "darkness_heaven_" + owner.hashCode(); }
    }

    private static final Map<UUID, Kingdom> ALL = new HashMap<>();
    private static final Map<UUID, Integer> STANDS = new HashMap<>();

    private TenebrousHeaven() {}

    // ---------- choosing ----------

    private static What chosen(ServerPlayer player) {
        if (kingdom(player) == null) return What.TAKE;
        String id = Kept.chosen(player, "tenebrous_heaven", What.HOME.id);
        for (What what : What.values()) if (what.id.equals(id)) return what;
        return What.HOME;
    }

    static void choose(ServerPlayer player) {
        List<What> all = kingdom(player) == null ? List.of(What.TAKE) : List.of(What.values());
        AbilityList list = AbilityList.create("darkness_heaven").title("Tenebrous Heaven").hint(all.size() == 1 ? "You have no Kingdom yet" : "Friends come in through any dark doorway: they stand in it and sneak");
        for (What what : all) list.row(DarknessPathway.icon("tenebrous_heaven"), what.title, what.price).description(what.does).marked(what == chosen(player));
        list.onPick((you, picks) -> { if (!picks.isEmpty()) Kept.choose(you, "tenebrous_heaven", all.get(Math.clamp(picks.getFirst(), 0, all.size() - 1)).id); }).open(player);
    }

    static int price(ServerPlayer player, int cost) { return chosen(player) == What.THROW ? cost / 2 : cost; }

    static boolean isFree(ServerPlayer player) { return chosen(player) != What.TAKE && chosen(player) != What.THROW; }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        Kingdom kingdom = kingdom(player);
        return switch (chosen(player)) {
            case TAKE -> takes(player, sl);
            case HOME -> {
                goes(player, kingdom);
                yield AbilityWheel.Result.FREE;
            }
            case THROW -> throwsIn(player, sl, kingdom);
            case FREE -> {
                kingdom.sealed.clear();
                player.sendOverlayMessage(Component.literal("Whoever was sealed there is free."));
                yield AbilityWheel.Result.FREE;
            }
            case GIVE -> {
                closes(kingdom);
                OwnerNotes.put(sl.getServer(), BOOK, player.getUUID(), new CompoundTag());
                Kept.choose(player, "tenebrous_heaven", What.HOME.id);
                player.sendOverlayMessage(Component.literal("The place is in the world again."));
                yield AbilityWheel.Result.FREE;
            }
        };
    }

    // ---------- the place ----------

    private static @Nullable Kingdom kingdom(ServerPlayer player) {
        Kingdom has = ALL.get(player.getUUID());
        if (has != null) return has;
        MinecraftServer server = player.level().getServer();
        CompoundTag notes = OwnerNotes.of(server, BOOK, player.getUUID());
        ServerLevel sl = notes.isEmpty() ? null : Teleport.levelNamed(server, notes.getStringOr("in", ""));
        if (sl == null) return null;
        Kingdom kingdom = new Kingdom(player, sl, new Vec3(notes.getDoubleOr("x", 0), notes.getDoubleOr("y", 0), notes.getDoubleOr("z", 0)));
        ALL.put(player.getUUID(), kingdom);
        return kingdom;
    }

    private static AbilityWheel.Result takes(ServerPlayer player, ServerLevel sl) {
        if (Pocket.is(sl)) return DarknessPathway.refuse(player, "This place is not in the world.");
        for (Kingdom other : ALL.values()) if (!other.owner.equals(player.getUUID()) && other.sl == sl && other.at.distanceTo(player.position()) < WIDE * 2) return DarknessPathway.refuse(player, "This place already belongs to somebody.");
        if (ALL.get(player.getUUID()) instanceof Kingdom old) closes(old);
        Vec3 at = player.position();
        CompoundTag notes = new CompoundTag();
        notes.putString("in", sl.dimension().toString());
        notes.putDouble("x", at.x);
        notes.putDouble("y", at.y);
        notes.putDouble("z", at.z);
        OwnerNotes.put(sl.getServer(), BOOK, player.getUUID(), notes);
        Kingdom kingdom = new Kingdom(player, sl, at);
        ALL.put(player.getUUID(), kingdom);
        Kept.choose(player, "tenebrous_heaven", What.HOME.id);
        ConcealmentFx.heavenTakes(Eyes.all(sl), at, WIDE);
        shuts(kingdom);
        return AbilityWheel.Result.DONE;
    }

    /** Nobody outside sees it, hears it or finds it on a map. */
    private static void shuts(Kingdom kingdom) {
        if (kingdom.edge != null && kingdom.edge.ticksLeft() > 0 || kingdom.you.level() != kingdom.sl) return;
        kingdom.edge = Seclusion.at(kingdom.at, WIDE).of(inside(kingdom)).silent().unmapped().lasts(Integer.MAX_VALUE).open(kingdom.you, kingdom.sl, HIDDEN);
        Scenery.at(NOTHING, kingdom.at, WIDE).height(48).depth(8).seenFrom(48).seenBy(player -> !kingdom.invited(player) && !kingdom.covers(player.position(), 0)).lasts(Integer.MAX_VALUE).open(kingdom.you, kingdom.sl, HIDDEN);
    }

    private static List<LivingEntity> inside(Kingdom kingdom) {
        return kingdom.sl.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(kingdom.at, kingdom.at).inflate(WIDE), one -> one.isAlive() && kingdom.covers(one.position(), 0));
    }

    private static void closes(Kingdom kingdom) {
        ALL.remove(kingdom.owner);
        if (kingdom.edge != null) kingdom.edge.end();
        Scenery.close(kingdom.you, HIDDEN);
        Eyes.all(kingdom.sl).clear(kingdom.at, kingdom.tag());
    }

    // ---------- in and out ----------

    /** In, and out again to where they came from. */
    private static void goes(ServerPlayer player, Kingdom kingdom) {
        MinecraftServer server = kingdom.sl.getServer();
        if (player.level() == kingdom.sl && kingdom.covers(player.position(), 0)) {
            CompoundTag back = Kept.of(player).getCompoundOrEmpty(BACK);
            ServerLevel to = Teleport.levelNamed(server, back.getStringOr("in", ""));
            if (to == null) {
                player.sendOverlayMessage(Component.literal("You walked in here. Walk out the same way."));
                return;
            }
            Vec3 there = new Vec3(back.getDoubleOr("x", 0), back.getDoubleOr("y", 0), back.getDoubleOr("z", 0));
            SafeSpots.load(to, there);
            if (Teleport.of(player).fallGuard(60).goTo(to, there)) Kept.of(player).remove(BACK);
            return;
        }
        CompoundTag back = new CompoundTag();
        back.putString("in", player.level().dimension().toString());
        back.putDouble("x", player.getX());
        back.putDouble("y", player.getY());
        back.putDouble("z", player.getZ());
        ConcealmentFx.heavenGate(Eyes.all(player.level()), player.position(), player.getYRot() + 180, 30, DarknessPathway.tag("heaven_gate", player));
        if (arrives(player, kingdom)) Kept.of(player).put(BACK, back);
    }

    private static boolean arrives(LivingEntity one, Kingdom kingdom) {
        SafeSpots.load(kingdom.sl, kingdom.at);
        Vec3 spot = SafeSpots.nearest(one, kingdom.sl, kingdom.at, 6, true);
        return Teleport.of(one).fallGuard(60).goTo(kingdom.sl, spot == null ? kingdom.at : spot);
    }

    private static AbilityWheel.Result throwsIn(ServerPlayer player, ServerLevel sl, Kingdom kingdom) {
        LivingEntity target = Spells.aimEnemy(player, sl, THROWS);
        if (target == null) return DarknessPathway.refuse(player, "Look at an enemy within " + (int) THROWS + " blocks.");
        if (!Teleport.canGo(target)) return DarknessPathway.refuse(player, "Something holds it here.");
        UUID id = target.getUUID();
        boolean great = DarknessPathway.great(target);
        ConcealmentFx.heavenGate(Eyes.all(sl), target.position(), player.getYRot() + 180, 30, DarknessPathway.tag("heaven_gate", target));
        if (!arrives(target, kingdom)) return DarknessPathway.refuse(player, "It does not go.");
        kingdom.sealed.put(id, great ? kingdom.sl.getGameTime() + SEALED : Long.MAX_VALUE);
        if (kingdom.sl.getEntity(id) instanceof LivingEntity there) {
            ConcealmentFx.heavenSeal(Eyes.all(kingdom.sl), there, great ? SEALED : 1200, DarknessPathway.tag("sealed", there));
            if (there instanceof Mob mob) mob.setPersistenceRequired();
        }
        return AbilityWheel.Result.DONE;
    }

    /** A friend stands in a dark doorway and sneaks for a second. */
    static void doorway(ServerPlayer player, ServerLevel sl) {
        if (ALL.isEmpty() || player.tickCount % 5 != 0) return;
        BlockPos feet = player.blockPosition();
        boolean stands = player.isShiftKeyDown() && sl.getBlockState(feet).getBlock() instanceof DoorBlock && LightsOut.light(player) <= 4;
        if (!stands) {
            if (!STANDS.isEmpty()) STANDS.remove(player.getUUID());
            return;
        }
        if (STANDS.merge(player.getUUID(), 5, Integer::sum) < DOORWAY) return;
        STANDS.remove(player.getUUID());
        for (Kingdom kingdom : ALL.values()) if (kingdom.invited(player)) {
            goes(player, kingdom);
            return;
        }
    }

    // ---------- while it lasts ----------

    static void second(ServerPlayer player) {
        if (!DarknessPathway.isDarkness(player, 0)) return;
        Kingdom kingdom = kingdom(player);
        if (kingdom == null) return;
        kingdom.you = player;
        shuts(kingdom);
    }

    static void tick(MinecraftServer server) {
        if (ALL.isEmpty() || server.getTickCount() % 5 != 0) return;
        for (Kingdom kingdom : List.copyOf(ALL.values())) {
            long now = kingdom.sl.getGameTime();
            boolean second = server.getTickCount() % 20 == 0;
            kingdom.sealed.values().removeIf(until -> until <= now);
            for (UUID id : List.copyOf(kingdom.sealed.keySet())) {                                                       // whoever was thrown in does not get out
                if (!(kingdom.sl.getEntity(id) instanceof LivingEntity one) || !one.isAlive()) continue;
                if (!kingdom.covers(one.position(), -2)) one.teleportTo(kingdom.at.x, kingdom.at.y + .2, kingdom.at.z);
            }
            for (ServerPlayer player : List.copyOf(kingdom.sl.players())) {
                if (player.isSpectator() || player.isCreative() || kingdom.invited(player) || kingdom.sealed.containsKey(player.getUUID()) || !kingdom.covers(player.position(), 0)) continue;
                through(player, kingdom);
            }
            if (!second) continue;
            Night.deepAt(kingdom.sl, kingdom.at, WIDE, 30, kingdom.you);
            List<LivingEntity> inside = inside(kingdom);
            Set<LivingEntity> those = new HashSet<>(inside);
            if (kingdom.edge != null) for (LivingEntity one : those) kingdom.edge.join(one);
            for (LivingEntity one : inside) if (one instanceof Enemy && one instanceof Mob mob && mob.tickCount < 40 && !kingdom.sealed.containsKey(one.getUUID()) && !mob.hasCustomName() && !mob.isPersistenceRequired() && !Spells.isFriend(kingdom.you, mob)) mob.discard();     // nothing is born here
            if (now / 20 % (LOOK / 20) != 0) continue;
            List<ServerPlayer> seers = new ArrayList<>();
            for (LivingEntity one : inside) if (one instanceof ServerPlayer player) seers.add(player);
            if (seers.isEmpty()) continue;
            Eyes eyes = Eyes.only(kingdom.sl, seers);
            ConcealmentFx.heavenPalace(eyes, kingdom.at.add(0, 40, 50), kingdom.at, LOOK + 25, kingdom.tag());
            ConcealmentFx.heavenThrone(eyes, kingdom.at, 180, LOOK + 25, kingdom.tag());
        }
    }

    /** They walk on, and where they come out they have not noticed anything. */
    private static void through(ServerPlayer player, Kingdom kingdom) {
        Vec3 off = player.position().subtract(kingdom.at).multiply(1, 0, 1);
        if (off.length() < 1) off = new Vec3(1, 0, 0);
        Vec3 there = kingdom.at.subtract(off.normalize().scale(WIDE + EDGE + 1)).add(0, player.getY() - kingdom.at.y, 0);
        SafeSpots.load(kingdom.sl, there);
        Vec3 ground = Spells.groundNear(player, kingdom.sl, there, 24);
        if (ground != null) there = ground;
        player.teleportTo(there.x, there.y, there.z);
        player.fallDistance = 0;
    }

    static void forget(ServerPlayer player) {
        STANDS.remove(player.getUUID());
        if (ALL.get(player.getUUID()) instanceof Kingdom kingdom) closes(kingdom);
    }

    static void stops() {
        ALL.clear();
        STANDS.clear();
    }
}
