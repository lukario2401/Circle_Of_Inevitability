package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Take the Threads: look at an enemy and pull its threads into your hand, one after the other. First it gets slower and weaker, then it belongs to you. Pain
 * tears them until Sequence 1. A player is led for three seconds, a boss stands still.
 */
final class TakeThreads {

    static final int LED = 60, FREE = 600, OUT = 40, STEP = 5;
    static final float THIRD = .67f, TEARS = .1f, PLAYER_LOSES = .25f, BOSS_LOSES = .1f;
    static final double[] REACH = {96, 64, 48, 32, 24, 8}, IN_HAND = {0, 1, 1.5, 2, 3, 5}, YOURS = {0, 3.5, 5, 10, 15, 30};

    /** Threads on their way into a hand. 'hand' is yours, or that of a puppet that takes them for you. */
    static final class Hold {
        final LivingEntity you, hand, target;
        double ticks;
        int out, shown = -1, age;
        /** They come by themselves: it costs nothing. */
        boolean free;

        Hold(LivingEntity you, LivingEntity hand, LivingEntity target) {
            this.you = you;
            this.hand = hand;
            this.target = target;
        }

        boolean inHand() { return ticks >= 20 * IN_HAND[at(you)]; }
        String tag() { return "fool_threads_" + hand.getId() + "_" + target.getId(); }
    }

    private static final List<Hold> ALL = new ArrayList<>();
    private static final Until SAFE = new Until();
    private record Lead(LivingEntity you, ServerPlayer target, long until, int[] swung) {}
    private static final Map<UUID, Lead> LEADS = new HashMap<>();
    /** While Pull a Thread or your own bite lands: this pain comes from the threads and does not tear them. */
    static boolean pulling;

    private TakeThreads() {}

    static int at(LivingEntity you) { return Math.min(5, FoolPathway.sequenceOf(you)); }

    static double reach(LivingEntity you) { return REACH[at(you)]; }

    static int most(LivingEntity you) { return at(you) <= 2 ? 8 : at(you) <= 4 ? 3 : 1; }

    static @Nullable Hold of(LivingEntity hand, LivingEntity target) {
        for (Hold hold : ALL) if (hold.hand == hand && hold.target == target) return hold;
        return null;
    }

    static List<Hold> by(LivingEntity hand) {
        List<Hold> all = new ArrayList<>(ALL);
        all.removeIf(hold -> hold.hand != hand);
        return all;
    }

    static boolean taken(LivingEntity target) {
        for (Hold hold : ALL) if (hold.target == target) return true;
        return false;
    }

    /** All the time it takes, for this one: a fifth less for each closed eye, half for beasts of instinct. */
    static double times(LivingEntity you, LivingEntity target) {
        int shut = FiveEyes.of(target, you);
        double time = Math.max(0, 1 - shut / 5.0);
        return target.is(FiveEyes.INSTINCT) ? time / 2 : time;
    }

    static @Nullable String why(LivingEntity you, LivingEntity target) {
        if (FiveEyes.most(you, target) <= 1 && FoolPathway.sequenceOf(you) > 0) return "It has no threads. It never lived";
        if (SAFE.is(target)) return "Its threads have just torn loose. They slip through your fingers";
        return null;
    }

