package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Likeness;
import net.lukario.circleofinevitability.combat.OneWay;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Invulnerable;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.ToDoubleFunction;

/**
 * Key 7 of the Second Law Pathway, Sequence 0: The Arrow, Equilibrium, One Virus, and the door to Ragnarok (SecondLawRagnarok).
 * For any caster: openArrow, equalise, SecondLawRagnarok.begin. From outside the Pathway: evenOut (The Last Hourglass).
 */
public final class SecondLawEnd implements SecondLawPart {

    static final int ARROW_COST = 60000, EQUILIBRIUM_COST = 55000, ONE_VIRUS_COST = 20000, RAGNAROK_COST = 78400;

    // The Arrow: it stays where it was opened
    static final double ARROW_RADIUS = 64;
    static final int ARROW_TICKS = 800;
    static final float ARROW_ROT = 1f;

    // Equilibrium: so many steps, EVEN_EVERY ticks apart
    static final double EVEN_RADIUS = 48;
    static final int EVEN_STEPS = 10, EVEN_EVERY = 10;
    /** A boss gives or takes this share of its max health at most: it is too great to be cooled by a handful of the dying. */
    static final float EVEN_BOSS = 0.08f;
    private static final float EVEN_ENOUGH = 0.005f;
    private static final int EVEN_SHOWN = 6;

    private static final String ARROW_TIMER = "second_law_arrow";
    private static final int ARROW_RGB = 0xBFD8DC;
    /** A Circle of the Eternal Aeon at Sequence 0 repeats what The Arrow forbids: a coin decides, once for each of them and each Arrow. */
    private static final String AEON = "Eternal Aeon";

    private static final class Arrow {
        final LivingEntity caster;
        final ServerLevel sl;
        final Vec3 center;
        final double radius;
        final long opened, until;
        final Set<UUID> told = new HashSet<>();
        final Map<UUID, Boolean> tosses = new HashMap<>();

        Arrow(LivingEntity caster, ServerLevel sl, double radius, int ticks) {
            this.caster = caster;
            this.sl = sl;
            this.center = caster.position();
            this.radius = radius;
            this.opened = sl.getGameTime();
            this.until = opened + ticks;
        }

        boolean covers(LivingEntity one) {
            return one.level() == sl && one.distanceToSqr(center) <= radius * radius;
        }
    }

    private static final class Even {
        final LivingEntity caster;
        final ServerLevel sl;
        final Vec3 center;
        final double radius;
        final long began;
        int steps = EVEN_STEPS, every = EVEN_EVERY;
        /** evenOut: who moves, and by which share of their health in all, settled when it began. Null: everyone, to the share they have now. */
        @Nullable Map<LivingEntity, Float> plan;
        /** What each boss has given or taken, as a share of its max health. */
        final Map<UUID, Float> moved = new HashMap<>();

        Even(LivingEntity caster, ServerLevel sl, double radius) {
            this.caster = caster;
            this.sl = sl;
            this.center = caster.position();
            this.radius = radius;
            this.began = sl.getGameTime();
        }
    }

    private static final Map<UUID, Arrow> ARROWS = new HashMap<>();
    private static final Map<UUID, Even> EVENS = new HashMap<>();

    @Override public void setUp() {
        OneWay.addRule(new OneWay.Rule() {
            @Override public boolean holds(LivingEntity entity) { return isForbidden(entity); }
            @Override public boolean yields(LivingEntity entity, LivingEntity to) { return winsToss(entity, to); }
            @Override public void refused(LivingEntity entity) {
                if (entity.level() instanceof ServerLevel sl) SecondLawFxHighest.arrowForbids(sl, entity);
            }
        });
    }

    // =========================
    // The Arrow
    // =========================

    /** Inside The Arrow nothing is undone: no heal, cleanse, renewal or return from death (combat/OneWay does the rest). */
    static boolean isForbidden(LivingEntity entity) {
        if (ARROWS.isEmpty()) return false;
        for (Arrow arrow : ARROWS.values()) if (arrow.covers(entity)) return true;
        return false;
    }

