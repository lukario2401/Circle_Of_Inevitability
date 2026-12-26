package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.combat.Offspring;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityMenu;
import net.lukario.circleofinevitability.menu.AbilityTextPrompt;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Implanted;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Chaos Primogenitor: The Cradle, the whole family on one page: every child, seed, second heart, listening tree, nest, circle and egg,
 * with its health and age. A click on a child tells it to fight, guard or stay, names it, or lays it in the Cradle, which keeps it for
 * good. Other parts add their own lines, once, in setUp:
 *
 *   PrimogenitorCradle.addPage(player -> eggsOf(player).stream().map(egg ->
 *           PrimogenitorCradle.line("egg", "Egg", egg.health() + "/40 health, " + PrimogenitorCradle.away(player, egg.level(), egg.position()),
 *                   "They hatch from it when they die.")).toList());
 */
final class PrimogenitorCradle implements PrimogenitorPart {

    private static final String ID = "chaos_primogenitor_cradle";
    private static final int NAME_LENGTH = 24;

    /** One line of the page: a small picture (textures/gui/chaos_primogenitor), a name, a second line, hover text, and what a click does (null: nothing, the page opens again). */
    record Line(String picture, String name, String detail, String hover, @Nullable Consumer<ServerPlayer> onClick) {}

    static Line line(String picture, String name, String detail, String hover) { return new Line(picture, name, detail, hover, null); }

    /** What stands on the page, in this order. */
    private static final List<Function<ServerPlayer, List<Line>>> PAGES = new ArrayList<>(List.of(
            PrimogenitorCradle::children, PrimogenitorCradle::seeds, PrimogenitorCradle::hearts, PrimogenitorCradle::trees, PrimogenitorCradle::nests, PrimogenitorCradle::circles));

    /** More lines at the end of the page, worked out for this player whenever it is opened. */
    static void addPage(Function<ServerPlayer, List<Line>> lines) { PAGES.add(lines); }

    static AbilityWheel.Result theCradle(ServerPlayer player, ServerLevel sl) {
        open(player);
        return AbilityWheel.Result.FREE;
    }

    // =========================
    // The page
    // =========================

    static List<Line> lines(ServerPlayer player) {
        List<Line> all = new ArrayList<>();
        for (Function<ServerPlayer, List<Line>> page : PAGES) all.addAll(page.apply(player));
        return all;
    }

    static void open(ServerPlayer player) {
        List<Line> lines = lines(player);
        AbilityList list = AbilityList.create(ID).title("The Cradle")
                .hint("Children " + PrimogenitorChildren.taken(player) + " of " + PrimogenitorChildren.room(player)
                        + ", in the Cradle " + PrimogenitorChildren.inCradle(player) + " of " + PrimogenitorChildren.cradle(player)
                        + ", seeds " + PrimogenitorSeeds.out(player) + " of " + PrimogenitorSeeds.room(player))
                .castsWhileSilenced(one -> true);
        for (Line line : lines) list.row(PrimogenitorFx.SMALL + line.picture, line.name, line.detail).description(line.hover);
        if (lines.isEmpty()) list.row(PrimogenitorFx.SMALL + "seed", "Nobody yet", "Sow a seed").locked(true);
        list.onPick((who, picks) -> {
            Consumer<ServerPlayer> click = picks.isEmpty() || picks.getFirst() >= lines.size() ? null : lines.get(picks.getFirst()).onClick;
            if (click == null) open(who);
            else click.accept(who);
        }).open(player);
    }

    private static List<Line> children(ServerPlayer player) {
        return PrimogenitorChildren.family(player).stream().map(child -> new Line(child.isKept() ? "child_cradle" : child.isGrown() ? "child" : "child_small",
                child.label(), describe(player, child), "Tell it what to do, name it, or lay it in the Cradle.", who -> orders(who, child))).toList();
    }

    private static String describe(ServerPlayer player, Offspring.Child child) {
        List<String> parts = new ArrayList<>();
        parts.add(Mth.ceil(child.health()) + "/" + Mth.ceil(child.maxHealth()) + " health");
        parts.add(child.isGrown() ? "grown" : "grown in " + time(PrimogenitorChildren.GROWS - child.age()));
        if (!child.pathway().isEmpty()) parts.add(child.pathway() + " " + child.sequence());
        parts.add(switch (child.order()) {
            case FIGHT -> "fights";
            case GUARD -> "guards you";
            case STAY -> "stays";
        });
        parts.add(child.body() == null ? "on its way to you" : away(player, child.body().level(), child.body().position()));
        return String.join(", ", parts);
    }

    private static List<Line> seeds(ServerPlayer player) {
        return PrimogenitorSeeds.of(player).stream().map(one -> line(stage(one), "In " + one.host().getName().getString(),
                "Born in " + time(PrimogenitorSeeds.secondsLeft(one) * 20) + ", " + away(player, one.host().level(), one.host().position()),
                "The fight feeds it. Milk, a cleanse and fire end it.")).toList();
    }

    private static String stage(Implanted one) { return one.isRipe() ? "ripe" : one.isLiving() ? "sprout" : "seed"; }

