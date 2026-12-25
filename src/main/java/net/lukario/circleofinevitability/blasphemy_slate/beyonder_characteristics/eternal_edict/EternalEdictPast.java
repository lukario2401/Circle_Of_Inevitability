package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.Dodge;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Leaning;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Connection;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Nocturnality;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Woven Past and A New Fate of the Eternal Edict Pathway (key 7, Web Weaver, Sequence 2).
 *
 * Woven Past: something that never happened is sewn into a creature's past, and it lives with it as if it had. One such
 * memory per creature at a time. A New Fate: three of twelve futures are drawn, and one is taken: a gift and a price.
 *
 * One more of either is one call in the static block:
 *
 *   past("poor", "It was always poor", "It drops all it holds.", false, 200, memory -> Disarm.apply(memory.who, memory.ticks), null);
 *   fate("miser", "The Miser", "You take a quarter less damage.", "And do a fifth less.").taken((me, by, amount) -> amount * 0.75f)
 *           .dealt((me, to, amount) -> amount * 0.8f);
 *
 * and a picture, textures/gui/blade_of_fate/past_poor or fate_miser.
 */
public final class EternalEdictPast {

    static final int COST = 28000;
    static final int FATE_COST = 26000;
    static final double RANGE = 32, REACH = 64;

    static final int LONG = 1200, SHORT = 300;                  // how long a memory lasts
    static final float WOUND_SHARE = 0.25f, WOUND_BOSS = 0.15f;
    static final float FEARED_WEAKER = 0.6f, LOST_MISSES = 0.5f, TRAINED = 1.3f, SURVIVED = 0.7f, RESTED = 0.5f, RESTED_SPEED = 0.2f;
    static final int FEARED_TICKS = 200, LOST_MADNESS = 5, FRIEND_BOSS = 600;  // the last: at most, half that to begin with
    /** Strings that run out by themselves kill the puppet: they last this much longer than the friendship, which lets go of them. */
    static final int FRIEND_SPARE = 100;
    static final Identifier PAST_ID = Physique.id("blade_of_fate_past");
    private static final String LOST = "blade_of_fate_lost", PAST = "blade_of_fate_past", PAST_THEIRS = "blade_of_fate_past_theirs";

    static final int FATE_TICKS = 3600;
    static final int DRAWS = 3;
    static final double NEAR = 16;                              // whom a new fate counts as near
    static final Identifier FATE_ID = Physique.id("blade_of_fate_new_fate");
    private static final String FATE = "blade_of_fate_new_fate";

    private static final int RGB = EternalEdictFx.SILVER & 0xFFFFFF, RED = EternalEdictFx.CUT & 0xFFFFFF;

    // =========================
    // Pasts
    // =========================

    /** wrong: why it cannot be woven into this one now, or null. */
    record Past(String id, String name, String words, boolean good, int ticks, Consumer<Memory> begins, @Nullable Consumer<Memory> ends,
                Function<LivingEntity, @Nullable String> wrong) {}

    /** What one creature remembers that never was. */
    static final class Memory {
        final LivingEntity weaver, who;
        final Past past;
        final int ticks;
        /** It fights for the weaver (it was a friend). */
        boolean serves;

        Memory(LivingEntity weaver, LivingEntity who, Past past, int ticks) {
            this.weaver = weaver;
            this.who = who;
            this.past = past;
            this.ticks = ticks;
        }
    }

    private static final Map<String, Past> PASTS = new LinkedHashMap<>();
    private static final Map<UUID, Memory> MEMORIES = new HashMap<>();

    static void past(String id, String name, String words, boolean good, int ticks, Consumer<Memory> begins, @Nullable Consumer<Memory> ends) {
        PASTS.put(id, new Past(id, name, words, good, ticks, begins, ends, who -> null));
    }