    static AbilityWheel.Result theArrow(ServerPlayer player, ServerLevel sl) {
        return openArrow(player, sl, ARROW_RADIUS, ARROW_TICKS) ? AbilityWheel.Result.DONE : SecondLaw.refuse(player, "Time runs one way here already.");
    }

    /** False if one of theirs is open already. */
    static boolean openArrow(LivingEntity caster, ServerLevel sl, double radius, int ticks) {
        if (hasArrow(caster) || !caster.isAlive()) return false;
        Arrow arrow = new Arrow(caster, sl, radius, ticks);
        ARROWS.put(caster.getUUID(), arrow);
        SecondLawFxHighest.arrow(sl, caster, arrow.center, radius, ticks);
        tellInside(arrow, ticks);
        return true;
    }

    static boolean hasArrow(LivingEntity caster) {
        return ARROWS.containsKey(caster.getUUID());
    }

    static void closeArrow(LivingEntity caster) {
        Arrow arrow = ARROWS.remove(caster.getUUID());
        if (arrow != null) SecondLawFxHighest.fieldEnds(arrow.sl, caster, "arrow");
        if (arrow != null) hideTimer(arrow.sl, arrow.told, ARROW_TIMER);
    }

    private static void tellInside(Arrow arrow, int left) {
        showInside(arrow.sl, arrow.center, arrow.radius, arrow.told, ARROW_TIMER, "The Arrow", left, ARROW_RGB,
                "Time runs one way here. Nobody heals, is cleansed or comes back from death.");
    }

    /** All Rot rises: the caster's and their friends' too. Only an enemy's is their doing. */
    private static void arrowSecond(Arrow arrow) {
        for (LivingEntity one : everyone(arrow.caster, arrow.sl, arrow.center, arrow.radius)) {
            if (Rot.of(one) > 0) Rot.add(one, Spells.isEnemy(arrow.caster, one) ? arrow.caster : null, ARROW_ROT);
        }
    }

    private static boolean winsToss(LivingEntity entity, LivingEntity aeon) {
        if (!AEON.equals(Beyonders.pathwayOf(aeon)) || SequenceGap.sequenceOf(aeon) > SecondLaw.SECOND_LAW) return false;
        for (Arrow arrow : ARROWS.values()) if (arrow.covers(entity) && !arrow.tosses.computeIfAbsent(aeon.getUUID(), id -> toss(arrow, aeon))) return false;
        return true;
    }

    private static boolean toss(Arrow arrow, LivingEntity aeon) {
        boolean circle = arrow.sl.getRandom().nextBoolean();
        String how = circle ? "The Circle turns against The Arrow." : "The Arrow breaks the Circle.";
        Spells.tell(arrow.caster, Component.literal(how + " The coin fell for " + (circle ? "them." : "you.")));
        Spells.tell(aeon, Component.literal(how + " The coin fell for " + (circle ? "you." : "them.")));
        return circle;
    }

    // =========================
    // Equilibrium
    // =========================

    static AbilityWheel.Result equilibrium(ServerPlayer player, ServerLevel sl) {
        if (EVENS.containsKey(player.getUUID())) return SecondLaw.refuse(player, "It is evening out already.");
        if (warmBodies(player, sl, player.position(), EVEN_RADIUS).size() < 2) return SecondLaw.refuse(player, "There is nobody here to share warmth with.");
        equalise(player, sl, EVEN_RADIUS);
        return AbilityWheel.Result.DONE;
    }

    /** Everyone round the spot where it was cast moves to the same share of their health, whoever steps in or out meanwhile. */
    static void equalise(LivingEntity caster, ServerLevel sl, double radius) {
        Even even = new Even(caster, sl, radius);
        EVENS.put(caster.getUUID(), even);
        SecondLawFxHighest.equilibrium(sl, caster, even.center, radius, EVEN_STEPS * EVEN_EVERY);
    }

