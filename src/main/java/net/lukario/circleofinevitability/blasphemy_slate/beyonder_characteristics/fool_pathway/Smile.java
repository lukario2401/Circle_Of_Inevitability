package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Smile: for four seconds nothing hurts you, and then you get the bill. */
final class Smile {

    static final int TICKS = 80, REST = 200, LATER = 600;
    static final double BESIDE = 4, PUPPET = 16;

    private static final class Show {
        final LivingEntity you;
        final ServerLevel sl;
        final long until;
        float bill;
        boolean halved;
        @Nullable LivingEntity last;
        Show(LivingEntity you, ServerLevel sl, int ticks) { this.you = you; this.sl = sl; until = sl.getGameTime() + ticks; }
    }

    private static final Map<UUID, Show> SHOWS = new HashMap<>();
    private static final Until RESTS = new Until();
    /** The bill itself is not smiled away, and no paper takes it. */
    static boolean billing;

    private Smile() {}

    static void init() {}

    static @Nullable String waits(ServerPlayer player) { return RESTS.is(player) ? "Your face needs " + (RESTS.left(player) / 20 + 1) + " seconds of rest" : null; }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        FoolDeeds.smiles(player);
        smiles(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static void smiles(LivingEntity you, ServerLevel sl) {
        int ticks = FoolPathway.grownTime(you, 8, TICKS);
        SHOWS.put(you.getUUID(), new Show(you, sl, ticks));
        RESTS.set(you, ticks + REST);
        FoolingFx.smiles(Eyes.all(sl), you, ticks, FoolPathway.tag("smile", you));
    }

    /** Whose show this one is part of: their own, or that of a friend beside them (Sequence 2). */
    private static @Nullable Show showOf(LivingEntity who) {
        if (SHOWS.isEmpty()) return null;
        Show own = SHOWS.get(who.getUUID());
        if (own != null) return own;
        for (Show show : SHOWS.values()) if (show.sl == who.level() && show.you.distanceTo(who) <= BESIDE && Spells.isFriend(show.you, who) && FoolPathway.sequenceOf(show.you) <= 2) return show;
        return null;
    }

    static boolean smiles(LivingEntity who) { return showOf(who) != null; }

    /** What would have hurt: it is written on the bill. True: it did not. */
    static boolean takes(LivingEntity victim, DamageSource source, float amount) {
        if (billing || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        Show show = showOf(victim);
        if (show == null) return false;
        show.bill += amount;
        FoolingFx.smileTakes(Eyes.all(show.sl), victim, source.getSourcePosition() == null ? victim.getEyePosition() : source.getSourcePosition());
        if (source.getEntity() instanceof LivingEntity attacker && attacker != show.you) {
            show.last = attacker;
            if (Spells.isEnemy(show.you, attacker)) FiveEyes.fallsFor(show.you, attacker, "smile");
        }
        if (show.you instanceof ServerPlayer player) {
            double part = show.bill * FoolGrowth.BILL.at(FoolPathway.sequenceOf(player)) / player.getMaxHealth();
            if (part > 0) FoolHud.bill(player, part);
        }
        return true;
    }

    /** Your Reveal hit somebody before the show was over: they pay half. */
    static void revealed(LivingEntity you, LivingEntity target) {
        Show show = SHOWS.get(you.getUUID());
        if (show == null || show.halved || FoolPathway.sequenceOf(you) > 7) return;
        show.halved = true;
        float half = bill(show) / 2;
        if (half <= 0) return;
        show.bill /= 2;
        FoolingFx.bill(Eyes.all(show.sl), target, you);
        Later.run(show.sl, FoolingFx.BILL_LANDS, () -> FoolPathway.strikeFlat(you, target, half, FoolPathway.How.TRUE));
    }

    private static float bill(Show show) { return show.bill * FoolGrowth.BILL.floatAt(FoolPathway.sequenceOf(show.you)); }

    static void tick() {
        if (SHOWS.isEmpty()) return;
        for (Show show : List.copyOf(SHOWS.values())) if (show.sl.getGameTime() >= show.until || !show.you.isAlive()) ends(show);
    }

    private static void ends(Show show) {
        SHOWS.remove(show.you.getUUID(), show);
        if (!show.you.isAlive()) return;
        if (show.you instanceof ServerPlayer player) FoolHud.hideBill(player);
        float bill = bill(show);
        if (bill <= 0) {
            FoolingFx.smileEnds(Eyes.all(show.sl), show.you, FoolPathway.tag("smile", show.you));
            return;
        }
        if (FoolPathway.sequenceOf(show.you) <= 3 && show.you.isShiftKeyDown()) {
            Spells.tell(show.you, Component.literal("You will pay later"));
            Later.run(show.sl, LATER, () -> pays(show, bill));
        } else pays(show, bill);
    }

    private static void pays(Show show, float bill) {
        LivingEntity you = show.you;
        if (!you.isAlive()) return;
        int sequence = FoolPathway.sequenceOf(you);
        LivingEntity pays = you;
        if (sequence <= 1 && show.last != null && show.last.isAlive()) pays = show.last;
        else if (sequence <= 5) for (Mob puppet : Marionette.of(you)) if (puppet.isAlive() && puppet.level() == you.level() && puppet.distanceTo(you) <= PUPPET && !Construct.isBuilt(puppet)) pays = puppet;
        LivingEntity who = pays;
        ServerLevel sl = (ServerLevel) you.level();
        FoolingFx.bill(Eyes.all(sl), who, you);
        Later.run(sl, FoolingFx.BILL_LANDS, () -> {
            if (!who.isAlive()) return;
            if (who != you && Spells.isEnemy(you, who)) {
                FoolPathway.strikeFlat(you, who, bill, FoolPathway.How.TRUE);
                if (!who.isAlive() && FoolRituals.deadly(you, bill)) FoolRituals.fooled(you, "fate");
                return;
            }
            billing = true;
            try {
                who.invulnerableTime = 0;
                who.hurtServer(sl, sl.damageSources().genericKill(), bill);
            } finally {
                billing = false;
            }
        });
    }

    static void forget(UUID who) { SHOWS.remove(who); }

    static void stops() {
        SHOWS.clear();
        RESTS.clear();
    }
}