    static {
        past("wounded", "It was wounded long ago", "A quarter of its health is gone, the greatest it can have too (15% for a boss).", false, LONG,
                m -> wound(m.who, Spells.isBoss(m.who) ? WOUND_BOSS : WOUND_SHARE), m -> Physique.remove(m.who, Attributes.MAX_HEALTH, PAST_ID));
        PASTS.put("unlearnt", new Past("unlearnt", "It never learnt its powers", "It has no powers. Only its hands are left to it.", false, SHORT,
                m -> AbilityLock.apply(m.who, m.ticks), null, who -> AbilityLock.isImmune(who) ? "What it knows cannot be taken from it." : null));
        past("feared", "It always feared you", "It flees from you for 10 seconds, and for all this time its blows on you are 40% weaker.", false, LONG,
                m -> Fear.apply(m.who, m.weaver, Spells.holdLength(m.who, FEARED_TICKS)), null);
        past("lost", "It lost someone dear", "Half its blows miss, its mind strains, and nothing heals it.", false, SHORT, m -> {
            Falter.apply(m.who, LOST, LOST_MISSES, m.ticks);
            NoHeal.apply(m.who, m.ticks);
            Madness.add(m.weaver, m.who, LOST_MADNESS);
        }, m -> Falter.remove(m.who, LOST));
        past("friend", "You were friends", "It fights at your side. A boss or a player only cannot bring itself to hurt you, for up to 30 seconds or until you strike it.", false, LONG, m -> {
            if (m.who instanceof Mob mob) {
                LoseTrack.forget(mob, m.weaver);
                if (!Spells.isBoss(mob)) m.serves = Marionette.control(mob, m.weaver, m.ticks + FRIEND_SPARE);
            }
        }, m -> {
            // the body it has now: an unloaded chunk or a portal gives it a new one
            if (m.serves && m.who.level() instanceof ServerLevel sl && Connection.find(sl.getServer(), m.who.getUUID()) instanceof Mob mob
                    && Marionette.isMarionetteOf(mob, m.weaver)) Marionette.release(mob);
        });

        past("rested", "Rested well", "Half of all health comes back, whatever clings to the body goes, and the step is 20% quicker.", true, LONG, m -> {
            Spells.cleanse(m.who);
            Healing.apply(m.weaver, m.who, m.who.getMaxHealth() * RESTED);
            Physique.keep(m.who, Attributes.MOVEMENT_SPEED, PAST_ID, RESTED_SPEED, Operation.ADD_MULTIPLIED_TOTAL, true);
        }, m -> Physique.remove(m.who, Attributes.MOVEMENT_SPEED, PAST_ID));
        past("trained", "Trained for this", "Every blow and power is 30% stronger.", true, LONG, m -> {}, null);
        past("survived", "Has survived worse", "Everything does 30% less damage.", true, LONG, m -> {}, null);
    }

    private EternalEdictPast() {}

    static AbilityWheel.Result wovenPast(ServerPlayer player, ServerLevel sl) {
        LivingEntity enemy = Spells.aimEnemy(player, sl, RANGE), friend = enemy == null ? Spells.aimAlly(player, sl, RANGE) : null;
        LivingEntity target = enemy != null ? enemy : friend != null ? friend : player;
        if (MEMORIES.containsKey(target.getUUID()))
            return EternalEdict.refuse(player, target == player ? "You remember something that never was already." : name(target) + " remembers something that never was already.");
        List<Past> fitting = PASTS.values().stream().filter(past -> past.good == (enemy == null)).toList();
        AbilityList list = AbilityList.create("blade_of_fate_past").title(target == player ? "Your past" : "The past of " + name(target)).hint("What never happened");
        for (Past past : fitting) {
            String wrong = past.wrong.apply(target);
            list.row(EternalEdictFx.SMALL + "past_" + past.id, past.name, wrong == null ? ticks(player, target, past) / 20 + " seconds" : wrong)
                    .description(past.words).locked(wrong != null);
        }
        UUID id = target.getUUID();
        list.onPick((p, picks) -> {
            if (!picks.isEmpty()) chosen(p, id, fitting.get(picks.getFirst()));
        }).open(player);
        return AbilityWheel.Result.FREE;                        // paid when it is chosen
    }