    /**
     * An Equilibrium for others than this Pathway: only the caster and 'with', and only one way. The caster rises to the
     * share of health they all have on average, whoever is above it comes down to it, and whoever is below stays as they
     * are. How far is settled now, and moves within 'ticks' whatever happens meanwhile. Nobody dies of it, a boss gives
     * EVEN_BOSS at most, and what comes in is no healing (Healing.transfer): nothing that forbids healing stops it.
     *
     * strength: 0..1, how much of the way everyone goes. gives: 0..1, how much of their part one of the others gives.
     * least: the share of their health the caster must gain by it. False, and nothing happens, if it would be less, or
     * if one of theirs is running already. It shows only the warmth that flows; the rest of the look is the caller's.
     */
    public static boolean evenOut(LivingEntity caster, ServerLevel sl, Collection<? extends LivingEntity> with, float strength,
                                  ToDoubleFunction<LivingEntity> gives, float least, int ticks) {
        if (!caster.isAlive() || EVENS.containsKey(caster.getUUID())) return false;
        List<LivingEntity> others = new ArrayList<>();
        for (LivingEntity one : with) {
            if (one != caster && one.isAlive() && one.level() == sl && isWarm(one) && Likeness.bodyOf(one) == null && !others.contains(one)) others.add(one);
        }
        if (others.isEmpty()) return false;
        float sum = share(caster);
        for (LivingEntity one : others) sum += share(one);
        float mean = sum / (others.size() + 1), gain = (mean - share(caster)) * Math.clamp(strength, 0f, 1f);
        if (gain <= 0f || gain < least) return false;
        Map<LivingEntity, Float> plan = new LinkedHashMap<>();
        plan.put(caster, gain);
        for (LivingEntity one : others) {
            float gift = (mean - share(one)) * Math.clamp(strength, 0f, 1f) * (float) Math.clamp(gives.applyAsDouble(one), 0, 1);
            if (gift < 0f) plan.put(one, gift);
        }
        Even even = new Even(caster, sl, 0);
        even.every = Math.max(1, ticks / EVEN_STEPS);
        even.plan = plan;
        EVENS.put(caster.getUUID(), even);
        return true;
    }

    /** All that is left of it moves now. For the tests. */
    public static void finishEven(LivingEntity caster) {
        Even even = EVENS.remove(caster.getUUID());
        while (even != null && even.steps > 0) flow(even);
    }

    private static List<LivingEntity> warmBodies(LivingEntity caster, ServerLevel sl, Vec3 center, double radius) {
        List<LivingEntity> all = everyone(caster, sl, center, radius);
        all.removeIf(one -> !isWarm(one));
        return all;
    }

    private static boolean isWarm(LivingEntity one) {
        return !(one.isInvulnerable() || Invulnerable.isGranted(one) || one instanceof Player player && player.getAbilities().invulnerable);
    }

    /** Those of a plan who can still give or take: they need not stay where they were. */
    private static List<LivingEntity> planned(Even even) {
        List<LivingEntity> all = new ArrayList<>(even.plan.keySet());
        all.removeIf(one -> !one.isAlive() || one.isRemoved() || one.level() != even.sl || one != even.caster && !isWarm(one));
        return all;
    }

    private static float share(LivingEntity one) {
        return Math.min(1f, one.getHealth() / one.getMaxHealth());
    }

    /**
     * One step toward the same share. Nobody can die of it: it only ever moves toward a share somebody living has.
     * It is no blow, so nothing answers it; what comes in is healing like any other, so Rot and The Arrow hold it back.
     * (With a plan, evenOut, it is neither: see there.)
     */
    private static void flow(Even even) {
        List<LivingEntity> bodies = even.plan != null ? planned(even) : warmBodies(even.caster, even.sl, even.center, even.radius);
        float mean = (float) bodies.stream().mapToDouble(SecondLawEnd::share).average().orElse(0);
        List<LivingEntity> gave = new ArrayList<>(), took = new ArrayList<>();
        for (LivingEntity one : bodies) {
            float move = limited(even, one, even.plan != null ? even.plan.get(one) / EVEN_STEPS : (mean - share(one)) / even.steps);
            if (even.plan == null && Math.abs(mean - share(one)) < EVEN_ENOUGH || move == 0) continue;
            float health = Math.abs(move) * one.getMaxHealth();
            if (move > 0) {
                if (even.plan != null) Healing.transfer(one, health);
                else Healing.apply(one, health);
                took.add(one);
            } else {
                one.setHealth(Math.max(Math.min(1f, one.getHealth()), one.getHealth() - health));
                gave.add(one);
            }
        }
        even.steps--;
        gave.sort(Comparator.comparingDouble(SecondLawEnd::share).reversed());
        took.sort(Comparator.comparingDouble(SecondLawEnd::share));
        for (int i = 0; i < Math.min(EVEN_SHOWN, Math.max(gave.size(), took.size())) && !gave.isEmpty() && !took.isEmpty(); i++)
            SecondLawFxHighest.warmthFlows(even.sl, gave.get(i % gave.size()), took.get(i % took.size()));
    }

