package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFxPreview.Show;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * /taildevourerfxhigher: every look and sound of keys 5 and 6 and of the Mythical Forms of the Tail Devourer Pathway in front of you,
 * without casting anything. Game masters only.
 *
 *   /taildevourerfxhigher all          every display one after another, each named in chat (about four minutes)
 *   /taildevourerfxhigher forms        every display of a group: stomach, deprive, sea, heads, forms, small
 *   /taildevourerfxhigher hydra        just that one (TAB lists the names). Look at a form in third person (F5), and with a second player
 *
 * What needs a target uses the nearest mob within 12 blocks, or you when there is none. To add one, add a Show to SHOWS.
 * The same list is filmed without the game by tools/model_gen/tail_devourer/scenes.py.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class TailDevourerFxHigherPreview {

    private TailDevourerFxHigherPreview() {}

    /** Colours of a few things that are eaten: fire, a soul, order, poison. */
    private static final int FIRE = 0xFF9040, SOUL = 0x60D8E8, ORDER = 0xFFE070, POISON = 0x8CD850;
    private static final int FORM_TICKS = 260;
    private static final List<Integer> ALL = Arrays.stream(TailDevourerFxHeads.SHOWN).boxed().toList(), ONE_FELL = List.of(ALL.get(0), ALL.get(1), 0, ALL.get(3), ALL.get(4), 0, ALL.get(6));

    static final List<Show> SHOWS = List.of(
            new Show("stomach", "maw", 60, (sl, you, t) -> maws(sl, you, false)),
            new Show("stomach", "maw_all_sides", 60, (sl, you, t) -> maws(sl, you, true)),
            new Show("stomach", "swallowed", 30, (sl, you, t) -> TailDevourerFxHigher.swallowed(you, sl, ahead(you, 5, 1.4), FIRE)),
            new Show("stomach", "spit", 40, (sl, you, t) -> TailDevourerFxHigher.spit(you, sl, t == you ? ahead(you, 9, 1) : middle(t), SOUL)),
            new Show("stomach", "digested", 30, (sl, you, t) -> TailDevourerFxHigher.digested(you, sl, ORDER)),
            new Show("stomach", "overeats", 40, (sl, you, t) -> TailDevourerFxHigher.overeats(you, sl, FIRE)),
            new Show("deprive", "deprive", 90, (sl, you, t) -> {
                TailDevourerFxHigher.deprive(you, t, sl, 2);
                Later.times(sl, 26, 20, 3, i -> TailDevourerFxHigher.deprived(you, t, sl));
            }),
            new Show("deprive", "ability_eaten", 60, (sl, you, t) -> {
                TailDevourerFxHigher.deprived(you, t, sl);
                Later.run(sl, 8, () -> TailDevourerFxHigher.abilityEaten(you, t, sl, SOUL));
            }),
            new Show("deprive", "ability_returns", 40, (sl, you, t) -> TailDevourerFxHigher.abilityReturns(t, sl)),
            new Show("deprive", "eat_corruption", 50, (sl, you, t) -> TailDevourerFxHigher.eatCorruption(you, t, sl)),
            new Show("deprive", "eat_corruption_own", 50, (sl, you, t) -> TailDevourerFxHigher.eatCorruption(you, you, sl)),
            new Show("sea", "maelstrom", 180, (sl, you, t) -> {
                TailDevourerFxHigher.maelstrom(you, sl, you.position(), 8, 160);
                Later.run(sl, 160, () -> TailDevourerFxHigher.maelstromEnds(you, sl));
            }),
            new Show("sea", "maelstrom_eats", 30, (sl, you, t) -> TailDevourerFxHigher.maelstromEats(you, t, sl)),
            new Show("sea", "swallow_whole", 50, (sl, you, t) -> TailDevourerFxHigher.swallowWhole(you, t, sl)),
            new Show("sea", "spat_out", 40, (sl, you, t) -> TailDevourerFxHigher.spatOut(you, t, sl)),
            new Show("sea", "breach", 80, (sl, you, t) -> breach(sl, you)),
            new Show("sea", "seal_eaten", 60, (sl, you, t) -> TailDevourerFxHigher.sealEaten(you, sl, ahead(you, 7, 0), 5)),
            new Show("sea", "seal_eaten_wide", 60, (sl, you, t) -> TailDevourerFxHigher.sealEaten(you, sl, ahead(you, 12, 0), 14)),
            new Show("sea", "eats_characteristic", 220, (sl, you, t) -> TailDevourerFxHigher.eatsCharacteristic(you, sl, ORDER, 200)),
            new Show("heads", "heads", 120, (sl, you, t) -> Later.times(sl, 0, 20, 5, i -> TailDevourerFxHigher.heads(you, sl, ALL))),
            new Show("heads", "head_grows", 80, (sl, you, t) -> TailDevourerFxHigher.headGrows(you, sl, 2, POISON)),
            new Show("heads", "head_falls", 160, (sl, you, t) -> Later.times(sl, 0, 20, 7, i -> {
                TailDevourerFxHigher.heads(you, sl, i < 2 ? ALL : ONE_FELL);
                if (i == 2) TailDevourerFxHigher.headFalls(you, sl, 2);
            })),
            new Show("heads", "head_strikes", 40, (sl, you, t) -> TailDevourerFxHigher.headStrikes(you, sl, 0, t, FIRE)),
            new Show("heads", "own_head_strikes", 40, (sl, you, t) -> TailDevourerFxHigher.headStrikes(you, sl, 8, t, 0xA8324A)),
            new Show("heads", "nine_strikes", 90, (sl, you, t) -> {
                TailDevourerFxHigher.heads(you, sl, ALL);
                Later.run(sl, 12, () -> strikes(sl, you, t));
            }),
            new Show("forms", "sea_monster", FORM_TICKS + 30, (sl, you, t) -> form(sl, you, TailDevourer.SEA_MONSTER, FORM_TICKS)),
            new Show("forms", "hydra", FORM_TICKS + 30, (sl, you, t) -> form(sl, you, TailDevourer.HYDRA, FORM_TICKS)),
            new Show("forms", "hydra_strikes", FORM_TICKS + 30, (sl, you, t) -> {
                form(sl, you, TailDevourer.HYDRA, FORM_TICKS);
                Later.run(sl, 90, () -> strikes(sl, you, t));
                Later.run(sl, 160, () -> TailDevourerFxHigher.headFalls(you, sl, 3));
            }),
            new Show("forms", "angel_of_devouring", FORM_TICKS + 30, (sl, you, t) -> form(sl, you, TailDevourer.ANGEL, FORM_TICKS)),
            new Show("forms", "chaos_gastric_juices", FORM_TICKS + 30, (sl, you, t) -> form(sl, you, TailDevourer.JUICES, FORM_TICKS)),
            new Show("forms", "tail_devourer", FORM_TICKS + 30, (sl, you, t) -> {
                form(sl, you, TailDevourer.TAIL_DEVOURER, FORM_TICKS);
                Later.run(sl, 120, () -> TailDevourerFxHigher.ringCloses(you, sl, 32));
            }),
            new Show("small", "dark_bolt", 30, (sl, you, t) -> TailDevourerFxHigher.darkBolt(you, t, sl)),
            new Show("small", "creeper_burst", 30, (sl, you, t) -> TailDevourerFxHigher.creeperBurst(you, sl)),
            new Show("small", "ender_blink", 30, (sl, you, t) -> TailDevourerFxHigher.enderBlink(sl, you.position(), ahead(you, 7, 0))));

    // --- what needs more than one call

    private static void maws(ServerLevel sl, ServerPlayer you, boolean allSides) {
        TailDevourerFxHigher.maw(you, sl, 50, allSides);
        for (int i = 0; i < 3; i++) {
            int colour = i == 0 ? FIRE : i == 1 ? SOUL : POISON;
            Later.run(sl, 14 + i * 11, () -> TailDevourerFxHigher.swallowed(you, sl, ahead(you, 4, 1.4), colour));
        }
        Later.run(sl, 48, () -> TailDevourerFxHigher.mawShuts(you, sl));
    }

    /** As in the game: down here, a fin for a second and a half, up there. */
    private static void breach(ServerLevel sl, ServerPlayer you) {
        Vec3 from = you.position(), way = Spells.flatLook(you).scale(0.55);
        TailDevourerFxHigher.breachDives(you, sl);
        Later.times(sl, 4, 1, 30, i -> TailDevourerFxHigher.breachSwims(you, sl, Spells.groundAt(you, sl, from.add(way.scale(i)).add(0, 1, 0)), way));
        Later.run(sl, 36, () -> TailDevourerFxHigher.breachUp(you, sl, Spells.groundAt(you, sl, from.add(way.scale(31)).add(0, 1, 0)), 5));
    }

    private static void strikes(ServerLevel sl, ServerPlayer you, LivingEntity target) {
        TailDevourerFxHigher.nineStrikes(you, sl);
        for (int i = 0; i < 9; i++) {
            int slot = i;
            Later.run(sl, 8 + i * 2, () -> TailDevourerFxHigher.headStrikes(you, sl, slot, target, slot == 8 ? 0xA8324A : ALL.get(slot)));
        }
    }

    private static void form(ServerLevel sl, ServerPlayer you, int shape, int ticks) {
        TailDevourerFxHigher.formBegins(you, sl, shape);
        Later.repeat(sl, 1, ticks, t -> {
            if (you.hasDisconnected() || !you.isAlive() || you.level() != sl) return false;
            TailDevourerFxHigher.formBeats(you, sl, shape, t + 1);
            return true;
        }, () -> TailDevourerFxHigher.formEnds(you, sl, shape));
    }

    private static Vec3 ahead(ServerPlayer you, double far, double up) {
        return Spells.groundAt(you, you.level(), you.position().add(Spells.flatLook(you).scale(far)).add(0, 1, 0)).add(0, up, 0);
    }

    private static Vec3 middle(LivingEntity one) {
        return one.position().add(0, one.getBbHeight() * 0.6, 0);
    }

    // =========================
    // The command
    // =========================

    private static List<LivingEntity> near(ServerPlayer you) {
        List<LivingEntity> all = new ArrayList<>(you.level().getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(12), one -> one != you && one.isAlive()));
        all.sort(Comparator.comparingDouble(you::distanceToSqr));
        return all;
    }

    private static List<String> names() {
        List<String> names = new ArrayList<>(List.of("all"));
        SHOWS.stream().map(Show::group).distinct().forEach(names::add);
        for (Show show : SHOWS) if (!names.contains(show.name())) names.add(show.name());
        return names;
    }

    /** All of them, a group, or the one of that name. */
    private static List<Show> called(String name) {
        return SHOWS.stream().filter(show -> name.equals("all") || show.group().equals(name) || show.name().equals(name)).toList();
    }

    private static void play(ServerLevel sl, ServerPlayer you, Show show) {
        List<LivingEntity> near = near(you);
        show.play().play(sl, you, near.isEmpty() ? you : near.getFirst());
    }

    private static void oneByOne(ServerLevel sl, ServerPlayer you, List<Show> shows) {
        int at = 0;
        for (Show show : shows) {
            Later.run(sl, at, () -> {
                if (you.hasDisconnected() || you.level() != sl) return;
                you.sendSystemMessage(Component.literal(show.name()));
                play(sl, you, show);
            });
            at += show.ticks() + 10;
        }
    }

    @SubscribeEvent
    public static void onRegisterTailDevourerFxHigher(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("taildevourerfxhigher")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("name", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(names(), builder))
                        .executes(ctx -> {
                            ServerPlayer you = ctx.getSource().getPlayerOrException();
                            ServerLevel sl = ctx.getSource().getLevel();
                            String name = StringArgumentType.getString(ctx, "name");
                            List<Show> shows = called(name);
                            if (shows.isEmpty()) {
                                ctx.getSource().sendFailure(Component.literal("No display called " + name + ". There are: " + String.join(", ", names())));
                                return 0;
                            }
                            if (shows.size() == 1) play(sl, you, shows.getFirst());
                            else oneByOne(sl, you, shows);
                            return shows.size();
                        })));
    }
}
