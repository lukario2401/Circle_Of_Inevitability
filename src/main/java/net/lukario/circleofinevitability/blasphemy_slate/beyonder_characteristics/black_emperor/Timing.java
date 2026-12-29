package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Threats;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * When somebody's next move comes, and the thin line over their head that runs out until then, which only you see.
 * What has an end of its own (a drawn bow, a fuse, a spell half cast) is read by combat/Intentions; a plain blow comes a second after the last
 * one, once they stand close enough.
 */
final class Timing {

    /** From here on it is time to object. */
    static final int HALF_A_SECOND = 10;
    private static final int BETWEEN_BLOWS = 20, BETWEEN_SWINGS = 12, SHOW_EVERY = 2;
    private static final Map<UUID, Long> LAST_BLOW = new HashMap<>();
    /** Until when a line is shown already, by "<viewer>|<who>". */
    private static final Map<String, Long> SHOWN = new HashMap<>();

    private Timing() {}

    static void struck(LivingEntity by) {
        LAST_BLOW.put(by.getUUID(), by.level().getGameTime());
    }

    /** Ticks until this one's next move against somebody, or -1 when none can be told. */
    static int until(LivingEntity one, ServerLevel sl) {
        if (Root.has(one, RootRestriction.ATTACK)) return -1;
        Intentions.Intent begun = Intentions.begunBy(one, sl);
        if (begun != null) return begun.kind().isHarm() ? Math.max(0, begun.soon()) : -1;
        long since = sl.getGameTime() - LAST_BLOW.getOrDefault(one.getUUID(), -1000L);
        if (one instanceof Mob mob) {
            LivingEntity target = mob.getTarget();
            if (target == null || !target.isAlive() || !mob.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) || !mob.isWithinMeleeAttackRange(target)) return -1;
            return since >= BETWEEN_BLOWS ? HALF_A_SECOND / 2 : (int) (BETWEEN_BLOWS - since);
        }
        if (!(one instanceof Player) || since > 60) return -1;               // a player fights when they have struck lately and look at somebody
        for (LivingEntity near : Spells.enemiesAround(one, sl, one.position(), 4))
            if (Threats.aimsAt(one, near.getEyePosition())) return since >= BETWEEN_SWINGS ? HALF_A_SECOND / 2 : (int) (BETWEEN_SWINGS - since);
        return -1;
    }

    /** Draws the lines for this player. */
    static void show(ServerPlayer you, ServerLevel sl) {
        if (you.tickCount % SHOW_EVERY != 0) return;
        long now = sl.getGameTime();
        for (LivingEntity one : Spells.enemiesAround(you, sl, you.position(), Lawyer.OBJECTS_WITHIN)) {
            String key = you.getUUID() + "|" + one.getUUID();
            if (SHOWN.getOrDefault(key, 0L) > now) continue;
            int until = until(one, sl);
            if (until < 0 || until > HALF_A_SECOND) continue;
            int ticks = Math.max(3, until);
            SHOWN.put(key, now + ticks);
            BlackEmperorFx.onFor(you, BlackEmperorFx.run("timing_line", ticks + 4).fade(0, 1), one, .35);
        }
    }

    static void sweep(long now) {
        LAST_BLOW.values().removeIf(at -> now - at > 200);
        SHOWN.values().removeIf(until -> until < now);
    }

    static void stops() {
        LAST_BLOW.clear();
        SHOWN.clear();
    }
}
