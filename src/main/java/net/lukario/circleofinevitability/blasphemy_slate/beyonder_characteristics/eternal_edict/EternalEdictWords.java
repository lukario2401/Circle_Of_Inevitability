package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.CertainDamage;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Reel;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Key 4 of the Eternal Edict Pathway, Words of Fate (Mute, Sequence 6): one sentence that settles what happens to
 * someone, and the Vow of Silence that follows each. While the vow holds none of the speaker's threads fray, and
 * another Word breaks it: that costs twice as much, and blood. The vow is shorter from Sequence 4 and gone at 1; at
 * Sequence 0 a Word against an enemy reaches every enemy near.
 */
final class EternalEdictWords {

    static final int VOW = 600, VOW_AT_4 = 400, VOW_AT_3 = 200;
    static final int BREAK_TICKS = 60;                          // the second press must come this soon
    static final float BREAK_BLOOD = 0.15f;                     // of max health
    static final float LEFT_ALIVE = 2;                          // breaking a vow never takes the last heart
    static final double EVERYONE = 32;                          // the reach of a Word at Sequence 0
    static final String VOW_TIMER = "blade_of_fate_vow";

    static final int AVOIDED_COST = 1300;
    static final double AVOIDED_RANGE = 24;
    static final float AVOIDED_DAMAGE = 10, SUFFERED_SHARE = 0.15f, SUFFERED_MOST = 40;
    static final int AVOIDED_HOLD = 40, AVOIDED_FEAR = 120;
    private static final String SUFFERED = "blade_of_fate_suffered";

    static final int FALL_COST = 1200;
    static final double FALL_RANGE = 24;
    static final int FALL_TICKS = 400;
    static final float FALL_EXTRA = 0.25f, FALL_PER_THREAD = 0.03f;
    static final double FALL_LEASH = 12, FALL_LOST = 24;        // dragged back past the first, brought back past the second
    static final int FALL_DRAG_EVERY = 20;
    static final String FALL_TIMER = "blade_of_fate_fall_here";

    static final int REACH_COST = 1000;
    static final double REACH_RANGE = 32;
    static final int REACH_TICKS = 200;
    static final double REACH_RADIUS = 5, REACH_SHOTS = 8;
    static final double REACH_PUSH = 0.45;
    static final String REACH_TIMER = "blade_of_fate_not_reach";

    static final int LIVE_COST = 1500;
    static final double LIVE_RANGE = 24;
    static final int LIVE_TICKS = 400, LIVE_GRACE = 40;
    static final String LIVE = "blade_of_fate_you_will_live";

    private static final int RGB = EternalEdictFx.SILVER & 0xFFFFFF, RED = EternalEdictFx.CUT & 0xFFFFFF, BLUE = EternalEdictFx.RIVER & 0xFFFFFF;

    /** A vow: until when it holds, and until when the next Word breaks it (0: not asked for yet). */
    private record Vow(long until, long breaks) {}

    private static final PlayerMap<Vow> VOWS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    /** One creature told where it will fall. */
    private static final class Doomed {
        LivingEntity who;
        final Vec3 place;
        final long boundUntil;

        Doomed(LivingEntity who, long boundUntil) {
            this.who = who;
            this.place = who.position();
            this.boundUntil = boundUntil;
        }
    }

    /** One "You Will Fall Here": everyone it was said to, and what its speaker gets back if one of them falls. */
    static final class Fall {
        final LivingEntity caster;
        final List<Doomed> doomed = new ArrayList<>();
        float refund;

        Fall(LivingEntity caster, float refund) {
            this.caster = caster;
            this.refund = refund;
        }
    }

    /** One creature told that it will not reach someone. */
    private record Barred(LivingEntity caster, LivingEntity who, long until) {}

    private static final List<Fall> FALLS = new ArrayList<>();
    private static final List<Barred> BARRED = new ArrayList<>();

    private EternalEdictWords() {}

    // =========================
    // The Vow of Silence
    // =========================

    /** How long this speaker's vow lasts (0: none). */
    static int vowTicks(LivingEntity speaker) {
        if (Beyonder.hasSequence(speaker, EternalEdict.BLADE)) return 0;
        if (Beyonder.hasSequence(speaker, EternalEdict.FATES_ATTENDANT)) return VOW_AT_3;
        return Beyonder.hasSequence(speaker, EternalEdict.FATEBENDER) ? VOW_AT_4 : VOW;
    }

