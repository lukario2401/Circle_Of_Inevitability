package net.lukario.circleofinevitability.item.artifacts;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.servant_of_concealment.ServantOfConcealment;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death.DeathPathway;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntToDoubleFunction;

/**
 * How much of a sealed artifact's downsides a bearer holds back: 0 (none) .. MAX. Some Pathways (Darkness, Death) and
 * some uniquenesses (worn or carried) suppress what sealed artifacts do to their bearer; the stronger the Beyonder
 * (lower Sequence), the more. Sources stack multiplicatively (1 - (1-a)(1-b)...) and stop at MAX, so a downside never
 * goes away completely. The one exception is complete(): the Unshadowed helmet spares its wearer every downside.
 *
 * Every sealed artifact reads it in one place, so its downsides need no code of their own:
 *  - a uniqueness's or storing artifact's downside's second() runs less often (dilate): its clocks, meters and
 *    effects slow down by the suppressed share;
 *  - a refusal or a price (a swallowed input, a closed menu, no sleep, a blocked or twisted cast, a cost per cast...)
 *    fails with that chance (resists);
 *  - corruption, heat and "lost" time grow by the remaining share (remaining / scale).
 *
 * To add a source:
 *  - a Pathway: one line in the static block below, PATHWAYS.put(pathway, sequence -> share);
 *  - a uniqueness: .suppresses(worn) in its declaration (Uniqueness): worn (or carried, for one that need not be
 *    worn) it suppresses 'worn'; from the inventory, that x its inventory share. It never suppresses its own downsides;
 *  - anything else: Suppression.source((player, artifactId) -> share).
 */
public final class Suppression {
    /** It never goes past this: some of the price is always paid. */
    public static final double MAX = .85;

    /** A source: the share (0..1) it suppresses of artifact 'artifactId's downsides for this player now. */
    @FunctionalInterface
    public interface Source {
        double share(ServerPlayer player, String artifactId);
    }

    /** Pathway name -> share by the bearer's Sequence (9 weakest .. 0 strongest). */
    private static final Map<String, IntToDoubleFunction> PATHWAYS = new LinkedHashMap<>();
    private static final List<Source> SOURCES = new ArrayList<>();
    /** Darkness and Death: 10% at Sequence 9, 5% more for every Sequence above it, 55% at Sequence 0. */
    public static final IntToDoubleFunction DARK_AND_DEATH = sequence -> .10 + .05 * (9 - Math.clamp(sequence, 0, 9));

    static {
        PATHWAYS.put(ServantOfConcealment.PATHWAY, DARK_AND_DEATH);
        PATHWAYS.put(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessPathway.PATHWAY, DARK_AND_DEATH);
        PATHWAYS.put(DeathPathway.PATHWAY, DARK_AND_DEATH);           // Death
        SOURCES.add(Suppression::fromUniquenesses);
    }

    private static final java.util.List<java.util.function.Predicate<Player>> EXEMPT = new java.util.ArrayList<>();

    /** One more reason to be spared all of it (complete), asked often: a Black Emperor with 10 Disorder or more. Once, in a static block. */
    public static void addExemption(java.util.function.Predicate<Player> rule) {
        EXEMPT.add(rule);
    }

    private static final List<java.util.function.ToDoubleFunction<Player>> OUTBREAKS = new ArrayList<>();

    /** The opposite: while this answers more than 1, nothing holds this bearer's downsides back, and what grows or costs does so that many times as fast. */
    public static void addOutbreak(java.util.function.ToDoubleFunction<Player> times) { OUTBREAKS.add(times); }

    /** How far the downsides of what they carry have broken out: 1 is as always. */
    public static double outbreak(Player player) {
        double most = 1;
        for (java.util.function.ToDoubleFunction<Player> one : OUTBREAKS) most = Math.max(most, one.applyAsDouble(player));
        return most;
    }

    private record Cached(long time, double value) {}

    private static final Map<UUID, Map<String, Cached>> CACHE = PlayerMap.untilLogout();
    /** Per player and downside: the share of a second() owed but not yet run (dilate). */
    private static final Map<UUID, Map<String, Double>> OWED = PlayerMap.untilLogout();

    private Suppression() {}

    /** A Pathway whose Beyonders suppress sealed artifacts' downsides: share by Sequence (9 weakest .. 0 strongest). */
    public static void pathway(String pathway, IntToDoubleFunction shareBySequence) {
        PATHWAYS.put(pathway, shareBySequence);
    }

    /** Any other source (an ability, an effect, an item...). */
    public static void source(Source source) {
        SOURCES.add(source);
    }

