package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.combat.Captives;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Burial;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Seal;
import net.lukario.circleofinevitability.status.Statue;
import net.lukario.circleofinevitability.status.Unbound;
import net.lukario.circleofinevitability.status.Weight;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.ai.village.ReputationEventType;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;

/**
 * Key 3 of the Chaos Primogenitor Pathway, the group "Lands": Magic Circle (combat/Captives), Undying Lands and Soul Traversal, and the
 * question every other part asks: is this ground theirs? Rules and numbers: docs/pathways/chaos_primogenitor/CHAOS_PRIMOGENITOR.md.
 */
final class PrimogenitorLands implements PrimogenitorPart {

    // Magic Circle
    static final double CIRCLE_REACH = 16, CIRCLE_RADIUS = 2;
    static final int CIRCLES = 3, CAPTIVES = 6;
    /** Half an hour. */
    static final int CIRCLE_TICKS = 36000;
    /** How often its look is sent, and a village with somebody in it remembers. */
    private static final int CIRCLE_BEAT = 100;
    static final String CIRCLE = "chaos_primogenitor_circle";

    // The village does not forgive
    static final double VILLAGE = 48;
    static final int GRUDGE = 25;

    // Undying Lands
    static final double LANDS_RADIUS = 20, SMALL_RADIUS = 10;
    static final int LANDS_TICKS = 400, CAPTIVE_TICKS = 200, SMALL_TICKS = 300;
    /** 4 hearts for the small one, and the last two stay. */
    static final float SMALL_BLOOD = 8, LAST_HEARTS = 4;
    static final int CAPTIVE_LIFE = 3;
    /** Awake for this many seconds, the lands have drunk a captive empty. */
    static final int DRAINED_AFTER = 20;
    /** Captives this near count as near (blocks). */
    static final double CAPTIVES_NEAR = 48;

    // Your ground
    static final float ON_GROUND = 1.5f, AWAY = 0.7f;

    // Soul Traversal
    static final double TRAVERSAL_REACH = 40;
    static final int AMONG_SOULS = 10, SOFT_LANDING = 40;

    private static final String TIMER = "chaos_primogenitor_lands";
    private static final int TIMER_COLOUR = 0xD9EE7A;

    /** Lands that are awake. One for each owner. */
    private record Lands(LivingEntity owner, ServerLevel level, Vec3 at, double radius, List<Captives> circles, long since, long until) {}

    /** A circle, for a page that lists them. */
    record CircleView(UUID id, Vec3 at, String dimension, int captives, int ticksLeft) {}

    private static final Map<UUID, Lands> AWAKE = new HashMap<>();
    /** Other kinds of own ground: Paramita. */
    private static final List<BiPredicate<LivingEntity, Vec3>> GROUNDS = new ArrayList<>();

    // =========================
    // Magic Circle
    // =========================

    static AbilityWheel.Result magicCircle(ServerPlayer player, ServerLevel sl) {
        Vec3 at = Spells.aimGround(player, sl, CIRCLE_REACH);
        Captives there = circleAt(player, sl, at);
        if (there != null) {                                                   // drawn over one of their own: wiped out
            there.close();
            Spells.tell(player, Component.literal("You wipe the circle out. Whoever was in it is free."));
            return AbilityWheel.Result.FREE;
        }
        if (!drawCircle(player, at, sl))
            return ChaosPrimogenitor.refuse(player, "You have " + CIRCLES + " circles already. Draw over one of them to wipe it out.");
        return AbilityWheel.Result.DONE;
    }

    /** A circle of theirs that a new one there would touch. */
    private static Captives circleAt(LivingEntity owner, ServerLevel sl, Vec3 at) {
        for (Captives circle : Captives.of(owner, CIRCLE))
            if (circle.level() == sl && circle.center().distanceTo(at) < CIRCLE_RADIUS * 2) return circle;
        return null;
    }

