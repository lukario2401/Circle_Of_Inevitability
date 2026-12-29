package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Silence;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * After You: everybody in a queue strikes, shoots and casts only when it is their turn. A turn ends with one move, or when its time is up.
 * Walking, eating and drinking are not moves.
 */
final class Turns {

    private static final List<Turns> ALL = new ArrayList<>();

    private final ServerPlayer host;
    private final ServerLevel sl;
    private final List<LivingEntity> queue;
    private final long until;
    private final int turn;
    private int at;
    private long turnEnds;
    private boolean moved;

    private Turns(ServerPlayer host, ServerLevel sl, List<LivingEntity> others, int ticks, int turn) {
        this.host = host;
        this.sl = sl;
        this.queue = new ArrayList<>(others);
        this.queue.add(host);
        this.until = sl.getGameTime() + ticks;
        this.turn = turn;
        begin();
    }

    static void init() {
        Root.addHold((who, what) -> (what == RootRestriction.ATTACK || what == RootRestriction.ABILITIES) && who instanceof LivingEntity one && waits(one));
        // one may object at any time
        Silence.addCastsThrough((player, key) -> key == 1 && waits(player) && Root.ticksLeft(player, RootRestriction.ABILITIES) <= 0
                && (player.isShiftKeyDown() || lastIsObjection(player)));
        Casts.addAnyCasterListener((caster, level, cast) -> { if (!Lawyer.isObjecting(caster)) moved(caster); });
        MobCasting.addWatcher(new MobCasting.CastWatcher() {
            @Override
            public void after(Mob mob, MobAbility ability, LivingEntity target, ServerLevel level, boolean wentOff) { if (wentOff) moved(mob); }
        });
    }

    private static boolean lastIsObjection(Player player) {
        var last = BlackEmperorPathway.LAWYER_KEY.lastPick(player);
        return last != null && last.key().equals("objection");
    }

    /** Begins. The others go first, in this order, and the host comes last. */
    static void begin(ServerPlayer host, ServerLevel sl, List<LivingEntity> others, int ticks, int turn) {
        List.copyOf(ALL).forEach(one -> { if (one.host == host) one.end(); });
        others.forEach(one -> ALL.forEach(turns -> turns.queue.remove(one)));
        ALL.add(new Turns(host, sl, others, ticks, turn));
    }

    static @Nullable Turns of(LivingEntity who) {
        for (Turns turns : ALL) if (turns.queue.contains(who)) return turns;
        return null;
    }

    /** It is somebody else's turn. */
    static boolean waits(LivingEntity who) {
        if (ALL.isEmpty()) return false;
        Turns turns = of(who);
        return turns != null && turns.queue.get(turns.at) != who;
    }

    /** They have made their move: the turn passes when this tick is over, so that one ability may strike several times. */
    static void moved(LivingEntity who) {
        if (ALL.isEmpty()) return;
        Turns turns = of(who);
        if (turns != null && turns.queue.get(turns.at) == who) turns.moved = true;
    }

    static int left(LivingEntity who) {
        Turns turns = of(who);
        return turns == null ? 0 : (int) (turns.until - turns.sl.getGameTime());
    }

    static void tick() {
        if (!ALL.isEmpty()) for (Turns turns : List.copyOf(ALL)) turns.step();
    }

    private void step() {
        LivingEntity now = queue.get(at);
        queue.removeIf(one -> one != host && (!one.isAlive() || one.isRemoved() || one.level() != sl || one.distanceToSqr(host) > 40 * 40));
        if (sl.getGameTime() >= until || queue.size() < 2 || !Spells.casterStillHere(host, sl)) {
            end();
            return;
        }
        int still = queue.indexOf(now);
        if (still < 0) {
            at %= queue.size();
            begin();
        } else {
            at = still;
            if (moved || sl.getGameTime() >= turnEnds) {
                at = (at + 1) % queue.size();
                begin();
            }
        }
    }

    private void begin() {
        moved = false;
        turnEnds = sl.getGameTime() + turn;
        LivingEntity now = queue.get(at);
        BlackEmperorFx.on(sl, BlackEmperorFx.still("your_turn", 0, turn), now, .9, now == host ? null : host);
        BlackEmperorFx.at(sl, BlackEmperorFx.run("turn_glass", turn), host.position().add(Spells.flatLook(host).scale(1.6)).add(0, .2, 0), host.getYRot() + 180);
        host.sendOverlayMessage(Component.literal(now == host ? "Your turn." : "After you, " + now.getName().getString() + "."));
        if (now instanceof ServerPlayer player && now != host) player.sendOverlayMessage(Component.literal("Your turn."));
    }

    private void end() {
        ALL.remove(this);
        host.sendOverlayMessage(Component.literal("Everybody may speak at once again."));
    }

    static void stops() { ALL.clear(); }
}
