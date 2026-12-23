package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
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
 * /secondlawfxhighest: every look and sound of keys 6 and 7 of the Second Law Pathway in front of you, without casting anything
 * or hurting anyone. Game masters only.
 *
 *   /secondlawfxhighest all             every display one after another, each named in chat
 *   /secondlawfxhighest certain_death   just that one (TAB lists the names)
 *
 * What stands on a target uses the nearest mob within 12 blocks, or you when there is none. The wide fields have their real
 * size, but last only a few seconds here. To add one, add a Show to SHOWS.
 */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability")
public final class SecondLawFxHighestPreview {

    private SecondLawFxHighestPreview() {}

    @FunctionalInterface
    private interface Play {
        void play(ServerLevel sl, ServerPlayer you, LivingEntity target);
    }

    private record Show(String name, int ticks, Play play) {}

    private static final List<Show> SHOWS = List.of(
            new Show("decline", 220, (sl, you, t) -> decline(sl, you, 48)),
            new Show("decline_widest", 220, (sl, you, t) -> decline(sl, you, 128)),
            new Show("certain_death", 70, (sl, you, t) -> {
                Vec3 from = you.getEyePosition(), to = from.add(you.getLookAngle().scale(64));
                SecondLawFxHighest.certainDeathGathers(sl, you, 20);
                Later.run(sl, 20, () -> SecondLawFxHighest.certainDeath(sl, you, from, to));
            }),
            new Show("certain_death_at_once", 50, (sl, you, t) -> SecondLawFxHighest.certainDeath(sl, you, you.getEyePosition(), you.getEyePosition().add(you.getLookAngle().scale(64)))),
            new Show("certain_death_on_you", 70, (sl, you, t) -> {                                  // as its victim sees it: from the nearest creature
                if (t == you) return;
                Spells.face(t, you.getEyePosition());
                Vec3 from = t.getEyePosition(), to = from.add(t.getLookAngle().scale(64));
                SecondLawFxHighest.certainDeathGathers(sl, t, 20);
                Later.run(sl, 20, () -> SecondLawFxHighest.certainDeath(sl, t, from, to));
            }),
            new Show("certainly_dies", 80, (sl, you, t) -> SecondLawFxHighest.certainlyDies(sl, t)),
            new Show("dying", 260, (sl, you, t) -> {
                SecondLawFxHighest.dying(sl, t, 400);
                Later.run(sl, 220, () -> SecondLawFxHighest.dying(sl, t, 0));
            }),
            new Show("sure_hit", 50, (sl, you, t) -> SecondLawFxHighest.sureHit(sl, you, List.of(you.getEyePosition().add(0, -0.3, 0), t.getBoundingBox().getCenter()), t)),
            new Show("sure_hit_corners", 60, (sl, you, t) -> {
                Vec3 look = Spells.flatLook(you), right = Spells.rightOf(you), eye = you.getEyePosition();
                SecondLawFxHighest.sureHit(sl, you, List.of(eye.add(0, -0.3, 0), eye.add(look.scale(7)), eye.add(look.scale(9)).add(right.scale(6)), t == you ? eye.add(look.scale(15)).add(right.scale(5)) : t.getBoundingBox().getCenter()), t);
            }),
            new Show("sure_hit_arm", 110, (sl, you, t) -> {
                SecondLawFxHighest.sureHitArm(sl, t, 100);
                Later.times(sl, 30, 25, 3, i -> SecondLawFxHighest.sureHitWhip(sl, t, you));
            }),
            new Show("sure_hit_whip", 30, (sl, you, t) -> SecondLawFxHighest.sureHitWhip(sl, you, t)),
            new Show("left_hand", 160, (sl, you, t) -> hand(sl, t, false)),
            new Show("left_hand_grown", 160, (sl, you, t) -> hand(sl, t, true)),
            new Show("left_hand_yours", 160, (sl, you, t) -> hand(sl, you, false)),
            new Show("hand_fills", 90, (sl, you, t) -> Later.times(sl, 0, 5, 14, i -> SecondLawFxHighest.handFills(you, t))),
            new Show("hand_holds", 70, (sl, you, t) -> Later.times(sl, 0, 20, 3, i -> {
                for (LivingEntity one : near(you)) SecondLawFxHighest.handHolds(sl, one);
            })),
            new Show("withering_palm", 100, (sl, you, t) -> palm(sl, t)),
            new Show("withering_palm_yours", 100, (sl, you, t) -> palm(sl, you)),
            new Show("grave_dirt", 60, (sl, you, t) -> {
                SecondLawFxHighest.graveDirt(sl, you);
                Vec3 from = you.getEyePosition().add(0, -0.3, 0);
                for (int i = 0; i < 12; i++) SecondLawFxHighest.graveDirtPiece(sl, from, from.add(you.getLookAngle().scale(24)).add(sl.getRandom().nextGaussian(), sl.getRandom().nextGaussian(), sl.getRandom().nextGaussian()), i % 2 == 0);
            }),

            new Show("pace_faster", 180, (sl, you, t) -> SecondLawFxHighest.pace(sl, you, you.position(), 24, 160, SecondLawTime.Pace.FASTER)),
            new Show("pace_slower", 220, (sl, you, t) -> SecondLawFxHighest.pace(sl, you, you.position(), 24, 200, SecondLawTime.Pace.SLOWER)),
            new Show("pace_broken", 180, (sl, you, t) -> SecondLawFxHighest.pace(sl, you, you.position(), 24, 160, SecondLawTime.Pace.BROKEN)),
            new Show("no_beginning", 70, (sl, you, t) -> SecondLawFxHighest.cut(sl, t, t, SecondLawTime.Cut.NO_BEGINNING)),
            new Show("no_process", 70, (sl, you, t) -> SecondLawFxHighest.cut(sl, you, t, SecondLawTime.Cut.NO_PROCESS)),
            new Show("no_outcome", 160, (sl, you, t) -> {
                SecondLawFxHighest.cut(sl, you, t, SecondLawTime.Cut.NO_OUTCOME);
                Later.times(sl, 70, 40, 2, i -> SecondLawFxHighest.noOutcome(sl, t));
            }),
            new Show("old_age", 330, (sl, you, t) -> {
                SecondLawFxHighest.oldAge(sl, you, t, 240);
                Later.run(sl, 240, () -> SecondLawFxHighest.turnsToDust(sl, t));
            }),
            new Show("years_fall", 260, (sl, you, t) -> {
                Vec3 at = you.position();
                SecondLawFxHighest.yearsFall(sl, you, at, 48, 240);
                Later.times(sl, 20, 20, 11, i -> SecondLawFxHighest.yearPasses(sl, at, 48, i + 1));
            }),
            new Show("obsolete", 80, (sl, you, t) -> {
                SecondLawFxHighest.obsolete(sl, you, ahead(you, 4).add(0, 1, 0), 1);
                SecondLawFxHighest.obsolete(sl, you, ahead(you, 14).add(0, 3.5, 0), 5);
            }),
            new Show("arrow", 260, (sl, you, t) -> {
                SecondLawFxHighest.arrow(sl, you, ahead(you, 8), 64, 240);
                Later.times(sl, 60, 60, 3, i -> SecondLawFxHighest.arrowForbids(sl, t));
            }),
            new Show("equilibrium", 140, (sl, you, t) -> {
                SecondLawFxHighest.equilibrium(sl, you, ahead(you, 5), 48, 100);
                Later.times(sl, 10, 10, 8, i -> {
                    for (LivingEntity one : near(you)) SecondLawFxHighest.warmthFlows(sl, one, you);
                });
            }),
            new Show("one_virus", 100, (sl, you, t) -> SecondLawFxHighest.oneVirus(sl, t)),
            new Show("ragnarok", 460, (sl, you, t) -> {                                             // its last 15 seconds
                Vec3 at = you.position();
                SecondLawFxHighest.ragnarok(sl, you, at, 96, 320);
                Later.times(sl, 20, 20, 15, i -> SecondLawFxHighest.ragnarokCounts(sl, at, 96, 15 - i));
                Later.run(sl, 320, () -> SecondLawFxHighest.ragnarokEnds(sl, at, 96));
            }),
            new Show("ragnarok_stopped", 230, (sl, you, t) -> {
                Vec3 at = you.position();
                SecondLawFxHighest.ragnarok(sl, you, at, 96, 1200);
                Later.times(sl, 20, 20, 6, i -> SecondLawFxHighest.ragnarokCounts(sl, at, 96, 59 - i));
                Later.run(sl, 145, () -> SecondLawFxHighest.ragnarokStopped(sl, at, 96));
            }));

