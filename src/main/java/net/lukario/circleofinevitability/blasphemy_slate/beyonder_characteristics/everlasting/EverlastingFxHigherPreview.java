package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingFxPreview.Show;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Implanted;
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
 * /everlastingfxhigher: every look and sound of keys 5 and 6 and the Mythical Forms of the Everlasting Pathway in front of you, without
 * casting anything. Game masters only.
 *
 *   /everlastingfxhigher all             every display one after another, each named in chat (about ten minutes)
 *   /everlastingfxhigher forms           every display whose name begins like that: secrets, wakes, questions, forms ...
 *   /everlastingfxhigher wakes_silver    just that one (TAB lists the names)
 *
 * What stands on a target uses the nearest mob within 12 blocks, or you when there is none. A form is put on you (F5): walk and fly in it;
 * a body that is really 1.6 times as large and hidden needs the ability itself. To add one, add a Show to SHOWS. The same list is filmed
 * without the game by tools/model_gen/everlasting/scenes.py.
 */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability")
public final class EverlastingFxHigherPreview {

    private EverlastingFxHigherPreview() {}

    /** The names a whole group goes by: all displays that begin with the word before the s. */
    private static final List<String> GROUPS = List.of("secrets", "wakes", "questions", "theres", "forms");
    /** A Mythical Form stays this long here (ticks). */
    private static final int FORM = 300;

    static final List<Show> SHOWS = shows();

    private static List<Show> shows() {
        List<Show> shows = new ArrayList<>();
        for (Heaven heaven : Heaven.all()) shows.add(new Show("secret_" + heaven.id, 250, (sl, you, t) -> grows(sl, t, heaven)));
        for (Heaven heaven : Heaven.all()) shows.add(new Show("wakes_" + heaven.id, 90, (sl, you, t) -> EverlastingFxHigher.secretWakes(sl, t, heaven, 1)));
        shows.addAll(List.of(
                new Show("secret_planted", 60, (sl, you, t) -> EverlastingFxHigher.secretPlanted(sl, you, t, Heaven.GOLD)),
                new Show("secret_leaps", 30, (sl, you, t) -> EverlastingFxHigher.secretLeaps(sl, you.position().add(Spells.flatLook(you).scale(1.5)).add(0, 0.5, 0), t, Heaven.TIN)),
                new Show("secret_gone", 40, (sl, you, t) -> EverlastingFxHigher.secretGone(sl, t, Heaven.MIXED)),
                new Show("secret_all", 90, (sl, you, t) -> Later.times(sl, 0, 20, 4, i -> {
                    for (Heaven heaven : Heaven.all()) EverlastingFxHigher.secretLives(sl, t, heaven, Implanted.Stage.LIVING);
                })),
                new Show("share_knowledge", 60, (sl, you, t) -> EverlastingFxHigher.shareKnowledge(sl, you, t)),
                new Show("dangerous_knowledge", 70, (sl, you, t) -> EverlastingFxHigher.dangerousKnowledge(sl, you)),
                new Show("open_secret", 70, (sl, you, t) -> EverlastingFxHigher.openSecret(sl, you, 48)),

                new Show("question", 190, (sl, you, t) -> {
                    EverlastingFxHigher.question(sl, you, t, 160);
                    for (int hit : new int[]{70, 100}) Later.run(sl, hit, () -> EverlastingFxHigher.questionMoves(sl, t));
                    Later.run(sl, 150, () -> EverlastingFxHigher.questionEnds(sl, t));
                }),
                new Show("question_stone", 130, (sl, you, t) -> EverlastingFxHigher.questionStone(sl, t, 110)),
                new Show("question_mad", 130, (sl, you, t) -> EverlastingFxHigher.questionMad(sl, t, 110)),
                new Show("question_lost", 50, (sl, you, t) -> EverlastingFxHigher.questionLost(sl, t, false)),
                new Show("question_dies", 60, (sl, you, t) -> EverlastingFxHigher.questionLost(sl, t, true)),
                new Show("there_appears", 110, (sl, you, t) -> {
                    EverlastingFxHigher.thereAppears(sl, t);
                    Later.times(sl, 40, 20, 3, i -> EverlastingFxHigher.thereLives(sl, t));
                }),
                new Show("there_gone", 40, (sl, you, t) -> EverlastingFxHigher.thereGone(sl, ahead(you, 4))),
                new Show("there_trades", 40, (sl, you, t) -> EverlastingFxHigher.tradePlaces(sl, you.position(), ahead(you, 6))),
                new Show("only_a_thought", 150, (sl, you, t) -> {
                    EverlastingFxHigher.onlyAThought(sl, t, 130);
                    Later.times(sl, 60, 20, 2, i -> EverlastingFxHigher.believedIn(sl, t, you));
                }),
                new Show("never_there", 60, (sl, you, t) -> EverlastingFxHigher.neverThere(sl, t)),
                new Show("materialism", 170, (sl, you, t) -> {
                    EverlastingFxHigher.materialism(sl, you.position(), 12, 150);
                    Later.times(sl, 50, 30, 2, i -> EverlastingFxHigher.materialismHolds(sl, you.position().add(Spells.flatLook(you).scale(2.5)).add(0, 1.4, 0)));
                }),
                new Show("expelled", 40, (sl, you, t) -> EverlastingFxHigher.expelled(sl, you.position(), ahead(you, 10))),
                new Show("zeno", 200, (sl, you, t) -> {
                    EverlastingFxHigher.zeno(sl, you, 180);
                    Later.times(sl, 40, 10, 6, i -> EverlastingFxHigher.zenoHolds(sl, t));
                }),
                new Show("stoicism", 240, (sl, you, t) -> {
                    EverlastingFxHigher.stoicism(sl, t, 160);
                    Later.times(sl, 30, 22, 5, i -> EverlastingFxHigher.stoicismNotes(sl, t));
                    Later.run(sl, 160, () -> EverlastingFxHigher.stoicismDue(sl, t, 60));
                }),
                new Show("nihilism", 90, (sl, you, t) -> {
                    EverlastingFxHigher.nihilism(sl, you, 16);
                    Later.run(sl, 14, () -> EverlastingFxHigher.nihilismOn(sl, t, 70));
                })));
        for (int shape : new int[]{4, 3, 2, 1, 0}) {
            shows.add(new Show("form_" + shape, FORM + 30, (sl, you, t) -> {
                EverlastingFxHigher.formTaken(sl, you, shape);
                Later.times(sl, 10, 10, FORM / 10 - 1, i -> {
                    if (shape == 1) {
                        if (i % 4 == 0) EverlastingFxHigher.formWhispers(sl, you);
                    } else EverlastingFxHigher.formLives(sl, you, shape);
                    if (i % 4 == 2 && t != you) EverlastingFxHigher.formReaches(sl, you, t, shape);
                    if (shape == 2 && i % 8 == 5 && t != you) EverlastingFxHigher.formSeizes(sl, you, t, 20);
                });
                Later.run(sl, FORM, () -> EverlastingFxHigher.formEnds(sl, you, shape));
            }));
        }
        return List.copyOf(shows);
    }