    private static List<Line> hearts(ServerPlayer player) {
        return PrimogenitorSeeds.hearts(player).stream().map(heart -> line("second_heart", "Second heart of " + heart.host.getName().getString(),
                (heart.isRipe() ? "Ripe" : "Not ripe yet") + ", " + time(heart.left) + " left", "Ripe, it takes one killing blow for them.")).toList();
    }

    private static List<Line> trees(ServerPlayer player) {
        return PrimogenitorSeeds.ears(player).stream().map(tree -> line("sprout", "Listening tree",
                tree.pos.toShortString() + ", " + time(tree.left) + " left, " + away(player, tree.sl, Vec3.atCenterOf(tree.pos)), "It tells you who comes within 16 blocks. Merge with Wood reaches it from anywhere.")).toList();
    }

    private static List<Line> nests(ServerPlayer player) {
        return PrimogenitorSeeds.nests(player).stream().map(nest -> line("nest", "Nest in the ground",
                "Grown to " + Math.min(100, (int) (100 * nest.grown / PrimogenitorSeeds.NEST_GROWS)) + "%, " + BlockPos.containing(nest.at).toShortString(), "Pick it up when it is there.")).toList();
    }

    private static List<Line> circles(ServerPlayer player) {
        return PrimogenitorLands.circles(player).stream().map(circle -> line("circle", "Magic Circle",
                circle.captives() + " captives, " + time(circle.ticksLeft()) + " left, " + BlockPos.containing(circle.at()).toShortString(), "It waits for the Undying Lands.")).toList();
    }

    // =========================
    // A child
    // =========================

    private static void orders(ServerPlayer player, Offspring.Child child) {
        AbilityMenu menu = AbilityMenu.create(ID + "_child").title(child.label()).ring(64).castsWhileSilenced(one -> true);
        order(menu, child, Offspring.Order.FIGHT, "order_fight", "Fight", "It fights what you fight.");
        order(menu, child, Offspring.Order.GUARD, "order_guard", "Guard", "It stays beside you and fights only what threatens you.");
        order(menu, child, Offspring.Order.STAY, "order_stay", "Stay", "It stands where it is and strikes who comes in reach.");
        menu.option(PrimogenitorFx.SMALL + "child", "Name", 0, 0, (who, sl) -> name(who, child)).description(who -> "Give it a name.");
        menu.option(PrimogenitorFx.SMALL + "child_cradle", child.isKept() ? "Out of the Cradle" : "Into the Cradle", 0, 0, (who, sl) -> {
                    if (isTheirs(who, child)) keep(who, child);
                    open(who);
                }).details(who -> PrimogenitorChildren.inCradle(who) + "/" + PrimogenitorChildren.cradle(who))
                .description(who -> "Those in the Cradle are yours for good: they come back after your death and when you come back into the game. The others go when you do.")
                .lockedWhen(who -> !child.isKept() && !hasPlace(who, child));
        menu.open(player);
    }

    private static void order(AbilityMenu menu, Offspring.Child child, Offspring.Order order, String picture, String label, String text) {
        menu.option(PrimogenitorFx.SMALL + picture, label, 0, 0, (who, sl) -> {
            if (isTheirs(who, child)) Offspring.order(child, order);
            open(who);
        }).details(who -> child.order() == order ? "now" : "").description(who -> text);
    }

    private static void name(ServerPlayer player, Offspring.Child child) {
        AbilityTextPrompt.create(ID + "_name").title("What is it called?").hint(child.label()).otherwise((who, sl, text) -> {
            if (isTheirs(who, child)) Offspring.rename(child, text.length() > NAME_LENGTH ? text.substring(0, NAME_LENGTH) : text);
            open(who);
        }).open(player);
    }

    /** It may have fallen while the page was open. */
    private static boolean isTheirs(ServerPlayer player, Offspring.Child child) { return PrimogenitorChildren.family(player).contains(child); }

    /** Lays it in the Cradle, or takes it out. The Thornlings of one boss lie in one place, each by itself. False: there is no place. */
    static boolean keep(ServerPlayer player, Offspring.Child child) {
        if (!child.isKept() && !hasPlace(player, child)) return false;
        Offspring.keep(child, !child.isKept());
        return true;
    }

    private static boolean hasPlace(ServerPlayer player, Offspring.Child child) {
        if (PrimogenitorChildren.inCradle(player) < PrimogenitorChildren.cradle(player)) return true;
        if (!PrimogenitorChildren.isThornling(child)) return false;
        long lying = PrimogenitorChildren.family(player).stream().filter(one -> one.isKept() && PrimogenitorChildren.isThornling(one)).count();
        return lying % PrimogenitorChildren.THORNLINGS != 0;
    }

    // =========================
    // Words
    // =========================

    /** "12 s", "3 min". */
    static String time(int ticks) {
        int seconds = Math.max(0, Mth.positiveCeilDiv(Math.max(0, ticks), 20));
        return seconds < 100 ? seconds + " s" : seconds / 60 + " min";
    }

    /** "30 blocks away", or that it is in another world. */
    static String away(ServerPlayer player, Level level, Vec3 at) {
        if (level != player.level()) return "in another world";
        int blocks = (int) player.position().distanceTo(at);
        return blocks + (blocks == 1 ? " block away" : " blocks away");
    }
}