    /** A boss moves EVEN_BOSS of its health in one Equilibrium at most, up or down. */
    private static float limited(Even even, LivingEntity one, float move) {
        if (!isBoss(one)) return move;
        float moved = even.moved.getOrDefault(one.getUUID(), 0f);
        float now = Math.clamp(moved + move, -EVEN_BOSS, EVEN_BOSS);
        even.moved.put(one.getUUID(), now);
        return now - moved;
    }

    static boolean isBoss(LivingEntity one) {
        return Spells.isBoss(one) && !(one instanceof Player);
    }

    /** Everybody alive in it, friend, enemy and the caster themself, without the faces an Avatar only wears. */
    private static List<LivingEntity> everyone(LivingEntity caster, ServerLevel sl, Vec3 center, double radius) {
        List<LivingEntity> all = Spells.livingAround(caster, sl, center, radius);
        all.removeIf(one -> Likeness.bodyOf(one) != null);
        if (Spells.casterStillHere(caster, sl) && Spells.distanceToBody(caster, center) <= radius) all.add(caster);
        return all;
    }

    // =========================
    // One Virus
    // =========================

    static AbilityWheel.Result oneVirus(ServerPlayer player, ServerLevel sl) {
        List<Case> carriers = carriers(player);
        if (carriers.isEmpty()) return SecondLaw.refuse(player, "Nobody anywhere carries your Strain.");
        AbilityList list = AbilityList.create("second_law_one_virus").title("Whom do you step out of?");
        for (Case c : carriers) list.row(SecondLawFx.WHEEL + "one_virus", c.victim.getDisplayName().getString(), whereabouts(player, c));
        list.onPick((who, picks) -> {
            if (!picks.isEmpty()) stepOutOf(who, carriers.get(picks.getFirst()));
        }).open(player);
        return AbilityWheel.Result.FREE;                        // paid when one is picked
    }

    /** Everyone who carries their Strain, wherever they are: those in this world first, the nearest first. */
    static List<Case> carriers(ServerPlayer player) {
        List<Case> all = Cases.all(player);
        all.removeIf(c -> !c.victim.isAlive() || c.victim.isRemoved());
        all.sort(Comparator.comparingDouble(c -> c.victim.level() == player.level() ? c.victim.distanceToSqr(player) : Double.MAX_VALUE));
        return all;
    }

    /** "The Nether, 120 64 -30, Rot 12", or how far it is when it is in this world. */
    private static String whereabouts(ServerPlayer player, Case c) {
        LivingEntity victim = c.victim;
        String where = victim.level() == player.level() ? Math.round(victim.distanceTo(player)) + " blocks away"
                : named(victim.level().dimension().identifier().getPath()) + ", " + victim.getBlockX() + " " + victim.getBlockY() + " " + victim.getBlockZ();
        int rot = Math.round(Rot.of(victim));
        return rot > 0 ? where + ", Rot " + rot : where;
    }