    /** Aim at somebody. When you are already taking theirs, you let them go. */
    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimLiving(player, sl, reach(player), at(player) <= 3, one -> Spells.isEnemy(player, one) || CallItUp.isOf(one, player) || one instanceof Mob && !Spells.isFriend(player, one));
        if (target == null) {
            if (by(player).isEmpty()) return FoolPathway.refuse(player, "Look at somebody within " + (int) reach(player) + " blocks");
            for (Hold hold : by(player)) ends(hold, false);
            return AbilityWheel.Result.FREE;
        }
        String why = why(player, target);
        if (why != null) return FoolPathway.refuse(player, why);
        if (of(player, target) instanceof Hold hold) {
            ends(hold, false);
            return AbilityWheel.Result.FREE;
        }
        if (!FoolPathway.great(target) && Puppets.count(player) >= Puppets.most(player)) return FoolPathway.refuse(player, "You cannot hold more than " + Puppets.most(player) + (Puppets.most(player) == 1 ? " puppet" : " puppets") + ". Let one go first");
        List<Hold> all = by(player);
        while (all.size() >= most(player)) ends(all.removeFirst(), false);
        begins(player, player, target);
        return AbilityWheel.Result.DONE;
    }

    static Hold begins(LivingEntity you, LivingEntity hand, LivingEntity target) {
        Hold hold = new Hold(you, hand, target);
        ALL.add(hold);
        ThreadsFx.reaches(Eyes.all((ServerLevel) hand.level()), hand, 30, FoolPathway.tag("reaches", hand));
        goesOn(hold);
        return hold;
    }

    static void ends(Hold hold, boolean torn) {
        if (!ALL.remove(hold)) return;
        Eyes all = Eyes.all((ServerLevel) hold.target.level());
        if (torn) ThreadsFx.torn(all, hold.target, hold.hand, hold.tag());
        else all.clear(hold.target, hold.tag());
        Tempo.remove(hold.target, "fool_threads");
    }

    static void tick() {
        if (!ALL.isEmpty()) for (Hold hold : List.copyOf(ALL)) if (ALL.contains(hold)) goesOn(hold);
        if (!LEADS.isEmpty()) LEADS.values().removeIf(TakeThreads::leads);
    }

    private static boolean gone(LivingEntity who) { return !who.isAlive() || who.isRemoved(); }

    private static void goesOn(Hold hold) {
        LivingEntity you = hold.you, target = hold.target;
        if (gone(you) || gone(hold.hand) || gone(target) || target.level() != hold.hand.level() || Puppets.isOf(target, you)) {
            ends(hold, false);
            return;
        }
        int sequence = at(you);
        boolean near = hold.hand.distanceTo(target) <= reach(you) + 2 && (sequence <= 3 || hold.hand.hasLineOfSight(target));
        hold.age++;
        if (!near) {
            if (++hold.out > OUT) ends(hold, true);
            return;
        }
        hold.out = 0;
        double times = times(you, target);
        double slow = hold.hand == you ? 1 : 2;                                                          // a puppet has slower fingers
        hold.ticks = times == 0 ? 20 * YOURS[sequence] : hold.ticks + 1 / (times * slow);
        if (!hold.free && hold.age % 20 == 0 && hold.hand == you && you instanceof Player player && !Spells.paySpirituality(player, FoolPathway.price(player, "take_the_threads", 900) / 6f)) {
            ends(hold, false);
            return;
        }
        double all = 20 * YOURS[sequence];
        int many = all == 0 ? ThreadsFx.ALL : (int) Math.min(ThreadsFx.ALL, Math.max(1, ThreadsFx.ALL * hold.ticks / all));
        if (many != hold.shown || hold.age % 40 == 0) {
            hold.shown = many;
            ThreadsFx.held(Eyes.all((ServerLevel) target.level()), target, hold.hand, many, 60, hold.tag());
        }
        if (hold.inHand() && hold.age % STEP == 0) Tempo.apply(target, "fool_threads", THIRD, STEP * 3);
        if (hold.ticks >= all) yours(hold);
    }

    /** All of them at once, whatever the way: somebody ate your bread. */
    static void now(LivingEntity you, LivingEntity target) { if (!SAFE.is(target) && !Puppets.isOf(target, you)) yours(new Hold(you, you, target)); }

    private static void yours(Hold hold) {
        LivingEntity you = hold.you, target = hold.target;
        ends(hold, false);
        ServerLevel sl = (ServerLevel) target.level();
        if (FoolPathway.great(target)) {
            SAFE.set(target, LED + FREE);
            boolean boss = !(target instanceof Player);
            Root.applyOwned(target, "fool_threads", LED, boss ? Set.of(RootRestriction.MOVE, RootRestriction.ATTACK, RootRestriction.ABILITIES) : Set.of(RootRestriction.ATTACK, RootRestriction.ABILITIES));
            ThreadsFx.held(Eyes.all(sl), target, you, ThreadsFx.ALL, LED, hold.tag());
            if (target instanceof ServerPlayer player) LEADS.put(player.getUUID(), new Lead(you, player, sl.getGameTime() + LED, new int[]{0}));
            net.lukario.circleofinevitability.combat.Later.run(sl, LED, () -> {
                if (!target.isAlive()) return;
                bites(you, target, target.getMaxHealth() * (boss ? BOSS_LOSES : PLAYER_LOSES));
                ThreadsFx.torn(Eyes.all(sl), target, you, hold.tag());
            });
            return;
        }
        if (!(target instanceof Mob mob)) return;
        if (Puppets.takes(you, mob)) Spells.tell(you, Component.literal(mob.getName().getString() + " is yours. " + Puppets.count(you) + " of " + Puppets.most(you)));
        else FoolPathway.refuse(you, "You cannot hold more puppets");
    }

    private static void bites(LivingEntity you, LivingEntity target, float damage) {
        boolean before = pulling;
        pulling = true;
        try {
            FoolPathway.strikeFlat(you, target, damage, FoolPathway.How.TRUE);
        } finally {
            pulling = before;
        }
    }

    /** A player does what your hand does: they walk as you walk, look where you look, and strike when you strike. True: it is over. */
    private static boolean leads(Lead lead) {
        ServerPlayer who = lead.target;
        LivingEntity you = lead.you;
        if (gone(who) || gone(you) || who.level() != you.level() || who.level().getGameTime() >= lead.until || !(who.level() instanceof ServerLevel sl)) return true;
        Vec3 way = you instanceof ServerPlayer player ? player.getKnownMovement() : Vec3.ZERO;
        who.setDeltaMovement(way.x, who.onGround() ? Math.min(.42, Math.max(0, way.y)) : who.getDeltaMovement().y, way.z);
        who.hurtMarked = true;
        who.forceSetRotation(you.getYRot(), false, you.getXRot(), false);
        if (lead.swung[0] > 0) lead.swung[0]--;
        if (you.swinging && lead.swung[0] == 0) {
            lead.swung[0] = 10;
            who.swing(InteractionHand.MAIN_HAND, true);
            LivingEntity hit = Spells.aimLiving(who, sl, 3.5, false, one -> one != who && one != you);
            if (hit != null) hit.hurtServer(sl, sl.damageSources().playerAttack(who), (float) who.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE));
        }
        return false;
    }

    /** What they do is a third weaker while enough of their threads are in a hand. */
    static float strikes(LivingEntity attacker) {
        if (!ALL.isEmpty()) for (Hold hold : ALL) if (hold.target == attacker && hold.inHand()) return THIRD;
        return 1;
    }

    /** Pain tears threads. */
    static void hurt(LivingEntity victim, float amount) {
        if (ALL.isEmpty() || pulling || amount < victim.getMaxHealth() * TEARS) return;
        for (Hold hold : List.copyOf(ALL)) if (hold.target == victim && FoolPathway.sequenceOf(hold.you) > 1) ends(hold, true);
    }

    static void forget(LivingEntity who) {
        for (Hold hold : List.copyOf(ALL)) if (hold.you == who || hold.target == who) ends(hold, false);
        LEADS.remove(who.getUUID());
    }

    static void stops() {
        ALL.clear();
        LEADS.clear();
        SAFE.clear();
    }
}
