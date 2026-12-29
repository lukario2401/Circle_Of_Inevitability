package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.network.CTurnedKeysPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.status.Disarm;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * What Disorder makes go wrong. The meter decides how often (timed ones, and 4% a point for every single thing somebody does)
 * and how strange. Every misfire leaves a loophole on whoever misfired.
 *
 * One more, once, in a static block:
 *
 *   Misfires.add("sneezes", "a sneeze").from(5).on(On.BLOW).creatures().does(m -> {
 *       Spells.push(m.who, m.target.position(), .5, .2);
 *       return true;                       // false: there is nothing for it to do here, and another one is tried
 *   });
 *
 * On.NOW needs no occasion: it happens when a timed misfire is due. For all others what they were about to do does not happen,
 * unless the misfire calls m.goOn().
 */
public final class Misfires {

    /** What goes wrong: nothing in particular, a blow, a shot, an ability, a healing, a teleport. */
    public enum On { NOW, BLOW, SHOT, CAST, HEAL, TELEPORT }

    /** The occasion: what is there depends on the On. */
    public static final class Moment {
        public final LivingEntity who;
        public final ServerLevel sl;
        /** Whose Disorder it is, or null. */
        public final @Nullable LivingEntity by;
        public @Nullable LivingEntity target;
        public float amount;
        public @Nullable Projectile shot;
        public @Nullable EntityTeleportEvent teleport;
        /** A player's cast: the wheel, what they wanted, and what comes out instead (null: nothing). */
        public @Nullable AbilityWheel wheel;
        public @Nullable AbilityWheel.Entry wanted, instead;
        private boolean goesOn;

        Moment(LivingEntity who, ServerLevel sl) {
            this.who = who;
            this.sl = sl;
            this.by = DisorderMeter.giver(DisorderMeter.find(who), sl);
        }

        /** What they were doing happens all the same. */
        public void goOn() { goesOn = true; }

        boolean goesOn() { return goesOn; }
    }

    @FunctionalInterface
    public interface Act {
        boolean run(Moment m);
    }

    public static final class Misfire {
        public final String id, text;
        private int from = 1;
        private On on = On.NOW;
        private boolean creatures = true, players = true;
        private Act act = m -> true;

        private Misfire(String id, String text) {
            this.id = id;
            this.text = text;
        }

        /** From this many points on. */
        public Misfire from(int points) { from = points; return this; }
        public Misfire on(On what) { on = what; return this; }
        public Misfire creatures() { players = false; return this; }
        public Misfire players() { creatures = false; return this; }
        public Misfire does(Act what) { act = what; return this; }

        boolean fits(LivingEntity who, On what, int points) {
            return on == what && points >= from && (who instanceof Player ? players : creatures);
        }
    }

    private static final List<Misfire> ALL = new ArrayList<>();
    private static boolean busy;

    /** 'text': what somebody reads to whom it happens. */
    public static Misfire add(String id, String text) {
        Misfire one = new Misfire(id, text);
        ALL.add(one);
        return one;
    }

    public static List<Misfire> all() { return List.copyOf(ALL); }

