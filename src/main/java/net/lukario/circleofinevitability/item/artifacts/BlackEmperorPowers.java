package net.lukario.circleofinevitability.item.artifacts;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionFx;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionMarks;
import net.lukario.circleofinevitability.combat.Abolish;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.status.Decree;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The two powers only the Black Emperor's crown has (on top of every Prince Of Abolition ability it lends):
 *
 *  Abolish a Rule (Sequence 1): a list of the rules of the world (combat/Abolish.Rule), each twice: abolished for you
 *  and yours, or turned against your enemies. It holds round you for ABOLISH_TICKS (x Their Order).
 *
 *  Write the Law (Sequence 0): a list of laws (status/Decree.Rule), pick up to LAW_PICKS; they hold over the ground
 *  round you for LAW_TICKS (x Their Order). An enemy who breaks one is judged: the gavel falls for LAW_DAMAGE, LAW_STEP
 *  more for each law it broke before (up to LAW_MAX), and it is Compromised. You and yours stand above the law.
 *
 * A NEW RULE OR LAW: add it to Abolish.Rule or Decree.Rule (with its meaning there), draw its picture in
 * tools/model_gen/black_emperor/laws.py, and list it in ABOLISHABLE or LAWS below.
 */
public final class BlackEmperorPowers {
    public static final double ABOLISH_RADIUS = 12, LAW_RADIUS = 16, LAW_HEIGHT = 10;
    public static final int ABOLISH_TICKS = 20 * 15, LAW_TICKS = 20 * 45 / 2, LAW_PICKS = 2;
    public static final float LAW_DAMAGE = 6, LAW_STEP = 3, LAW_MAX = 18;
    public static final int LAW_COMPROMISED_TICKS = 20 * 5;
    static final String ABOLISH = "black_emperor_abolish", LAW = "black_emperor_law";

    /** The rules Abolish a Rule offers, in list order. */
    public static final List<Abolish.Rule> ABOLISHABLE = List.of(Abolish.Rule.values());
    /** The laws Write the Law offers, in list order. */
    public static final List<Decree.Rule> LAWS = List.of(Decree.Rule.PASSAGE, Decree.Rule.PROJECTILES, Decree.Rule.HEALING,
            Decree.Rule.RUNNING, Decree.Rule.FLEEING, Decree.Rule.DEFIANCE, Decree.Rule.ABILITIES,
            Decree.Rule.CONCEALMENT, Decree.Rule.RESURRECTION);

    /** More on a rule in its list tooltip, by "RULE/SIDE" (the row already says its meaning). */
    static final java.util.Map<String, String> DETAILS = java.util.Map.of(
            "GRAVITY/THEIRS", "They drift up to 5 blocks and hang there; they fall when it ends. ",
            "HEALING/OURS", "A heart every two seconds. ",
            "EFFECTS/OURS", "No harmful effect takes while it holds. ",
            "EFFECTS/THEIRS", "No helpful effect takes while it holds. ",
            "PROJECTILES/OURS", "Arrows and other shots fly through you. ");

    private BlackEmperorPowers() {}

    public static final UniquePower ABOLISH_A_RULE = UniquePower.choosing("black_emperor/abolish_rule", "Abolish a Rule",
            "black_emperor/abolish_rule", 1, 20 * 40,
            "Pick a rule of the world and abolish it round you: for you and yours, or turned against your enemies "
                    + "(gravity, knockback, fire, healing, projectiles, effects).",
            BlackEmperorPowers::openRules);

    public static final UniquePower WRITE_THE_LAW = UniquePower.choosing("black_emperor/write_law", "Write the Law",
            "black_emperor/write_law", 0, 20 * 60,
            "Decree up to two laws over the ground round you (no flying, no running, no healing...). Enemies who break "
                    + "one are judged; you stand above the law.",
            BlackEmperorPowers::openLaws);

    // ---------- Abolish a Rule

    private static void openRules(ServerPlayer player, ServerLevel level, Runnable done) {
        AbilityList list = AbilityList.create("black_emperor_abolish").title("Abolish a Rule · " + (int) ABOLISH_RADIUS
                + " blocks round you, " + ticks(player, ABOLISH_TICKS) / 20 + " s");
        List<Object[]> choices = new ArrayList<>();
        for (Abolish.Rule rule : ABOLISHABLE) {
            for (Abolish.Side side : Abolish.Side.values()) {
                list.row("black_emperor/rule_" + rule.id(), rule.title() + (side == Abolish.Side.OURS ? " · for you" : " · against them"),
                        rule.meaning(side)).description(DETAILS.getOrDefault(rule.name() + "/" + side.name(), "")
                        + "Lasts " + ticks(player, ABOLISH_TICKS) / 20 + " s, " + (int) ABOLISH_RADIUS + " blocks round you (it follows you).");
                choices.add(new Object[]{rule, side});
            }
        }
        list.onPick((picker, picks) -> {
            Object[] chosen = choices.get(picks.getFirst());
            if (abolish(picker, (Abolish.Rule) chosen[0], (Abolish.Side) chosen[1])) done.run();
        }).open(player);
    }

