package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Phase;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Erase: you rub somebody out of the world for a while (status/Exile), or yourself (status/Phase) for as long as you pay. Without anybody in front of you it
 * is you. At Sequence 0 it takes everybody your eyes meet for a second, and creatures need not come back.
 */
final class Erase {

    static final double REACH = 24, RETURNS = 32;
    static final int GONE = 160, LOOKS = 20, UPKEEP = 900, HOUR = 72000;
    static final String SELF = "darkness_erased";

    /** Who is gone because of whom, for the look of coming back. */
    private static final Map<UUID, Vec3> GONE_FROM = new HashMap<>();

    static {
        Phase.addListener((who, why) -> {
            if (!(who instanceof ServerPlayer player) || GONE_FROM.remove(who.getUUID()) == null) return;
            ConcealmentFx.erasedBack(Eyes.all(player.level()), player.position(), player.getYRot(), 1, DarknessPathway.tag("erased", player));
        });
    }

    private Erase() {}

    static void init() {}

    private static final java.util.Set<UUID> ERASED = new java.util.HashSet<>();

    /** Somebody a Darkness has rubbed out, and not yet written down again. */
    static boolean isGone(LivingEntity one) {
        if (ERASED.contains(one.getUUID()) && !Exile.isExiled(one)) ERASED.remove(one.getUUID());
        return ERASED.contains(one.getUUID());
    }

    /** The key brings you back. */
    static boolean isErased(ServerPlayer player) { return Phase.isPhased(player) && SELF.equals(Phase.source(player)); }

    /** At Sequence 0 you say whether creatures come back at all. */
    static void choose(ServerPlayer player) {
        if (DarknessPathway.sequenceOf(player) > 0) return;
        boolean never = forGood(player);
        AbilityList.create("darkness_erase").title("Do creatures come back?")
                .row(DarknessPathway.icon("erase"), "They come back", "").description("After 8 seconds, as always.").marked(!never)
                .row(DarknessPathway.icon("erase"), "They never were", "").description("Creatures do not come back, they leave nothing, and nobody remembers them. Bosses and players come back all the same.").marked(never)
                .onPick((you, picks) -> { if (!picks.isEmpty()) Kept.choose(you, "erase", picks.getFirst() == 1 ? "never" : ""); }).open(player);
    }

    private static boolean forGood(LivingEntity you) { return you instanceof ServerPlayer player && DarknessPathway.sequenceOf(you) == 0 && Kept.chosen(player, "erase", "").equals("never"); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (isErased(player)) {
            Phase.leave(player);
            return AbilityWheel.Result.FREE;
        }
        double reach = DarknessPathway.grownReach(player, 2, REACH);
        LivingEntity target = Spells.aimEnemy(player, sl, reach);
        if (target == null) return yourself(player, sl);
        if (!erases(player, sl, target)) return DarknessPathway.refuse(player, "It has only just come back.");
        if (DarknessPathway.sequenceOf(player) > 0) return AbilityWheel.Result.DONE;
        Set<UUID> seen = new HashSet<>(List.of(target.getUUID()));
        Later.repeat(sl, 1, LOOKS, tick -> {
            if (!player.isAlive() || player.level() != sl) return false;
            LivingEntity next = Spells.aimEnemy(player, sl, REACH * 2);
            if (next != null && seen.add(next.getUUID())) erases(player, sl, next);
            return true;
        });
        return AbilityWheel.Result.DONE;
    }

    private static AbilityWheel.Result yourself(ServerPlayer player, ServerLevel sl) {
        ConcealmentFx.erase(Eyes.all(sl), player);
        Later.run(sl, ConcealmentFx.DRAWN, () -> {
            if (!player.isAlive() || player.level() != sl || !Phase.enter(player, HOUR, SELF)) return;
            GONE_FROM.put(player.getUUID(), player.position());
        });
        return AbilityWheel.Result.DONE;
    }

    /** They are a drawing for a moment, and then they are not. */
    static boolean erases(LivingEntity you, ServerLevel sl, LivingEntity target) {
        int sequence = DarknessPathway.sequenceOf(you);
        boolean great = DarknessPathway.great(target);
        int ticks = DarknessPathway.holdFor(target, "erase", DarknessPathway.grownTime(you, 2, great ? GONE / 2 : GONE));
        if (ticks == 0) return false;
        Vec3 at = target.position();
        float yaw = target.yBodyRot, size = net.lukario.circleofinevitability.particles.fx.FxPlaces.bodySize(target);
        String tag = DarknessPathway.tag("erased", target);
        ConcealmentFx.erase(Eyes.all(sl), target);
        Tide.touched(you, target);
        Later.run(sl, ConcealmentFx.DRAWN, () -> {
            if (!target.isAlive() || target.level() != sl) return;
            if (!great && forGood(you)) {
                target.discard();                                                                                         // it never was
                return;
            }
            if (you instanceof ServerPlayer player) ConcealmentFx.erasedRest(player, at, yaw, size, ticks, tag);
            if (target instanceof ServerPlayer player) {
                DarknessHud.unseeing(player, ticks);
                DarknessHud.sign(player, DarknessHud.Sign.ERASED, ticks);
            }
            if (!Exile.banish(target, ticks, null, (who, level) -> back(you, level, who, sequence, tag))) return;
            ERASED.add(target.getUUID());
            if (sequence <= 1) Later.run(sl, ticks - 1, () -> elsewhere(you, sl, target));
        });
        return true;
    }

    /** From Sequence 1 on you choose where they come back: where you look at that moment. */
    private static void elsewhere(LivingEntity you, ServerLevel sl, LivingEntity target) {
        if (!Exile.isExiled(target) || !you.isAlive() || you.level() != sl || target.level() != sl) return;
        Vec3 there = Spells.aimGround(you, sl, RETURNS);
        Vec3 spot = there == null ? null : Teleport.standNear(target, sl, there, 3);
        if (spot != null) Exile.banish(target, 1, spot, (who, level) -> back(you, level, who, 1, DarknessPathway.tag("erased", who)));
    }

    private static void back(LivingEntity you, ServerLevel sl, LivingEntity who, int sequence, String tag) {
        ConcealmentFx.erasedBack(Eyes.all(sl), who.position(), who.yBodyRot, net.lukario.circleofinevitability.particles.fx.FxPlaces.bodySize(who), tag);
        if (sequence <= 1 && Spells.isEnemy(you, who)) Curse.gives(you, who, 3, Misfortune.MAX_LEVEL);
    }

    static void second(ServerPlayer player) {
        if (!isErased(player)) return;
        if (!Spells.paySpirituality(player, UPKEEP * (float) DarknessPathway.cheaper(player))) Phase.leave(player);
        else DarknessHud.sign(player, DarknessHud.Sign.ERASED, 25);
    }

    static void stops() {
        GONE_FROM.clear();
        ERASED.clear();
    }
}
