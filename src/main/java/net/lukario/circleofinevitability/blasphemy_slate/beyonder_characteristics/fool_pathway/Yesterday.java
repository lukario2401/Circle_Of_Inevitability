package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Borrow from Yesterday: the you of yesterday stands behind you and lends you a second life, so many times a Minecraft day. At Sequence 0 the you of tomorrow does too, and tomorrow you have less. */
final class Yesterday {

    static final int TICKS = 600, DAY = 24000;
    static final double FRIEND = 16;
    static final float MORE = .3f, TOMORROW_LESS = .1f;
    private static final String CHOSEN = "borrow_from_yesterday", DAY_KEPT = "fool_yesterday_day", TIMES = "fool_yesterday_times", USED = "fool_used_today", FREE = "fool_used_free", LESS = "fool_less_on";
    private static final Identifier LIFE = Physique.id("fool_yesterday"), LESS_LIFE = Physique.id("fool_tomorrow_less");

    /** Whoever has borrowed, and how much more they strike with. */
    private static final Until BORROWS = new Until(), TWICE = new Until();
    private static final Map<UUID, Float> HAD = new HashMap<>();

    static { Casts.addListener((caster, sl, cast) -> { if (caster instanceof ServerPlayer player && cast.entry() != null && FoolPathway.isFool(player, 3)) used(player, cast.entry().key()); }); }

    private Yesterday() {}

    static void init() {}

    static boolean is(@Nullable LivingEntity who) { return BORROWS.is(who); }

    // ---------- so many times a day ----------

    static int most(LivingEntity you) { return FoolGrowth.YESTERDAYS.intAt(FoolPathway.sequenceOf(you)); }

    private static long day(LivingEntity who) { return who.level().getServer().overworld().getGameTime() / DAY; }

    /** What belongs to this day, empty again every morning. */
    private static CompoundTag today(ServerPlayer player) {
        CompoundTag kept = Kept.of(player);
        if (kept.getLongOr(DAY_KEPT, -1) != day(player)) {
            kept.putLong(DAY_KEPT, day(player));
            kept.remove(TIMES);
            kept.remove(USED);
        }
        return kept;
    }

    static int left(ServerPlayer player) { return Math.max(0, most(player) - today(player).getIntOr(TIMES, 0)); }

    static String lacks(ServerPlayer player) { return left(player) > 0 ? "" : "Yesterday has nothing left for you until tomorrow"; }

    /** From Sequence 1 on: the next ability you have already used today is free. */
    static boolean free(Player player, String id) {
        return player instanceof ServerPlayer one && Kept.of(one).getBooleanOr(FREE, false) && !id.equals(CHOSEN) && List.of(today(one).getStringOr(USED, "").split(";")).contains(id);
    }

    private static void used(ServerPlayer player, String id) {
        if (free(player, id)) Kept.of(player).remove(FREE);
        CompoundTag today = today(player);
        String all = today.getStringOr(USED, "");
        if (!List.of(all.split(";")).contains(id)) today.putString(USED, all + ";" + id);
    }

    // ---------- borrowing ----------

