package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequencePassives;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.SidePrompt;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.ritual.Worship;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.Gravity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** What a Black Emperor has without doing anything from Sequence 4: Partial Godhood, Not Quite Fatal, Above it all. 3: Prayers. (Strata is its own class.) */
final class Demigod {

    static final int NOT_AGAIN = 1200, GRACE = 20, ABOVE = 25, HEARS = 256, PROMPT = 400, PRAYER_COST = 5000, PRAYER_LEVELS = 5;
    static final String DEITY = "the_anarchy";

    /** Until when somebody has used up Not Quite Fatal. */
    private static final Map<UUID, Long> SPENT = new HashMap<>();
    /** The tick in which it saved somebody: the Totem asked first, and the death that follows is no death either. */
    private static final Map<UUID, Long> SAVED = new HashMap<>();
    private static final Set<UUID> FLOATS = new HashSet<>();

    private Demigod() {}

    static void init() {
        SequencePassives.effect(BlackEmperorPathway.PATHWAY, BlackEmperorPathway.EARL, MobEffects.RESISTANCE, 0);
        Worship.onPrayer(Demigod::prayed);
    }

    static void second(ServerPlayer you) {
        Physique.keep(you, Attributes.MAX_HEALTH, Physique.id("black_emperor_demigod"), 8, AttributeModifier.Operation.ADD_VALUE, BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.EARL));
    }

    // ---------- Not Quite Fatal ----------

    static boolean wasNearlyFatal(LivingEntity who) { return SPENT.getOrDefault(who.getUUID(), 0L) > who.level().getGameTime(); }

    static void readyAgain(LivingEntity who) { SPENT.remove(who.getUUID()); }

    /** A blow would kill them. True: it was not quite fatal. */
    static boolean saves(LivingEntity who, DamageSource source, ServerLevel sl) {
        long now = sl.getGameTime();
        if (SAVED.getOrDefault(who.getUUID(), -1L) == now) {
            who.setHealth(Math.max(who.getHealth(), who.getMaxHealth() / 10));
            return true;
        }
        if (!(who instanceof Player player) || !BlackEmperorPathway.isBlackEmperor(player, BlackEmperorPathway.EARL) || wasNearlyFatal(player) || !DeathSaves.check(player, source).claim()) return false;
        SPENT.put(player.getUUID(), now + NOT_AGAIN);
        SAVED.put(player.getUUID(), now);
        player.setHealth(Math.max(1, player.getMaxHealth() / 10));
        DeathSaves.grace(player, GRACE);
        Vec3 from = source.getSourcePosition();
        if (from != null) Spells.push(player, from, 1.6, .4);
        BlackEmperorFx.around(sl, BlackEmperorFx.still("not_quite", 0, 30), player, .1);
        Spells.sound(sl, player.position(), SoundEvents.ANVIL_LAND, .8f, .6f);
        player.sendOverlayMessage(Component.literal("Not quite fatal."));
        return true;
    }

    // ---------- Above it all ----------

    /** Hold jump, and as soon as you would come down you do not. */
    static void tick(ServerPlayer you, ServerLevel sl) {
        boolean floats = FLOATS.contains(you.getUUID());
        boolean holds = you.getLastClientInput().jump() && !you.onGround() && !you.isInWater() && !you.isFallFlying() && !you.isPassenger() && !you.onClimbable()
                && !you.getAbilities().flying && !you.isSpectator() && !you.isSleeping() && !comesDown(you) && BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.EARL);
        if (holds && !floats && you.getKnownMovement().y > -.02) return;                    // still on the way up
        if (!holds || net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore.getSpirituality(you) < Spells.costFor(you, ABOVE) || !Spells.paySpirituality(you, ABOVE)) {
            if (floats) ends(you);
            return;
        }
        Gravity.set(you, "black_emperor_above", 0, 3);
        if (!floats || you.getKnownMovement().y < -.05) {
            Vec3 moves = you.getKnownMovement();
            you.setDeltaMovement(moves.x, 0, moves.z);
            you.hurtMarked = true;
            FLOATS.add(you.getUUID());
        }
        you.resetFallDistance();
        if (you.tickCount % 20 == 0 || !floats) BlackEmperorFx.around(sl, BlackEmperorFx.run("above", 24), you, -.3);
    }

    /** In a border of somebody who reads "what goes up must come down", it does. */
    private static boolean comesDown(ServerPlayer you) { return OldLaws.over(you, OldLaws.DOWN) != null; }

    private static void ends(ServerPlayer you) {
        FLOATS.remove(you.getUUID());
        Gravity.clear(you, "black_emperor_above");
    }

    // ---------- 3: Prayers ----------

    private static void prayed(ServerPlayer worshipper, String deity) {
        if (!deity.endsWith(DEITY) || !(worshipper.level() instanceof ServerLevel sl)) return;
        boolean[] answered = {false};
        for (ServerPlayer you : List.copyOf(sl.players())) {
            if (you == worshipper || !BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.MAGE) || you.distanceToSqr(worshipper) > HEARS * HEARS) continue;
            SidePrompt.ask(you, "A prayer to The Anarchy", List.of(worshipper.getDisplayName().getString() + " prays, " + Math.round(you.distanceTo(worshipper)) + " blocks from you.",
                    "Answer? It costs " + PRAYER_COST + " spirituality. Every curse, hold and sickness leaves them, they are healed, and the next blow on them is not quite fatal. You get up to "
                            + PRAYER_LEVELS + " levels of theirs."), null, PROMPT, answer -> {
                if (!answer.yes()) return;
                if (answered[0]) Spells.tell(you, Component.literal("Somebody else has answered it."));
                else answered[0] = answers(you, worshipper);
            });
        }
    }

    static boolean answers(ServerPlayer you, ServerPlayer worshipper) {
        if (!worshipper.isAlive() || worshipper.isRemoved()) {
            Spells.tell(you, Component.literal("The prayer has ended."));
            return false;
        }
        if (!Spells.paySpirituality(you, PRAYER_COST)) return false;
        int levels = Math.min(PRAYER_LEVELS, worshipper.experienceLevel);
        worshipper.giveExperienceLevels(-levels);
        you.giveExperienceLevels(levels);
        Cleansing.cleanseStatuses(worshipper);
        for (var effect : List.copyOf(worshipper.getActiveEffects())) if (!effect.getEffect().value().isBeneficial()) worshipper.removeEffect(effect.getEffect());
        worshipper.setHealth(worshipper.getMaxHealth());
        PROMISED.add(worshipper.getUUID());
        if (worshipper.level() instanceof ServerLevel sl) BlackEmperorFx.page(sl, worshipper);
        Spells.tell(worshipper, Component.literal("Somebody up there has read the rules again, in your favour."));
        return true;
    }

    /** Whom an answered prayer keeps from one death. */
    private static final Set<UUID> PROMISED = new HashSet<>();

    /** The same for whoever was promised it. */
    static boolean promised(LivingEntity who, DamageSource source, ServerLevel sl) {
        if (PROMISED.isEmpty() || !PROMISED.contains(who.getUUID()) || !DeathSaves.check(who, source).claim()) return false;
        PROMISED.remove(who.getUUID());
        SAVED.put(who.getUUID(), sl.getGameTime());
        who.setHealth(Math.max(1, who.getMaxHealth() / 10));
        DeathSaves.grace(who, GRACE);
        BlackEmperorFx.around(sl, BlackEmperorFx.still("not_quite", 0, 30), who, .1);
        return true;
    }

    // ---------- the end ----------

    static void sweep(long now) {
        SPENT.values().removeIf(until -> until < now);
        SAVED.values().removeIf(at -> at < now);
    }

    static void forget(LivingEntity who) { if (who instanceof ServerPlayer you && FLOATS.contains(you.getUUID())) ends(you); }

    static void stops() {
        SPENT.clear();
        SAVED.clear();
        FLOATS.clear();
        PROMISED.clear();
    }
}