    /** Four seconds alive, a bite, ripe, a bite, and it withers. */
    private static void grows(ServerLevel sl, LivingEntity host, Heaven heaven) {
        EverlastingFxHigher.secretStage(sl, host, heaven, Implanted.Stage.LIVING);
        Later.times(sl, 0, 20, 6, i -> EverlastingFxHigher.secretLives(sl, host, heaven, Implanted.Stage.LIVING));
        Later.run(sl, 70, () -> EverlastingFxHigher.secretActs(sl, host, heaven));
        Later.run(sl, 120, () -> EverlastingFxHigher.secretStage(sl, host, heaven, Implanted.Stage.RIPE));
        Later.times(sl, 120, 20, 5, i -> EverlastingFxHigher.secretLives(sl, host, heaven, Implanted.Stage.RIPE));
        Later.run(sl, 180, () -> EverlastingFxHigher.secretActs(sl, host, heaven));
        Later.run(sl, 215, () -> EverlastingFxHigher.secretGone(sl, host, heaven));
    }

    private static Vec3 ahead(ServerPlayer you, double blocks) {
        return Spells.groundAt(you, you.level(), you.position().add(Spells.flatLook(you).scale(blocks)));
    }

    private static List<LivingEntity> near(ServerPlayer you) {
        List<LivingEntity> all = new ArrayList<>(you.level().getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(12), one -> one != you && one.isAlive()));
        all.sort(Comparator.comparingDouble(you::distanceToSqr));
        return all;
    }

    private static List<String> names() {
        List<String> names = new ArrayList<>(List.of("all"));
        names.addAll(GROUPS);
        for (Show show : SHOWS) names.add(show.name());
        return names;
    }

    /** All of them, a group, or the one of that name. */
    private static List<Show> called(String name) {
        if (name.equals("all")) return SHOWS;
        if (GROUPS.contains(name)) {
            String start = name.equals("wakes") ? "wakes_" : name.substring(0, name.length() - 1);
            return SHOWS.stream().filter(show -> show.name().startsWith(start)).toList();
        }
        return SHOWS.stream().filter(show -> show.name().equals(name)).toList();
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
    public static void onRegisterEverlastingFxHigher(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("everlastingfxhigher")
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