    private static void decline(ServerLevel sl, ServerPlayer you, double radius) {
        SecondLawFxHighest.decline(sl, you, radius);
        Later.times(sl, 20, 20, 9, i -> SecondLawFxHighest.declineBreathes(sl, you, radius));
        Later.times(sl, 20, 2, 80, i -> SecondLawFxHighest.declineAges(sl, BlockPos.containing(ahead(you, 3 + i % 9)).offset(i % 7 - 3, -1, i % 5 - 2)));
        Later.times(sl, 40, 20, 6, i -> SecondLawFxHighest.declineWears(sl, ahead(you, 5).add(0, 1.2, 0)));
        Later.run(sl, 200, () -> SecondLawFxHighest.declineEnd(sl, you, radius));
    }

    private static void hand(ServerLevel sl, LivingEntity who, boolean grown) {
        SecondLawFxHighest.heartbeat(sl, who);
        Later.run(sl, SecondLawHand.HEARTBEAT, () -> SecondLawFxHighest.handRises(sl, who, SecondLawHand.HAND_TICKS, grown));
        Later.run(sl, SecondLawHand.HEARTBEAT + SecondLawHand.HAND_TICKS - 5, () -> SecondLawFxHighest.handFalls(sl, who));
    }

    private static void palm(ServerLevel sl, LivingEntity who) {
        SecondLawFxHighest.witheringPalm(sl, who, SecondLawDoom.PALM_TICKS);
        Later.times(sl, 15, 12, 4, i -> SecondLawFxHighest.palmWithers(sl, who, who.getEyePosition().add(who.getLookAngle().scale(1.9)).add(i % 2 * 0.6 - 0.3, i * 0.2 - 0.4, 0)));
        Later.run(sl, SecondLawDoom.PALM_TICKS - 3, () -> SecondLawFxHighest.palmEnd(sl, who));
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
        List<String> names = new ArrayList<>(List.of("all"));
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
        event.getDispatcher().register(Commands.literal("secondlawfxhighest")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("name", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(names(), builder))
                        .executes(ctx -> {
                            ServerPlayer you = ctx.getSource().getPlayerOrException();
                            ServerLevel sl = ctx.getSource().getLevel();
                            String name = StringArgumentType.getString(ctx, "name");
                            if (name.equals("all")) {
                                oneByOne(sl, you, SHOWS);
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
