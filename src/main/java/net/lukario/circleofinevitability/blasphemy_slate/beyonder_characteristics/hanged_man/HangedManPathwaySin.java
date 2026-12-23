package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.SinBond;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;

import java.util.UUID;

/**
 * Key 4, Sin and Sacrifice: Bear the Sin, Blood Sacrifice, Scapegoat, Sin Returned and Sacrifice for Hope. The bond
 * and its count of borne sin are status/SinBond.
 */
final class HangedManPathwaySin {

    private HangedManPathwaySin() {}

    // Bear the Sin (Rose Bishop 6)
    static final int BEAR_SEQUENCE = HangedManPathway.ROSE_BISHOP;
    static final int BEAR_COST = 1200;                       // Sequence 6 holds 6400
    static final int BEAR_COOLDOWN = 400;
    static final double BEAR_RANGE = 20.0;
    static final int BEAR_TICKS = 400;
    static final String BEARING = "dark_angel_bearing";      // whom you bear for (shown once a second)

    // Blood Sacrifice (Shepherd 5): paid in blood, not spirituality
    static final int BLOOD_SEQUENCE = HangedManPathway.SHEPHERD;
    static final int BLOOD_COOLDOWN = 600;
    static final float BLOOD_PRICE = 0.3f;                   // this share of your health...
    static final float BLOOD_FLOOR = 4f;                     // ...never leaving you below this
    static final int BLOOD_TICKS = 300;
    static final float BLOOD_REFUND = 0.2f;                  // this share of your max spirituality back

    // Scapegoat (Trinity Templar 3)
    static final int GOAT_SEQUENCE = HangedManPathway.TRINITY_TEMPLAR;
    static final int GOAT_COST = 9000;
    static final int GOAT_COOLDOWN = 900;
    static final double GOAT_RANGE = 24.0;
    static final int GOAT_TICKS = 600;
    static final String GOAT = "dark_angel_scapegoat";
    static final String GOAT_UNTIL = "dark_angel_scapegoat_until";

    // Sin Returned (Profane Presbyter 2)
    static final int RETURN_SEQUENCE = HangedManPathway.PROFANE_PRESBYTER;
    static final int RETURN_COST = 15000;
    static final int RETURN_COOLDOWN = 400;
    static final double RETURN_RADIUS = 9.0;
    static final float RETURN_MULTIPLIER = 1.5f;
    static final float RETURN_BASE = 10f;

    // Sacrifice for Hope (Hanged Man 0)
    static final int HOPE_SEQUENCE = HangedManPathway.HANGED_MAN;
    static final int HOPE_COST = 50000;
    static final int HOPE_COOLDOWN = 2400;
    static final double HOPE_RADIUS = 16.0;
    static final float HOPE_LEFT = 2f;                       // you fall to one heart

    // =========================
    // Bear the Sin
    // =========================