    /** The player is bound to silence now. */
    static boolean vowed(Player player) {
        Vow vow = VOWS.get(player);
        return vow != null && vow.until > player.level().getGameTime();
    }

    /**
     * Speaks a Word: the vow is asked first (null means it may be spoken). When it goes off the vow begins again.
     * 'cost' is what the wheel takes for it, so breaking a vow takes the same once more here.
     */
    private static AbilityWheel.Result speak(ServerPlayer player, ServerLevel sl, int cost, List<LivingEntity> to, Consumer<LivingEntity> word) {
        if (vowed(player) && !breakVow(player, sl, cost)) return AbilityWheel.Result.REFUSED;
        for (LivingEntity target : to) {
            if (!target.isAlive()) continue;
            EternalEdictFx.word(sl, player, target);
            word.accept(target);
        }
        int ticks = vowTicks(player);
        if (ticks > 0) {
            VOWS.put(player, new Vow(sl.getGameTime() + ticks, 0));
            FateThreads.keep(player, ticks);
            HudTimer.show(player, VOW_TIMER, "Vow of Silence", ticks, RGB);
            EternalEdictFx.vowBegins(sl, player, ticks);
        }
        return AbilityWheel.Result.DONE;
    }

    /** The first press only warns; the second one soon after breaks it and pays. False: nothing is said. */
    private static boolean breakVow(ServerPlayer player, ServerLevel sl, int cost) {
        Vow vow = VOWS.get(player);
        long now = sl.getGameTime();
        if (vow.breaks < now) {
            VOWS.put(player, new Vow(vow.until, now + BREAK_TICKS));
            long seconds = (vow.until - now + 19) / 20;
            EternalEdict.refuse(player, "Your vow holds for " + seconds + " more " + (seconds == 1 ? "second" : "seconds")
                    + ". Press again to break it: twice the cost, and blood.");
            return false;
        }
        if (SoulCore.getSpirituality(player) < Spells.costFor(player, cost * 2f)) {
            EternalEdict.refuse(player, "You do not have the spirituality to break your vow (" + Math.round(Spells.costFor(player, cost * 2f)) + ").");
            return false;
        }
        if (!Spells.paySpirituality(player, cost)) return false;
        float blood = Math.min(player.getMaxHealth() * BREAK_BLOOD, player.getHealth() - LEFT_ALIVE);
        if (blood > 0) Spells.payBlood(player, blood, 0);
        VOWS.remove(player);
        EternalEdictFx.vowEnds(sl, player, true);
        Spells.tell(player, Component.literal("You break your vow, and bleed for it."));
        return true;
    }

    static Function<ServerPlayer, String> described(String text) {
        return player -> {
            if (player == null) return text;
            int vow = vowTicks(player);
            boolean everyone = Beyonder.hasSequence(player, EternalEdict.ETERNAL_EDICT) && text.contains("the enemy you look at");
            return text + (everyone ? " As the Eternal Edict you say it to every enemy within 32 blocks." : "")
                    + (vow == 0 ? "" : " Then a Vow of Silence for " + vow / 20 + " seconds: none of your threads fray, and speaking another Word costs double and 15% of your health.");
        };
    }

    /** Whom a Word against enemies reaches: the one looked at, or at Sequence 0 everyone near. */
    private static List<LivingEntity> enemies(ServerPlayer player, ServerLevel sl, double range) {
        if (Beyonder.hasSequence(player, EternalEdict.ETERNAL_EDICT)) {
            List<LivingEntity> all = Spells.enemiesAround(player, sl, player.position(), EVERYONE);
            all.removeIf(one -> !Spells.canBeChosen(player, one));
            if (!all.isEmpty()) return all;
        }
        LivingEntity one = Spells.aimEnemy(player, sl, range);
        return one == null ? List.of() : List.of(one);
    }

    private static float power(LivingEntity caster, LivingEntity target) {
        return EternalEdict.growth(caster, EternalEdict.MUTE) * EternalEdict.grip(caster, target);
    }