    private static void chosen(ServerPlayer player, UUID id, Past past) {
        LivingEntity target = stillThere(player, id);
        if (target == null) return;
        String wrong = past.wrong.apply(target);
        if (MEMORIES.containsKey(id)) wrong = "It remembers something that never was already.";
        else if (past.good != Spells.isFriend(player, target)) wrong = "That does not fit any more.";
        if (wrong != null) EternalEdict.refuse(player, wrong);
        else if (Spells.paySpirituality(player, COST)) remember(player, target, past.id);
    }

    /** Whoever was meant when the list opened, or null, and the player is told. */
    private static @Nullable LivingEntity stillThere(ServerPlayer player, UUID id) {
        if (!(player.level() instanceof ServerLevel sl) || !player.isAlive() || Root.has(player, RootRestriction.ABILITIES)) return null;
        LivingEntity target = id.equals(player.getUUID()) ? player : Connection.find(sl.getServer(), id);
        if (target != null && target.isAlive() && target.level() == sl && target.distanceTo(player) <= REACH) return target;
        EternalEdict.refuse(player, "They are out of your reach.");
        return null;
    }

    /** How long it lasts: longer for a stronger weaver and with threads, shorter on bosses and players. */
    static int ticks(LivingEntity weaver, LivingEntity target, Past past) {
        float longer = EternalEdict.growth(weaver, EternalEdict.WEB_WEAVER) * (past.good ? 1 : EternalEdict.grip(weaver, target));
        if (!past.good && past.id.equals("friend") && (Spells.isBoss(target) || target instanceof Player)) return Math.round(FRIEND_BOSS * Math.min(1, longer * 0.5f));
        return past.good ? Math.round(past.ticks * longer) : Spells.holdLength(target, Math.round(past.ticks * longer));
    }

    /** This share of its health is gone, now and of the greatest it can have. */
    private static void wound(LivingEntity who, float share) {
        float left = who.getHealth() * (1 - share);
        Physique.keep(who, Attributes.MAX_HEALTH, PAST_ID, -share, Operation.ADD_MULTIPLIED_TOTAL, true);
        who.setHealth(Math.max(1, left));
    }

    /** It is sewn in. */
    static @Nullable Memory remember(LivingEntity weaver, LivingEntity target, String id) {
        Past past = PASTS.get(id);
        if (past == null || !canScar(target) || !(target.level() instanceof ServerLevel sl)) return null;
        Memory memory = begins(weaver, target, past, ticks(weaver, target, past), sl);
        EternalEdictFxHighest.pastWoven(sl, weaver, target, past.good);
        if (target instanceof Player player) HudTimer.show(player, PAST, past.good ? past.name : "A false past", memory.ticks, past.good ? RGB : RED);
        if (target != weaver) {
            Spells.tell(target, Component.literal(past.good ? "A past that never was is yours now: " + lower(past.name) + "."
                    : "You remember something that you are not sure ever happened."));
            if (weaver instanceof Player player) HudTimer.show(player, PAST_THEIRS, name(target) + ": " + lower(past.name), memory.ticks, past.good ? RGB : RED);
        }
        return memory;
    }

    private static Memory begins(LivingEntity weaver, LivingEntity target, Past past, int ticks, ServerLevel sl) {
        Memory memory = new Memory(weaver, target, past, ticks);
        MEMORIES.put(target.getUUID(), memory);
        past.begins.accept(memory);
        // the overworld is always there: it ends in time wherever they have gone
        Later.run(sl.getServer().overworld(), ticks, () -> forgotten(memory));
        return memory;
    }

    /** It is gone from their mind, once. */
    private static void forgotten(Memory memory) {
        if (!MEMORIES.remove(memory.who.getUUID(), memory)) return;
        if (memory.past.ends != null) memory.past.ends.accept(memory);
        if (memory.who instanceof Player player) HudTimer.hide(player, PAST);
        if (memory.weaver instanceof Player player && player != memory.who && !memory.past.id.equals(SCAR)) HudTimer.hide(player, PAST_THEIRS);
    }

    // =========================
    // A scar, for a power outside the Pathway
    // =========================

    private static final String SCAR = "scar";

