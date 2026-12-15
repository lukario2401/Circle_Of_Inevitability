package net.lukario.circleofinevitability.item.artifacts;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_order.HandOfOrderFx;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/**
 * The Justiciar's own three powers, beyond the Hand Of Order abilities it lends.
 *
 *  Summons            (Sequence 5)  the one you look at is pulled before you, held still and Charged.
 *  Balance the Scales (Sequence 2)  if they are healthier than you (as a share of their health), you trade.
 *  Final Judgment     (Sequence 0)  every guilty thing within 32 blocks is struck; the weak are executed.
 */
public final class JusticiarPowers {
    public static final double SUMMONS_RANGE = 24, SUMMONS_DISTANCE = 2;
    public static final int SUMMONS_HOLD = 30, SUMMONS_CHARGE = 20 * 30;
    public static final double BALANCE_RANGE = 24;
    public static final float BALANCE_MOST_FROM_THE_GREAT = .3f;      // a boss or a player loses at most this share
    public static final double JUDGMENT_RADIUS = 32;
    public static final int JUDGMENT_MOST = 12;
    public static final float JUDGMENT_DAMAGE = 40f, JUDGMENT_EXECUTES_UNDER = .3f;

    public static final UniquePower SUMMONS = UniquePower.of("justiciar/summons", "Summons",
            "ability_menus/hand_of_order/imprison", 5, 20 * 8,
            "Justiciar: the one you look at is summoned before you, held still for 1.5 s and Charged for 30 s.",
            JusticiarPowers::summons);
    public static final UniquePower BALANCE = UniquePower.of("justiciar/balance", "Balance the Scales",
            "ability_menus/hand_of_order/balance", 2, 20 * 60,
            "Justiciar: if the one you look at has a larger share of its health left than you, you trade shares (a boss or player loses at most 30%).",
            JusticiarPowers::balance);
    public static final UniquePower FINAL_JUDGMENT = UniquePower.of("justiciar/final_judgment", "Final Judgment",
            "ability_menus/hand_of_order/court_of_judgment", 0, 20 * 45,
            "Justiciar: every guilty thing within 32 blocks (monsters, the Charged, whatever hunts you) is struck for 40; those under 30% are executed.",
            JusticiarPowers::finalJudgment);

    private JusticiarPowers() {}

    static boolean summons(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, SUMMONS_RANGE);
        if (target == null) return false;
        Vec3 before = player.position().add(Spells.flatLook(player).scale(SUMMONS_DISTANCE));
        if (!Spells.isBoss(target) && Spells.fits(target, sl, before)) {
            target.teleportTo(before.x, before.y, before.z);
            target.setDeltaMovement(Vec3.ZERO);
            target.hurtMarked = true;
        }
        HandOfOrderFx.halt(sl, player, target);
        HandOfOrderFx.halted(sl, target, SUMMONS_HOLD, "justiciar_summons");
        Root.apply(target, Spells.holdLength(target, SUMMONS_HOLD), RootRestriction.EVERYTHING);
        JusticiarCourt.charge(sl, player, target, SUMMONS_CHARGE);
        return true;
    }

    static boolean balance(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, BALANCE_RANGE);
        if (target == null) return false;
        float mine = player.getHealth() / player.getMaxHealth();
        float theirs = target.getHealth() / target.getMaxHealth();
        if (theirs <= mine) {
            player.sendOverlayMessage(Component.literal("The scales already lean your way.").withStyle(ChatFormatting.GRAY));
            return false;
        }
        String tag = "justiciar_balance";
        HandOfOrderFx.speak(sl, player, HandOfOrderFx.Word.BALANCE);
        HandOfOrderFx.balance(sl, player, target, HandOfOrderFx.BALANCE_SETTLED + 10, tag);
        Later.run(sl, HandOfOrderFx.BALANCE_SETTLED, () -> {
            HandOfOrderFx.balanceEnd(sl, player, target, tag);
            if (!player.isAlive() || !target.isAlive()) return;
            float now = target.getHealth() / target.getMaxHealth();
            float floor = Spells.isBoss(target) || target instanceof Player ? now - BALANCE_MOST_FROM_THE_GREAT : 0f;
            float settled = Math.max(mine, floor);
            if (settled < now) target.setHealth(Math.max(1f, settled * target.getMaxHealth()));
            player.setHealth(Math.max(player.getHealth(), now * player.getMaxHealth()));
        });
        return true;
    }

    static boolean finalJudgment(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> guilty = sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(JUDGMENT_RADIUS),
                        e -> e != player && e.isAlive() && !(e instanceof ArmorStand) && !Spells.isFriend(player, e)
                                && e.distanceToSqr(player) <= JUDGMENT_RADIUS * JUDGMENT_RADIUS && JusticiarCourt.guilty(player, e))
                .stream().sorted(Comparator.comparingDouble(e -> e.distanceToSqr(player))).limit(JUDGMENT_MOST).toList();
        if (guilty.isEmpty()) {
            player.sendOverlayMessage(Component.literal("No one here stands guilty.").withStyle(ChatFormatting.GRAY));
            return false;
        }
        HandOfOrderFx.speak(sl, player, HandOfOrderFx.Word.JUDGMENT);
        HandOfOrderFx.brassPillar(sl, player, 40, "justiciar_final_judgment");
        int delay = 10;
        for (LivingEntity one : guilty) {
            Later.run(sl, delay, () -> {
                if (!one.isAlive() || !player.isAlive()) return;
                boolean slain = !Spells.isBoss(one) && !(one instanceof Player) && one.getHealth() / one.getMaxHealth() < JUDGMENT_EXECUTES_UNDER;
                HandOfOrderFx.executionStrike(sl, player, one, slain);
                Later.run(sl, 4, () -> {
                    if (!one.isAlive()) return;
                    Spells.strikeTrue(player, one, slain ? one.getHealth() + one.getAbsorptionAmount() + 1000f : JUDGMENT_DAMAGE);
                });
            });
            delay += 3;
        }
        return true;
    }
}
