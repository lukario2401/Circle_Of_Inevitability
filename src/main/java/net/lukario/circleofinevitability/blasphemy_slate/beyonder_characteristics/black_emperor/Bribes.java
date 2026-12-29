package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.combat.DeedBans;
import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.EffectDuration;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who has taken a gift from whom, and what that does to them until it runs out.
 *
 * One more bribe is one entry in KINDS below, and an icon named after its id. It shows up in the wheel, in Everyone Has a Price and over
 * the head of whoever takes it (the coin of the model "bought_<id>", or a plain coin):
 *
 *   new Kind("sloth", "Sloth", 200, "It takes its time.").deals(who -> .8f).second((who, by, sl) -> ...)
 */
public final class Bribes {

    /** What a bribe does to one who took it, at a certain moment. */
    @FunctionalInterface
    public interface Doing {
        void run(LivingEntity who, LivingEntity by, ServerLevel sl);
    }

    @FunctionalInterface
    public interface Share {
        float of(LivingEntity who);
    }

    public static final class Kind {
        private static final Doing NOTHING = (who, by, sl) -> {};
        private final String id, name, description;
        private final int cost;
        private Share deals = who -> 1;
        private float takes = 1;
        private double armour = 1;
        private Doing begins = NOTHING, second = NOTHING, ends = NOTHING;

        Kind(String id, String name, int cost, String description) {
            this.id = id;
            this.name = name;
            this.cost = cost;
            this.description = description;
        }

        /** What is left of the damage they do to you. */
        Kind deals(Share share) { deals = share; return this; }
        /** How much of any damage they take. */
        Kind takes(float share) { takes = share; return this; }
        /** How much their armour counts against you. */
        Kind armour(double share) { armour = share; return this; }
        Kind begins(Doing what) { begins = what; return this; }
        Kind second(Doing what) { second = what; return this; }
        /** However it ended. */
        Kind ends(Doing what) { ends = what; return this; }

        public String id() { return id; }
        public String name() { return name; }
        public int cost() { return cost; }
        public String description() { return description; }
    }

    static final class Bribe {
        final Kind kind;
        final LivingEntity who, by;
        final double worth;
        long until;

        Bribe(Kind kind, LivingEntity who, LivingEntity by, long until, double worth) {
            this.kind = kind;
            this.who = who;
            this.by = by;
            this.until = until;
            this.worth = worth;
        }
    }

    static final double FAR = 64, FARTHER = 128;
    private static final List<PathType> DANGERS = List.of(PathType.FIRE, PathType.FIRE_IN_NEIGHBOR, PathType.DAMAGING, PathType.DAMAGING_IN_NEIGHBOR);
    private static final Map<UUID, Map<PathType, Float>> CAREFUL = new HashMap<>();
    private static final Map<UUID, List<Bribe>> TAKEN = new HashMap<>();

    static final Kind WEAKEN = new Kind("weaken", "Weaken", 150, "It does 35% less damage to you, its armour counts half against you, and bad effects on you last half as long.")
            .deals(who -> .65f).armour(.5);
    static final Kind CHARM = new Kind("charm", "Charm", 200, "A creature is fond of you and stops fighting you until you strike it. Now and then it strikes one of its own who is after you. Blows of players and bosses on you do half.")
            .deals(who -> isCharmed(who) ? 1 : .5f)
            .begins((who, by, sl) -> { if (isCharmed(who)) LoseTrack.forget((Mob) who, by); })
            .second(Bribes::fond);
    static final Kind ARROGANCE = new Kind("arrogance", "Arrogance", 200, "It is far above such things. It does not flee, block or heal, walks through fire to reach you, and takes 25% more damage. A player sees a full health bar.")
            .takes(1.25f)
            .begins(Bribes::becomesArrogant).second(Bribes::above).ends(Bribes::comesDown);
    static final Kind CONNECTION = new Kind("connection", "Connection", 150, "A golden thread only you see. You know where it is, and can use on it anything you can aim, through walls, 64 blocks far (128 from Sequence 5).");