    /**
     * An old wound as deep and as long as the caller says (The Fate Spindle's Scar the Past): 'share' of its health is gone, now and
     * of the greatest it can have. It is a false memory like the others: one for each creature at a time (false: it has one
     * already), and it ends as they do. But it is on no list of pasts, and its look and the weaver's timer are the caller's.
     * onEnd: once, when it is gone, however that came.
     */
    public static boolean scar(LivingEntity weaver, LivingEntity target, float share, int ticks, @Nullable Runnable onEnd) {
        if (!canScar(target) || !(target.level() instanceof ServerLevel sl) || ticks <= 0) return false;
        begins(weaver, target, new Past(SCAR, "An old wound", "", false, ticks, m -> wound(m.who, share), m -> {
            Physique.remove(m.who, Attributes.MAX_HEALTH, PAST_ID);
            if (onEnd != null) onEnd.run();
        }, who -> null), ticks, sl);
        if (target instanceof Player player) {
            HudTimer.show(player, PAST, "An old wound", ticks, RED);
            Spells.tell(player, Component.literal("You remember a wound that you are not sure you ever had."));
        }
        return true;
    }

    /** Whether a false past can be sewn into it now: it is there, and remembers nothing that never was. */
    public static boolean canScar(LivingEntity target) {
        return target.isAlive() && !MEMORIES.containsKey(target.getUUID());
    }

    public static boolean isScarred(LivingEntity one) {
        return remembers(one, SCAR);
    }

    /** The scar closes before its time. Any other false memory stays. */
    public static void unscar(LivingEntity one) {
        if (isScarred(one)) forgotten(MEMORIES.get(one.getUUID()));
    }

    /** What this one falsely remembers (its id), or null. */
    static @Nullable String remembers(LivingEntity one) {
        Memory memory = MEMORIES.get(one.getUUID());
        return memory == null ? null : memory.past.id;
    }

    private static boolean remembers(LivingEntity one, String id) {
        return id.equals(remembers(one));
    }

    private static String name(LivingEntity one) {
        return one.getDisplayName().getString();
    }

    private static String lower(String text) {
        return Character.toLowerCase(text.charAt(0)) + text.substring(1);
    }

    // =========================
    // New fates
    // =========================

    /** What a blow becomes. 'other' is who strikes, or who is struck (null: nobody, a fall or fire). */
    @FunctionalInterface
    interface Blow {
        float of(Living me, @Nullable LivingEntity other, float amount);
    }

    private record Body(Holder<Attribute> attribute, double amount, Operation operation) {}

    /** One future that can be drawn: a gift, a price, and what they come to. */
    static final class NewFate {
        final String id, name, gift, price;
        private final List<Body> body = new ArrayList<>();
        private Blow dealt = (me, to, amount) -> amount, taken = (me, by, amount) -> amount;
        private float misses;
        private Consumer<Living> second = me -> {};

        private NewFate(String id, String name, String gift, String price) {
            this.id = id;
            this.name = name;
            this.gift = gift;
            this.price = price;
        }

        /** Their body is changed by this share of what it is (0.4: 40% more). */
        NewFate body(Holder<Attribute> attribute, double share) { body.add(new Body(attribute, share, Operation.ADD_MULTIPLIED_TOTAL)); return this; }
        NewFate add(Holder<Attribute> attribute, double amount) { body.add(new Body(attribute, amount, Operation.ADD_VALUE)); return this; }
        NewFate dealt(Blow blow) { dealt = blow; return this; }
        NewFate taken(Blow blow) { taken = blow; return this; }
        /** This share of the blows and shots at them passes through. */
        NewFate misses(float share) { misses = share; return this; }
        NewFate everySecond(Consumer<Living> beat) { second = beat; return this; }
    }

    /** Someone who lives a new fate. */
    static final class Living {
        final LivingEntity who;
        final NewFate fate;
        /** Told once when it is over, however that came about; or null. */
        final @Nullable Runnable over;
        int seconds;

        Living(LivingEntity who, NewFate fate, @Nullable Runnable over) {
            this.who = who;
            this.fate = fate;
            this.over = over;
        }

        ServerLevel level() { return (ServerLevel) who.level(); }