    /** Magic Circle, for anyone. False: they have too many, or one of theirs lies there. */
    static boolean drawCircle(LivingEntity caster, Vec3 at, ServerLevel sl) {
        if (Captives.of(caster, CIRCLE).size() >= CIRCLES || circleAt(caster, sl, at) != null) return false;
        PrimogenitorFx.circleDrawn(caster, sl, at, CIRCLE_RADIUS);
        Captives.at(at, CIRCLE_RADIUS).cap(CAPTIVES).lasts(CIRCLE_TICKS)
                .only(one -> one instanceof Mob && !Spells.isBoss(one))
                .onCatch(one -> caught(one, sl))
                .onKept(one -> PrimogenitorFx.circleKeeps(one, sl))
                .onBeat(CIRCLE_BEAT, PrimogenitorLands::circleBeat)
                .onEnd((circle, why) -> PrimogenitorFx.circleEnds(sl, circle.center(), circle.id()))
                .open(caster, sl, CIRCLE);
        return true;
    }

    private static void circleBeat(Captives circle) {
        PrimogenitorFx.circle(circle.level(), circle.center(), circle.radius(), circle.count(), circle.id());
        Player owner = circle.level().getServer().getPlayerList().getPlayer(circle.ownerId());
        if (owner == null) return;
        for (LivingEntity one : circle.inside()) if (one instanceof Villager villager) golemsCome(owner, villager, circle.level());
    }

    private static void caught(LivingEntity one, ServerLevel sl) {
        Captives circle = Captives.holding(one);
        if (circle == null) return;
        PrimogenitorFx.circle(sl, circle.center(), circle.radius(), circle.count(), circle.id());
        Player owner = sl.getServer().getPlayerList().getPlayer(circle.ownerId());
        if (owner != null && one instanceof Villager villager) villageRemembers(owner, villager, sl);
    }

    /** Everyone in the village knows who holds one of them. */
    private static void villageRemembers(Player owner, Villager villager, ServerLevel sl) {
        sl.onReputationEvent(ReputationEventType.VILLAGER_HURT, owner, villager);
        for (Villager neighbour : sl.getEntitiesOfClass(Villager.class, around(villager.position(), VILLAGE), LivingEntity::isAlive))
            neighbour.getGossips().add(owner.getUUID(), GossipType.MAJOR_NEGATIVE, GRUDGE);
        golemsCome(owner, villager, sl);
    }

    /** The iron golems least of all. The ones the owner built themself stay out of it. */
    private static void golemsCome(Player owner, Villager villager, ServerLevel sl) {
        if (owner.level() != sl || owner.isCreative() || owner.isSpectator()) return;
        for (IronGolem golem : sl.getEntitiesOfClass(IronGolem.class, around(villager.position(), VILLAGE), one -> one.isAlive() && !one.isPlayerCreated())) {
            if (Spells.isFriend(owner, golem) || Captives.isCaptive(golem)) continue;
            golem.setPersistentAngerTarget(net.minecraft.world.entity.EntityReference.of(owner));
            golem.startPersistentAngerTimer();
            golem.setTarget(owner);
        }
    }

    private static AABB around(Vec3 at, double radius) {
        return AABB.ofSize(at, radius * 2, radius * 2, radius * 2);
    }

    /** Their circles, the oldest first, for the Cradle: where, how many captives, how long still. */
    static List<CircleView> circles(LivingEntity owner) {
        return Captives.of(owner, CIRCLE).stream()
                .map(circle -> new CircleView(circle.id(), circle.center(), circle.level().dimension().identifier().toString(), circle.count(), circle.ticksLeft())).toList();
    }

    /** How many captives stand in their circles near them. */
    static int captives(LivingEntity caster) {
        int count = 0;
        for (Captives circle : Captives.of(caster, CIRCLE))
            if (circle.level() == caster.level() && circle.center().distanceTo(caster.position()) <= CAPTIVES_NEAR) count += circle.count();
        return count;
    }

    // =========================
    // Undying Lands
    // =========================

    static AbilityWheel.Result undyingLands(ServerPlayer player, ServerLevel sl) {
        if (!wake(player, sl)) return ChaosPrimogenitor.refuse(player, "No circle of yours is near, and you do not have 4 hearts to give the ground instead.");
        return AbilityWheel.Result.DONE;
    }

