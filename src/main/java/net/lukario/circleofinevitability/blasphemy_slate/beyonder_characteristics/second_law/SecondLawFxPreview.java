package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.BodyPose;
import net.lukario.circleofinevitability.status.Rot;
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
 * /secondlawfx: every look and sound of the disease, the Rot and keys 1 to 3 of the Second Law Pathway in front of you, without
 * casting anything or making anyone ill. Game masters only.
 *
 *   /secondlawfx all              every display one after another, each named in chat
 *   /secondlawfx symptoms         every symptom one after another
 *   /secondlawfx symptom_fever    just that one (TAB lists the names)
 *
 * What stands on a target uses the nearest mob within 12 blocks, or you when there is none. To add one, add a Show to SHOWS.
 */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability")
public final class SecondLawFxPreview {

    private SecondLawFxPreview() {}

    @FunctionalInterface
    private interface Play {
        void play(ServerLevel sl, ServerPlayer you, LivingEntity target);
    }

    private record Show(String name, int ticks, Play play) {}

    private static final List<String> SYMPTOMS = List.of("fever", "sores", "cough", "fatigue", "delirium", "laziness", "obesity", "degeneracy", "necrosis",
            "tumours", "brittle_blood", "failing_mind", "short_course", "senescence", "deafness", "sleeplessness", "weightlessness", "displacement",
            "black_blood", "lead_limbs", "photophobia", "sleeping_sickness", "burning_blood", "relapse", "grave_call", "stolen_vigour", "puppet_limbs",
            "ill_luck", "storm_in_the_lungs");

    private static final List<Show> SHOWS = shows();