        /** Enemies that fight, not every cow. */
        List<LivingEntity> foes(double radius) {
            List<LivingEntity> all = Spells.enemiesAround(who, level(), who.position(), radius);
            all.removeIf(one -> !(one instanceof Enemy || one instanceof Player || one instanceof Mob mob && mob.getTarget() == who) || !Spells.canBeChosen(who, one));
            return all;
        }

        boolean friendNear() {
            return Spells.alliesAround(who, level(), who.position(), NEAR).stream().anyMatch(one -> one != who && one.isAlive());
        }

        boolean night() { return level().isDarkOutside() || Nocturnality.isForcedNight(who); }

        boolean sun() { return Spells.inDaylight(level(), who.blockPosition()); }
    }

    private record Drawn(List<String> fates, long until) {}

    private static final Map<String, NewFate> FATES = new LinkedHashMap<>();
    private static final Map<UUID, Living> LIVING = new HashMap<>();
    /** What was drawn, for whom, stays drawn until one is taken: neither closing the list nor looking at someone else shuffles it. */
    private static final PlayerMap<Map<UUID, Drawn>> DRAWN = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    static NewFate fate(String id, String name, String gift, String price) {
        NewFate fate = new NewFate(id, name, gift, price);
        FATES.put(id, fate);
        return fate;
    }

    static {
        fate("duelist", "The Duelist", "You do 40% more damage while exactly one enemy is within 12 blocks.", "You do 25% less while there are three or more.")
                .dealt((me, to, amount) -> {
                    int foes = me.foes(12).size();
                    return amount * (foes == 1 ? 1.4f : foes >= 3 ? 0.75f : 1);
                });
        fate("hermit", "The Hermit", "With no friend within 16 blocks you heal 3 health a second and take 25% less damage.", "With one near you, you do 30% less damage.")
                .everySecond(me -> {
                    if (!me.friendNear()) Healing.apply(me.who, 3);
                })
                .dealt((me, to, amount) -> me.friendNear() ? amount * 0.7f : amount)
                .taken((me, by, amount) -> me.friendNear() ? amount : amount * 0.75f);
        fate("martyr", "The Martyr", "Your friends within 16 blocks take 40% less damage.", "Half of what they are spared hurts you. It never takes your last heart.");
        fate("gambler", "The Gambler", "Half of your blows do double damage.", "The other half do only half, and every fourth blow on you does double.")
                .dealt((me, to, amount) -> amount * (me.who.getRandom().nextBoolean() ? 2 : 0.5f))
                .taken((me, by, amount) -> by != null && me.who.getRandom().nextInt(4) == 0 ? amount * 2 : amount);
        fate("giant", "The Giant", "You are half again as big, with 40% more health, and do 25% more damage.", "You are 25% slower.")
                .body(Attributes.SCALE, 0.5).body(Attributes.MAX_HEALTH, 0.4).body(Attributes.MOVEMENT_SPEED, -0.25).add(Attributes.STEP_HEIGHT, 0.5)
                .dealt((me, to, amount) -> amount * 1.25f);
        fate("ghost", "The Ghost", "40% of all blows and shots pass through you.", "You have 30% less health.")
                .body(Attributes.MAX_HEALTH, -0.3).misses(0.4f);
        fate("hunter", "The Hunter", "You are 30% faster, see every enemy within 32 blocks through walls, and do 25% more damage to those below half health.", "You take 20% more damage.")
                .body(Attributes.MOVEMENT_SPEED, 0.3)
                .everySecond(me -> {
                    if (me.who instanceof ServerPlayer player) for (LivingEntity one : me.foes(32)) EntitySight.show(player, one, 30);
                })
                .dealt((me, to, amount) -> to != null && to.getHealth() < to.getMaxHealth() / 2 ? amount * 1.25f : amount)
                .taken((me, by, amount) -> amount * 1.2f);
        fate("king", "The King", "Your friends within 16 blocks do 25% more damage, and while one is there you take 25% less.", "Every enemy within 24 blocks that is no boss comes for you first.")
                .taken((me, by, amount) -> me.friendNear() ? amount * 0.75f : amount)
                .everySecond(me -> {
                    if (me.seconds % 4 == 0) for (LivingEntity one : me.foes(24)) if (!Spells.isBoss(one)) Taunt.apply(one, me.who, 100);
                });
        fate("beggar", "The Beggar", "Each blow you land heals you by 15% of it, 15 at most, and takes one blessing from whom you strike.", "You do 25% less damage.")
                .dealt(EternalEdictPast::begs);
        fate("storm", "The Storm", "Every 4 seconds lightning strikes the nearest enemy within 16 blocks for 50.", "Each bolt takes 4 health from you too, but never your last two hearts.")
                .everySecond(EternalEdictPast::storms);
        fate("mountain", "The Mountain", "You take half damage and nothing pushes you.", "You are 40% slower and cannot jump.")
                .body(Attributes.MOVEMENT_SPEED, -0.4).body(Attributes.JUMP_STRENGTH, -1).add(Attributes.STEP_HEIGHT, 0.5).add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .taken((me, by, amount) -> amount * 0.5f);
        fate("moon", "The Moon", "At night you do 40% more damage and heal 3 health a second.", "In the sun you do 20% less damage and take 25% more.")
                .everySecond(me -> {
                    if (me.night()) Healing.apply(me.who, 3);
                })
                .dealt((me, to, amount) -> amount * (me.night() ? 1.4f : me.sun() ? 0.8f : 1))
                .taken((me, by, amount) -> me.sun() && !me.night() ? amount * 1.25f : amount);
    }