    /** Undying Lands, for anyone. False: no circle is near, and they cannot spare the blood. */
    static boolean wake(LivingEntity caster, ServerLevel sl) {
        List<Captives> theirs = new ArrayList<>(Captives.of(caster, CIRCLE));
        theirs.removeIf(circle -> circle.level() != sl);
        theirs.sort(Comparator.comparingDouble(circle -> circle.center().distanceToSqr(caster.position())));
        long now = sl.getGameTime();
        Lands lands;
        if (theirs.isEmpty() || !isWithin(theirs.getFirst().center(), LANDS_RADIUS, caster.position())) {
            if (!Spells.payBlood(caster, SMALL_BLOOD, SMALL_BLOOD + LAST_HEARTS)) return false;
            lands = new Lands(caster, sl, caster.position(), SMALL_RADIUS, List.of(), now, now + SMALL_TICKS);
        } else {
            Vec3 middle = theirs.getFirst().center();
            theirs.removeIf(circle -> !isWithin(middle, LANDS_RADIUS, circle.center()));
            int captives = theirs.stream().mapToInt(Captives::count).sum();
            lands = new Lands(caster, sl, middle, LANDS_RADIUS, List.copyOf(theirs), now, now + LANDS_TICKS + (long) CAPTIVE_TICKS * captives);
        }
        Lands before = AWAKE.put(caster.getUUID(), lands);
        if (before != null) PrimogenitorFx.landsEnd(before.level, before.at, before.radius);
        PrimogenitorFx.landsWake(caster, sl, lands.at, lands.radius);
        if (caster instanceof Player player) HudTimer.show(player, TIMER, "Undying Lands", (int) (lands.until - now), TIMER_COLOUR);
        return true;
    }

    /** A second of lands that are awake: they are seen, and the captives' life runs into their owner. */
    private static void beat(Lands lands, long now) {
        PrimogenitorFx.lands(lands.level, lands.at, lands.radius, (int) (lands.until - now));
        for (Captives circle : lands.circles) if (circle.isOpen()) for (LivingEntity one : circle.inside()) drink(one, lands);
    }

    private static void drink(LivingEntity one, Lands lands) {
        PrimogenitorFx.captiveGives(one, lands.owner, lands.level);
        if (BodyKind.isLiving(one)) PrimogenitorLife.give(lands.owner, CAPTIVE_LIFE);                // the dead and the made have none to give
        if (one instanceof Villager villager && lands.owner instanceof Player) lands.level.onReputationEvent(ReputationEventType.VILLAGER_HURT, lands.owner, villager);
        float share = one.getMaxHealth() / DRAINED_AFTER;
        if (one.getHealth() > share) one.setHealth(one.getHealth() - share);
        else Spells.execute(lands.owner, one);
    }

    private static void sleep(Lands lands) {
        if (!AWAKE.remove(lands.owner.getUUID(), lands)) return;
        PrimogenitorFx.landsEnd(lands.level, lands.at, lands.radius);
        if (lands.owner instanceof Player player) HudTimer.hide(player, TIMER);
    }

    @Override public void serverTick(long time) {
        if (AWAKE.isEmpty()) return;
        for (Lands lands : List.copyOf(AWAKE.values())) {
            long now = lands.level.getGameTime();
            if (now >= lands.until || !lands.owner.isAlive() || lands.owner.isRemoved() || lands.owner.level() != lands.level) sleep(lands);
            else if ((now - lands.since) % 20 == 0) beat(lands, now);
        }
    }

    // =========================
    // Your ground
    // =========================

    /** Do they stand on ground of their own (the Undying Lands, from Sequence 4 their Paramita)? */
    static boolean onGround(LivingEntity caster) { return isGround(caster, caster.position()); }

    /** Is that spot, in the world they are in, ground of theirs? */
    static boolean isGround(LivingEntity owner, Vec3 at) {
        Lands lands = AWAKE.isEmpty() ? null : AWAKE.get(owner.getUUID());
        if (lands != null && lands.level == owner.level() && lands.until > lands.level.getGameTime() && isWithin(lands.at, lands.radius, at)) return true;
        for (BiPredicate<LivingEntity, Vec3> rule : GROUNDS) if (rule.test(owner, at)) return true;
        return false;
    }