    private static String nameOf(List<LivingEntity> targets) {
        return targets.size() == 1 ? targets.getFirst().getDisplayName().getString() : targets.size() + " of them";
    }

    // =========================
    // It Cannot Be Avoided
    // =========================

    static AbilityWheel.Result itCannotBeAvoided(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> targets = enemies(player, sl, AVOIDED_RANGE);
        if (targets.isEmpty()) return EternalEdict.refuse(player, "Look at the enemy you speak of.");
        return speak(player, sl, AVOIDED_COST, targets, target -> cannotBeAvoided(player, target, sl));
    }

    static void cannotBeAvoided(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        EternalEdictFx.cannotBeAvoided(sl, caster, target);
        Root.apply(target, Spells.holdLength(target, AVOIDED_HOLD), RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK, RootRestriction.TELEPORT);
        Fear.apply(target, caster, Spells.holdLength(target, AVOIDED_FEAR));
        float damage = AVOIDED_DAMAGE + Math.min(SUFFERED_MOST, suffered(target) * SUFFERED_SHARE);
        // no dodge, armour or shield is asked; a ward against death that is on it already still holds
        CertainDamage.strike(caster, target, damage * power(caster, target), DeathWard.snapshot(target));
    }

    /** All the harm this creature has taken in its life, as far as anyone saw it. */
    static float suffered(LivingEntity target) {
        return Math.max(target.getPersistentData().getFloatOr(SUFFERED, 0f), target.getMaxHealth() - target.getHealth());
    }

    // =========================
    // You Will Fall Here
    // =========================

    static AbilityWheel.Result youWillFallHere(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> targets = enemies(player, sl, FALL_RANGE);
        if (targets.isEmpty()) return EternalEdict.refuse(player, "Look at the enemy who will fall.");
        Fall fall = new Fall(player, Spells.costFor(player, FALL_COST) / 2);
        AbilityWheel.Result result = speak(player, sl, FALL_COST, targets, target -> willFall(fall, target, sl));
        if (result != AbilityWheel.Result.DONE) return result;
        begin(fall, sl);
        HudTimer.show(player, FALL_TIMER, nameOf(targets) + " will fall", FALL_TICKS, RED);
        return result;
    }

    static void willFall(Fall fall, LivingEntity target, ServerLevel sl) {
        float extra = FALL_EXTRA * EternalEdict.growth(fall.caster, EternalEdict.MUTE) + FALL_PER_THREAD * FateThreads.count(fall.caster, target);
        Vulnerable.add(target, extra, extra, FALL_TICKS);
        fall.doomed.add(new Doomed(target, sl.getGameTime() + Spells.holdLength(target, FALL_TICKS)));
        EternalEdictFx.fallHere(sl, target, target.position(), FALL_TICKS);
    }

    static void begin(Fall fall, ServerLevel sl) {
        FALLS.add(fall);
        Later.repeat(sl, FALL_DRAG_EVERY / 2, FALL_TICKS + 1, tick -> beat(fall, sl, tick % FALL_DRAG_EVERY == 0), () -> FALLS.remove(fall));
    }

    /** The last place this one named that still holds, or null. */
    static @Nullable Fall fallOf(LivingEntity caster) {
        for (Fall fall : FALLS.reversed()) if (fall.caster == caster) return fall;
        return null;
    }

    /** Twice a second: who has fallen, and once a second who has strayed. False when it is over. */
    static boolean beat(Fall fall, ServerLevel sl, boolean drags) {
        if (!FALLS.contains(fall) || !Spells.casterStillHere(fall.caster, sl)) return false;
        for (Doomed one : List.copyOf(fall.doomed)) {
            if (one.who.isDeadOrDying()) {
                fall.doomed.remove(one);
                if (one.who.level() == sl && one.who.position().distanceTo(one.place) <= FALL_LEASH + 4) fell(fall, one);
                continue;
            }
            if (one.who.isRemoved()) {                              // unloaded, or gone to another world: perhaps it comes back
                if (sl.getEntity(one.who.getUUID()) instanceof LivingEntity back) one.who = back;
                else continue;
            }
            if (drags && one.who.level() == sl && sl.getGameTime() < one.boundUntil) dragBack(one, sl);
        }
        return !fall.doomed.isEmpty();
    }