    private static float begs(Living me, @Nullable LivingEntity from, float amount) {
        amount *= 0.75f;
        Healing.apply(me.who, Math.min(15, amount * 0.15f));
        if (from == null) return amount;
        for (MobEffectInstance blessing : List.copyOf(from.getActiveEffects())) {
            if (!blessing.getEffect().value().isBeneficial() || !from.removeEffect(blessing.getEffect())) continue;
            // one without an end (a spider's, a passive's) is not theirs for ever
            me.who.addEffect(blessing.isInfiniteDuration() ? new MobEffectInstance(blessing.getEffect(), FATE_TICKS, blessing.getAmplifier()) : new MobEffectInstance(blessing));
            break;
        }
        return amount;
    }

    private static void storms(Living me) {
        if (me.seconds % 4 != 0) return;
        ServerLevel sl = me.level();
        List<LivingEntity> foes = me.foes(NEAR);
        foes.removeIf(one -> !Spells.clearLine(me.who, sl, me.who.getEyePosition(), one.getEyePosition()));
        LivingEntity nearest = Spells.nearest(foes, me.who);
        if (nearest == null) return;
        SpellFx.bolt(sl, nearest.position());
        Spells.strike(me.who, nearest, 50 * EternalEdict.growth(me.who, EternalEdict.WEB_WEAVER));
        hurtSelf(me.who, 4, 4);
    }

    /** A price in blood that leaves this much at least. */
    private static void hurtSelf(LivingEntity who, float amount, float left) {
        float now = who.getHealth();
        if (now > left) who.setHealth(Math.max(left, now - amount));
    }

    // =========================
    // A New Fate
    // =========================

    static AbilityWheel.Result aNewFate(ServerPlayer player, ServerLevel sl) {
        LivingEntity friend = Spells.aimAlly(player, sl, RANGE), target = friend == null ? player : friend;
        List<NewFate> drawn = draw(player, target, sl);
        String now = lives(target);
        AbilityList list = AbilityList.create("blade_of_fate_new_fate").title(target == player ? "Three futures" : "Three futures for " + name(target))
                .hint(now == null ? "Each lasts 3 minutes. Closing costs nothing" : "In place of " + FATES.get(now).name);
        for (NewFate fate : drawn) list.row(EternalEdictFx.SMALL + "fate_" + fate.id, fate.name, "a gift and a price").description("Gift: " + fate.gift + " Price: " + fate.price);
        UUID id = target.getUUID();
        list.onPick((p, picks) -> {
            if (picks.isEmpty()) return;
            LivingEntity one = stillThere(p, id);
            if (one == null || !Spells.isFriend(p, one) || !Spells.paySpirituality(p, FATE_COST)) return;
            taken(p, id);
            take(one, drawn.get(picks.getFirst()).id);
            if (one != p) Spells.tell(one, Component.literal(name(p) + " chose a new fate for you."));
        }).open(player);
        EternalEdictFxHighest.threeFates(sl, player);
        return AbilityWheel.Result.FREE;                        // paid when one is taken
    }

