package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictLoom;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictPast;
import net.lukario.circleofinevitability.combat.Flank;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PassedOn;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Scar the Past (part 3), on R while the eye is open: an old wound is woven into the past of the enemy looked at (up to
 * SCAR_RANGE, 48 blocks) for SCAR_TICKS (60 s; less for a stronger Sequence, never more for a weaker one):
 *
 *   SCAR_SHARE (25%) of its health is gone, now and of the greatest it can have; SCAR_BOSS (12%) of a boss's
 *   a weak spot: what the bearer, their friends and their servants strike it from behind with does SCAR_BEHIND (50%) more
 *
 * Behind is where its body has its back (combat/Flank). Harm that is only passed on comes from nowhere and finds no scar.
 *
 * The wound itself is one of the pathway's false memories (EternalEdictPast.scar), so whoever remembers something that never
 * was already cannot be scarred as well, and the other way round. When it closes it gives back the room for health, not the health.
 * A boss never loses so much that it stops counting as one (Spells.isBoss goes by full health).
 *
 * It closes when its time is up, when the scarred one is gone, when the eye closes and when the spindle stops working for the bearer.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ScarThePast {

    private static final String TIMER = "fate_spindle_scar_";
    /** How often it is looked at whether the scarred one is still there, and the least time between two looks of a struck scar (ticks). */
    private static final int LOOK = 10, STRUCK_EVERY = 10;

    private static final class Scar {
        final ServerPlayer player;
        final LivingEntity foe;
        long struckAt;

        Scar(ServerPlayer player, LivingEntity foe) {
            this.player = player;
            this.foe = foe;
        }

        /** A bearer can have scarred more than one: each has its own clock. */
        String timer() {
            return TIMER + foe.getId();
        }
    }

    /** The scarred one -> its scar. */
    private static final Map<UUID, Scar> SCARS = new HashMap<>();

    private ScarThePast() {}

    static String description() {
        return "Look at an enemy: a wound it never had is woven into its past. For " + SpindleTuning.SCAR_TICKS / 20 + " seconds it has "
                + WebOfFate.percent(SpindleTuning.SCAR_SHARE) + "% less health, a boss " + WebOfFate.percent(SpindleTuning.SCAR_BOSS) + "%, and hits from behind by you, your friends "
                + "and your servants do " + WebOfFate.percent(SpindleTuning.SCAR_BEHIND) + "% more. Costs " + FateWeaving.number(SpindleTuning.SCAR_PRICE) + " health and Fate Debt.";
    }

    static boolean cast(ServerPlayer player, ServerLevel sl) {
        LivingEntity foe = Spells.aimEnemy(player, sl, SpindleTuning.SCAR_RANGE);
        if (foe == null) return SpindleWeaves.refuse(player, "Look at the enemy whose past you want to scar.");
        if (!EternalEdictPast.canScar(foe))
            return SpindleWeaves.refuse(player, SpindleWeaves.capital(EternalEdictLoom.nameOf(foe)) + " remembers something that never was already.");
        return SpindleWeaves.pays(player, SpindleTuning.SCAR_PRICE, SpindleTuning.SCAR_DEBT) && scar(player, sl, foe);
    }

    /** False: it remembers something that never was already. */
    static boolean scar(ServerPlayer player, ServerLevel sl, LivingEntity foe) {
        int ticks = Math.round(SpindleTuning.SCAR_TICKS * FateSpindle.power(player) * Math.min(1, SpindleWeaves.gap(player, foe)));
        Scar scar = new Scar(player, foe);
        if (!EternalEdictPast.scar(player, foe, share(foe), ticks, () -> closed(scar))) return false;
        SCARS.put(foe.getUUID(), scar);
        FateSpindleFx.scarred(player, foe, ticks);
        HudTimer.show(player, scar.timer(), "Scarred: " + foe.getDisplayName().getString(), ticks, FateSpindle.UNSEALED_RGB);
        SpindleFoes.fought(player);
        Later.repeat(sl, LOOK, ticks, tick -> SCARS.get(foe.getUUID()) == scar && foe.isAlive() && !foe.isRemoved() && !Spells.isFriend(player, foe), () -> {
            if (SCARS.get(foe.getUUID()) == scar) EternalEdictPast.unscar(foe);
        });
        return true;
    }

    /** How much of its health is gone. A boss stays one. */
    static float share(LivingEntity foe) {
        if (!SpindleFoes.isBoss(foe)) return SpindleTuning.SCAR_SHARE;
        return Spells.isNaturalBoss(foe) ? SpindleTuning.SCAR_BOSS : Math.clamp(1 - (Spells.BOSS_HEALTH + 1) / foe.getMaxHealth(), 0, SpindleTuning.SCAR_BOSS);
    }

    /** The memory is gone, however that came. */
    private static void closed(Scar scar) {
        if (!SCARS.remove(scar.foe.getUUID(), scar)) return;
        HudTimer.hide(scar.player, scar.timer());
        FateSpindleFx.scarFades(scar.foe);
    }

    /** Every scar of this bearer closes. */
    public static void end(ServerPlayer player) {
        for (Scar scar : List.copyOf(SCARS.values())) if (scar.player.getUUID().equals(player.getUUID())) EternalEdictPast.unscar(scar.foe);
    }

    @SubscribeEvent
    public static void onScarStruck(LivingHurtEvent event) {
        LivingEntity foe = event.getEntity();
        if (SCARS.isEmpty() || foe.level().isClientSide() || event.getAmount() <= 0 || PassedOn.now()) return;
        Scar scar = SCARS.get(foe.getUUID());
        if (scar == null || !(event.getSource().getEntity() instanceof LivingEntity by) || !Spells.isFriend(scar.player, by) || !Flank.struckFromBehind(foe, event.getSource())) return;
        event.setAmount(event.getAmount() * (1 + SpindleTuning.SCAR_BEHIND * Math.min(1, FateSpindle.power(scar.player))));     // (half while the spindle sleeps)
        long now = foe.level().getGameTime();
        if (now - scar.struckAt < STRUCK_EVERY) return;
        scar.struckAt = now;
        FateSpindleFx.scarStruck(scar.player, foe);
    }
}
