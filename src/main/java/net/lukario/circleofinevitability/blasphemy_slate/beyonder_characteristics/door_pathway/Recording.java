package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.ReplicationFx.Page;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Projection;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Record: for a few seconds you watch, and what somebody does stands in your book, if the ink holds. This also keeps count of what you have
 * seen, read and felt (Replicate a Power) and of whom you have met (Replicate a Person). Everything any Pathway casts arrives here by itself
 * (combat/Casts); what ordinary creatures do arrives through creature(...), called from DoorEvents.
 */
final class Recording {

    static final int WATCHES = 120, LOOKS_BACK = 200, MET = 48;
    static final double NEAR = 24;
    static final String PEOPLE = "door_people", PLAYER = "player/";

    private static final class Watch {
        final ServerPlayer player;
        final long until;
        int left;

        Watch(ServerPlayer player, long until, int left) {
            this.player = player;
            this.until = until;
            this.left = left;
        }
    }

    /** Somebody did something: for whoever looks back. */
    private record Done(LivingEntity who, Book.What what, int as, ServerLevel sl, Vec3 at, long time) {}

    private static final Map<UUID, Watch> WATCHING = new HashMap<>();
    private static final List<Done> LATELY = new ArrayList<>();
    /** What was used on somebody last, and which use it was. */
    private static final Map<UUID, Done> FELT = new HashMap<>();

    private Recording() {}

    static void init() {
        Casts.addAnyCasterListener((caster, sl, cast) -> {
            if (cast.copyable() && Casts.last(caster) != null && Book.what(AbilityCatalog.id(cast)) instanceof Book.What what) does(caster, sl, what, Math.max(0, Beyonders.sequenceOf(caster)));
        });
        Slam.addKilled(Recording::killed);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DoorPathway.sequenceOf(player), ticks = DoorPathway.grownTime(player, 6, WATCHES);
        if (isWatching(player)) return DoorPathway.refuse(player, "You are watching already.");
        WATCHING.put(player.getUUID(), new Watch(player, sl.getGameTime() + ticks, sequence <= 5 ? 2 : 1));
        ReplicationFx.records(Eyes.all(sl), player, ticks, tag(player));
        List<Done> back = new ArrayList<>();
        if (sequence <= 3) for (Done one : LATELY.reversed()) if (one.sl == sl && one.at.distanceTo(player.position()) <= NEAR && one.who != player) back.add(one);
        Done felt = FELT.get(player.getUUID());
        if (sequence <= 4 && felt != null && felt.sl == sl && !back.contains(felt)) back.addFirst(felt);
        for (Done one : back) if (isWatching(player) && sl.getGameTime() - one.time <= LOOKS_BACK) watched(player, one.who, one.what, one.as);
        return AbilityWheel.Result.DONE;
    }

    private static String tag(LivingEntity one) { return "door_record_" + one.getId(); }

    static boolean isWatching(ServerPlayer player) {
        Watch watch = WATCHING.get(player.getUUID());
        return watch != null && watch.left > 0 && watch.until > player.level().getGameTime();
    }

    // ---------- somebody does something ----------

    static void does(LivingEntity who, ServerLevel sl, Book.What what, int as) {
        Done done = new Done(who, what, as, sl, who.position(), sl.getGameTime());
        boolean anybody = false;
        for (ServerPlayer player : sl.players()) {
            if (player == who || !DoorPathway.isDoor(player, Book.WRITES) || isKept(who, player)) continue;
            // whoever holds Replication reads through walls, as far as the Permission reaches
            if (!(DoorPermissions.REPLICATION.holds(player) && player.distanceTo(who) <= DoorPermissions.REPLICATION.reach(player)) && (player.distanceTo(who) > DoorPathway.grownReach(player, 6, NEAR) || !player.hasLineOfSight(who))) continue;
            anybody = true;
            sees(player, who, what, as);
        }
        if (!anybody) return;
        LATELY.removeIf(one -> sl.getGameTime() - one.time > LOOKS_BACK);
        LATELY.add(done);
    }

    /** Nobody copies what somebody does who holds Replication. */
    private static boolean isKept(LivingEntity who, ServerPlayer reader) { return who instanceof ServerPlayer holder && DoorPermissions.REPLICATION.holds(holder) && !DoorPathway.isDoor(reader, net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders.sequenceOf(holder)); }

    /** An ordinary creature has just done what only it can do. */
    static void creature(@Nullable Entity one) {
        if (one instanceof Mob mob && mob.level() instanceof ServerLevel sl && !sl.players().isEmpty() && !Projection.is(mob) && !Beyonders.isBeyonder(mob) && Deeds.what(mob) instanceof Book.What what) does(mob, sl, what, 9);
    }

    private static void sees(ServerPlayer player, LivingEntity who, Book.What what, int as) {
        Book.seen(player, what.id());
        meets(player, who, what, as);
        if (isWatching(player)) {
            watched(player, who, what, as);
            return;
        }
        if (DoorLocks.isOpen(player, who, Authority.REPLICATION)) {
            DoorLocks.LOCKS.shut(player, who, Authority.REPLICATION);                       // the next power, and only that one
            writes(player, who, what, as);
        } else if (DoorPermissions.REPLICATION.holds(player) && Book.next(player, what.id()) == null && Book.hasRoom(player, what.colour())) writes(player, who, what, as);
    }

    private static void watched(ServerPlayer player, LivingEntity who, Book.What what, int as) {
        Watch watch = WATCHING.get(player.getUUID());
        watch.left--;
        writes(player, who, what, as);
        DoorLocks.open(player, who, Authority.REPLICATION);
        if (watch.left <= 0) Later.run(player.level(), ReplicationFx.PAGE_ARRIVES + 12, () -> shuts(player));
    }