    /** Three different ones, the same three until one is taken or their time would have been over. Never the one they live. */
    static List<NewFate> draw(ServerPlayer player, LivingEntity target, ServerLevel sl) {
        Map<UUID, Drawn> mine = DRAWN.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
        mine.values().removeIf(old -> old.until <= sl.getGameTime());
        Drawn before = mine.get(target.getUUID());
        String now = lives(target);
        if (before != null && !before.fates.contains(String.valueOf(now)))
            return before.fates.stream().map(FATES::get).toList();
        List<NewFate> all = new ArrayList<>(FATES.values());
        all.removeIf(fate -> fate.id.equals(now));
        RandomSource random = player.getRandom();
        List<NewFate> drawn = new ArrayList<>();
        while (drawn.size() < DRAWS && !all.isEmpty()) drawn.add(all.remove(random.nextInt(all.size())));
        mine.put(target.getUUID(), new Drawn(drawn.stream().map(fate -> fate.id).toList(), sl.getGameTime() + FATE_TICKS));
        return drawn;
    }

    /** One of the three drawn for that one was taken: the next time others are drawn. */
    static void taken(ServerPlayer player, UUID target) {
        Map<UUID, Drawn> mine = DRAWN.get(player);
        if (mine != null) mine.remove(target);
    }

    /** This one lives that fate from now on. An older one ends. */
    static void take(LivingEntity who, String id) {
        take(who, id, FATE_TICKS, true, null);
    }

    /**
     * The same for so long. looks: the cards of the Pathway show it (whoever draws it in their own way says no). over: told
     * once when it ends, by time, death or another fate. Null: nothing happened.
     */
    static @Nullable Living take(LivingEntity who, String id, int ticks, boolean looks, @Nullable Runnable over) {
        NewFate fate = FATES.get(id);
        if (fate == null || ticks <= 0 || !who.isAlive() || !(who.level() instanceof ServerLevel sl)) return null;
        endFate(who);
        Living living = new Living(who, fate, over);
        LIVING.put(who.getUUID(), living);
        float share = who.getHealth() / who.getMaxHealth();
        for (Body body : fate.body) Physique.keep(who, body.attribute, FATE_ID, body.amount, body.operation, true);
        if (who.getMaxHealth() * share > who.getHealth()) who.setHealth(who.getMaxHealth() * share);       // the giant's new health is not empty
        who.refreshDimensions();
        if (looks) EternalEdictFxHighest.fateTaken(sl, who, ticks);
        if (who instanceof Player player) {
            HudTimer.show(player, FATE, fate.name, ticks, RGB);
            Spells.tell(player, Component.literal(fate.name + ". " + fate.gift + " " + fate.price));
        }
        Later.repeat(sl.getServer().overworld(), 20, ticks, tick -> {
            if (LIVING.get(who.getUUID()) != living || !who.isAlive() || who.isRemoved()) return false;
            living.seconds++;
            fate.second.accept(living);
            return true;
        }, () -> endOnly(living));
        return living;
    }

    /** Only this one ends, if it is still the one that is lived. */
    static void endOnly(Living living) {
        if (isLived(living)) endFate(living.who);
    }

    static boolean isLived(Living living) {
        return LIVING.get(living.who.getUUID()) == living;
    }

    /** The fate this one lives now (its id), or null. */
    static @Nullable String lives(LivingEntity who) {
        Living living = LIVING.get(who.getUUID());
        return living == null ? null : living.fate.id;
    }

    /** Their own fate again. */
    static void endFate(LivingEntity who) {
        Living living = LIVING.remove(who.getUUID());
        if (living == null) return;
        for (Body body : living.fate.body) Physique.remove(living.who, body.attribute, FATE_ID);
        if (living.who.getHealth() > living.who.getMaxHealth()) living.who.setHealth(living.who.getMaxHealth());
        living.who.refreshDimensions();
        if (who instanceof Player player) HudTimer.hide(player, FATE);
        if (living.over != null) living.over.run();
    }

