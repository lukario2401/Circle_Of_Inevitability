package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.DeedBans;
import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ItemWorth;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AttackTempo;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Key 6, Bestow: a state of mind for somebody within 32 blocks. It takes no gift, and nobody asked them. One more, once, in a static block (it
 * wears the model "mask_<id>" if there is one, and its icon is "bestow_<id>"):
 *
 *   Moods.add("joy", "Joy", "It dances.").begins(m -> ...).every(m -> ...).ends(m -> ...);      // every(...): twice a second
 */
public final class Moods {

    static final double REACH = 32;
    static final int LASTS = 200, PLAYER = 80, BOSS = 60, EVERY = 10;
    static final float WAKES = 10;
    private static final String LAST = "black_emperor_last_mood";

    @FunctionalInterface public interface Step { void run(Mooded m); }

    public static final class Mood {
        final String id, name, description;
        private Step begins = m -> {}, every = m -> {}, ends = m -> {};

        private Mood(String id, String name, String description) {
            this.id = id;
            this.name = name;
            this.description = description;
        }

        public Mood begins(Step what) { begins = what; return this; }
        public Mood every(Step what) { every = what; return this; }
        public Mood ends(Step what) { ends = what; return this; }
    }

    public static final class Mooded {
        public final LivingEntity who, by;
        public final ServerLevel sl;
        final Mood mood;
        final long until;
        int blows, casts;

        private Mooded(LivingEntity who, LivingEntity by, ServerLevel sl, Mood mood, long until) {
            this.who = who;
            this.by = by;
            this.sl = sl;
            this.mood = mood;
            this.until = until;
        }

        public int ticksLeft() { return (int) Math.max(0, until - sl.getGameTime()); }
    }

    private static final List<Mood> ALL = new ArrayList<>();

    static List<Mood> all() { return List.copyOf(ALL); }
    private static final Map<UUID, Mooded> ACTIVE = new HashMap<>();

    public static Mood add(String id, String name, String description) {
        Mood mood = new Mood(id, name, description);
        ALL.add(mood);
        return mood;
    }

    static final Mood MONEY = add("money", "Money", "Nothing else matters any more. It runs to whatever valuable thing is nearest, and fights whoever carries more than it does.")
            .every(Moods::wantsMoney);
    static final Mood IMPATIENCE = add("impatience", "Impatience", "It cannot wait. Every cast breaks off before it is ready, and every second blow misses.")
            .every(m -> { if (Intentions.preparing(m.who, m.sl) != null || Deeds.isDoing(m.who, Deeds.DRAWS)) Intentions.breakOff(m.who, m.sl, 0); });
    static final Mood DESPAIR = add("despair", "Despair", "What for? It sits down and does not fight. One blow of more than 10 wakes it up.")
            .begins(m -> {
                Intentions.breakOff(m.who, m.sl, 0);
                Root.applyOwned(m.who, "black_emperor_despair", m.ticksLeft(), EnumSet.allOf(RootRestriction.class));
                Rank.Seats.down(m.who, m.who.yBodyRot, m.sl, m.ticksLeft(), .05);
            })
            .every(m -> { if (m.who instanceof Mob mob && mob.getTarget() != null) LoseTrack.forget(mob, mob.getTarget()); })
            .ends(m -> {
                Root.removeOwned(m.who, "black_emperor_despair");
                Rank.Seats.up(m.who);
            });
    static final Mood SLOTH = add("sloth", "Sloth", "Everything it does takes twice as long.")
            .begins(m -> {
                Tempo.apply(m.who, "black_emperor_sloth", .5, m.ticksLeft());
                AttackTempo.apply(m.who, "black_emperor_sloth", .5, m.ticksLeft());
            })
            .ends(m -> {
                Tempo.remove(m.who, "black_emperor_sloth");
                AttackTempo.remove(m.who, "black_emperor_sloth");
            });

    private Moods() {}

    static void init() {}

    // ---------- the ability ----------

    private static @Nullable Mood chosen(Player player) {
        String id = player.getPersistentData().getStringOr(LAST, "");
        for (Mood mood : ALL) if (mood.id.equals(id)) return mood;
        return null;
    }

    static String chosenName(Player player) {
        Mood mood = chosen(player);
        return mood == null ? "none yet" : mood.name;
    }

    /** Picked in the wheel: which one. */
    static void open(ServerPlayer player) {
        AbilityList list = AbilityList.create("black_emperor_moods").title("Bestow").hint("The key grants the one you pick");
        for (Mood mood : ALL) list.row(BlackEmperorPathway.icon("bestow_" + mood.id), mood.name, "").description(mood.description).marked(mood == chosen(player));
        list.onPick((who, picks) -> {
            Mood mood = ALL.get(picks.getFirst());
            who.getPersistentData().putString(LAST, mood.id);
            who.sendOverlayMessage(Component.literal("Bestow: " + mood.name));
        }).open(player);
    }