    static {
        add("blow_lost", "Your blow goes into the air.").on(On.BLOW);
        add("shot_lost", "Your shot falls apart.").on(On.SHOT);
        add("cast_lost", "Nothing comes of it.").on(On.CAST);
        add("loses_target", "").creatures().does(m -> {
            if (!(m.who instanceof Mob mob) || mob.getTarget() == null) return false;
            LivingEntity was = mob.getTarget();
            LoseTrack.forget(mob, was);
            LoseTrack.ignore(mob, was, 60, 0);
            return true;
        });
        add("wrong_way", "").creatures().does(m -> {
            if (!(m.who instanceof Mob mob) || mob.getTarget() == null || mob.isNoAi()) return false;
            LoseTrack.ignore(mob, mob.getTarget(), 30, 0);
            Vec3 off = Spells.spotAround(mob.position(), m.sl.getRandom().nextFloat() * 360, 6);
            LoseTrack.forget(mob, mob.getTarget());
            mob.getNavigation().moveTo(off.x, off.y, off.z, 1.2);
            return true;
        });
        add("late", "Your blow comes too late.").players().on(On.BLOW).does(m -> {
            LivingEntity target = m.target;
            float amount = m.amount;
            if (target == null) return false;
            Later.run(m.sl, 12, () -> quietly(() -> {
                if (m.who.isAlive() && target.isAlive() && m.who.distanceToSqr(target) < 36) hit(m.who, target, amount);
            }));
            return true;
        });
        add("keys_turn", "Left is ahead now.").players().does(m -> {
            if (!Config.blackEmperorScreenTricks || !(m.who instanceof ServerPlayer player)) return false;
            PacketHandler.sendToPlayer(new CTurnedKeysPacket(40, m.sl.getRandom().nextInt(3) + 1), player);
            return true;
        });
        add("hotbar_jumps", "Was that in your hand?").players().does(m -> {
            if (!Config.blackEmperorScreenTricks || !(m.who instanceof ServerPlayer player)) return false;
            int slot = (player.getInventory().getSelectedSlot() + 1 + m.sl.getRandom().nextInt(8)) % 9;
            player.getInventory().setSelectedSlot(slot);
            player.connection.send(new ClientboundSetHeldSlotPacket(slot));
            return true;
        });

        add("hits_itself", "You strike yourself.").from(5).on(On.BLOW).does(m -> {
            hit(m.who, m.who, m.amount);
            return true;
        });
        add("hits_neighbour", "You strike the wrong one.").from(5).on(On.BLOW).does(m -> {
            LivingEntity other = neighbour(m, 4);
            if (other == null) return false;
            hit(m.who, other, m.amount);
            return true;
        });
        add("shot_wide", "Your shot goes wide.").from(5).on(On.SHOT).does(m -> {
            if (m.shot == null) return false;
            double off = 25 + m.sl.getRandom().nextInt(50);
            m.shot.setDeltaMovement(Spells.turned(m.shot.getDeltaMovement(), m.sl.getRandom().nextBoolean() ? off : -off));
            m.goOn();
            return true;
        });
        add("weapon_slips", "It slips out of your hand.").from(5).does(m -> !m.who.getMainHandItem().isEmpty() && Disarm.apply(m.who, 100) > 0);
        add("another_entry", "That is not what you meant to do.").from(5).players().on(On.CAST).does(m -> {
            if (m.wheel == null || m.wanted == null || !(m.who instanceof ServerPlayer player)) return false;
            List<AbilityWheel.Entry> others = m.wheel.unlocked(player).stream()
                    .filter(one -> one != m.wanted && one.copyable() && one.cost() > 0 && one.missing(player).isEmpty()).toList();
            if (others.isEmpty()) return false;
            m.instead = others.get(m.sl.getRandom().nextInt(others.size()));
            return true;
        });

        add("wrong_power", "").from(10).creatures().on(On.CAST).does(m -> {
            LivingEntity other = neighbour(m, 8);
            float strength = m.who.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) ? (float) m.who.getAttributeValue(Attributes.ATTACK_DAMAGE) : 4;
            hit(m.who, other != null ? other : m.who, Math.max(4, strength * 1.5f));
            return true;
        });
        add("heals_the_enemy", "").from(10).creatures().on(On.HEAL).does(m -> {
            if (m.by == null || m.by.distanceToSqr(m.who) > 32 * 32) return false;
            m.by.heal(m.amount);
            return true;
        });
        add("healing_hurts", "That does not feel like healing.").from(10).players().on(On.HEAL).does(m -> {
            m.who.setHealth(Math.max(1, m.who.getHealth() - m.amount));
            return true;
        });
        add("wrong_place", "This is not where you wanted to go.").from(10).on(On.TELEPORT).does(m -> {
            if (m.teleport == null) return false;
            Vec3 spot = Spells.groundAt(m.who, m.sl, Spells.spotAround(m.teleport.getTarget(), m.sl.getRandom().nextFloat() * 360, 4 + m.sl.getRandom().nextInt(5)));
            m.teleport.setTargetX(spot.x);
            m.teleport.setTargetY(spot.y);
            m.teleport.setTargetZ(spot.z);
            m.goOn();
            return true;
        });