    static List<String> allFates() { return List.copyOf(FATES.keySet()); }
    static List<Past> allPasts() { return List.copyOf(PASTS.values()); }
    static NewFate fateNamed(String id) { return FATES.get(id); }

    // =========================
    // Events
    // =========================

    static void tick(ServerPlayer player, ServerLevel sl) {}

    /** True stops the blow: a friend that never was does not strike you, and some of it passes through a ghost. */
    static boolean attacked(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (!MEMORIES.isEmpty() && event.getSource().getEntity() instanceof LivingEntity attacker) {
            Memory memory = MEMORIES.get(attacker.getUUID());
            if (memory != null && memory.past.id.equals("friend") && memory.weaver.getUUID().equals(victim.getUUID())) return true;
        }
        Living living = LIVING.isEmpty() ? null : LIVING.get(victim.getUUID());
        return living != null && living.fate.misses > 0 && Dodge.catchable(event.getSource()) && !Spells.isPiercing(victim)
                && Leaning.comes(victim.getRandom(), living.fate.misses, victim, event.getSource().getEntity());
    }

    static void hurt(LivingHurtEvent event) {
        if (MEMORIES.isEmpty() && LIVING.isEmpty() || event.getAmount() <= 0) return;
        LivingEntity victim = event.getEntity(), attacker = event.getSource().getEntity() instanceof LivingEntity one && one != victim ? one : null;
        float amount = event.getAmount();
        if (attacker != null) {
            Memory memory = MEMORIES.get(attacker.getUUID());
            if (memory != null && memory.past.id.equals("trained")) amount *= TRAINED;
            if (memory != null && memory.past.id.equals("feared") && memory.weaver.getUUID().equals(victim.getUUID())) amount *= FEARED_WEAKER;
            Memory friend = MEMORIES.get(victim.getUUID());
            if (friend != null && friend.past.id.equals("friend") && !friend.serves && friend.weaver.getUUID().equals(attacker.getUUID())) forgotten(friend);
            Living living = LIVING.get(attacker.getUUID());
            if (living != null) amount = living.fate.dealt.of(living, victim, amount);
            if (near(attacker, "king") != null) amount *= 1.25f;
        }
        if (remembers(victim, "survived")) amount *= SURVIVED;
        Living living = LIVING.get(victim.getUUID());
        if (living != null) amount = living.fate.taken.of(living, attacker, amount);
        Living martyr = near(victim, "martyr");
        if (martyr != null) {
            float spared = amount * 0.4f;
            amount -= spared;
            hurtSelf(martyr.who, spared / 2, 2);
        }
        event.setAmount(amount);
    }

    /** Someone near who lives that fate and counts this one as a friend, or null. */
    private static @Nullable Living near(LivingEntity one, String fate) {
        for (Living living : LIVING.values())
            if (living.who != one && living.fate.id.equals(fate) && living.who.isAlive() && living.who.level() == one.level()
                    && living.who.distanceTo(one) <= NEAR && Spells.isFriend(living.who, one)) return living;
        return null;
    }

    static void clearState(Player player) {
        Memory memory = MEMORIES.get(player.getUUID());
        if (memory != null) forgotten(memory);
        endFate(player);
        DRAWN.remove(player);
        HudTimer.hide(player, PAST_THEIRS);
    }

    /** The timers that end these stop with the server, and in single player the next world would still know them. */
    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class PastEvents {

        private PastEvents() {}

        @SubscribeEvent
        public static void onPastServerStops(ServerStoppingEvent event) {
            for (Memory memory : List.copyOf(MEMORIES.values())) forgotten(memory);
            for (Living living : List.copyOf(LIVING.values())) endFate(living.who);
        }
    }

    /** For tests: a creature is itself again. */
    static void release(LivingEntity one) {
        Memory memory = MEMORIES.get(one.getUUID());
        if (memory != null) forgotten(memory);
        endFate(one);
    }
}