    /** As far up and down as to the sides: a round piece of the world. */
    private static boolean isWithin(Vec3 middle, double radius, Vec3 at) {
        double x = at.x - middle.x, z = at.z - middle.z;
        return x * x + z * z <= radius * radius && Math.abs(at.y - middle.y) <= radius;
    }

    /** What the spells of key 3 (and the shriek) are multiplied by: 1.5 on their own ground, 0.7 away from it before Sequence 4, else 1. */
    static float strength(LivingEntity caster) {
        if (onGround(caster)) return ON_GROUND;
        return ChaosPrimogenitor.sequenceOf(caster) > ChaosPrimogenitor.MADAME ? AWAY : 1;
    }

    /** Another kind of own ground (Paramita): once, in setUp. */
    static void addGround(BiPredicate<LivingEntity, Vec3> rule) { GROUNDS.add(rule); }

    // =========================
    // Soul Traversal
    // =========================

    static AbilityWheel.Result soulTraversal(ServerPlayer player, ServerLevel sl) {
        if (!onGround(player)) return ChaosPrimogenitor.refuse(player, "No souls here know you. Stand on your own ground.");
        LivingEntity target = Spells.aimEnemy(player, sl, TRAVERSAL_REACH);
        if (target == null) target = Spells.aimAlly(player, sl, TRAVERSAL_REACH);
        if (target == null) return ChaosPrimogenitor.refuse(player, "Look at a creature to step out in its place.");
        if (!isGround(player, target.position())) return ChaosPrimogenitor.refuse(player, "It does not stand on your ground.");
        if (!traverse(player, target, sl)) return ChaosPrimogenitor.refuse(player, "It cannot be moved from where it stands.");
        return AbilityWheel.Result.DONE;
    }

    /** Gone among the souls for half a second, then the two have changed places. False: one of them does not move. For anyone. */
    static boolean traverse(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        if (Spells.cannotBeMoved(target) || Teleport.isStopped(target) || Teleport.isStopped(caster)) return false;
        slip(caster);
        PrimogenitorFx.soulGone(caster, sl);
        Concealment.hide(caster, AMONG_SOULS);
        Later.run(sl, AMONG_SOULS, () -> {
            if (!Spells.casterStillHere(caster, sl)) return;
            Concealment.reveal(caster);
            if (target.isAlive() && target.level() == sl) change(caster, target, sl);
            PrimogenitorFx.soulComes(caster, target, sl);
        });
        return true;
    }

    /** Whatever held them holds nothing. */
    private static void slip(LivingEntity one) {
        Seal.lift(one);
        Root.remove(one);
        Freeze.thaw(one);
        Statue.releaseAll(one);
        Burial.release(one);
        Weight.end(one);
        Unbound.breakControl(one);
        Captives.letGo(one);
        one.stopRiding();
    }

    private static void change(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        Vec3 from = caster.position(), to = target.position();
        Captives.letGo(target);
        target.stopRiding();
        if (!Teleport.of(caster).ignoringTeleportRoots().fallGuard(SOFT_LANDING).go(sl, roomAt(caster, sl, to))) return;
        Teleport.of(target).ignoringTeleportRoots().fallGuard(SOFT_LANDING).go(sl, roomAt(target, sl, from));
    }

    private static Vec3 roomAt(LivingEntity one, ServerLevel sl, Vec3 wanted) {
        if (sl.noBlockCollision(one, one.getDimensions(one.getPose()).makeBoundingBox(wanted))) return wanted;    // whoever stands there is about to be gone
        Vec3 spot = Teleport.standNear(one, sl, wanted, 3);
        return spot == null ? wanted : spot;
    }

    // =========================
    // When it ends
    // =========================

    @Override public void clearState(Player player) {
        Lands lands = AWAKE.get(player.getUUID());
        if (lands != null) sleep(lands);
        if (!ChaosPrimogenitor.isPrimogenitor(player, ChaosPrimogenitor.SPELLMASTER)) Captives.closeAll(player, CIRCLE);        // no longer of this Pathway
    }

    @Override public void leaves(ServerPlayer player) {
        Lands lands = AWAKE.get(player.getUUID());
        if (lands != null) sleep(lands);
        Captives.closeAll(player, CIRCLE);
    }

    @Override public void stops() { AWAKE.clear(); }
}
