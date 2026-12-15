package net.lukario.circleofinevitability.item.artifacts;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_order.HandOfOrderFx;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.menu.AbilityList;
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
 *
 * And the three of its Brass Book form (JusticiarLaws):
 *
 *  Write a Law                                (Sequence 7)  write a law in the open book, or strike one out.
 *  Death by Hanging                           (Sequence 2)  one who broke a law is hoisted, strangled, and the weak die.
 *  All the Following Rules Are Ineffective    (Sequence 0)  every rule round you is void: effects, zones, shots, laws.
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

    public static final UniquePower WRITE_A_LAW = UniquePower.choosing("justiciar/write_a_law", "Write a Law",
            "ability_menus/hand_of_order/contract", 7, 20 * 2,
            "Brass Book: write a law over the ground round you (none may approach, fly, shoot, teleport or spill blood), or strike one out. "
                    + "It is announced and binds 2 s later.",
            JusticiarPowers::openLaws);
    public static final double HANGING_RANGE = 32;
    public static final UniquePower DEATH_BY_HANGING = UniquePower.of("justiciar/death_by_hanging", "Death by Hanging",
            "ability_menus/hand_of_order/execution", 2, 20 * 30,
            "Brass Book: one you look at who broke a law of the book (32 blocks) is hoisted by an invisible rope for 5 s and strangled; "
                    + "if it is left under 30% (not a boss or a player) it dies.",
            JusticiarPowers::deathByHanging);
    public static final double INEFFECTIVE_RADIUS = 32;
    public static final int INEFFECTIVE_HOLD = 20 * 6;
    public static final UniquePower RULES_INEFFECTIVE = UniquePower.of("justiciar/rules_ineffective", "All the Following Rules Are Ineffective",
            "ability_menus/hand_of_order/imperative_reality", 0, 20 * 60,
            "Brass Book: within 32 blocks every rule but the book's own is void: your enemies lose every effect, are held still for 6 s, "
                    + "their shots fall and their fields end. The book's own laws are wiped too.",
            JusticiarPowers::rulesIneffective);

    private JusticiarPowers() {}

    // ---------- the Brass Book

    private static void openLaws(ServerPlayer player, ServerLevel sl, Runnable done) {
        if (!JusticiarLaws.open(player)) {
            player.sendOverlayMessage(Component.literal("The Brass Book is not open yet.").withStyle(ChatFormatting.GRAY));
            return;
        }
        List<JusticiarLaws.Law> written = JusticiarLaws.written(player);
        int cap = JusticiarLaws.cap(player);
        List<JusticiarLaws.Law> laws = JusticiarLaws.Law.writables();
        AbilityList list = AbilityList.create("justiciar_write_a_law")
                .title("Write a Law · " + written.size() + " of " + cap + " written")
                .hint(written.size() >= cap ? "The book is full: a new law strikes out the oldest. Striking one out within "
                        + Justiciar.LOOPHOLE_TICKS / 20 + " s of writing it is a loophole." : "A law binds everyone in reach who is not yours, and the guilty.");
        for (JusticiarLaws.Law law : laws) {
            boolean in = written.contains(law);
            list.row("ability_menus/hand_of_order/" + LAW_ICONS[law.ordinal()], law.title,
                    in ? "written · pick to strike it out" : "whoever would " + law.breaks).marked(in);
            list.description("Breakers are lashed, then flogged, then hanged, then sentenced to death.");
        }
        list.onPick((picker, picks) -> {
            JusticiarLaws.Law law = laws.get(picks.getFirst());
            boolean went = JusticiarLaws.written(picker).contains(law) ? JusticiarLaws.strike(picker, law, true)
                    : JusticiarLaws.write(picker, law, false);
            if (went) done.run();
        }).open(player);
    }

    /** The picture of each law's row (in JusticiarLaws.Law order). */
    private static final String[] LAW_ICONS = {"prohibition_passage", "imprison", "divide_battlefield",
            "exile", "death", "maintain_secrecy"};

    static boolean deathByHanging(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, HANGING_RANGE);
        if (target == null) return false;
        if (!JusticiarLaws.lawbreaker(player, target)) {
            player.sendOverlayMessage(Component.literal(target.getDisplayName().getString() + " has broken none of the book's laws.")
                    .withStyle(ChatFormatting.GRAY));
            return false;
        }
        HandOfOrderFx.speak(sl, player, HandOfOrderFx.Word.EXECUTE);
        JusticiarLaws.hang(sl, target, Justiciar.HANGING_POWER_TICKS, Justiciar.HANGING_POWER_DAMAGE, true);
        return true;
    }

    static boolean rulesIneffective(ServerPlayer player, ServerLevel sl) {
        Vec3 center = player.position();
        String tag = "justiciar_rules_ineffective";
        HandOfOrderFx.speak(sl, player, HandOfOrderFx.Word.REALITY, .8f, true);
        HandOfOrderFx.reality(sl, player, center, INEFFECTIVE_RADIUS, INEFFECTIVE_HOLD, tag);
        Later.run(sl, INEFFECTIVE_HOLD, () -> HandOfOrderFx.realityEnd(sl, center, INEFFECTIVE_RADIUS, tag));
        for (LivingEntity one : Spells.enemiesAround(player, sl, center, INEFFECTIVE_RADIUS)) {
            if (one instanceof ArmorStand) continue;
            one.removeAllEffects();
            Root.apply(one, Spells.holdLength(one, INEFFECTIVE_HOLD), RootRestriction.EVERYTHING);
            HandOfOrderFx.quelled(sl, one);
        }
        for (var shot : Spells.hostileShotsAround(player, sl, center, INEFFECTIVE_RADIUS)) shot.discard();
        net.lukario.circleofinevitability.combat.Zone.closeNear(sl, center, INEFFECTIVE_RADIUS, owner -> owner != player && !Spells.isFriend(player, owner));
        JusticiarLaws.repealAll(player);
        return true;
    }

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
