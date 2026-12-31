package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Seclusion;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Hide in the Fog: a gap in history (combat/Seclusion) where nobody reaches you, and out again where you went in. One more depth: a value in HistoryFx.Depth and one line in the static block. */
final class HideInTheFog {

    static final String NAME = "fool_gap_in_history", KNOWS = "fool_knows_history", ROOT = "fool_in_the_fog", LEAVE = "leave_in_the_fog";
    static final double OUT = 64, LEAVES = 8;
    static final int LEFT = 200, LONG = 72000;
    /** What you can still do from in there. */
    static final Set<String> FROM_THERE = Set.of("hide_in_the_fog", "call_it_up");

    interface Follows { boolean can(LivingEntity you, LivingEntity other); }
    record Is(int price, String says, Follows follows) {}
    static final Map<HistoryFx.Depth, Is> DEPTHS = new EnumMap<>(HistoryFx.Depth.class);

    private static final class Gap {
        final HistoryFx.Depth depth;
        final ServerLevel sl;
        final Vec3 at;
        int age;

        Gap(HistoryFx.Depth depth, ServerLevel sl, Vec3 at) {
            this.depth = depth;
            this.sl = sl;
            this.at = at;
        }
    }

    private static final Map<UUID, Gap> IN = new HashMap<>();

    static {
        DEPTHS.put(HistoryFx.Depth.LAST_WEEK, new Is(1000, "Every other Scholar of Yore can follow you.", (you, other) -> FoolPathway.isFool(other, 3)));
        DEPTHS.put(HistoryFx.Depth.OLDEST_HOUSE, new Is(2000, "Only a Scholar of Yore who has hidden here themselves knows that piece of history and can follow you.", (you, other) -> FoolPathway.isFool(other, 3) && other instanceof ServerPlayer player && knows(player)));
        DEPTHS.put(HistoryFx.Depth.BEFORE_PEOPLE, new Is(4000, "Nobody can follow you.", (you, other) -> false));
        Spells.addNoRegen(HideInTheFog::is);
        AbilityWheel.addRefusal((player, entry) -> is(player) && !FROM_THERE.contains(entry.key()) ? "In the fog you can only call somebody up, or come out" : null);
    }

    private HideInTheFog() {}

    static void init() {}

    static boolean is(LivingEntity who) { return IN.containsKey(who.getUUID()); }

    // ---------- who knows this piece of history ----------

    private static String piece(LivingEntity who) { return who.level().dimension().identifier() + "/" + (who.getBlockX() >> 6) + "/" + (who.getBlockZ() >> 6); }

    private static boolean knows(ServerPlayer who) { return List.of(Kept.of(who).getStringOr(KNOWS, "").split(";")).contains(piece(who)); }

    private static void learns(ServerPlayer who) {
        if (knows(who)) return;
        List<String> all = new ArrayList<>(List.of(Kept.of(who).getStringOr(KNOWS, "").split(";")));
        all.removeIf(String::isEmpty);
        all.addFirst(piece(who));
        while (all.size() > 32) all.removeLast();
        Kept.of(who).putString(KNOWS, String.join(";", all));
    }

    // ---------- in ----------