    static void choose(ServerPlayer player) {
        boolean god = FoolPathway.sequenceOf(player) == 0, tomorrow = Kept.chosen(player, CHOSEN, "").equals("tomorrow");
        AbilityList.create("fool_borrows").title("From when?").hint(left(player) + " times left today. Look at a friend, and they borrow from their own")
                .row(FoolPathway.icon("borrow_from_yesterday"), "From yesterday", "").description("Your full health once more on top, 30% more damage, and nothing bad sticks to you.").marked(!tomorrow)
                .row(FoolPathway.icon("borrow_from_tomorrow"), "From tomorrow as well", god ? "" : "Sequence 0").description("Twice as much of everything. But tomorrow you will have a tenth less health, and do a tenth less.").locked(!god).marked(tomorrow && god)
                .onPick((you, picks) -> {
                    if (picks.isEmpty() || picks.getFirst() < 0) return;
                    Kept.choose(you, CHOSEN, picks.getFirst() == 1 ? "tomorrow" : "yesterday");
                    FoolPathway.fire(you, CHOSEN);
                }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = FoolPathway.sequenceOf(player);
        LivingEntity friend = sequence <= 2 ? Spells.aimAlly(player, sl, FRIEND) : null;
        LivingEntity who = friend == null ? player : friend;
        boolean tomorrow = who == player && sequence == 0 && Kept.chosen(player, CHOSEN, "").equals("tomorrow");
        borrows(player, who, sl, tomorrow);
        CompoundTag today = today(player);
        today.putInt(TIMES, today.getIntOr(TIMES, 0) + 1);
        if (sequence <= 1) today.putBoolean(FREE, true);
        if (tomorrow) today.putLong(LESS, day(player) + 1);
        player.sendOverlayMessage(Component.literal(left(player) == 1 ? "Once more today" : left(player) + " times more today"));
        return AbilityWheel.Result.DONE;
    }

    static void borrows(LivingEntity you, LivingEntity who, ServerLevel sl, boolean tomorrow) {
        int ticks = FoolPathway.grownTime(you, 3, TICKS);
        HistoryFx.yesterday(Eyes.all(sl), who, ticks + HistoryFx.BORROWED, FoolPathway.tag("yesterday", who));
        if (tomorrow) HistoryFx.tomorrow(Eyes.all(sl), who, ticks + HistoryFx.BORROWED, FoolPathway.tag("yesterday", who));
        Later.run(sl, HistoryFx.BORROWED, () -> {
            if (!who.isAlive() || who.level() != sl) return;
            float life = who.getMaxHealth() * (tomorrow ? 2 : 1);
            HAD.putIfAbsent(who.getUUID(), who.getAbsorptionAmount());
            BORROWS.set(who, ticks);
            if (tomorrow) TWICE.set(who, ticks);
            Physique.keep(who, Attributes.MAX_ABSORPTION, LIFE, life, AttributeModifier.Operation.ADD_VALUE, true);
            who.setAbsorptionAmount(Math.max(who.getAbsorptionAmount(), life));
            clean(who);
            Later.repeat(sl, 10, ticks, tick -> {
                if (!is(who) || !who.isAlive()) return false;
                clean(who);
                return true;
            }, () -> { if (!is(who)) ends(who); });
        });
    }

    /** Nothing bad sticks to you. */
    private static void clean(LivingEntity who) {
        Spells.cleanse(who);
        for (var bad : Spells.harmfulEffects(who)) who.removeEffect(bad.getEffect());
        Misfortune.clear(who);
        who.clearFire();
        who.setTicksFrozen(0);
    }

    static boolean refuses(LivingEntity who, MobEffectInstance effect) { return is(who) && effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL; }

    static void ends(LivingEntity who) {
        BORROWS.end(who.getUUID());
        TWICE.end(who.getUUID());
        Float had = HAD.remove(who.getUUID());
        if (had == null) return;
        who.setAbsorptionAmount(Math.min(who.getAbsorptionAmount(), had));
        Physique.remove(who, Attributes.MAX_ABSORPTION, LIFE);
        if (who.level() instanceof ServerLevel sl) HistoryFx.givenBack(Eyes.all(sl), who, FoolPathway.tag("yesterday", who));
    }

    // ---------- what it is good for ----------

    static float strikes(LivingEntity who) {
        float times = BORROWS.is(who) ? 1 + MORE * (TWICE.is(who) ? 2 : 1) : 1;
        return who instanceof ServerPlayer player && isLess(player) ? times * (1 - TOMORROW_LESS) : times;
    }

    /** It is tomorrow, and you have already spent a tenth of it. */
    static boolean isLess(ServerPlayer player) { return Kept.of(player).getLongOr(LESS, -1) == day(player); }

    static void tick(ServerPlayer player) {
        if (player.tickCount % 20 == 0 && (isLess(player) || Physique.has(player, Attributes.MAX_HEALTH, LESS_LIFE))) Physique.keep(player, Attributes.MAX_HEALTH, LESS_LIFE, -TOMORROW_LESS, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, isLess(player));
    }

    static void forget(LivingEntity who) { ends(who); }

    static void stops() {
        BORROWS.clear();
        TWICE.clear();
        HAD.clear();
    }
}
