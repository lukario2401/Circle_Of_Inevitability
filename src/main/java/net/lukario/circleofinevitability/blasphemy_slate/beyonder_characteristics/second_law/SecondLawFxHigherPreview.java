package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.HiddenBody;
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
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * /secondlawfxhigher: every look and sound of keys 4 and 5 and the Mythical Forms of the Second Law Pathway in front of you, without
 * casting anything or making anyone ill. Game masters only.
 *
 *   /secondlawfxhigher all                every display one after another, each named in chat
 *   /secondlawfxhigher forms              the four Mythical Forms one after another
 *   /secondlawfxhigher form_time_giant    just that one (TAB lists the names)
 *
 * What stands on a target uses the nearest mob within 12 blocks, or you when there is none; so do the forms, which are drawn on a
 * body that is not really grown (look at yourself with F5, and walk). To add one, add a Show to SHOWS.
 */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability")
public final class SecondLawFxHigherPreview {

    private SecondLawFxHigherPreview() {}

    @FunctionalInterface
    private interface Play {
        void play(ServerLevel sl, ServerPlayer you, LivingEntity target);
    }

    private record Show(String name, int ticks, Play play) {}

    private static final List<Show> SHOWS = shows();

    private static List<Show> shows() {
        List<Show> shows = new ArrayList<>(List.of(
                new Show("release", 60, (sl, you, t) -> SecondLawFxHigher.release(sl, you, you.position(), 12)),
                new Show("release_ahead", 60, (sl, you, t) -> SecondLawFxHigher.release(sl, you, ahead(you, 14), 12)),
                new Show("release_wide", 80, (sl, you, t) -> SecondLawFxHigher.release(sl, you, you.position(), 40)),
                new Show("let_it_sleep", 60, (sl, you, t) -> SecondLawFxHigher.letItSleep(sl, you, near(you), 100)),
                new Show("outbreak", 50, (sl, you, t) -> SecondLawFxHigher.outbreak(sl, you, near(you))),
                new Show("mutate", 50, (sl, you, t) -> SecondLawFxHigher.mutate(sl, you, near(you))),
                new Show("patient_zero", 240, (sl, you, t) -> {
                    long until = sl.getGameTime() + 180;
                    SecondLawFxHigher.patientZero(sl, you, t, 400, () -> sl.getGameTime() < until);
                }),
                new Show("call_it_back", 60, (sl, you, t) -> SecondLawFxHigher.callItBack(sl, you, t, 4)),
                new Show("call_it_back_self", 60, (sl, you, t) -> SecondLawFxHigher.callItBack(sl, you, you, 4)),

                new Show("rot_away", 230, (sl, you, t) -> {
                    SecondLawFxHigher.rotAway(sl, you, t, 200);
                    Later.run(sl, 100, () -> SecondLawFxHigher.rotAwayDrop(sl, t));
                    Later.run(sl, 200, () -> SecondLawFxHigher.rotAwayEnd(sl, t, false));
                }),
                new Show("rot_away_death", 160, (sl, you, t) -> {
                    SecondLawFxHigher.rotAway(sl, you, t, 80);
                    Later.run(sl, 80, () -> SecondLawFxHigher.rotAwayEnd(sl, t, true));
                }),
                new Show("dissolve", 130, (sl, you, t) -> {
                    SecondLawFxHigher.dissolve(sl, t, 100);
                    Later.times(sl, 0, 3, 33, i -> SecondLawFxHigher.dissolveDrifts(sl, t));
                    Later.run(sl, 100, () -> SecondLawFxHigher.dissolveEnd(sl, t));
                }),
                new Show("divide", 90, (sl, you, t) -> SecondLawFxHigher.divide(sl, you, ahead(you, 3), 60)),
                new Show("avatar_stands", 40, (sl, you, t) -> SecondLawFxHigher.avatarStands(sl, t)),
                new Show("avatar_mark", 100, (sl, you, t) -> Later.times(sl, 0, 20, 4, i -> SecondLawFxHigher.avatarMark(you, t))),
                new Show("trade_places", 40, (sl, you, t) -> SecondLawFxHigher.tradePlaces(sl, you.position(), t == you ? ahead(you, 6) : t.position())),
                new Show("avatar_returns", 60, (sl, you, t) -> SecondLawFxHigher.avatarReturns(sl, ahead(you, 6), you)),
                new Show("avatar_dies", 60, (sl, you, t) -> SecondLawFxHigher.avatarReturns(sl, ahead(you, 6), null)),
                new Show("reservoir", 70, (sl, you, t) -> SecondLawFxHigher.reservoir(sl, you, t)),
                new Show("reservoir_mark", 100, (sl, you, t) -> Later.times(sl, 0, 20, 4, i -> SecondLawFxHigher.reservoirMark(you, t))),
                new Show("grows_out_of", 90, (sl, you, t) -> SecondLawFxHigher.growsOutOf(sl, t, t.position())),
                new Show("embodiment", 50, (sl, you, t) -> SecondLawFxHigher.embodiment(sl, t)),
                new Show("burst_certain_death", 60, (sl, you, t) -> burst(sl, you, t, true, 8)),
                new Show("burst_sure_hit", 60, (sl, you, t) -> burst(sl, you, t, false, 24))));
        for (SecondLawForms.Shape shape : SecondLawForms.Shape.values()) {
            shows.add(new Show("form_" + shape.name().toLowerCase(Locale.ROOT), 330, (sl, you, t) -> form(sl, you, t, shape)));
        }
        return List.copyOf(shows);
    }