    /** It fell where it was told to: half the price comes back, once for each time the Word is spoken. */
    private static void fell(Fall fall, Doomed one) {
        if (fall.refund <= 0) return;
        Spells.giveSpirituality(fall.caster, fall.refund);
        Spells.tell(fall.caster, Component.literal(one.who.getDisplayName().getString() + " fell where you said. Half the price returns to you."));
        fall.refund = 0;
        if (fall.caster instanceof Player player && fall.doomed.isEmpty()) HudTimer.hide(player, FALL_TIMER);
    }

    private static void dragBack(Doomed one, ServerLevel sl) {
        double strayed = one.who.position().distanceTo(one.place);
        if (strayed <= FALL_LEASH || Spells.cannotBeMoved(one.who)) return;
        EternalEdictFx.draggedBack(sl, one.who, one.place);
        // too far for a pull: the place itself takes it back (not a boss, it has to be dragged)
        if (strayed > FALL_LOST && !Spells.isBoss(one.who) && Teleport.of(one.who).go(sl, one.place)) return;
        Reel.in(one.who, () -> one.place).speed(1.2).stopAt(FALL_LEASH / 2).lasts(FALL_DRAG_EVERY - 2).start(sl);
    }

    // =========================
    // You Will Not Reach Me
    // =========================

    static AbilityWheel.Result youWillNotReachMe(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> targets = enemies(player, sl, REACH_RANGE);
        if (targets.isEmpty()) return EternalEdict.refuse(player, "Look at the enemy you mean to keep away.");
        AbilityWheel.Result result = speak(player, sl, REACH_COST, targets, target -> willNotReach(player, target, sl));
        if (result == AbilityWheel.Result.DONE) {
            int ticks = targets.stream().mapToInt(EternalEdictWords::reachTicks).max().orElse(REACH_TICKS);
            HudTimer.show(player, REACH_TIMER, nameOf(targets) + " kept away", ticks, BLUE);
        }
        return result;
    }

    private static int reachTicks(LivingEntity target) {
        return Spells.holdLength(target, REACH_TICKS);
    }

    static void willNotReach(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        int ticks = reachTicks(target);
        BARRED.removeIf(old -> old.caster == caster && old.who.getUUID().equals(target.getUUID()));
        Barred barred = new Barred(caster, target, sl.getGameTime() + ticks);
        BARRED.add(barred);
        EternalEdictFx.willNotReach(sl, caster, target, ticks);
        Later.repeat(sl, 1, ticks, tick -> keepAway(barred, sl, tick), () -> BARRED.remove(barred));
    }

    /** Every tick: it slides off when it comes near, and what it threw drops. False when it is over. */
    private static boolean keepAway(Barred barred, ServerLevel sl, int tick) {
        LivingEntity caster = barred.caster, who = barred.who;
        if (!BARRED.contains(barred) || !Spells.casterStillHere(caster, sl) || !who.isAlive()) return false;
        for (Projectile shot : sl.getEntitiesOfClass(Projectile.class, caster.getBoundingBox().inflate(REACH_SHOTS),
                shot -> shot.isAlive() && shot.getOwner() == who)) dropShort(shot, caster, sl);
        if (who.level() != sl || Spells.distanceToBody(who, caster.position()) >= REACH_RADIUS) return true;
        LivingEntity carried = who.getRootVehicle() instanceof LivingEntity mount && Spells.isEnemy(caster, mount) ? mount : who;
        if (Spells.cannotBeMoved(carried)) return true;
        Spells.push(carried, caster.position(), REACH_PUSH, carried.onGround() ? 0.08 : Math.min(0, carried.getDeltaMovement().y));
        if (tick % 10 == 0) EternalEdictFx.slidOff(sl, caster, who.position().add(0, who.getBbHeight() / 2, 0));
        return true;
    }

    private static void dropShort(Projectile shot, LivingEntity caster, ServerLevel sl) {
        Vec3 way = shot.getDeltaMovement(), to = caster.getBoundingBox().getCenter().subtract(shot.position());
        if (way.horizontalDistance() < 0.1 || way.dot(to) <= 0) return;                 // it lies there, or flies elsewhere
        shot.setDeltaMovement(0, -0.5, 0);
        shot.hurtMarked = true;
        EternalEdictFx.slidOff(sl, caster, shot.position());
    }