    /** In the order of the wheel. */
    public static final List<Kind> KINDS = new ArrayList<>(List.of(WEAKEN, CHARM, ARROGANCE, CONNECTION));

    private Bribes() {}

    static void init() {
        Spells.addFarAim((caster, sl) -> {
            LivingEntity best = null;
            double nearest = 5;                                              // degrees off the line of sight
            double far = BlackEmperorPathway.sequenceOf(caster) <= 5 ? FARTHER : FAR;
            for (List<Bribe> bribes : TAKEN.values()) for (Bribe one : bribes) {
                if (one.kind != CONNECTION || one.by != caster || one.who.level() != sl || !one.who.isAlive() || one.who.distanceToSqr(caster) > far * far) continue;
                Vec3 to = one.who.getBoundingBox().getCenter().subtract(caster.getEyePosition()).normalize();
                double off = Math.toDegrees(Math.acos(Math.clamp(to.dot(caster.getLookAngle()), -1, 1)));
                if (off < nearest && Spells.canBeChosen(caster, one.who)) {
                    nearest = off;
                    best = one.who;
                }
            }
            return best;
        });
        EffectDuration.addRule((one, effect) -> !TAKEN.isEmpty() && !effect.getEffect().value().isBeneficial() && isWeakenedFor(one) ? .5 : 1);
    }

    /** Somebody near who fights this one has taken Weaken from them. (An effect does not say who laid it on.) */
    private static boolean isWeakenedFor(LivingEntity you) {
        for (List<Bribe> bribes : TAKEN.values()) for (Bribe one : bribes)
            if (one.kind == WEAKEN && one.by == you && one.who.level() == you.level() && one.who.distanceToSqr(you) <= 32 * 32) return true;
        return false;
    }

    // ---------- giving ----------

    /** How many kinds one can carry at once. */
    static int most(LivingEntity by) {
        int sequence = BlackEmperorPathway.sequenceOf(by);
        return sequence <= 3 ? 4 : sequence <= 5 ? 3 : 2;
    }

    static void take(LivingEntity by, LivingEntity who, Kind kind, int ticks, double worth, ServerLevel sl) {
        List<Bribe> mine = TAKEN.computeIfAbsent(who.getUUID(), id -> new ArrayList<>());
        for (Bribe old : List.copyOf(mine)) if (old.kind == kind && old.by == by) {
            old.until = Math.max(old.until, sl.getGameTime() + ticks);        // the longer of the two
            return;
        }
        List<Bribe> fromYou = mine.stream().filter(one -> one.by == by).toList();
        if (fromYou.size() >= most(by)) end(fromYou.getFirst(), sl);
        Bribe bribe = new Bribe(kind, who, by, sl.getGameTime() + ticks, worth);
        TAKEN.computeIfAbsent(who.getUUID(), id -> new ArrayList<>()).add(bribe);
        kind.begins.run(who, by, sl);
        show(bribe, sl, 22);
    }

    private static void end(Bribe bribe, ServerLevel sl) {
        List<Bribe> mine = TAKEN.get(bribe.who.getUUID());
        if (mine == null || !mine.remove(bribe)) return;
        if (mine.isEmpty()) TAKEN.remove(bribe.who.getUUID());
        bribe.kind.ends.run(bribe.who, bribe.by, sl);
    }

    // ---------- asking ----------

    static List<Bribe> on(LivingEntity who) {
        return TAKEN.isEmpty() ? List.of() : List.copyOf(TAKEN.getOrDefault(who.getUUID(), List.of()));
    }

    /** This one has taken a gift from 'by' (null: from anybody), of this kind (null: any). */
    public static boolean has(LivingEntity who, @Nullable LivingEntity by, @Nullable Kind kind) {
        if (TAKEN.isEmpty()) return false;
        for (Bribe one : TAKEN.getOrDefault(who.getUUID(), List.of())) if ((by == null || one.by == by) && (kind == null || one.kind == kind)) return true;
        return false;
    }

    /** Nobody is bought. */
    static boolean none() { return TAKEN.isEmpty(); }

    static int ticksLeft(LivingEntity who, LivingEntity by, Kind kind) {
        for (Bribe one : on(who)) if (one.by == by && one.kind == kind) return (int) Math.max(0, one.until - who.level().getGameTime());
        return 0;
    }