    private static List<Show> shows() {
        List<Show> shows = new ArrayList<>(List.of(
                new Show("caught", 40, (sl, you, t) -> SecondLawFx.caught(sl, you, t)),
                new Show("falls_ill", 80, (sl, you, t) -> SecondLawFx.fallsIll(sl, t)),
                new Show("crisis", 140, (sl, you, t) -> SecondLawFx.inCrisis(sl, t, 130, true)),
                new Show("cured", 40, (sl, you, t) -> SecondLawFx.cured(sl, t, false)),
                new Show("burned_out", 40, (sl, you, t) -> SecondLawFx.cured(sl, t, true)),
                new Show("sick_death", 80, (sl, you, t) -> SecondLawFx.sickDeath(sl, t)),
                new Show("burst", 50, (sl, you, t) -> SecondLawFx.burst(sl, ahead(you, 4).add(0, 0.9, 0), 4)),
                new Show("leap", 30, (sl, you, t) -> SecondLawFx.leap(sl, you, t, false)),
                new Show("leap_spark", 30, (sl, you, t) -> SecondLawFx.leap(sl, you, t, true)),
                new Show("sample", 60, (sl, you, t) -> SecondLawFx.sample(sl, you, t, "relapse")),
                new Show("rot_stages", 260, (sl, you, t) -> {
                    Rot.Stage[] stages = Rot.Stage.values();
                    Later.times(sl, 0, 60, stages.length - 1, i -> SecondLawFx.rotStage(sl, t, stages[i], stages[i + 1]));
                    Later.run(sl, 250, () -> SecondLawFx.rotStage(sl, t, Rot.Stage.ENDED, Rot.Stage.NONE));
                }),
                new Show("rotting", 100, (sl, you, t) -> Later.times(sl, 0, 20, 5, i -> SecondLawFx.rotting(sl, t, 60))),
                new Show("purified", 40, (sl, you, t) -> SecondLawFx.purified(sl, t)),

                new Show("ulcer", 130, (sl, you, t) -> SecondLawFx.ulcer(sl, you, 4, 2, 120)),
                new Show("spit", 40, (sl, you, t) -> SecondLawFx.spit(you, sl, 16, one -> {})),
                new Show("coated", 160, (sl, you, t) -> Later.times(sl, 0, 25, 6, i -> SecondLawFx.coated(sl, you, 5 - i))),
                new Show("coated_hit", 30, (sl, you, t) -> SecondLawFx.coatedHit(sl, t)),
                new Show("tainted", 120, (sl, you, t) -> SecondLawFx.tainted(sl, ahead(you, 3))),
                new Show("sickbed", 130, (sl, you, t) -> {
                    BodyPose.hold(t, SecondLawPatient.bedPose(t));
                    SecondLawFx.sickbed(sl, t, 100);
                    Later.times(sl, 20, 20, 4, i -> SecondLawFx.sickbedBreath(sl, t));
                    Later.run(sl, 100, () -> {
                        BodyPose.release(t);
                        SecondLawFx.sickbedEnd(sl, t);
                    });
                }),

                new Show("take_office", 130, (sl, you, t) -> SecondLawFx.takeOffice(sl, you, near(you))),
                new Show("pending_approval", 180, (sl, you, t) -> SecondLawFx.pendingApproval(sl, you, t, 160)),
                new Show("filed_denied", 160, (sl, you, t) -> {
                    Later.times(sl, 0, 12, 3, i -> SecondLawFx.filed(sl, t, 60));
                    Later.times(sl, 60, 12, 3, i -> SecondLawFx.denied(sl, t));
                }),
                new Show("filed_approved", 100, (sl, you, t) -> {
                    SecondLawFx.filed(sl, t, 60);
                    Later.run(sl, 60, () -> SecondLawFx.approved(sl, t));
                }),
                new Show("pass_it_down", 120, (sl, you, t) -> {                                  // the red lines run to your real staff only
                    SecondLawFx.passItDown(sl, you, 100);
                    Later.times(sl, 30, 30, 2, i -> SecondLawFx.passed(sl, you, t));
                }),
                new Show("loophole", 120, (sl, you, t) -> SecondLawFx.loophole(sl, t, 100)),
                new Show("loophole_used", 120, (sl, you, t) -> SecondLawFx.loopholeUsed(sl, t, 100)),
                new Show("read_superior", 110, (sl, you, t) -> {
                    List<LivingEntity> under = near(you);
                    under.remove(t);
                    Later.times(sl, 0, 10, 10, i -> SecondLawFx.readSuperior(you, sl, t, under, under.isEmpty() ? you : under.getFirst()));
                }),

                new Show("corrupt", 140, (sl, you, t) -> SecondLawFx.corrupt(sl, you, t, 120)),
                new Show("hollowed", 70, (sl, you, t) -> SecondLawFx.hollowed(sl, t)),
                new Show("hollow_mark", 100, (sl, you, t) -> Later.times(sl, 0, 20, 4, i -> SecondLawFx.hollowMark(you, t))),
                new Show("counterpart", 100, (sl, you, t) -> SecondLawFx.counterpart(sl, you, t)),
                new Show("counterpart_mark", 100, (sl, you, t) -> Later.times(sl, 0, 20, 4, i -> SecondLawFx.counterpartMark(you, t))),
                new Show("feeds", 40, (sl, you, t) -> SecondLawFx.feeds(sl, t, you)),
                new Show("collapse", 100, (sl, you, t) -> SecondLawFx.collapse(sl, you, ahead(you, 9), near(you))),
                new Show("hollow_death", 100, (sl, you, t) -> SecondLawFx.hollowDeath(sl, t)),
                new Show("panics", 80, (sl, you, t) -> SecondLawFx.panics(sl, t, 70))));
        for (String id : SYMPTOMS) {
            boolean everySecond = List.of("fever", "tumours", "senescence", "black_blood", "lead_limbs", "photophobia").contains(id);
            shows.add(new Show("symptom_" + id, 64, (sl, you, t) -> Later.times(sl, 0, 20, everySecond ? 3 : 1, i -> SecondLawFxSymptoms.show(sl, t, id, false))));
        }
        return List.copyOf(shows);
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
        List<String> names = new ArrayList<>(List.of("all", "symptoms"));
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
        event.getDispatcher().register(Commands.literal("secondlawfx")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("name", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(names(), builder))
                        .executes(ctx -> {
                            ServerPlayer you = ctx.getSource().getPlayerOrException();
                            ServerLevel sl = ctx.getSource().getLevel();
                            String name = StringArgumentType.getString(ctx, "name");
                            if (name.equals("all") || name.equals("symptoms")) {
                                oneByOne(sl, you, SHOWS.stream().filter(show -> name.equals("all") || show.name.startsWith("symptom_")).toList());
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