        MobCasting.addFizzle((mob, ability, target, sl) -> {
            if (Moods.is(mob, Moods.IMPATIENCE)) return true;
            Exploits.does(mob, sl);
            Moment moment = new Moment(mob, sl);
            moment.target = target;
            return happens(moment, On.CAST);
        });
        AbilityWheel.addTwist((player, sl, wheel, wanted) -> {
            if (Moods.misses(player, false)) return null;
            Exploits.does(player, sl);
            Moment moment = new Moment(player, sl);
            moment.wheel = wheel;
            moment.wanted = wanted;
            return happens(moment, On.CAST) ? moment.instead : wanted;
        });
    }

    private Misfires() {}

    /** Loads the class and with it the list. */
    static void init() {}

    /** Ticks between two timed misfires; 0: none. */
    static int every(int points) {
        return points <= 0 ? 0 : points < 5 ? 200 : points < 10 ? 120 : points < 15 ? 80 : 40;
    }

    /** How much of what goes wrong for others goes wrong for this one: a Black Emperor gets used to it. */
    static double share(LivingEntity who) {
        if (!BlackEmperorPathway.isBlackEmperor(who, 6)) return 1;
        int sequence = BlackEmperorPathway.sequenceOf(who);
        return sequence <= 2 ? 0 : sequence <= 4 ? .25 : .5;
    }

    static void tick(DisorderMeter.State state, ServerLevel sl) {
        int points = (int) (state.points + 1e-6), every = every(points);
        double share = share(state.who);
        if (every == 0 || share <= 0) {
            state.sinceMisfire = state.armed = 0;
            return;
        }
        if (++state.sinceMisfire * share < every) return;
        state.sinceMisfire = 0;
        // half of them happen at once, the others wait for the next thing they do
        if (sl.getRandom().nextBoolean() && pick(new Moment(state.who, sl), On.NOW, points)) return;
        state.armed = Math.min(points >= 15 ? 2 : 1, state.armed + 1);
    }

    /** Somebody is about to do this. True: it does not happen (a misfire took its place). */
    static boolean happens(Moment moment, On on) {
        Boolean distorted = busy ? null : Distortions.happens(moment, on);      // somebody has decided already what goes wrong
        if (distorted != null) return distorted;
        DisorderMeter.State state = busy ? null : DisorderMeter.find(moment.who);
        int points = DisorderMeter.of(moment.who);
        if (state == null || points <= 0) return false;
        double share = share(moment.who);
        boolean due = state.armed > 0 && share > 0;
        if (!due && moment.sl.getRandom().nextDouble() >= .04 * points * share) return false;
        if (!pick(moment, on, points)) return false;
        if (due) state.armed--;
        return !moment.goesOn;
    }

    static void teleports(EntityTeleportEvent event) {
        if (!(event.getEntity() instanceof LivingEntity one) || !(one.level() instanceof ServerLevel sl) || DisorderMeter.of(one) < 10 && Distortions.of(one) == null) return;
        Moment moment = new Moment(one, sl);
        moment.teleport = event;
        if (!happens(moment, On.TELEPORT)) return;
        event.setTargetX(one.getX());                                           // it stays where it is
        event.setTargetY(one.getY());
        event.setTargetZ(one.getZ());
    }

    /** So many at once, on top of each other. */
    static void burst(LivingEntity who, ServerLevel sl, int times) {
        for (int i = 0; i < times && who.isAlive(); i++) {
            Moment moment = new Moment(who, sl);
            moment.target = who instanceof Mob mob ? mob.getTarget() : null;
            moment.amount = Distortions.blowOf(who);
            if (sl.getRandom().nextBoolean() && pick(moment, On.NOW, DisorderMeter.of(who))) continue;
            pick(moment, On.BLOW, DisorderMeter.of(who));
        }
    }

    /** One of those that fit, in any order, until one has something to do. */
    private static boolean pick(Moment moment, On on, int points) {
        List<Misfire> fitting = new ArrayList<>(ALL.stream().filter(one -> one.fits(moment.who, on, points)).toList());
        while (!fitting.isEmpty()) if (run(fitting.remove(moment.sl.getRandom().nextInt(fitting.size())), moment)) return true;
        return false;
    }

    /** Makes this one happen. False: it had nothing to do. */
    static boolean run(Misfire misfire, Moment moment) {
        boolean[] done = {false};
        quietly(() -> done[0] = misfire.act.run(moment));
        if (!done[0]) return false;
        BlackEmperorFx.on(moment.sl, BlackEmperorFx.run("misfire", 16), moment.who, .8, moment.by);
        Spells.sound(moment.sl, moment.who.position(), SoundEvents.DISPENSER_FAIL, .7f, 1.4f);
        if (moment.who instanceof ServerPlayer player && !misfire.text.isEmpty()) player.sendOverlayMessage(Component.literal(misfire.text));
        Loopholes.open(moment.who, moment.by);
        return true;
    }

    /** What happens in here is a misfire itself, and nothing goes wrong with it. */
    static void quietly(Runnable action) {
        boolean before = busy;
        busy = true;
        try {
            action.run();
        } finally {
            busy = before;
        }
    }

    static boolean isBusy() { return busy; }

    static void hit(LivingEntity by, LivingEntity who, float amount) {
        who.invulnerableTime = 0;
        who.hurt(by instanceof Player player ? by.damageSources().playerAttack(player) : by.damageSources().mobAttack(by), amount);
    }

    /** Somebody of its own side near it, or anybody who is not on the side of whoever's Disorder it is. */
    private static @Nullable LivingEntity neighbour(Moment m, double radius) {
        List<LivingEntity> near = m.sl.getEntitiesOfClass(LivingEntity.class, m.who.getBoundingBox().inflate(radius), one -> one != m.who && one != m.target
                && one.isAlive() && one != m.by && DisorderMeter.canHave(one) && (m.by == null || !Spells.isFriend(m.by, one)));
        return Spells.nearest(near, m.who.position());
    }
}
