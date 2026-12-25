package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictLooks;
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
import java.util.Comparator;
import java.util.List;

import static net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.FateSpindleFx.GATHERER;
import static net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.FateSpindleFx.JUDGE;
import static net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.FateSpindleFx.WEAVER;

/**
 * /spindlefx: every look and sound of The Fate Spindle in front of you, without fighting, hurting or changing anyone.
 * Game masters only.
 *
 *   /spindlefx all               every moment one after another, each named in chat (about eight minutes)
 *   /spindlefx edict_punishes    just that one (TAB lists the names)
 *
 * What happens to a foe uses the nearest creature within 16 blocks, or you when there is none (two or three zombies make the web and
 * the tangle worth seeing; hold the spindle, or the threads come out of an empty hand). What is shown is taken off again. To add one,
 * add a Show to SHOWS.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class FateSpindleFxPreview {

    private FateSpindleFxPreview() {}

    @FunctionalInterface
    private interface Play {
        void play(ServerLevel sl, ServerPlayer you, LivingEntity target);
    }

    private record Show(String name, int ticks, Play play) {}

    private static final List<Show> SHOWS = List.of(
            // the spindle itself
            new Show("unsealed", 130, (sl, you, t) -> {
                FateSpindleFx.unsealed(you);
                FateSpindleFx.ladiesStand(you);                                         // (as the Turning does)
                FateSpindleFx.ladyLeads(you, GATHERER, 0);
                Later.run(sl, 110, () -> FateSpindleFx.ladiesLeave(you));
            }),
            new Show("sealing", 100, (sl, you, t) -> {
                FateSpindleFx.sealingBegins(you, 60);
                Later.run(sl, 60, () -> FateSpindleFx.sealed(you));
            }),
            new Show("sealing_broken", 70, (sl, you, t) -> {
                FateSpindleFx.sealingBegins(you, 60);
                Later.run(sl, 30, () -> FateSpindleFx.sealingBroken(you));
            }),
            new Show("picked", 30, (sl, you, t) -> FateSpindleFx.picked(you)),
            new Show("fails", 30, (sl, you, t) -> FateSpindleFx.fails(you)),

            // threads and sight
            new Show("thread_gathered", 100, (sl, you, t) -> Later.times(sl, 0, 14, 5, i -> FateSpindleFx.threadGathered(you, t, i * 2 + 1, 9))),
            new Show("threads_spent", 50, (sl, you, t) -> {
                FateSpindleFx.threadsSpent(you, t, 1);
                Later.run(sl, 20, () -> FateSpindleFx.threadsSpent(you, t, 5));
            }),
            new Show("prying", 150, (sl, you, t) -> {
                FateSpindleFx.pryingBegins(you, 32, 120);
                List<LivingEntity> foes = foes(you);
                for (LivingEntity foe : foes) FateSpindleFx.pryingLine(you, foe, foe == t ? you : t, 120);
            }),
            new Show("sensation", 90, (sl, you, t) -> {
                FateSpindleFx.sensation(you, t.getEyePosition(), .3f);
                Later.run(sl, 45, () -> FateSpindleFx.sensation(you, null, 1));
            }),
            new Show("premonition", 100, (sl, you, t) -> Later.times(sl, 0, 20, 4, i -> FateSpindleFx.premonition(you, t, 20))),
            new Show("read_ahead", 40, (sl, you, t) -> FateSpindleFx.readAhead(you, t)),
            new Show("fated_meeting", 60, (sl, you, t) -> FateSpindleFx.fatedMeeting(you, t, ahead(you, 9), ahead(you, 3))),

            // weaving
            new Show("weaving", 60, (sl, you, t) -> FateSpindleFx.weavingBegins(you, t)),
            new Show("weave_laid", 90, (sl, you, t) -> {
                FateSpindleFx.weaveLaid(you, t, false);
                Later.run(sl, 40, () -> FateSpindleFx.weaveLaid(you, t, true));
            }),
            new Show("weave_came_true", 90, (sl, you, t) -> {
                FateSpindleFx.weaveCameTrue(you, t, false);
                Later.run(sl, 40, () -> FateSpindleFx.weaveCameTrue(you, t, true));
            }),
            new Show("sky_falls", 70, (sl, you, t) -> FateSpindleFx.skyFalls(you, t.position(), 20)),
            new Show("catches_fire", 60, (sl, you, t) -> FateSpindleFx.catchesFire(you, t)),
            new Show("lightning", 50, (sl, you, t) -> FateSpindleFx.lightning(you, t)),
            new Show("web", 170, (sl, you, t) -> {
                List<LivingEntity> foes = foes(you);
                FateSpindleFx.web(you, foes, 130);
                Later.times(sl, 40, 25, 3, i -> FateSpindleFx.webShares(foes.get(i % foes.size()), foes));
                Later.run(sl, 120, () -> foes.forEach(FateSpindleFx::webEnds));
            }),
            new Show("tangled", 130, (sl, you, t) -> {
                LivingEntity other = second(you, t);
                FateSpindleFx.tangled(you, t, other, 200);
                Later.times(sl, 35, 25, 2, i -> FateSpindleFx.tangleTells(i == 0 ? t : other, i == 0 ? other : t));
                Later.run(sl, 90, () -> FateSpindleFx.tangleEnds(t));
            }),
            new Show("tangled_to_death", 130, (sl, you, t) -> {
                FateSpindleFx.tangledToDeath(you, t, 200);
                Later.run(sl, 80, () -> FateSpindleFx.tangledDeathComes(second(you, t), t));
            }),
            new Show("scar", 170, (sl, you, t) -> {
                FateSpindleFx.scarred(you, t, 400);
                Later.times(sl, 80, 25, 2, i -> FateSpindleFx.scarStruck(you, t));
                Later.run(sl, 140, () -> FateSpindleFx.scarFades(t));
            }),

            // the Turning
            new Show("turning", 300, (sl, you, t) -> {
                FateSpindleFx.ladiesStand(you);
                for (int lady = GATHERER; lady <= JUDGE; lady++) {
                    int leads = lady;
                    Later.run(sl, 30 + lady * 70, () -> FateSpindleFx.ladyLeads(you, leads, 0));
                    Later.times(sl, 55 + lady * 70, 14, 3, i -> FateSpindleFx.ladyWorks(you, leads, i + 1, 3));
                }
                Later.run(sl, 235, () -> FateSpindleFx.roundTurns(you, 1));
                Later.run(sl, 285, () -> FateSpindleFx.ladiesLeave(you));
            }),
            new Show("river", 200, (sl, you, t) -> {
                FateSpindleFx.river(you, 12);
                Later.times(sl, 5, 10, 16, i -> FateSpindleFx.riverFlow(you, Spells.flatLook(you)));
                Later.times(sl, 40, 30, 4, i -> FateSpindleFx.riverTakes(you, t));
                Later.times(sl, 55, 30, 3, i -> FateSpindleFx.riverHeals(you, you));
                Later.run(sl, 175, () -> FateSpindleFx.riverEnds(you));
            }),
            new Show("blow_sews", 50, (sl, you, t) -> {
                FateSpindleFx.blowSews(you, t);
                FateSpindleFx.weaveLaid(you, t, false);
            }),

            // the Edicts
            new Show("edict_opens", 70, (sl, you, t) -> FateSpindleFx.edictOpens(you)),
            new Show("edict_spoken", 150, (sl, you, t) -> {
                FateSpindleFx.edictSpoken(you, 0, "No enemy may jump, or the sky answers", 24, 120, false);
                Later.run(sl, 120, () -> FateSpindleFx.edictEnds(you, 0));
            }),
            new Show("edict_everyone", 150, (sl, you, t) -> {
                FateSpindleFx.edictSpoken(you, 1, "Whoever heals shall be slowed", 24, 120, true);
                Later.run(sl, 120, () -> FateSpindleFx.edictEnds(you, 1));
            }),
            new Show("edict_broken", 170, (sl, you, t) -> {
                Later.times(sl, 0, 35, 3, i -> FateSpindleFx.edictStruck(you, t, "hurt", i + 1, 3));
                Later.run(sl, 85, () -> FateSpindleFx.edictPunishes(you, t));
            }),
            new Show("edict_binds_writer", 60, (sl, you, t) -> FateSpindleFx.edictBindsWriter(you)),

            // escaping death
            new Show("false_death", 130, (sl, you, t) -> {
                FateSpindleFx.falseDeath(you, you.position());
                Later.run(sl, 90, () -> FateSpindleFx.falseDeathEnds(you));
            }),
            new Show("prepared_death", 90, (sl, you, t) -> FateSpindleFx.preparedDeath(you, ahead(you, 6), ahead(you, 2))),
            new Show("fork", 160, (sl, you, t) -> {
                Vec3 marked = you.position();
                FateSpindleFx.forkMarked(you, 200);
                Later.run(sl, 100, () -> FateSpindleFx.forkTaken(you, ahead(you, 8), marked, false));
            }),
            new Show("fork_by_death", 110, (sl, you, t) -> {
                Vec3 marked = you.position();
                FateSpindleFx.forkMarked(you, 200);
                Later.run(sl, 50, () -> FateSpindleFx.forkTaken(you, ahead(you, 8), marked, true));
            }),
            new Show("fork_fades", 90, (sl, you, t) -> {
                FateSpindleFx.forkMarked(you, 60);
                Later.run(sl, 60, () -> FateSpindleFx.forkFades(you));
            }),
            new Show("anchor", 160, (sl, you, t) -> {
                Vec3 at = ahead(you, 3);
                FateSpindleFx.anchorSet(you, at);
                Later.times(sl, 80, 20, 4, i -> FateSpindleFx.anchorBeat(you, at));
            }),
            new Show("eternal_life", 180, (sl, you, t) -> {
                FateSpindleFx.eternalLifeBegins(you, ahead(you, 4), 100);
                Later.run(sl, 100, () -> FateSpindleFx.eternalLifeReturns(you, ahead(you, 4)));
            }),

            // music and bending
            new Show("symphony", 120, (sl, you, t) -> {
                FateSpindleFx.symphonyBegins(you, 60);
                Later.run(sl, 60, () -> FateSpindleFx.symphonyPlays(you, t));
            }),
            new Show("symphony_broken", 70, (sl, you, t) -> {
                FateSpindleFx.symphonyBegins(you, 60);
                Later.run(sl, 30, () -> FateSpindleFx.symphonyBroken(you));
            }),
            new Show("grand_symphony", 370, (sl, you, t) -> {
                int[] at = SpindleTuning.GRAND_MOVEMENTS;
                FateSpindleFx.grandBegins(you, 24);
                for (int i = 0; i < 3; i++) {
                    int movement = i;
                    Later.run(sl, at[i], () -> FateSpindleFx.grandMovement(you, movement + 1, 24, movement));
                }
                Later.run(sl, at[3], () -> {
                    FateSpindleFx.grandCrescendo(you, 24, JUDGE);
                    FateSpindleFx.grandEnds(you, false);
                });
            }),
            new Show("grand_broken", 130, (sl, you, t) -> {
                FateSpindleFx.grandBegins(you, 24);
                Later.run(sl, 50, () -> FateSpindleFx.grandMovement(you, 1, 24, WEAVER));
                Later.run(sl, 90, () -> FateSpindleFx.grandEnds(you, true));
            }),
            new Show("word_of_fate", 130, (sl, you, t) -> FateSpindleFx.wordOfFate(you, t, 100)),
            new Show("silenced", 110, (sl, you, t) -> {
                FateSpindleFx.silenced(you, 200);
                Later.run(sl, 80, () -> FateSpindleFx.silenceEnds(you));
            }),
            new Show("fates_swapped", 50, (sl, you, t) -> FateSpindleFx.fatesSwapped(you, t)),
            new Show("new_fate", 230, (sl, you, t) -> {
                FateSpindleFx.threeFates(you);
                Later.run(sl, 60, () -> FateSpindleFx.newFate(you, "giant", 2400));
                Later.run(sl, 190, () -> FateSpindleFx.newFateEnds(you));
            }),

            // judgement
            new Show("blade_of_fate", 130, (sl, you, t) -> {
                FateSpindleFx.bladeOfFate(you, t);
                Later.run(sl, 8, () -> {                                                // it lands, and SpindleBlade cuts
                    FateSpindleFx.blessingsCut(t, 3);
                    FateSpindleFx.noHealing(t, 100);
                });
            }),
            new Show("blessing_cut", 50, (sl, you, t) -> FateSpindleFx.blessingsCut(t, 1)),
            new Show("judges_blade", 130, (sl, you, t) -> {
                FateSpindleFx.bladeInHand(you);
                Later.times(sl, 30, 15, 4, i -> FateSpindleFx.bladeSwings(you, t));
                Later.run(sl, 100, () -> FateSpindleFx.bladeAway(you));
            }),
            new Show("judged", 50, (sl, you, t) -> FateSpindleFx.judged(you, t, false)),
            new Show("judged_end", 70, (sl, you, t) -> FateSpindleFx.judged(you, t, true)),
            new Show("last_edict_dies", 180, (sl, you, t) -> lastEdict(sl, you, t, "dies", "death")),
            new Show("last_edict_sleeps", 180, (sl, you, t) -> lastEdict(sl, you, t, "sleeps", "sleep")),
            new Show("last_edict_leaves", 180, (sl, you, t) -> lastEdict(sl, you, t, "leaves", "exile")),
            new Show("last_edict_serves", 180, (sl, you, t) -> lastEdict(sl, you, t, "serves", "service")),
            new Show("last_edict_forgiven", 180, (sl, you, t) -> lastEdict(sl, you, t, "forgiven", "forgiveness")),
            new Show("last_edict_undone", 120, (sl, you, t) -> {
                EternalEdictLooks.endNamed(sl, you, t, "death", 600);
                FateSpindleFx.lastEdictNamed(you, t, "dies", 600);
                Later.run(sl, 80, () -> {
                    EternalEdictLooks.endUndone(sl, t);
                    FateSpindleFx.lastEdictUndone(t);
                });
            }),

            // prices
            new Show("debt", 160, (sl, you, t) -> {
                FateSpindleFx.debtGrows(you, .25f);
                Later.run(sl, 50, () -> FateSpindleFx.debtGrows(you, .75f));
                Later.run(sl, 100, () -> FateSpindleFx.debtPaid(you, .375f));
            }),
            new Show("debt_collected", 360, (sl, you, t) -> {
                FateSpindleFx.debtCalls(you, 260);
                Later.times(sl, 20, 20, 12, i -> FateSpindleFx.debtTick(you, 12 - i));
                Later.run(sl, 260, () -> FateSpindleFx.debtCollected(you));
            }),
            new Show("debt_called_off", 160, (sl, you, t) -> {
                FateSpindleFx.debtCalls(you, 1200);
                Later.run(sl, 90, () -> FateSpindleFx.debtPaid(you, .6f));
            }),
            new Show("backlash", 60, (sl, you, t) -> {
                FateSpindleFx.backlash(you, 2);
                Later.run(sl, 25, () -> FateSpindleFx.backlash(you, 9));
            }),
            new Show("heart_torn", 130, (sl, you, t) -> {
                FateSpindleFx.heartTorn(you);
                Later.run(sl, 60, () -> FateSpindleFx.heartsMended(you));
            }),
            new Show("dreamless", 70, (sl, you, t) -> FateSpindleFx.dreamless(you)),
            new Show("blind", 80, (sl, you, t) -> FateSpindleFx.blind(you, 60)),
            new Show("eyeless", 130, (sl, you, t) -> {
                FateSpindleFx.eyeless(you, true);
                Later.run(sl, 90, () -> FateSpindleFx.eyeless(you, false));
            }),
            new Show("hunter", 160, (sl, you, t) -> {
                FateSpindleFx.hunterComes(you, t);
                Later.run(sl, 110, () -> FateSpindleFx.hunterLeaves(t));
            }),
            // whatever a preview that was cut short has left on you
            new Show("clean_up", 10, (sl, you, t) -> {
                for (LivingEntity one : near(you)) {
                    FateSpindleFx.webEnds(one);
                    FateSpindleFx.tangleEnds(one);
                }
                FateSpindleFx.ended(you);
            }));

    /** Its end is named, and comes five seconds later, with the pathway's hourglass and sign round it as in a fight (those without their own sounds). */
    private static void lastEdict(ServerLevel sl, ServerPlayer you, LivingEntity target, String end, String what) {
        EternalEdictLooks.endNamed(sl, you, target, what, 100);
        FateSpindleFx.lastEdictNamed(you, target, end, 100);
        Later.run(sl, 100, () -> {
            EternalEdictLooks.endComes(sl, target, what);
            FateSpindleFx.lastEdictComes(you, target, end);
        });
    }

    private static Vec3 ahead(ServerPlayer you, double blocks) {
        return you.position().add(Spells.flatLook(you).scale(blocks));
    }

    private static List<LivingEntity> near(ServerPlayer you) {
        List<LivingEntity> all = new ArrayList<>(you.level().getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(16), one -> one != you && one.isAlive()));
        all.sort(Comparator.comparingDouble(you::distanceToSqr));
        return all;
    }

    /** All of them, or you alone. */
    private static List<LivingEntity> foes(ServerPlayer you) {
        List<LivingEntity> near = near(you);
        return near.isEmpty() ? List.of(you) : near;
    }

    /** Another one than this: the next nearest, or you. */
    private static LivingEntity second(ServerPlayer you, LivingEntity first) {
        for (LivingEntity one : near(you)) if (one != first) return one;
        return you;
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
        event.getDispatcher().register(Commands.literal("spindlefx")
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