    static boolean writes(ServerPlayer player, LivingEntity who, Book.What what, int as) {
        Eyes eyes = Eyes.all(player.level());
        Page page = what.colour();
        if (!Book.hasRoom(player, page)) {
            player.sendOverlayMessage(Component.literal(Book.most(player, page) == 0 ? what.name() + ": you cannot hold a " + page.title.toLowerCase(Locale.ROOT) + " page yet." : "No " + page.title.toLowerCase(Locale.ROOT) + " page is left for " + what.name() + "."));
            ReplicationFx.recordFails(eyes, player);
            return false;
        }
        if (!Book.holds(player, what)) {
            player.sendOverlayMessage(Component.literal(what.name() + " is too strong for your ink. Next time: " + Book.ink(player, what) + "%."));
            ReplicationFx.recordFails(eyes, player);
            return false;
        }
        Book.add(player, what, as);
        ReplicationFx.recorded(eyes, player, who.getBoundingBox().getCenter(), page);
        player.sendOverlayMessage(Component.literal("I came, I saw, I recorded: " + what.name() + "."));
        return true;
    }

    /** What an enemy struck you with. */
    static void feels(ServerPlayer player, LivingEntity attacker) {
        if (!DoorPathway.isDoor(player, Book.WRITES)) return;
        ServerLevel sl = player.level();
        Casts.Cast cast = Casts.last(attacker);
        Book.What what = cast != null && cast.age(sl) <= 100 && cast.copyable() ? Book.what(AbilityCatalog.id(cast)) : Beyonders.isBeyonder(attacker) ? null : Deeds.what(attacker);
        if (what == null) return;
        long time = cast != null ? cast.time() : sl.getGameTime() / 40;                    // one use is felt once, however often it strikes
        Done before = FELT.get(player.getUUID());
        if (before != null && before.what == what && (cast != null ? before.time == time : sl.getGameTime() - before.time < 40)) return;
        FELT.put(player.getUUID(), new Done(attacker, what, Math.max(0, Beyonders.sequenceOf(attacker)), sl, attacker.position(), cast != null ? time : sl.getGameTime()));
        Book.felt(player, what.id());
        meets(player, attacker, what, Math.max(0, Beyonders.sequenceOf(attacker)));
    }

    // ---------- whom you have met ----------

    static String id(LivingEntity who) { return who instanceof Player ? PLAYER + who.getUUID() : BuiltInRegistries.ENTITY_TYPE.getKey(who.getType()).toString(); }

    /** You know them from now on, and the strongest power of a player you have seen. */
    static void meets(ServerPlayer player, LivingEntity who, Book.@Nullable What what, int as) {
        if (!(who instanceof Player) && (Deeds.of(who.getType()) == null || Beyonders.isBeyonder(who))) return;
        CompoundTag kept = Kept.of(player), people = kept.getCompoundOrEmpty(PEOPLE);
        String id = id(who);
        boolean known = people.contains(id);
        CompoundTag one = people.getCompoundOrEmpty(id);
        boolean better = who instanceof Player && what != null && what.cast() != null && (!one.contains("what") || what.sequence() <= one.getIntOr("sequence", 9));
        if (known && !better) return;
        if (!known && people.size() >= MET) return;
        one.putString("name", who instanceof Player ? who.getName().getString() : who.getType().getDescription().getString());
        if (better) {
            one.putString("what", what.id());
            one.putInt("sequence", what.sequence());
            one.putInt("as", as);
        }
        people.put(id, one);
        kept.put(PEOPLE, people);
    }

    /** Twice a second: whoever is in sight is somebody you have met. */
    static void looksAround(ServerPlayer player) {
        for (LivingEntity one : Spells.livingAround(player, player.level(), player.position(), NEAR)) if (player.hasLineOfSight(one)) meets(player, one, null, 9);
    }

    // ---------- the Slam leaves a page ----------

    private static void killed(LivingEntity you, LivingEntity who) {
        if (!(you instanceof ServerPlayer player) || !DoorPathway.isDoor(player, Book.WRITES)) return;
        Book.What what = strongest(player, who);
        if (what == null || !Book.add(player, what, Math.max(0, Beyonders.isBeyonder(who) ? Beyonders.sequenceOf(who) : 9))) return;
        ReplicationFx.loosePage(Eyes.all(player.level()), who.position().add(0, .8, 0), 0, what.colour(), 30, "door_loose_" + who.getId());
        ReplicationFx.recorded(Eyes.all(player.level()), player, who.position().add(0, .8, 0), what.colour());
        player.sendOverlayMessage(Component.literal("The Door leaves you a page: " + what.name() + "."));
    }

    /** The strongest power it had for which there is a page left. */
    private static Book.@Nullable What strongest(ServerPlayer player, LivingEntity who) {
        if (!Beyonders.isBeyonder(who)) return Deeds.what(who);
        for (AbilityCatalog.Power one : AbilityCatalog.soulPowers(Beyonders.pathwayOf(who), Beyonders.sequenceOf(who)).reversed())
            if (Book.what(one.id()) instanceof Book.What what && Book.hasRoom(player, what.colour())) return what;
        return null;
    }

    // ---------- the end ----------

    private static void shuts(ServerPlayer player) {
        if (WATCHING.remove(player.getUUID()) != null) ReplicationFx.bookShuts(Eyes.all(player.level()), player, tag(player));
    }

    static void second(ServerPlayer player) {
        Watch watch = WATCHING.isEmpty() ? null : WATCHING.get(player.getUUID());
        if (watch != null && watch.until <= player.level().getGameTime()) shuts(player);
    }

    static void forget(UUID who) {
        WATCHING.remove(who);
        FELT.remove(who);
    }

    static void stops() {
        WATCHING.clear();
        FELT.clear();
        LATELY.clear();
    }
}