    /** Whoever stands there comes apart, strikes everyone near, and gathers again where it was. */
    private static void burst(ServerLevel sl, ServerPlayer you, LivingEntity t, boolean certainDeath, double radius) {
        Vec3 from = t.getBoundingBox().getCenter();
        SecondLawFxHigher.burst(sl, t, certainDeath, radius);
        HiddenBody.hide(t, 10);
        for (LivingEntity one : near(you)) if (one != t) SecondLawFxHigher.burstLance(sl, from, one, certainDeath);
        Later.run(sl, 8, () -> SecondLawFxHigher.burstGathers(sl, t, t.position(), certainDeath));
    }

    /** Fifteen seconds of a form, with a few blows landing on it. */
    private static void form(ServerLevel sl, ServerPlayer you, LivingEntity t, SecondLawForms.Shape shape) {
        SecondLawFxHigher.form(sl, t, shape, 300);
        Later.times(sl, 20, 20, 13, i -> {
            if (t.isAlive()) SecondLawFxHigher.formBreathes(sl, t, shape);
        });
        Later.times(sl, 100, 50, 3, i -> {
            if (shape.isSwollen()) SecondLawFxHigher.formSore(sl, t);
            else if (shape == SecondLawForms.Shape.GOD_OF_DECAY && t != you) SecondLawFxHigher.formAges(sl, t, you);
        });
        Later.run(sl, 300, () -> SecondLawFxHigher.formEnd(sl, t, shape));
    }

    private static Vec3 ahead(ServerPlayer you, double blocks) {
        return you.position().add(Spells.flatLook(you).scale(blocks));
    }

    private static List<LivingEntity> near(ServerPlayer you) {
        List<LivingEntity> all = new ArrayList<>(you.level().getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(12), one -> one != you && one.isAlive()));
        all.sort(Comparator.comparingDouble(you::distanceToSqr));
        return all;
    }

    private static List<String> names() {
        List<String> names = new ArrayList<>(List.of("all", "forms"));
        for (Show show : SHOWS) names.add(show.name);
        return names;
    }

    private static void play(ServerLevel sl, ServerPlayer you, Show show) {
        List<LivingEntity> near = near(you);
        show.play.play(sl, you, near.isEmpty() ? you : near.getFirst());
    }

    private static void oneByOne(ServerLevel sl, ServerPlayer you, List<Show> shows) {
        int at = 0;
        for (Show show : shows) {
            Later.run(sl, at, () -> {
                if (you.hasDisconnected() || you.level() != sl) return;
                you.sendSystemMessage(Component.literal(show.name));
                play(sl, you, show);
            });
            at += show.ticks + 10;
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("secondlawfxhigher")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("name", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(names(), builder))
                        .executes(ctx -> {
                            ServerPlayer you = ctx.getSource().getPlayerOrException();
                            ServerLevel sl = ctx.getSource().getLevel();
                            String name = StringArgumentType.getString(ctx, "name");
                            if (name.equals("all") || name.equals("forms")) {
                                oneByOne(sl, you, SHOWS.stream().filter(show -> name.equals("all") || show.name.startsWith("form_")).toList());
                                return 1;
                            }
                            for (Show show : SHOWS) {
                                if (!show.name.equals(name)) continue;
                                play(sl, you, show);
                                return 1;
                            }
                            ctx.getSource().sendFailure(Component.literal("No display called " + name + ". There are: " + String.join(", ", names())));
                            return 0;
                        })));
    }
}