    /**
     * True while this player is wholly spared every sealed artifact's downsides: they wear the Unshadowed helmet. The
     * powers still work. Every downside already asks Wielder.exempt / Bearer.exempt (or its artifact's own exempt
     * check) before it bites, and each of those asks this too, so a new artifact that follows them is covered.
     */
    public static boolean complete(Player player) {
        if (outbreak(player) > 1) return false;
        for (java.util.function.Predicate<Player> rule : EXEMPT) if (rule.test(player)) return true;
        return net.lukario.circleofinevitability.item.armor.UnshadowedArmor.wearing(player, net.minecraft.world.entity.EquipmentSlot.HEAD);
    }

    /** The share of artifact 'artifactId's downsides this player suppresses now: 0 .. MAX. */
    public static double of(Player player, String artifactId) {
        if (!(player instanceof ServerPlayer sp)) return 0;
        long now = sp.level().getGameTime();
        Map<String, Cached> mine = CACHE.computeIfAbsent(sp.getUUID(), id -> new HashMap<>());
        Cached cached = mine.get(artifactId);
        if (cached != null && cached.time == now) return cached.value;
        double kept = 1 - fromPathway(sp);
        for (Source source : SOURCES) kept *= 1 - Math.clamp(source.share(sp, artifactId), 0, 1);
        double value = outbreak(sp) > 1 ? 0 : Math.clamp(1 - kept, 0, MAX);
        mine.put(artifactId, new Cached(now, value));
        return value;
    }

    /** What still gets through: 1 - of(). */
    public static double remaining(Player player, String artifactId) {
        return (1 - of(player, artifactId)) * outbreak(player);
    }

    /** A cost or growth after suppression: amount x remaining. */
    public static double scale(Player player, String artifactId, double amount) {
        return amount * remaining(player, artifactId);
    }

    /** An int cost after suppression, rounded at random so it is right on average (a 1 can become 0). */
    public static int scale(Player player, String artifactId, int amount) {
        double scaled = amount * remaining(player, artifactId);
        int whole = (int) Math.floor(scaled);
        return whole + (player.getRandom().nextDouble() < scaled - whole ? 1 : 0);
    }

    /** A chance (per second, per act) after suppression. */
    public static float chance(Player player, String artifactId, float chance) {
        return (float) (chance * remaining(player, artifactId));
    }

    /** True when the bearer holds this one off: a refusal or a price fails, with the suppressed share as its chance. */
    public static boolean resists(Player player, String artifactId) {
        double share = of(player, artifactId);
        return share > 0 && player.getRandom().nextDouble() < share;
    }

    /**
     * True when a downside's once-a-second work runs this second. It runs 'remaining' of the seconds, evenly (not at
     * random): at 40% suppressed, three seconds in five. 'key' names the downside (artifact id + its own name).
     */
    public static boolean dilate(Player player, String artifactId, String key) {
        double remaining = remaining(player, artifactId);
        if (remaining >= 1) return true;
        Map<String, Double> owed = OWED.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
        double now = owed.getOrDefault(key, 0.0) + remaining;
        boolean runs = now >= 1 - 1e-9;                   // 0.45 x 20 must make 9, not 8.999...
        owed.put(key, runs ? now - 1 : now);
        return runs;
    }

    /** Forget a player now (both maps also forget them by themselves on logout). */
    public static void forget(UUID player) {
        CACHE.remove(player);
        OWED.remove(player);
    }

    /** The Pathway part alone (the strongest matching Pathway). */
    public static double fromPathway(ServerPlayer player) {
        IntToDoubleFunction share = PATHWAYS.get(Beyonders.pathwayOf(player));
        if (share == null) return 0;
        return Math.clamp(share.applyAsDouble(Beyonders.sequenceOf(player)), 0, 1);
    }

    /** Every uniqueness on them that suppresses (never one's own downsides). */
    private static double fromUniquenesses(ServerPlayer player, String artifactId) {
        if (!(player.level() instanceof ServerLevel level)) return 0;
        double kept = 1;
        for (Uniqueness uniqueness : Uniqueness.all()) {
            if (uniqueness.suppresses() <= 0 || uniqueness.id().equals(artifactId)) continue;
            ItemStack stack = SealedArtifacts.carried(player, uniqueness.id());
            if (stack.isEmpty() && !uniqueness.bound(player)) continue;
            Wielder wielder = uniqueness.wielder(level, player, stack);
            kept *= 1 - uniqueness.suppresses() * wielder.strength();
        }
        return 1 - kept;
    }
}