    static AbilityWheel.Result bearTheSin(ServerPlayer player, ServerLevel sl) {
        LivingEntity ally = Spells.aimAlly(player, sl, BEAR_RANGE);
        if (ally == null || ally == player) {
            Spells.tell(player, Component.literal("Look at the ally whose sins you will bear."));
            return AbilityWheel.Result.REFUSED;
        }
        SinBond.bear(ally, player, 1f, BEAR_TICKS);
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, BEAR_TICKS, 0));
        player.getPersistentData().putString(BEARING, ally.getUUID().toString());
        HangedManPathwayFx.sinBond(sl, player, ally);
        return AbilityWheel.Result.DONE;
    }

    /** Once a second: the chain of sin between you and the one you bear for. */
    static void secondTick(ServerPlayer player, ServerLevel sl) {
        String id = player.getPersistentData().getStringOr(BEARING, "");
        if (id.isEmpty()) return;
        if (!SinBond.isBearing(player)) {
            player.getPersistentData().remove(BEARING);
            return;
        }
        if (sl.getEntity(UUID.fromString(id)) instanceof LivingEntity ally && SinBond.bearerOf(ally) == player) {
            HangedManPathwayFx.sinBondPulse(sl, player, ally);
        }
    }

    // =========================
    // Blood Sacrifice
    // =========================

    static AbilityWheel.Result bloodSacrifice(ServerPlayer player, ServerLevel sl) {
        if (!Spells.payBloodFraction(player, BLOOD_PRICE, BLOOD_FLOOR)) {
            Spells.tell(player, Component.literal("You have too little blood left to give."));
            return AbilityWheel.Result.REFUSED;
        }
        player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, BLOOD_TICKS, 1));
        float max = net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder.maxSpirituality(player);
        SoulCore.setSpirituality(player, Math.min(max, SoulCore.getSpirituality(player) + max * BLOOD_REFUND));
        HangedManPathwayFx.bloodSacrifice(sl, player);
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Scapegoat
    // =========================

    static AbilityWheel.Result scapegoat(ServerPlayer player, ServerLevel sl) {
        LivingEntity goat = Spells.aimEnemy(player, sl, GOAT_RANGE);
        if (goat == null) {
            Spells.tell(player, Component.literal("Look at the one who will die in your place."));
            return AbilityWheel.Result.REFUSED;
        }
        player.getPersistentData().putString(GOAT, goat.getUUID().toString());
        player.getPersistentData().putLong(GOAT_UNTIL, sl.getGameTime() + GOAT_TICKS);
        goat.addEffect(new MobEffectInstance(MobEffects.GLOWING, GOAT_TICKS, 0));
        HangedManPathwayFx.scapegoat(sl, player, goat);
        return AbilityWheel.Result.DONE;
    }

    /** Scapegoat: a hit that would kill you lands on the marked one instead. */
    static void damage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !HangedManPathway.isActive(player, GOAT_UNTIL)) return;
        if (event.getAmount() < player.getHealth() + player.getAbsorptionAmount()) return;
        if (!(player.level() instanceof ServerLevel sl)) return;
        String id = player.getPersistentData().getStringOr(GOAT, "");
        if (id.isEmpty() || !(sl.getEntity(UUID.fromString(id)) instanceof LivingEntity goat) || !goat.isAlive()) return;
        float amount = event.getAmount();
        event.setAmount(0f);
        player.getPersistentData().remove(GOAT);
        player.getPersistentData().remove(GOAT_UNTIL);
        goat.removeEffect(MobEffects.GLOWING);
        Spells.strikeTrue(player, goat, amount);
        HangedManPathwayFx.scapegoatTaken(sl, player, goat);
    }

    // =========================
    // Sin Returned
    // =========================

    static AbilityWheel.Result sinReturned(ServerPlayer player, ServerLevel sl) {
        float borne = SinBond.borne(player);
        if (borne <= 0f) {
            Spells.tell(player, Component.literal("You bear no sins to return. Bear the Sin first."));
            return AbilityWheel.Result.REFUSED;
        }
        SinBond.takeBorne(player);
        float damage = (RETURN_BASE + borne * RETURN_MULTIPLIER) * HangedManPathway.growth(player, RETURN_SEQUENCE);
        for (LivingEntity enemy : Spells.enemiesAround(player, sl, player.position(), RETURN_RADIUS)) {
            HangedManPathway.hit(player, enemy, damage);
        }
        HangedManPathwayFx.sinReturned(sl, player, RETURN_RADIUS);
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Sacrifice for Hope
    // =========================

    static AbilityWheel.Result sacrificeForHope(ServerPlayer player, ServerLevel sl) {
        float given = player.getHealth() - HOPE_LEFT;
        if (given <= 0f) {
            Spells.tell(player, Component.literal("You have nothing left to give."));
            return AbilityWheel.Result.REFUSED;
        }
        player.setHealth(HOPE_LEFT);
        for (LivingEntity ally : Spells.alliesAround(player, sl, player.position(), HOPE_RADIUS)) {
            if (ally == player) continue;
            ally.setHealth(ally.getMaxHealth());
            Spells.cleanse(ally);
            HangedManPathwayFx.healed(sl, ally);
        }
        for (LivingEntity enemy : Spells.enemiesAround(player, sl, player.position(), HOPE_RADIUS)) {
            Spells.strikeTrue(player, enemy, given);
        }
        HangedManPathwayFx.sacrificeForHope(sl, player, HOPE_RADIUS);
        return AbilityWheel.Result.DONE;
    }

    static void clearState(Player player) {
        player.getPersistentData().remove(BEARING);
        player.getPersistentData().remove(GOAT);
        player.getPersistentData().remove(GOAT_UNTIL);
    }
}
