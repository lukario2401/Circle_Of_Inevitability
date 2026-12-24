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
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * /taildevourerfxhighest: every look and sound of key 7 and Sequence 0 of the Tail Devourer Pathway in front of you, without casting
 * anything. Game masters only.
 *
 *   /taildevourerfxhighest all             every display one after another, each named in chat (about six minutes)
 *   /taildevourerfxhighest eaten           every display of a group: eaten, served, alone, devouring, zero, layer
 *   /taildevourerfxhighest eat_light       just that one (TAB lists the names): eat_RULE, serve_RULE, take_RULE for all sixteen,
 *                                          the_third_layer (the whole meal, 32 seconds), course_1 to course_6 alone
 *
 * What needs a target uses the nearest mob within 12 blocks, or you when there is none. Look at what is worn in third person (F5). To add
 * one, add a Show to SHOWS. The same list is filmed without the game by tools/model_gen/tail_devourer/scenes.py.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class TailDevourerFxHighestPreview {

    private TailDevourerFxHighestPreview() {}

    /** All that can be eaten, in its colour (as in EatenRules and EatenConcepts). */
    private static final Map<String, Integer> RULES = new LinkedHashMap<>();

    static {
        Object[] all = {"light", 0xFFF0A0, "fire", 0xFF8030, "gravity", 0xB8A8D8, "healing", 0x7FD08A, "edges", 0xC8D0D8, "armour", 0x8C98A8, "shots", 0xC8B080, "passage", 0x7A8CF0,
                "emotions", 0xE87A9A, "memories", 0x9AD0E0, "spirit", 0x8FE8D8, "consciousness", 0xC0B0F0, "day_night", 0x5A6AB0, "good_evil", 0xD0D0D0, "order", 0xE0C060, "disaster", 0xB85038};
        for (int i = 0; i < all.length; i += 2) RULES.put((String) all[i], (Integer) all[i + 1]);
    }

    private static final double WIDE = 48, LAYER = 64, FAR = 96;
    private static final int COURSE = 100;

    static final List<Show> SHOWS = new ArrayList<>();

    static {
        RULES.forEach((rule, rgb) -> SHOWS.add(new Show("eaten", "eat_" + rule, 180, (sl, you, t) -> {
            Vec3 at = ahead(you, 26);
            TailDevourerFxHighest.ruleEaten(you, sl, at, WIDE, rule, rgb);
            Later.times(sl, 20, 20, 5, i -> TailDevourerFxHighest.ruleMissing(sl, at, WIDE, rule, rgb));
            Later.run(sl, 130, () -> TailDevourerFxHighest.ruleReturns(sl, at, rule, rgb));
        })));
        RULES.forEach((rule, rgb) -> SHOWS.add(new Show("served", "serve_" + rule, rule.equals("disaster") ? 150 : 110, (sl, you, t) -> {
            Vec3 at = ahead(you, 14);
            TailDevourerFxHighest.ruleServed(you, sl, at, rule, rgb);
            if (rule.equals("disaster")) Later.times(sl, 20, 20, 5, i -> TailDevourerFxHighest.ruleServed(you, sl, at, rule, rgb));
        })));
        RULES.forEach((rule, rgb) -> SHOWS.add(new Show("alone", "take_" + rule, 110, (sl, you, t) -> {
            TailDevourerFxHighest.ruleTaken(you, t, sl, rule, rgb);
            Later.run(sl, 50, () -> TailDevourerFxHighest.ruleMissing(sl, t.position(), 0.9, rule, rgb));
            Later.run(sl, 74, () -> TailDevourerFxHighest.ruleReturns(sl, t.position(), rule, rgb));
        })));
        SHOWS.addAll(List.of(
                new Show("devouring", "vortex", 150, (sl, you, t) -> {
                    TailDevourerFxHighest.vortexOpens(you, sl, 120);
                    Later.repeat(sl, 1, 120, i -> {
                        TailDevourerFxHighest.vortex(you, sl, 40);
                        return true;
                    }, () -> TailDevourerFxHighest.vortexShuts(you, sl));
                }),
                new Show("devouring", "devour_the_place", 80, (sl, you, t) -> {
                    Vec3 at = ahead(you, 20);
                    TailDevourerFxHighest.teethClose(sl, at, 12, 40);
                    Later.run(sl, 40, () -> TailDevourerFxHighest.placeGone(sl, at, 12));
                }),
                new Show("devouring", "juices", 320, (sl, you, t) -> {
                    Vec3 at = you.position();
                    TailDevourerFxHighest.juicesPour(you, sl, at, 20, 300);
                    Later.times(sl, 10, 10, 29, i -> TailDevourerFxHighest.juices(sl, at, 20));
                    Later.times(sl, 20, 20, 13, i -> TailDevourerFxHighest.dissolved(t, sl));
                }),
                new Show("devouring", "own_mind", 140, (sl, you, t) -> TailDevourerFxHighest.ownMind(you, sl, 110)),
                new Show("zero", "convergence", 190, (sl, you, t) -> {
                    Vec3 at = ahead(you, 18);
                    TailDevourerFxHighest.convergence(you, sl, at, FAR, 170);
                    Later.times(sl, 20, 40, 4, i -> TailDevourerFxHighest.drawn(t, sl, at));
                }),
                new Show("zero", "hunger_falls", 260, (sl, you, t) -> {
                    TailDevourerFxHighest.hungerFalls(you, sl, FAR, 240);
                    Later.times(sl, 100, 20, 3, i -> TailDevourerFxHighest.starves(t, you, sl));
                }),
                new Show("zero", "own_tail", 210, (sl, you, t) -> {
                    TailDevourerFxHighest.ownTail(you, sl, 120);
                    Later.times(sl, 42, 5, 14, i -> TailDevourerFxHighest.ownTailBursts(you, sl, i));
                    Later.run(sl, 120, () -> TailDevourerFxHighest.anew(you, sl));
                }),
                new Show("zero", "anew", 90, (sl, you, t) -> TailDevourerFxHighest.anew(you, sl)),
                new Show("layer", "the_third_layer", 6 * COURSE + 60, (sl, you, t) -> layer(sl, you, 1, 6))));
        for (int course = 1; course <= 6; course++) {
            int only = course;
            SHOWS.add(new Show("layer", "course_" + course, 2 * COURSE + 50, (sl, you, t) -> layer(sl, you, only, only)));
        }
    }

    // --- what needs more than one call

    /** As TailDevourerThirdLayer opens it, but with these courses only. */
    private static void layer(ServerLevel sl, ServerPlayer you, int first, int last) {
        Vec3 at = you.position();
        int[] course = {first};
        TailDevourerFxHighest.layerOpens(you, sl, at, LAYER, (last - first + 1) * COURSE);
        TailDevourerFxHighest.courseNext(sl, at, LAYER, first);
        Later.repeat(sl, 1, (last - first + 1) * COURSE + 1, tick -> {
            if (you.hasDisconnected() || !you.isAlive() || you.level() != sl) return false;
            if (tick > 0 && tick % COURSE == 0) {
                TailDevourerFxHighest.course(you, sl, at, LAYER, course[0]);
                if (++course[0] <= last) TailDevourerFxHighest.courseNext(sl, at, LAYER, course[0]);
            }
            return true;
        }, () -> TailDevourerFxHighest.layerShuts(sl, at));
    }

    private static Vec3 ahead(ServerPlayer you, double far) {
        return Spells.groundAt(you, you.level(), you.position().add(Spells.flatLook(you).scale(far)).add(0, 1, 0));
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
    public static void onRegisterTailDevourerFxHighest(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("taildevourerfxhighest")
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
