package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.lukario.circleofinevitability.CircleOfInevitability;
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
import java.util.UUID;

/**
 * /chaosprimogenitorfx: every look and sound of the systems and of keys 1 to 4 of the Chaos Primogenitor Pathway in front of you, without
 * casting anything or sowing anyone. Game masters only.
 *
 *   /chaosprimogenitorfx all          every display one after another, each named in chat (about seven minutes)
 *   /chaosprimogenitorfx spells       every display of a group: life, villain, gardener, spells, sower, given, shared (pieces other Fx classes borrow)
 *   /chaosprimogenitorfx hedge        just that one (TAB lists the names)
 *
 * What stands on a target uses the nearest mob within 12 blocks, or you when there is none. To add one, add a Show to SHOWS.
 * The same list is filmed without the game by tools/model_gen/chaos_primogenitor/scenes.py.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class PrimogenitorFxPreview {

    private PrimogenitorFxPreview() {}

    @FunctionalInterface
    interface Play {
        void play(ServerLevel sl, ServerPlayer you, LivingEntity target);
    }

    /** One display: the group it belongs to, its name, how long it takes, what it does. */
    record Show(String group, String name, int ticks, Play play) {}

    private static final List<String> BOTTLES = List.of("scorpion_poison", "healing_agent", "bark_agent", "berserk_agent", "nest_tonic");

    static final List<Show> SHOWS = shows();

    private static List<Show> shows() {
        List<Show> shows = new ArrayList<>(List.of(
                new Show("life", "life_drawn", 25, (sl, you, t) -> PrimogenitorFx.lifeDrawn(sl, PrimogenitorFx.chest(t), you, 12)),
                new Show("life", "blood_pays", 30, (sl, you, t) -> PrimogenitorFx.bloodPays(you, sl)),
                new Show("life", "open_wound", 60, (sl, you, t) -> Later.times(sl, 0, 20, 3, i -> PrimogenitorFx.openWound(t, sl))),

                new Show("villain", "intimidate", 55, (sl, you, t) -> PrimogenitorFx.intimidate(you, sl, 10)),
                new Show("villain", "cowed", 110, (sl, you, t) -> PrimogenitorFx.cowed(t, sl, 100)),
                new Show("villain", "cowed_you", 50, (sl, you, t) -> PrimogenitorFx.cowed(you, sl, 50)),
                new Show("villain", "merciless", 30, (sl, you, t) -> PrimogenitorFx.merciless(you, t, sl, false)),
                new Show("villain", "merciless_hard", 60, (sl, you, t) -> PrimogenitorFx.merciless(you, t, sl, true)),
                new Show("villain", "shield", 75, (sl, you, t) -> {
                    PrimogenitorFx.shieldHeld(you, t, sl, 80);
                    Later.run(sl, 16, () -> PrimogenitorFx.shieldTakes(t, sl, t.position().add(PrimogenitorFx.toward(you, t.position()).scale(6))));
                    Later.run(sl, 34, () -> PrimogenitorFx.shieldThrown(you, t, sl));
                    Later.run(sl, 44, () -> PrimogenitorFx.shieldLands(sl, t.position()));
                }),
                new Show("villain", "shakedown", 45, (sl, you, t) -> PrimogenitorFx.shakedown(you, t, sl)),
                new Show("villain", "exit", 45, (sl, you, t) -> PrimogenitorFx.exit(you, sl, ahead(you, 5), you.position())),

                new Show("gardener", "prune", 40, (sl, you, t) -> PrimogenitorFx.prune(you, t, sl, false)),
                new Show("gardener", "prune_friend", 40, (sl, you, t) -> PrimogenitorFx.prune(you, t, sl, true)),
                new Show("gardener", "mow", 40, (sl, you, t) -> {
                    PrimogenitorFx.mow(you, sl, 5);
                    Later.times(sl, 5, 1, 4, i -> PrimogenitorFx.reaped(sl, BlockPos.containing(ahead(you, 3)).offset(i - 2, 0, i % 2)));
                })));
        for (String herb : List.of("scorpionwort", "motherwort", "ironbark", "red_poppy")) shows.add(new Show("gardener", "bed_" + herb, 150, (sl, you, t) -> bed(sl, ahead(you, 3), herb)));
        for (String bottle : BOTTLES) shows.add(new Show("gardener", "concoct_" + bottle, 45, (sl, you, t) -> PrimogenitorFx.concoct(you, sl, bottle)));
        for (String bottle : BOTTLES) shows.add(new Show("gardener", "drunk_" + bottle, 50, (sl, you, t) -> PrimogenitorFx.bottleDrunk(you, sl, bottle)));
        for (String bottle : BOTTLES) shows.add(new Show("gardener", "breaks_" + bottle, 45, (sl, you, t) -> PrimogenitorFx.bottleBreaks(sl, ahead(you, 5), bottle, 3)));
        shows.addAll(List.of(
                new Show("gardener", "breath_stops", 45, (sl, you, t) -> PrimogenitorFx.breathStops(t, sl)),
                new Show("gardener", "breath_stops_you", 45, (sl, you, t) -> PrimogenitorFx.breathStops(you, sl)),
                new Show("gardener", "hedge", 130, (sl, you, t) -> {
                    Vec3 at = ahead(you, 6);
                    UUID id = UUID.randomUUID();
                    PrimogenitorFx.hedge(sl, at, you.getYRot(), 9, 3, 90, id);
                    Later.run(sl, 40, () -> PrimogenitorFx.hedgePricks(t, sl));
                    Later.run(sl, 90, () -> PrimogenitorFx.hedgeEnds(sl, at, id));
                }),

                new Show("spells", "circle", 260, (sl, you, t) -> circle(sl, you, ahead(you, 4), t)),
                new Show("spells", "lands", 170, (sl, you, t) -> {
                    PrimogenitorFx.landsWake(you, sl, you.position(), 12);
                    Later.times(sl, 20, 20, 6, i -> PrimogenitorFx.lands(sl, you.position(), 12, 120 - 20 * i));
                    Later.times(sl, 40, 20, 4, i -> PrimogenitorFx.captiveGives(t, you, sl));
                    Later.run(sl, 140, () -> PrimogenitorFx.landsEnd(sl, you.position(), 12));
                }),
                new Show("spells", "soul_gone", 40, (sl, you, t) -> PrimogenitorFx.soulGone(you, sl)),
                new Show("spells", "soul_comes", 40, (sl, you, t) -> PrimogenitorFx.soulComes(you, t, sl)),
                new Show("spells", "blood_rises", 45, (sl, you, t) -> PrimogenitorFx.bloodRises(you, sl, ahead(you, 4))),
                new Show("spells", "blood_figure", 110, (sl, you, t) -> {
                    PrimogenitorFx.bloodFigure(t, sl, 80, false);
                    Later.run(sl, 40, () -> PrimogenitorFx.bloodStrikes(t, you, sl));
                    Later.run(sl, 80, () -> PrimogenitorFx.bloodFalls(sl, t.position()));
                }),
                new Show("spells", "blood_double", 90, (sl, you, t) -> PrimogenitorFx.bloodFigure(t, sl, 80, true)),
                new Show("spells", "corpse_rises", 90, (sl, you, t) -> PrimogenitorFx.corpseRises(t, sl, 80)),
                new Show("spells", "armour", 110, (sl, you, t) -> {
                    PrimogenitorFx.armour(you, sl, 200);
                    Later.run(sl, 80, () -> PrimogenitorFx.armourBursts(you, sl, 3));
                }),
                new Show("spells", "life_burning", 90, (sl, you, t) -> PrimogenitorFx.lifeBurning(t, sl, 80)),
                new Show("spells", "life_burning_you", 90, (sl, you, t) -> PrimogenitorFx.lifeBurning(you, sl, 80)),
                new Show("spells", "burns_itself", 210, (sl, you, t) -> PrimogenitorFx.burnsItself(you, sl, 200)),
                new Show("spells", "evil_word", 50, (sl, you, t) -> PrimogenitorFx.evilWord(you, sl, 10))));
        for (String word : List.of("racing_heart", "headache", "blurred_eyes", "nosebleed", "spinning_head")) shows.add(new Show("spells", "word_" + word, 55, (sl, you, t) -> PrimogenitorFx.word(t, sl, word)));
        shows.addAll(List.of(
                new Show("spells", "word_you", 55, (sl, you, t) -> PrimogenitorFx.word(you, sl, "blurred_eyes")),
                new Show("spells", "black_flame", 90, (sl, you, t) -> PrimogenitorFx.blackFlame(you, t, sl, 70)),
                new Show("spells", "black_flame_leaps", 60, (sl, you, t) -> PrimogenitorFx.blackFlameLeaps(ahead(you, 9).add(0, 1, 0), you, sl, 50)),
                new Show("spells", "new_life", 120, (sl, you, t) -> {
                    Vec3 at = ahead(you, 2.6);
                    PrimogenitorFx.statue(you, sl, at, you.getYRot() + 180, 40);
                    Later.run(sl, 44, () -> PrimogenitorFx.reborn(you, sl, at));
                }),
                new Show("spells", "command", 130, (sl, you, t) -> PrimogenitorFx.command(you, t, sl, 120)),

                new Show("sower", "seed_flies", 40, (sl, you, t) -> PrimogenitorFx.seedFlies(you, sl, ahead(you, 8), 10)),
                new Show("sower", "carries_leaf", 60, (sl, you, t) -> Later.times(sl, 0, 20, 3, i -> PrimogenitorFx.carries(t, sl, 0))),
                new Show("sower", "carries_sprout", 60, (sl, you, t) -> Later.times(sl, 0, 20, 3, i -> PrimogenitorFx.carries(t, sl, 1))),
                new Show("sower", "carries_fruit", 60, (sl, you, t) -> Later.times(sl, 0, 20, 3, i -> PrimogenitorFx.carries(t, sl, 2))),
                new Show("sower", "carries_you", 60, (sl, you, t) -> Later.times(sl, 0, 20, 3, i -> PrimogenitorFx.carries(you, sl, 2))),
                new Show("sower", "seed_dies", 40, (sl, you, t) -> PrimogenitorFx.seedDies(t, sl)),
                new Show("sower", "seed_leaps", 40, (sl, you, t) -> PrimogenitorFx.seedLeaps(ahead(you, 9).add(1.5, 1, 0), t, sl)),
                new Show("sower", "born", 80, (sl, you, t) -> PrimogenitorFx.born(t, sl, t.position())),
                new Show("sower", "sprig", 110, (sl, you, t) -> PrimogenitorFx.sprig(t, sl)),
                new Show("sower", "grown_up", 110, (sl, you, t) -> {
                    PrimogenitorFx.sprig(t, sl);
                    Later.run(sl, 20, () -> PrimogenitorFx.grownUp(t, sl));
                }),
                new Show("sower", "child_falls", 50, (sl, you, t) -> PrimogenitorFx.childFalls(t, you, sl)),
                new Show("sower", "thornling", 90, (sl, you, t) -> PrimogenitorFx.thornling(t, sl, 80)),
                new Show("sower", "second_heart_young", 45, (sl, you, t) -> PrimogenitorFx.secondHeart(t, sl, false)),
                new Show("sower", "second_heart", 85, (sl, you, t) -> Later.times(sl, 0, 40, 2, i -> PrimogenitorFx.secondHeart(t, sl, true))),
                new Show("sower", "heart_takes", 65, (sl, you, t) -> PrimogenitorFx.heartTakes(t, sl)),
                new Show("sower", "heart_takes_you", 65, (sl, you, t) -> PrimogenitorFx.heartTakes(you, sl)),
                new Show("sower", "tree_listens", 110, (sl, you, t) -> {
                    BlockPos pos = trunk(you);
                    PrimogenitorFx.treeListens(sl, pos);
                    Later.run(sl, 60, () -> PrimogenitorFx.treeHears(you, sl, pos, t));
                }),
                new Show("sower", "nest", 220, (sl, you, t) -> {
                    Vec3 at = ahead(you, 2.5);
                    UUID id = UUID.randomUUID();
                    Later.times(sl, 0, 40, 5, i -> PrimogenitorFx.nest(sl, at, i / 5f, id));
                    Later.run(sl, 180, () -> PrimogenitorFx.nestReady(sl, at, id));
                }),
                new Show("sower", "harvest", 60, (sl, you, t) -> PrimogenitorFx.harvest(you, sl, 24)),
                new Show("sower", "torn_out_seed", 40, (sl, you, t) -> PrimogenitorFx.tornOut(t, sl, false)),
                new Show("sower", "torn_out_sprout", 40, (sl, you, t) -> PrimogenitorFx.tornOut(t, sl, true)),

                new Show("given", "bestow", 80, (sl, you, t) -> PrimogenitorFx.bestow(you, t, sl)),
                new Show("given", "bestow_yourself", 80, (sl, you, t) -> PrimogenitorFx.bestow(you, you, sl)),
                new Show("given", "bestow_burns", 45, (sl, you, t) -> PrimogenitorFx.bestowBurns(t, sl)),
                new Show("given", "blooms", 110, (sl, you, t) -> PrimogenitorFx.blooms(sl, ahead(you, 5), 6))));
        shows.addAll(List.of(
                new Show("given", "surgery_friend", 90, (sl, you, t) -> surgery(sl, you, t, true)),
                new Show("given", "surgery_foe", 90, (sl, you, t) -> surgery(sl, you, t, false)),
                new Show("given", "stands_on", 110, (sl, you, t) -> PrimogenitorFx.standsOn(t, sl, 100)),
                new Show("given", "stands_on_you", 110, (sl, you, t) -> PrimogenitorFx.standsOn(you, sl, 100)),
                new Show("given", "merge", 130, (sl, you, t) -> {
                    BlockPos pos = trunk(you);
                    PrimogenitorFx.mergeIn(you, sl, pos);
                    Later.times(sl, 20, 20, 3, i -> PrimogenitorFx.merged(you, sl, pos));
                    Later.run(sl, 80, () -> PrimogenitorFx.mergeOut(you, sl, pos, 40));
                }),
                new Show("given", "merge_shell", 110, (sl, you, t) -> PrimogenitorFx.mergeOut(you, sl, trunk(you), 100)),
                new Show("given", "teem", 100, (sl, you, t) -> Later.times(sl, 0, 20, 4, i -> PrimogenitorFx.teem(sl, ahead(you, 4), 2.5 + 0.5 * i))),

                new Show("shared", "shared_claws", 50, (sl, you, t) -> PrimogenitorFx.clawRing(sl, ahead(you, 5), 2, 1.2f, 9, 40, 0)),
                new Show("shared", "shared_fruit", 80, (sl, you, t) -> PrimogenitorFx.fruit(sl, ahead(you, 4), 0, 1.8f, 15, 50)),
                new Show("shared", "shared_blossoms", 70, (sl, you, t) -> {
                    for (int i = 0; i < 4; i++) PrimogenitorFx.blossom(sl, ahead(you, 3).add(i - 1.5, 0, 0), PrimogenitorFx.BLOOMS.get(i).model(), 1, 60, 2 * i);
                }),
                new Show("shared", "shared_birth_light", 40, (sl, you, t) -> PrimogenitorFx.birthLight(sl, ahead(you, 4).add(0, 1.2, 0), 2.5f, 30, 0))));
        return List.copyOf(shows);
    }

    /** It is dug, grows in four steps, is picked, and is gone. */
    private static void bed(ServerLevel sl, Vec3 at, String herb) {
        UUID id = UUID.randomUUID();
        Later.times(sl, 0, 20, 5, i -> PrimogenitorFx.bed(sl, at, herb, i / 4f, id));
        Later.run(sl, 106, () -> PrimogenitorFx.bedPicked(sl, at, herb));
        Later.run(sl, 126, () -> PrimogenitorFx.bedEnds(sl, at, id));
    }

    /** It is drawn, takes captives one after another, keeps one, and is gone. */
    private static void circle(ServerLevel sl, ServerPlayer you, Vec3 at, LivingEntity captive) {
        UUID id = UUID.randomUUID();
        PrimogenitorFx.circleDrawn(you, sl, at, 2);
        Later.run(sl, 12, () -> PrimogenitorFx.circle(sl, at, 2, 0, id));
        for (int i = 1; i <= 6; i++) {
            int captives = i;
            Later.run(sl, 30 + 25 * i, () -> PrimogenitorFx.circle(sl, at, 2, captives, id));
        }
        Later.run(sl, 200, () -> PrimogenitorFx.circleKeeps(captive, sl));
        Later.run(sl, 235, () -> PrimogenitorFx.circleEnds(sl, at, id));
    }

    private static void surgery(ServerLevel sl, ServerPlayer you, LivingEntity target, boolean friend) {
        PrimogenitorFx.surgery(you, target, sl, 40, friend);
        Later.run(sl, 40, () -> PrimogenitorFx.surgeryDone(target, sl, friend));
    }

    private static Vec3 ahead(ServerPlayer you, double blocks) {
        return Spells.groundAt(you, you.level(), you.position().add(Spells.flatLook(you).scale(blocks)));
    }

    /** Where a trunk would stand: two blocks before you (put a log there to see it as it is). */
    private static BlockPos trunk(ServerPlayer you) {
        return BlockPos.containing(ahead(you, 2.2).add(0, 0.5, 0)).above();
    }

    private static List<LivingEntity> near(ServerPlayer you) {
        List<LivingEntity> all = new ArrayList<>(you.level().getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(12), one -> one != you && one.isAlive()));
        all.sort(Comparator.comparingDouble(you::distanceToSqr));
        return all;
    }

    private static List<String> names() {
        List<String> names = new ArrayList<>(List.of("all"));
        SHOWS.stream().map(Show::group).distinct().forEach(names::add);
        for (Show show : SHOWS) names.add(show.name);
        return names;
    }

    /** All of them, a group, or the one of that name. */
    private static List<Show> called(String name) {
        return SHOWS.stream().filter(show -> name.equals("all") || show.group.equals(name) || show.name.equals(name)).toList();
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
    public static void onRegisterPrimogenitorFx(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("chaosprimogenitorfx")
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