    /** "the_nether" is "The Nether". */
    private static String named(String path) {
        StringBuilder name = new StringBuilder();
        for (String word : path.replace('/', '_').split("_")) {
            if (word.isEmpty()) continue;
            if (!name.isEmpty()) name.append(' ');
            name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return name.toString();
    }

    /** Picked: false, and nothing is paid, if it cannot be done any more. */
    static boolean stepOutOf(ServerPlayer player, Case c) {
        if (!SecondLaw.isSecondLaw(player, SecondLaw.SECOND_LAW) || !player.isAlive() || !(player.level() instanceof ServerLevel sl)) return false;
        LivingEntity carrier = c.victim;
        String name = carrier.getDisplayName().getString(), no = null;
        if (!carrier.isAlive() || carrier.isRemoved() || Cases.of(carrier, player) != c) no = name + " no longer carries your Strain.";
        else if (SecondLawRagnarok.keepsIn(player, carrier)) no = "You cannot leave the field before the last horn.";
        if (no != null) {
            SecondLaw.refuse(player, no);
            return false;
        }
        if (!Spells.paySpirituality(player, ONE_VIRUS_COST)) return false;
        SecondLawFxHighest.oneVirus(sl, player);
        if (!SecondLawBodies.stepOutOf(player, carrier)) {
            Spells.giveSpirituality(player, ONE_VIRUS_COST);
            SecondLaw.refuse(player, "Something keeps you out of " + name + ".");
            return false;
        }
        Spells.tell(player, Component.literal("You step out of " + name + "."));
        return true;
    }

    // =========================
    // Ragnarok
    // =========================

    static AbilityWheel.Result ragnarok(ServerPlayer player, ServerLevel sl) {
        return SecondLawRagnarok.begin(player, sl) ? AbilityWheel.Result.DONE : SecondLaw.refuse(player, "It has begun already.");
    }

    // =========================
    // What everyone inside sees
    // =========================

    /** Whoever is in it sees how long it still lasts, from the moment they come in until they leave. */
    static void showInside(ServerLevel sl, Vec3 center, double radius, Set<UUID> told, String timer, String label, int left, int rgb, String what) {
        for (ServerPlayer player : List.copyOf(sl.players())) {
            boolean inside = player.distanceToSqr(center) <= radius * radius;
            if (inside && told.add(player.getUUID())) {
                HudTimer.show(player, timer, label, left, rgb);
                Spells.tell(player, Component.literal(what));
            } else if (!inside && told.remove(player.getUUID())) HudTimer.hide(player, timer);
        }
    }

    static void hideTimer(ServerLevel sl, Set<UUID> told, String timer) {
        for (UUID id : told) {
            ServerPlayer player = sl.getServer().getPlayerList().getPlayer(id);
            if (player != null) HudTimer.hide(player, timer);
        }
    }

    // =========================
    // Moments
    // =========================

    @Override public void serverTick(long time) {
        for (Arrow arrow : List.copyOf(ARROWS.values())) {
            long now = arrow.sl.getGameTime();
            if (now >= arrow.until || !Spells.casterStillHere(arrow.caster, arrow.sl)) closeArrow(arrow.caster);
            else if (now > arrow.opened && (now - arrow.opened) % 20 == 0) {
                tellInside(arrow, (int) (arrow.until - now));
                arrowSecond(arrow);
            }
        }
        for (Even even : List.copyOf(EVENS.values())) {
            if (!Spells.casterStillHere(even.caster, even.sl) || even.steps <= 0) {
                EVENS.remove(even.caster.getUUID(), even);
                SecondLawFxHighest.fieldEnds(even.sl, even.caster, "equilibrium");
            }
            else if (even.sl.getGameTime() > even.began && (even.sl.getGameTime() - even.began) % even.every == 0) flow(even);
        }
        SecondLawRagnarok.tick();
    }

    /** Whatever of key 7 this caster has running at Sequence 0 is over. */
    static void endAll(LivingEntity caster) {
        closeArrow(caster);
        EVENS.remove(caster.getUUID());
        SecondLawRagnarok.stop(caster);
    }

    @Override public void clearState(Player player) {
        endAll(player);
    }

    @Override public void leaves(ServerPlayer player) {
        clearState(player);
    }

    @Override public void stops() {
        ARROWS.clear();
        EVENS.clear();
        SecondLawRagnarok.clear();
    }
}