    static List<LivingEntity> boughtBy(LivingEntity by, ServerLevel sl, double radius) {
        List<LivingEntity> found = new ArrayList<>();
        for (List<Bribe> bribes : TAKEN.values()) for (Bribe one : bribes)
            if (one.by == by && one.who.isAlive() && one.who.level() == sl && one.who.distanceToSqr(by) <= radius * radius && !found.contains(one.who)) found.add(one.who);
        return found;
    }

    /** What is left of a blow of 'attacker' on 'you'. */
    static float deals(LivingEntity attacker, LivingEntity you) {
        float share = 1;
        for (Bribe one : on(attacker)) if (one.by == you) share *= one.kind.deals.of(attacker);
        return share;
    }

    static float takes(LivingEntity who) {
        float share = 1;
        for (Bribe one : on(who)) share *= one.kind.takes;
        return share;
    }

    static double armour(LivingEntity who, LivingEntity attacker) {
        double share = 1;
        for (Bribe one : on(who)) if (one.by == attacker) share = Math.min(share, one.kind.armour);
        return share;
    }

    // ---------- Charm ----------

    /** Those who really stop fighting: creatures, but neither players nor bosses. */
    private static boolean isCharmed(LivingEntity who) { return who instanceof Mob && !Spells.isBoss(who); }

    static boolean refusesToFight(LivingEntity who, LivingEntity you) { return isCharmed(who) && has(who, you, CHARM); }

    /** You struck it: it is not fond of you any more. */
    static void struckBy(LivingEntity who, LivingEntity you, ServerLevel sl) {
        for (Bribe one : on(who)) if (one.kind == CHARM && one.by == you && isCharmed(who)) end(one, sl);
    }

    private static void fond(LivingEntity who, LivingEntity by, ServerLevel sl) {
        if (!isCharmed(who)) return;
        Mob mob = (Mob) who;
        LoseTrack.forget(mob, by);
        if (sl.getRandom().nextInt(10) != 0) return;
        for (Mob other : LoseTrack.chasing(by, 24)) if (other != mob && other.distanceToSqr(mob) <= 16 * 16) {
            Taunt.apply(mob, other, 60);
            return;
        }
    }

    // ---------- Arrogance ----------

    private static void becomesArrogant(LivingEntity who, LivingEntity by, ServerLevel sl) {
        BlackEmperorFx.on(sl, BlackEmperorFx.still("arrogance_mirror", 0, 30), who, -who.getBbHeight() * .3, by);
        if (who instanceof Mob mob) {
            Map<PathType, Float> careful = new EnumMap<>(PathType.class);
            for (PathType danger : DANGERS) {
                careful.put(danger, mob.getPathfindingMalus(danger));
                mob.setPathfindingMalus(danger, 0);
            }
            CAREFUL.putIfAbsent(who.getUUID(), careful);
        }
        above(who, by, sl);
    }

    private static void above(LivingEntity who, LivingEntity by, ServerLevel sl) {
        Fear.end(who);
        DeedBans.forbid(who, Deeds.BLOCKS, 25);
    }

    private static void comesDown(LivingEntity who, LivingEntity by, ServerLevel sl) {
        Map<PathType, Float> careful = CAREFUL.remove(who.getUUID());
        if (careful != null && who instanceof Mob mob) careful.forEach(mob::setPathfindingMalus);
        if (who instanceof ServerPlayer player) player.resetSentInfo();
    }

    /** A player's own bar looks full to them, and they do not duck. */
    private static void looksFine(ServerPlayer player) {
        player.setShiftKeyDown(false);
        if (Config.blackEmperorScreenTricks && player.tickCount % 5 == 0)
            player.connection.send(new ClientboundSetHealthPacket(player.getMaxHealth(), player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel()));
    }

    // ---------- time ----------