    private static boolean isBarred(LivingEntity caster, LivingEntity attacker) {
        long now = caster.level().getGameTime();
        for (Barred barred : BARRED)
            if (barred.until > now && barred.caster == caster && barred.who.getUUID().equals(attacker.getUUID())) return true;
        return false;
    }

    /** True stops the blow: a barred creature's hand and shots do not land on the one who spoke. Its spells still do. */
    static boolean attacked(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (BARRED.isEmpty() || !(event.getSource().getEntity() instanceof LivingEntity attacker) || !isBarred(victim, attacker)
                || Spells.isSpellHit(victim) || Spells.isPiercing(victim)) return false;
        boolean shot = event.getSource().getDirectEntity() instanceof Projectile;
        if (!shot && !Spells.isMelee(event.getSource(), victim)) return false;
        if (victim.level() instanceof ServerLevel sl) EternalEdictFx.slidOff(sl, victim, attacker.getEyePosition().lerp(victim.getEyePosition(), 0.5));
        return true;
    }

    // =========================
    // You Will Live
    // =========================

    static AbilityWheel.Result youWillLive(ServerPlayer player, ServerLevel sl) {
        LivingEntity friend = Spells.aimAlly(player, sl, LIVE_RANGE), target = friend == null ? player : friend;
        // another ward would be thrown away for this one, and it may be the better of the two
        if (DeathWard.isArmed(target) && !DeathWard.isArmedBy(target, LIVE))
            return EternalEdict.refuse(player, (target == player ? "Something keeps you" : "Something keeps them") + " from death already.");
        if (Decree.forbids(target, Decree.Rule.RESURRECTION))
            return EternalEdict.refuse(player, "A Law here forbids cheating death.");
        AbilityWheel.Result result = speak(player, sl, LIVE_COST, List.of(target), one -> willLive(player, one, sl));
        if (result == AbilityWheel.Result.DONE && target != player)
            player.sendOverlayMessage(Component.literal(target.getDisplayName().getString() + " will live.").withStyle(ChatFormatting.GRAY));
        return result;
    }

    static void willLive(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        Object ward = DeathWard.armWhen(target, LIVE, LIVE_TICKS, 0f, LIVE_GRACE, () -> true, (saved, source, level) -> {
            saved.setHealth(Math.min(LEFT_ALIVE, saved.getMaxHealth()));
            EternalEdictFx.lived(level, saved);
            if (!(saved instanceof Player player)) return;
            HudTimer.hide(player, LIVE);
            Spells.tell(player, Component.literal("You live, as it was said."));
        });
        if (ward == null) return;
        EternalEdictFx.willLive(sl, caster, target, LIVE_TICKS);
        if (!(target instanceof ServerPlayer player)) return;
        HudTimer.show(player, LIVE, "You will live", LIVE_TICKS, RGB);
        if (player != caster) Spells.tell(player, Component.literal(caster.getDisplayName().getString() + " says that you will live."));
    }

    // =========================
    // Events
    // =========================

    static void tick(ServerPlayer player, ServerLevel sl) {
        Vow vow = VOWS.get(player);
        if (vow == null || vow.until > sl.getGameTime()) return;
        VOWS.remove(player);
        EternalEdictFx.vowEnds(sl, player, false);
    }

    /** What anyone suffers is remembered: "It Cannot Be Avoided" brings a share of it back. */
    static void hurt(LivingHurtEvent event) {
        LivingEntity one = event.getEntity();
        float amount = Math.min(event.getAmount(), one.getHealth());
        if (amount > 0) one.getPersistentData().putFloat(SUFFERED, one.getPersistentData().getFloatOr(SUFFERED, 0f) + amount);
    }

    static void clearState(Player player) {
        VOWS.remove(player);
        FALLS.removeIf(fall -> fall.caster.getUUID().equals(player.getUUID()));
        BARRED.removeIf(barred -> barred.caster.getUUID().equals(player.getUUID()));
        if (DeathWard.isArmedBy(player, LIVE)) DeathWard.disarm(player);
        for (String timer : List.of(VOW_TIMER, FALL_TIMER, REACH_TIMER, LIVE)) HudTimer.hide(player, timer);
    }
}