    static AbilityWheel.Result bestow(ServerPlayer player, ServerLevel sl) {
        Mood mood = chosen(player);
        if (mood == null) {
            open(player);
            return AbilityWheel.Result.FREE;
        }
        LivingEntity target = Spells.aimEnemy(player, sl, REACH);
        if (target == null) return BlackEmperorPathway.refuse(player, "There is nobody to grant it to.");
        if (OnGuard.against(target, "bestow_" + mood.id)) return OnGuard.refuse(player, target);
        begin(player, target, mood, sl);
        return AbilityWheel.Result.DONE;
    }

    static void begin(LivingEntity by, LivingEntity target, Mood mood, ServerLevel sl) {
        end(target);
        int ticks = target instanceof Player ? PLAYER : Spells.isBoss(target) ? BOSS : LASTS;
        Mooded m = new Mooded(target, by, sl, mood, sl.getGameTime() + ticks);
        ACTIVE.put(target.getUUID(), m);
        OnGuard.fooled(target, "bestow_" + mood.id, ticks);
        if (BlackEmperorModels.entry("mask_" + mood.id) != null) BlackEmperorFx.on(sl, BlackEmperorFx.still("mask_" + mood.id, 0, ticks), target, .25, by);
        Spells.sound(sl, target.position(), SoundEvents.ENCHANTMENT_TABLE_USE, 1f, .6f);
        mood.begins.run(m);
    }

    static @Nullable Mooded of(LivingEntity who) {
        Mooded m = ACTIVE.isEmpty() ? null : ACTIVE.get(who.getUUID());
        return m != null && m.ticksLeft() > 0 ? m : null;
    }

    static boolean is(LivingEntity who, Mood mood) {
        Mooded m = of(who);
        return m != null && m.mood == mood;
    }

    private static void end(LivingEntity who) {
        Mooded m = ACTIVE.remove(who.getUUID());
        if (m != null) m.mood.ends.run(m);
    }

    // ---------- what listens ----------

    /** An impatient one misses with every second blow, and a player's every second ability comes to nothing. True: it is lost. */
    static boolean misses(LivingEntity who, boolean blow) {
        Mooded m = of(who);
        if (m == null || m.mood != IMPATIENCE) return false;
        return (blow ? ++m.blows : ++m.casts) % 2 == 0;
    }

    /** A hard blow, and there is something to live for again. */
    static void took(LivingEntity who, float amount) {
        if (amount > WAKES && is(who, DESPAIR)) end(who);
    }

    private static double carries(LivingEntity who) { return ItemWorth.worth(who.getMainHandItem()) + ItemWorth.worth(who.getOffhandItem()); }

    private static void wantsMoney(Mooded m) {
        ItemEntity thing = Spells.nearest(m.sl.getEntitiesOfClass(ItemEntity.class, m.who.getBoundingBox().inflate(24), one -> ItemWorth.worth(one.getItem()) >= Briber.SOMETHING), m.who.position());
        LivingEntity richer = null;
        double most = carries(m.who);
        for (LivingEntity one : m.sl.getEntitiesOfClass(LivingEntity.class, m.who.getBoundingBox().inflate(16), one -> one != m.who && one != m.by && one.isAlive() && !one.isSpectator()))
            if (carries(one) > most) {
                most = carries(one);
                richer = one;
            }
        if (m.who instanceof Mob mob) {
            if (thing == null && richer != null) {
                Taunt.apply(mob, richer, EVERY * 2);
                return;
            }
            if (mob.getTarget() != null) LoseTrack.forget(mob, mob.getTarget());
            if (!mob.isWithinMeleeAttackRange(m.by)) DeedBans.forbid(mob, Deeds.ABILITY, EVERY + 2);
            if (thing == null) return;
            if (thing.distanceToSqr(mob) > 2.5) mob.getNavigation().moveTo(thing, 1.4);
            else if (ItemWorth.worth(thing.getItem()) > carries(mob)) {
                mob.spawnAtLocation(m.sl, mob.getMainHandItem().copyAndClear());
                mob.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, thing.getItem().copy());
                mob.setGuaranteedDrop(net.minecraft.world.entity.EquipmentSlot.MAINHAND);
                thing.discard();
            }
            return;
        }
        // a player's feet go there by themselves, and their hands are not free for anybody who has less
        if (thing != null) Spells.pull(m.who, thing.position(), .5, 0);
        Root.applyOwned(m.who, "black_emperor_money", EVERY + 2, EnumSet.of(RootRestriction.ATTACK, RootRestriction.ABILITIES));
    }

    // ---------- time ----------

    static void tick() {
        if (ACTIVE.isEmpty()) return;
        for (Mooded m : List.copyOf(ACTIVE.values())) {
            if (!m.who.isAlive() || m.who.level() != m.sl || m.ticksLeft() <= 0) end(m.who);
            else if (m.ticksLeft() % EVERY == 0) m.mood.every.run(m);
        }
    }

    static void forget(LivingEntity who) { end(who); }

    static void stops() { ACTIVE.clear(); }
}