    static void tick() {
        if (TAKEN.isEmpty()) return;
        for (List<Bribe> bribes : List.copyOf(TAKEN.values())) for (Bribe one : List.copyOf(bribes)) {
            if (!(one.who.level() instanceof ServerLevel sl)) continue;
            if (!one.who.isAlive() || one.who.isRemoved() || !one.by.isAlive() || one.by.isRemoved() || one.by.level() != sl || sl.getGameTime() >= one.until) {
                end(one, sl);
                continue;
            }
            if (one.kind == ARROGANCE && one.who instanceof ServerPlayer player) looksFine(player);
            if ((one.until - sl.getGameTime()) % 20 != 0) continue;
            one.kind.second.run(one.who, one.by, sl);
            show(one, sl, 22);
        }
    }

    /** The small coins over whoever is bought, side by side, and the golden thread for the one who holds it. */
    private static void show(Bribe bribe, ServerLevel sl, int ticks) {
        List<Bribe> all = on(bribe.who);
        double beside = (all.indexOf(bribe) - (all.size() - 1) / 2.0) * .5;
        String coin = "bought_" + bribe.kind.id;
        Vec3 side = Spells.rightOf(bribe.who).scale(beside).add(0, bribe.who.getBbHeight() + .1, 0);
        net.lukario.circleofinevitability.particles.fx.ParticleShapes.modelOn(sl,
                BlackEmperorModels.of(BlackEmperorModels.entry(coin) == null ? "gift_coin" : coin).glow().lifetime(ticks).fade(0, 2).scale(.8f),
                bribe.who, side, bribe.who.getYRot(), 0f, 0f);
        if (bribe.kind == CONNECTION && bribe.by instanceof ServerPlayer you) thread(you, bribe.who, ticks);
    }

    private static void thread(ServerPlayer you, LivingEntity who, int ticks) {
        Vec3 from = you.position().add(0, you.getBbHeight() * .6, 0), way = who.getBoundingBox().getCenter().subtract(from);
        double far = way.length();
        if (far < 1) return;
        int pieces = (int) Math.min(16, Math.ceil(far / 2));                    // near you a thread, further off its direction is enough
        for (int k = 0; k < pieces; k++) {
            if (far * (k + .5) / pieces < 1.5) continue;                       // not across your own eyes
            Vec3 at = from.add(way.scale((k + .5) / pieces));
            net.lukario.circleofinevitability.particles.fx.ParticleShapes.modelFor(you,
                    BlackEmperorModels.of("connection").glow().seeThrough().lifetime(ticks).fade(0, 2).scale(.2f, .2f, (float) (far / pieces)), at, Spells.yawOf(way), Spells.pitchOf(way), 0f);
        }
        BlackEmperorFx.onFor(you, BlackEmperorModels.of("connection_knot").glow().seeThrough().lifetime(ticks).fade(0, 2), who, -who.getBbHeight() * .5);
    }

    /** All bribes of 'by' on this one end. True if there were any. */
    static boolean endAll(LivingEntity who, LivingEntity by, ServerLevel sl) {
        boolean any = false;
        for (Bribe one : on(who)) if (one.by == by) {
            end(one, sl);
            any = true;
        }
        return any;
    }

    /** All of them are bought by nobody any more. */
    static void endAll(java.util.function.Predicate<LivingEntity> whose, ServerLevel sl) {
        for (List<Bribe> mine : List.copyOf(TAKEN.values())) for (Bribe one : List.copyOf(mine)) if (one.who.level() == sl && whose.test(one.who)) end(one, sl);
    }

    /** Everybody alive who still carries a gift of this one, wherever they are. */
    static List<LivingEntity> carriers(LivingEntity by) {
        List<LivingEntity> found = new ArrayList<>();
        for (List<Bribe> mine : TAKEN.values()) for (Bribe one : mine) if (one.by.getUUID().equals(by.getUUID()) && one.who.isAlive() && !one.who.isRemoved()) found.add(one.who);
        return found;
    }

    /** The most any gift of 'by' was worth that this one holds. */
    static double worth(LivingEntity who, LivingEntity by) {
        double most = 0;
        for (Bribe one : on(who)) if (one.by == by) most = Math.max(most, one.worth);
        return most;
    }

    static void stops() {
        TAKEN.clear();
        CAREFUL.clear();
    }
}
