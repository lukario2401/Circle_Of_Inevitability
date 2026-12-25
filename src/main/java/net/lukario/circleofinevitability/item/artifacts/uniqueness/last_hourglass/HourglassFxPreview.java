package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SandBody;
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
import java.util.Comparator;
import java.util.List;

/**
 * /hourglassfx: every look and sound of The Last Hourglass in front of you, without fighting, hurting or changing anyone.
 * Game masters only.
 *
 *   /hourglassfx all               every moment one after another, each named in chat (about four minutes)
 *   /hourglassfx hour_dusk         just that one (TAB lists the names)
 *
 * What happens to a foe uses the nearest creature within 12 blocks, or you when there is none (a few zombies make the pack, the
 * outbreak and the equilibrium worth seeing). What is shown is taken off again. To add one, add a Show to SHOWS.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class HourglassFxPreview {

    private HourglassFxPreview() {}

    @FunctionalInterface
    private interface Play {
        void play(ServerLevel sl, ServerPlayer you, LivingEntity target);
    }

    private record Show(String name, int ticks, Play play) {}

    private static final List<Show> SHOWS = List.of(
            // the glass and the Hours
            new Show("unsealed", 80, (sl, you, t) -> HourglassFx.unsealed(you)),
            new Show("sealing", 150, (sl, you, t) -> {
                HourglassFx.sealingBegins(you, 110);
                Later.run(sl, 110, () -> HourglassFx.sealed(you));
            }),
            new Show("sealing_broken", 90, (sl, you, t) -> {
                HourglassFx.sealingBegins(you, 600);
                Later.run(sl, 60, () -> HourglassFx.sealingBroken(you));
            }),
            new Show("hour_morning", 70, (sl, you, t) -> HourglassFx.hourTurns(you, 0)),
            new Show("hour_noon", 200, (sl, you, t) -> hour(sl, you, 1)),
            new Show("hour_dusk", 200, (sl, you, t) -> hour(sl, you, 2)),
            new Show("hour_midnight", 260, (sl, you, t) -> hour(sl, you, 3)),
            new Show("hours_end", 60, (sl, you, t) -> HourglassFx.hoursEnd(you)),

            // the disease
            new Show("infected", 40, (sl, you, t) -> HourglassFx.infected(you, t)),
            new Show("wind_carries", 40, (sl, you, t) -> HourglassFx.windCarries(you, t)),
            new Show("sand_changes", 50, (sl, you, t) -> HourglassFx.sandChanges(you, t)),
            new Show("outbreak", 60, (sl, you, t) -> HourglassFx.outbreak(you, foes(you))),
            new Show("collapse", 80, (sl, you, t) -> HourglassFx.collapse(you, ahead(you, 5), foes(you))),
            new Show("hollowed", 140, (sl, you, t) -> {
                HourglassFx.hollowed(you, t, 300);
                Later.run(sl, 110, () -> HourglassFx.hollowEnds(t));
            }),
            new Show("husk", 150, (sl, you, t) -> {
                HourglassFx.huskRises(you, t);
                Later.run(sl, 90, () -> HourglassFx.huskCrumbles(t));
            }),

            // long fights and time
            new Show("long_fight_slows", 60, (sl, you, t) -> HourglassFx.longFightSlows(you, t)),
            new Show("long_fight_rusts", 60, (sl, you, t) -> HourglassFx.longFightRusts(you, t)),
            new Show("long_fight_old_age", 180, (sl, you, t) -> HourglassFx.longFightOldAge(you, t, 160)),
            new Show("no_outcome", 40, (sl, you, t) -> HourglassFx.noOutcome(you, t == you ? null : t)),
            new Show("river_jumps", 50, (sl, you, t) -> Later.times(sl, 0, 14, 3, i -> HourglassFx.riverJumps(you, t))),
            new Show("shot_sinks", 40, (sl, you, t) -> HourglassFx.shotSinks(t)),
            new Show("obsolete", 90, (sl, you, t) -> {
                HourglassFx.obsolete(you, t);
                Later.times(sl, 52, 12, 2, i -> HourglassFx.obsoleteHit(you, t));
            }),

            // entropy, one way, the ash
            new Show("entropy", 60, (sl, you, t) -> Later.times(sl, 0, 10, 5, i -> HourglassFx.entropy(t))),
            new Show("one_way", 60, (sl, you, t) -> Later.times(sl, 0, 20, 3, i -> HourglassFx.oneWay(t))),
            new Show("ash", 110, (sl, you, t) -> {
                Later.times(sl, 0, 1, 80, i -> HourglassFx.ashSpreads(sl, ahead(you, 3).add(Vec3.directionFromRotation(0, i * 37f).scale(i * 0.05))));
                Later.times(sl, 30, 12, 3, i -> HourglassFx.ashFireDies(sl, ahead(you, 3 + i)));
                Later.times(sl, 60, 10, 3, i -> HourglassFx.ashCrumbles(sl, ahead(you, 3 + i)));
            }),

            // filed hits and balance
            new Show("filed_lands", 110, (sl, you, t) -> {
                HourglassFx.filed(you, 60);
                Later.run(sl, 60, () -> HourglassFx.filedLands(you));
            }),
            new Show("filed_dropped", 100, (sl, you, t) -> {
                HourglassFx.filed(you, 60);
                Later.run(sl, 60, () -> HourglassFx.filedDropped(you));
            }),
            new Show("passed_down", 50, (sl, you, t) -> HourglassFx.passedDown(you, t)),
            new Show("equilibrium", 80, (sl, you, t) -> HourglassFx.equilibrium(you, foes(you), false)),
            new Show("great_equilibrium", 80, (sl, you, t) -> HourglassFx.equilibrium(you, foes(you), true)),

            // saves
            new Show("one_virus", 90, (sl, you, t) -> HourglassFx.oneVirus(you, ahead(you, 3), t)),
            new Show("self", 190, (sl, you, t) -> {
                HourglassFx.selfRises(you, t);
                Later.run(sl, 120, () -> HourglassFx.selfCrumbles(t));
            }),
            new Show("self_takes_blow", 130, (sl, you, t) -> {
                HourglassFx.selfRises(you, t);
                Later.run(sl, 70, () -> HourglassFx.selfTakesBlow(you, t));
            }),
            new Show("heart_lost", 60, (sl, you, t) -> HourglassFx.heartLost(you)),

            // the end
            new Show("ragnarok_small", 400, (sl, you, t) -> {
                HourglassFx.ragnarokBegins(you, 16, 300, false);
                Later.run(sl, 300, () -> HourglassFx.ragnarokEnds(you, 16, false));
            }),
            new Show("ragnarok_great", 760, (sl, you, t) -> {
                HourglassFx.ragnarokBegins(you, 48, 600, true);
                Later.run(sl, 300, () -> HourglassFx.ragnarokHorn(you, 1));
                Later.run(sl, 600, () -> HourglassFx.ragnarokEnds(you, 48, true));
            }),
            new Show("ragnarok_stops", 260, (sl, you, t) -> {
                HourglassFx.ragnarokBegins(you, 48, 600, true);
                Later.run(sl, 160, () -> HourglassFx.ragnarokStops(you, 48));
            }),
            new Show("ragnarok_horn_breaks", 140, (sl, you, t) -> HourglassFx.ragnarokHorn(you, 2)),
            new Show("ragnarok_takes", 70, (sl, you, t) -> HourglassFx.ragnarokTakes(t, false)),
            new Show("ragnarok_takes_boss", 60, (sl, you, t) -> HourglassFx.ragnarokTakes(t, true)),
            new Show("certain_death", 120, (sl, you, t) -> {
                HourglassFx.certainDeathReady(you);
                Later.run(sl, 45, () -> HourglassFx.certainDeath(you, t));
            }),

            // prices
            new Show("slow_start", 70, (sl, you, t) -> {
                HourglassFx.slowStart(you);
                Later.run(sl, 40, () -> HourglassFx.slowStartOver(you));
            }),
            new Show("ages", 50, (sl, you, t) -> HourglassFx.ages(you)),
            new Show("no_healing", 40, (sl, you, t) -> HourglassFx.noHealing(you)),
            new Show("spoils", 40, (sl, you, t) -> HourglassFx.spoils(you)),
            new Show("rested", 60, (sl, you, t) -> HourglassFx.rested(you)),
            // whoever was left dressed or under a sky by a preview that was cut short
            new Show("clean_up", 10, (sl, you, t) -> {
                HourglassFx.hoursEnd(you);
                for (LivingEntity one : near(you)) SandBody.takeOff(one);
                SandBody.takeOff(you);
            }));

    /** An Hour with the one before it, so that the hand has somewhere to come from; the sky lifts at the end. */
    private static void hour(ServerLevel sl, ServerPlayer you, int hour) {
        HourglassFx.hourTurns(you, hour);
        Later.run(sl, hour == 3 ? 230 : 170, () -> HourglassFx.hoursEnd(you));
    }

    private static Vec3 ahead(ServerPlayer you, double blocks) {
        return you.position().add(Spells.flatLook(you).scale(blocks));
    }

    private static List<LivingEntity> near(ServerPlayer you) {
        List<LivingEntity> all = new ArrayList<>(you.level().getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(12), one -> one != you && one.isAlive()));
        all.sort(Comparator.comparingDouble(you::distanceToSqr));
        return all;
    }

    /** All of them, or you alone. */
    private static List<LivingEntity> foes(ServerPlayer you) {
        List<LivingEntity> near = near(you);
        return near.isEmpty() ? List.of(you) : near;
    }

    private static List<String> names() {
        List<String> names = new ArrayList<>(List.of("all"));
        for (Show show : SHOWS) names.add(show.name);
        return names;
    }

    private static void play(ServerLevel sl, ServerPlayer you, Show show) {
        show.play.play(sl, you, foes(you).getFirst());
    }

    private static void oneByOne(ServerLevel sl, ServerPlayer you) {
        int at = 0;
        for (Show show : SHOWS) {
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
        event.getDispatcher().register(Commands.literal("hourglassfx")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("name", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(names(), builder))
                        .executes(ctx -> {
                            ServerPlayer you = ctx.getSource().getPlayerOrException();
                            ServerLevel sl = ctx.getSource().getLevel();
                            String name = StringArgumentType.getString(ctx, "name");
                            if (name.equals("all")) {
                                oneByOne(sl, you);
                                return 1;
                            }
                            for (Show show : SHOWS) {
                                if (!show.name.equals(name)) continue;
                                play(sl, you, show);
                                return 1;
                            }
                            ctx.getSource().sendFailure(Component.literal("No moment called " + name + ". There are: " + String.join(", ", names())));
                            return 0;
                        })));
    }
}