    /** Abolishes 'rule' round the player for 'side', now. True if it went off. */
    public static boolean abolish(ServerPlayer player, Abolish.Rule rule, Abolish.Side side) {
        if (!(player.level() instanceof ServerLevel level) || !player.isAlive()) return false;
        int ticks = ticks(player, ABOLISH_TICKS);
        BlackEmperorFx.abolish(level, player, rule, side, ABOLISH_RADIUS, ticks, ABOLISH);
        Abolish.around(player, ABOLISH_RADIUS).rule(rule).side(side).lasts(ticks + BlackEmperorFx.ABOLISH_BREAKS)
                .onEnter(entity -> {
                    if (entity != player) BlackEmperorFx.abolishTouches(level, entity, rule, side);
                })
                .onPulse(left -> BlackEmperorFx.abolishPulse(level, player.position(), ABOLISH_RADIUS, side))
                .onEnd(() -> BlackEmperorFx.abolishEnd(level, player, ABOLISH))
                .open(player, level, ABOLISH);
        player.sendOverlayMessage(Component.literal(rule.title() + " is abolished " + (side == Abolish.Side.OURS ? "for you." : "for them."))
                .withStyle(ChatFormatting.GOLD));
        return true;
    }

    // ---------- Write the Law

    private static void openLaws(ServerPlayer player, ServerLevel level, Runnable done) {
        AbilityList list = AbilityList.create("black_emperor_law").title("Write the Law · up to " + LAW_PICKS + " laws, "
                + (int) LAW_RADIUS + " blocks round you, " + ticks(player, LAW_TICKS) / 20 + " s")
                .maxPicks(LAW_PICKS).confirmLabel("Decree");
        for (Decree.Rule law : LAWS)
            list.row("black_emperor/law_" + law.name().toLowerCase(Locale.ROOT), law.title(), law.text())
                    .description("Each time an enemy breaks it, the gavel falls on it for " + (int) LAW_DAMAGE + " (" + (int) LAW_STEP
                            + " more each time, up to " + (int) LAW_MAX + ") and it is Compromised. You and yours are above the law.");
        list.onPick((picker, picks) -> {
            List<Decree.Rule> chosen = new ArrayList<>();
            for (int pick : picks) chosen.add(LAWS.get(pick));
            if (writeLaw(picker, chosen)) done.run();
        }).open(player);
    }

    /** Decrees these laws over the ground round the player, now. True if it went off. */
    public static boolean writeLaw(ServerPlayer player, List<Decree.Rule> laws) {
        if (!(player.level() instanceof ServerLevel level) || !player.isAlive() || laws.isEmpty()) return false;
        Vec3 center = player.position();
        int ticks = ticks(player, LAW_TICKS);
        BlackEmperorFx.writeLaw(level, player, center, LAW_RADIUS, laws, ticks + BlackEmperorFx.LAW_RISES, LAW);
        Later.run(level, BlackEmperorFx.LAW_RISES, () -> {
            if (!player.isAlive()) return;
            Decree.at(center, LAW_RADIUS).height(LAW_HEIGHT).lasts(ticks).forbid(laws.toArray(Decree.Rule[]::new))
                    .onViolation((who, rule, count, sl) -> judge(player, who, rule, count, sl, center))
                    .onPulse(20, left -> BlackEmperorFx.lawPulse(level, center, LAW_RADIUS))
                    .onEnd(() -> BlackEmperorFx.lawEnd(level, center, LAW_RADIUS, LAW))
                    .write(player, level, LAW);
        });
        StringBuilder text = new StringBuilder("The law is written: ");
        for (int i = 0; i < laws.size(); i++) text.append(i > 0 ? ", " : "").append(laws.get(i).title());
        player.sendOverlayMessage(Component.literal(text.append(".").toString()).withStyle(ChatFormatting.GOLD));
        return true;
    }

    /** A law broken: the gavel falls on the breaker, harder each time, and it is Compromised. */
    static void judge(ServerPlayer judge, LivingEntity who, Decree.Rule rule, int count, ServerLevel level, Vec3 center) {
        BlackEmperorFx.lawBroken(level, judge, who, rule, center, LAW_RADIUS);
        if (who instanceof ServerPlayer breaker)
            breaker.sendOverlayMessage(Component.literal("You broke the law: " + rule.title() + ".").withStyle(ChatFormatting.GOLD));
        float damage = Math.min(LAW_MAX, LAW_DAMAGE + LAW_STEP * (count - 1));
        Later.run(level, PrinceOfAbolitionFx.VERDICT_LANDS, () -> {
            if (!who.isAlive() || !judge.isAlive()) return;
            who.invulnerableTime = 0;
            Spells.strikeThrough(judge, who, damage);
            PrinceOfAbolitionMarks.put(judge, who, PrinceOfAbolitionMarks.Kind.COMPROMISED, LAW_COMPROMISED_TICKS);
        });
    }

    /** How long a field of the crown lasts for this player (Their Order makes it longer). */
    static int ticks(ServerPlayer player, int base) {
        return Math.round(base * BlackEmperor.theirOrder(player));
    }
}