    static void choose(ServerPlayer player) {
        int sequence = FoolPathway.sequenceOf(player);
        String chosen = Kept.chosen(player, "hide_in_the_fog", HistoryFx.Depth.LAST_WEEK.id);
        List<HistoryFx.Depth> all = List.of(HistoryFx.Depth.values());
        AbilityList list = AbilityList.create("fool_depths").title("How deep?").hint("Nobody reaches you there. When your spirituality runs out, you fall out with half of your health");
        for (HistoryFx.Depth one : all) list.row(FoolPathway.icon("fog_" + one.id), one.title, DEPTHS.get(one).price + " a second").description(DEPTHS.get(one).says).marked(one.id.equals(chosen));
        list.row(FoolPathway.icon(LEAVE), "Leave an enemy in there", sequence > 0 ? "Sequence 0" : "10 seconds").description("The enemy you look at, within 8 blocks, is in the fog for 10 seconds, and you are not.").locked(sequence > 0).marked(chosen.equals(LEAVE));
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0) return;
            Kept.choose(you, "hide_in_the_fog", picks.getFirst() < all.size() ? all.get(picks.getFirst()).id : LEAVE);
            if (!is(you)) FoolPathway.fire(you, "hide_in_the_fog");
        }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (is(player)) {
            comesOut(player, true);
            return AbilityWheel.Result.FREE;
        }
        String chosen = Kept.chosen(player, "hide_in_the_fog", HistoryFx.Depth.LAST_WEEK.id);
        if (chosen.equals(LEAVE) && FoolPathway.sequenceOf(player) == 0) {
            LivingEntity target = Spells.aimEnemy(player, sl, LEAVES);
            if (target == null) return FoolPathway.refuse(player, "Look at an enemy within " + (int) LEAVES + " blocks");
            return leaves(player, sl, target) ? AbilityWheel.Result.DONE : FoolPathway.refuse(player, "It has just been in there");
        }
        HistoryFx.Depth depth = HistoryFx.Depth.LAST_WEEK;
        for (HistoryFx.Depth one : HistoryFx.Depth.values()) if (one.id.equals(chosen)) depth = one;
        goesIn(player, sl, depth);
        return AbilityWheel.Result.DONE;
    }

    static boolean leaves(LivingEntity you, ServerLevel sl, LivingEntity target) {
        int ticks = FoolPathway.hold(you, target, "left_in_the_fog", 0, LEFT);
        if (ticks <= 0) return false;
        HistoryFx.leftInTheFog(Eyes.all(sl), target);
        Later.run(sl, HistoryFx.LEFT_IN_THERE, () -> { if (target.isAlive() && target.level() == sl) Exile.banish(target, ticks); });
        return true;
    }

    private static String tag(LivingEntity you) { return FoolPathway.tag("in_the_fog", you); }

    static void goesIn(ServerPlayer you, ServerLevel sl, HistoryFx.Depth depth) {
        HistoryFx.intoTheFog(Eyes.all(sl), you, depth, LONG, tag(you));
        Later.run(sl, HistoryFx.INTO_THE_FOG, () -> {
            if (!you.isAlive() || you.level() != sl || is(you)) return;
            IN.put(you.getUUID(), new Gap(depth, sl, you.position()));
            Follows follows = DEPTHS.get(depth).follows;
            Seclusion.at(you.position(), 3).of(List.of(you)).follows(you).lasts(LONG).silent().knownTo(other -> follows.can(you, other)).open(you, sl, NAME);
            for (Mob mob : LoseTrack.chasing(you, 48)) LoseTrack.forget(mob, you);
            holds(you);
            learns(you);
            if (FoolPathway.sequenceOf(you) > 2) return;                                              // curses lose you in there
            Spells.cleanse(you);
            for (var bad : Spells.harmfulEffects(you)) you.removeEffect(bad.getEffect());
            Misfortune.clear(you);
        });
    }

    private static void holds(ServerPlayer you) { Root.applyOwned(you, ROOT, 30, Set.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK)); }

    static void tick(ServerPlayer you, ServerLevel sl) {
        if (IN.isEmpty() || !(IN.get(you.getUUID()) instanceof Gap gap)) return;
        if (gap.sl != sl || !you.isAlive() || !FoolPathway.isFool(you, 3)) {
            comesOut(you, false);
            return;
        }
        you.fallDistance = 0;
        you.setAirSupply(you.getMaxAirSupply());
        if (++gap.age % 20 != 0) return;
        holds(you);
        if (you.position().distanceTo(gap.at) > .5) you.teleportTo(gap.at.x, gap.at.y, gap.at.z);
        if (gap.age % 40 == 0) for (ServerPlayer one : sl.players()) if (one != you && one.distanceTo(you) < 48 && DEPTHS.get(gap.depth).follows.can(you, one)) HistoryFx.hiddenHere(one, gap.at, 45, tag(you));
        if (Spells.paySpirituality(you, DEPTHS.get(gap.depth).price)) return;
        comesOut(you, false);
        you.setHealth(Math.max(1, Math.min(you.getHealth(), you.getMaxHealth() / 2)));
        Spells.tell(you, Component.literal("The fog lets go of you."));
    }

    // ---------- out ----------

    /** Exactly where you went in; from Sequence 1 on where you look, if you look somewhere. */
    static void comesOut(ServerPlayer you, boolean chosen) {
        Gap gap = IN.remove(you.getUUID());
        if (gap == null) return;
        Seclusion.close(you, NAME);
        Root.removeOwned(you, ROOT);
        Eyes.all(gap.sl).clear(gap.at, tag(you));
        if (chosen && you.level() == gap.sl && FoolPathway.sequenceOf(you) <= 1) {
            Vec3 to = Spells.aimGround(you, gap.sl, OUT);
            Vec3 stands = to.distanceTo(gap.at) < 2 ? null : Teleport.standNear(you, gap.sl, to, 4);
            if (stands != null) Teleport.of(you).ignoringTeleportRoots().fallGuard(40).go(gap.sl, stands);
        }
        if (you.level() instanceof ServerLevel sl) HistoryFx.outOfTheFog(Eyes.all(sl), you, tag(you));
    }

    /** Nothing reaches whoever is in there, but whoever could follow. */
    static boolean unreachable(@Nullable LivingEntity attacker, LivingEntity victim) {
        return !IN.isEmpty() && IN.get(victim.getUUID()) instanceof Gap gap && (attacker == null || !DEPTHS.get(gap.depth).follows.can(victim, attacker));
    }

    static void forget(ServerPlayer you) { comesOut(you, false); }

    static void stops() { IN.clear(); }
}
