package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.DamageLimit;
import net.lukario.circleofinevitability.combat.PassedOn;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.WhatHit;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Judge's gift (part 4): while she leads, her blade is in the bearer's hand for free. Every blow struck by hand or weapon
 * is handed to SpindleBlade.blow (part 8) as it lands: it cuts one blessing, goes half past armour, and ends what
 * is below 10% (bosses 4%). Shots and abilities are no blows of the blade.
 *
 * Her work, 3 judged, is counted here whatever did it: a foe killed by the bearer (or that died of what they had done to it) is
 * one, and so is each 15% of its full health a boss loses to them. Healing in between takes nothing back. The count
 * of a boss begins when she steps forward.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class JudgesHand {

    /** What each boss has lost to the bearer since the Judge stepped forward, less what was counted, as a share of its health. */
    private static final PlayerMap<Map<UUID, Float>> BROUGHT_DOWN = PlayerMap.untilLogout();

    private JudgesHand() {}

    /** Once, from SpindleWiring. */
    static void connect() {
        Turning.onTurn((player, before, now, round) -> {
            BROUGHT_DOWN.remove(player);
            SpindleBlade.show(player);                          // only in a hand that holds the spindle, and not beside the Pathway's own
        });
        Turning.onGone(player -> {
            BROUGHT_DOWN.remove(player);
            SpindleBlade.show(player);
        });
    }

    /** As the blow lands, before armour (SpindleBlade says there how much of it goes past). */
    @SubscribeEvent
    public static void onJudgesBlow(LivingHurtEvent event) {
        LivingEntity foe = event.getEntity();
        if (event.getAmount() <= 0 || PassedOn.now() || !(event.getSource().getEntity() instanceof ServerPlayer player)
                || !Turning.leads(player, Turning.Lady.JUDGE) || !SpindleFoes.isFoe(player, foe)) return;
        WhatHit.Use use = WhatHit.by(event.getSource(), foe);
        if (use == null || use.kind() != WhatHit.Kind.BLOW) return;
        if (SpindleBlade.blow(player, foe, event.getSource())) FateSpindleFx.bladeSwings(player, foe);
    }

    /** What a boss really loses. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onJudgesBossHurt(LivingDamageEvent event) {
        LivingEntity boss = event.getEntity();
        if (event.getAmount() <= 0 || !(event.getSource().getEntity() instanceof ServerPlayer player)
                || !Turning.leads(player, Turning.Lady.JUDGE) || !SpindleFoes.isBoss(boss) || !SpindleFoes.isFoe(player, boss)) return;
        lost(player, boss, Math.min(Math.min(event.getAmount(), DamageLimit.maximum(boss)), boss.getHealth()));       // a capped stroke counts for what it may take
    }

    /** This boss lost so much health to the bearer: for a power that takes it without a blow, too. */
    static void lost(ServerPlayer player, LivingEntity boss, float health) {
        if (health <= 0 || !Turning.leads(player, Turning.Lady.JUDGE)) return;
        Map<UUID, Float> all = BROUGHT_DOWN.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
        float share = all.getOrDefault(boss.getUUID(), 0f) + health / boss.getMaxHealth(), each = SpindleTuning.JUDGE_BOSS_SHARE;
        int judged = (int) (share / each + 1e-4f);
        all.put(boss.getUUID(), share - judged * each);
        if (judged > 0) Turning.worked(player, Turning.Lady.JUDGE, judged);
    }

    /** After everyone who might save it. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onJudgesKill(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide()) return;
        LivingEntity killer = event.getSource().getEntity() instanceof LivingEntity one ? one : dead.getKillCredit();
        if (killer instanceof ServerPlayer player && player != dead && Turning.leads(player, Turning.Lady.JUDGE)
                && Spells.isFoe(player, dead) && !Spells.isFriend(player, dead)) Turning.worked(player, Turning.Lady.JUDGE, 1);
    }
}
