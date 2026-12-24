package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingFxPreview.Show;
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

/**
 * /everlastingfxhighest: every look and sound of key 7 and of Sequence 0 of the Everlasting Pathway in front of you, without casting
 * anything. Game masters only.
 *
 *   /everlastingfxhighest all            every display one after another, each named in chat
 *   /everlastingfxhighest letters        every display whose name begins like that: letters, aspects, bodies, names, hearts, creeds, ravings ...
 *   /everlastingfxhighest ravings        just that one (TAB lists the names)
 *
 * What stands on a target uses the nearest mob within 12 blocks, or you when there is none. To add one, add a Show to SHOWS (first list:
 * letters, aspects, bodies, what remains; second list: the name, the heart, the creeds, the door in the sky). The same list is filmed
 * without the game by tools/model_gen/everlasting/scenes.py.
 */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability")
public final class EverlastingFxHighestPreview {

    private EverlastingFxHighestPreview() {}

    static final List<Show> SHOWS = shows();

    private static List<Show> shows() {
        List<Show> shows = new ArrayList<>();
        letters(shows);
        voices(shows);
        return List.copyOf(shows);
    }

    // =========================
    // Letters, borrowed thoughts, bodies, what remains
    // =========================

    private static void letters(List<Show> shows) {
        for (GreatOldOne one : GreatOldOnes.all()) shows.add(new Show("letter_" + one.id(), 130, (sl, you, t) -> opens(sl, t, one)));
        shows.add(new Show("letter_flies", 40, (sl, you, t) -> {                                                  // across what lies between them, and opened
            GreatOldOne sender = GreatOldOnes.byId("desire");
            Vec3 from = you.position().add(0, 1, 0), to = t.position().add(0, 1.1, 0), look = Spells.flatLook(you), aside = look.cross(new Vec3(0, 1, 0)).scale(-13).add(0, 3, 0);
            EverlastingFxHighest.letterFolds(sl, you, sender);
            HiddenBody.hide(you, 40);
            int ticks = 18;                                                                                       // a way round, so that it can be seen flying
            Later.times(sl, 1, 1, ticks, i -> {
                double a = i / (double) ticks, b = (i + 1.0) / ticks;
                Vec3 was = from.lerp(to, a).add(aside.scale(Math.sin(Math.PI * a) * 0.8)), at = from.lerp(to, b).add(aside.scale(Math.sin(Math.PI * b) * 0.8));
                EverlastingFxHighest.letterFlies(sl, at, at.subtract(was).normalize(), sender);
            });
            Later.run(sl, 1 + ticks, () -> EverlastingFxHighest.letterArrives(sl, t, sender));
        }));
        shows.add(new Show("letter_again", 50, (sl, you, t) -> Later.times(sl, 0, 20, 2, i -> EverlastingFxHighest.letterWorks(sl, t, GreatOldOnes.byId(i == 0 ? "circle" : "mist"), 0))));
        for (GreatOldOne one : GreatOldOnes.all()) shows.add(new Show("aspect_" + one.id(), 180, (sl, you, t) -> thinks(sl, you, t, one, 150)));
        shows.add(new Show("body_taken", 120, (sl, you, t) -> {
            EverlastingFxHighest.bodyTaken(sl, you, t);
            Later.times(sl, 40, 20, 3, i -> EverlastingFxHighest.bodyHeld(sl, t));
            Later.run(sl, 90, () -> EverlastingFxHighest.bodyLeft(sl, t.position().add(0, t.getBbHeight() * 0.5, 0)));
        }));
        shows.add(new Show("body_block", 120, (sl, you, t) -> {                                                   // you are where your own block would be
            EverlastingFxHighest.bodyTaken(sl, you, you);
            Later.times(sl, 50, 20, 3, i -> EverlastingFxHighest.inThing(sl, you.getEyePosition()));
        }));
        shows.add(new Show("remains", 300, (sl, you, t) -> {
            EverlastingFxHighest.remains(sl, you, 200);
            HiddenBody.hide(you, 199);
            Later.times(sl, 60, 20, 6, i -> EverlastingFxHighest.remainsNear(sl, t));
            Later.run(sl, 200, () -> EverlastingFxHighest.returns(sl, you));
        }));
    }

    /** One letter opened on it, and what is in it for as long as it would work. */
    private static void opens(ServerLevel sl, LivingEntity t, GreatOldOne one) {
        EverlastingFxHighest.letterArrives(sl, t, one);
        int ticks = switch (one.id()) {
            case "circle", "mist", "desire" -> 100;
            case "supernova" -> GreatOldOnes.STAR_AFTER;
            case "overseer" -> GreatOldOnes.FLAT;
            case "fate" -> 110;
            default -> 0;
        };
        EverlastingFxHighest.letterWorks(sl, t, one, ticks);
        if (one.id().equals("supernova")) Later.run(sl, ticks, () -> EverlastingFxHighest.letterWorks(sl, t, one, 0));
    }

    /** Five seconds with one of those minds, and what it does as often as it does it. */
    private static void thinks(ServerLevel sl, ServerPlayer you, LivingEntity t, GreatOldOne one, int ticks) {
        EverlastingFxHighest.aspect(sl, you, one, ticks);
        boolean own = List.of("circle", "mist", "ravings").contains(one.id());
        int every = List.of("depravity", "desire", "supernova").contains(one.id()) ? 20 : 45;
        Later.times(sl, 40, every, (ticks - 40) / every, i -> EverlastingFxHighest.aspectActs(sl, you, own ? you : t, one));
        Later.run(sl, ticks, () -> EverlastingFxHighest.aspectEnds(sl, you));
    }

    // =========================
    // The name, the heart, the creeds, the door in the sky
    // =========================

    private static void voices(List<Show> shows) {
        for (boolean dies : new boolean[]{true, false}) shows.add(new Show(dies ? "name_ends" : "name_wounds", 70, (sl, you, t) -> {
            EverlastingFxHighest.trueNameGathers(sl, you, t, 30);
            Later.run(sl, 30, () -> EverlastingFxHighest.trueName(sl, you, t, dies));
        }));
        shows.add(new Show("name_echo", 30, (sl, you, t) -> EverlastingFxHighest.trueNameEcho(sl, t)));
        shows.add(new Show("listens", 150, (sl, you, t) -> EverlastingFxHighest.listens(sl, you, 900)));
        shows.add(new Show("heart_voice", 150, (sl, you, t) -> {
            EverlastingFxHighest.voiceOfTheHeart(sl, you, 400);
            Later.times(sl, 0, 20, 6, i -> EverlastingFxHighest.inTheHeart(sl, t));
        }));
        shows.add(new Show("heart_inside", 40, (sl, you, t) -> Later.times(sl, 0, 20, 2, i -> EverlastingFxHighest.inTheHeart(sl, t))));
        shows.add(new Show("heart_steps_out", 50, (sl, you, t) -> EverlastingFxHighest.outOfTheHeart(sl, t.position().add(0, 1.1, 0), you, t)));
        for (String id : List.of("peace", "each", "devotion", "asceticism", "despair", "martyrdom")) shows.add(new Show("creed_" + id, 220, (sl, you, t) -> {
            Vec3 centre = you.position();
            EverlastingFxHighest.creed(sl, you, id, 96, 1200);
            Later.times(sl, 40, 40, 4, i -> EverlastingFxHighest.creedPulse(sl, centre, id, 96));
            Later.times(sl, 60, 50, 2, i -> EverlastingFxHighest.believes(sl, t, id));
            Later.run(sl, 170, () -> EverlastingFxHighest.creedEnds(sl, centre, id));
        }));
        shows.add(new Show("ravings", 500, (sl, you, t) -> {                                                      // as EverlastingRaving does it
            Vec3 centre = you.position();
            EverlastingFxHighest.doorInTheSky(sl, you, centre, 400);
            Later.times(sl, 40, 80, 5, i -> EverlastingFxHighest.ravingSentence(sl, centre, i, 64));
            Later.run(sl, 400, () -> {
                EverlastingFxHighest.ravingTakes(sl, t, true);
                EverlastingFxHighest.ravingEnds(sl, centre, 64);
            });
        }));
        shows.add(new Show("raving_breaks", 110, (sl, you, t) -> {                                                // called off in the middle of a sentence
            Vec3 centre = you.position();
            EverlastingFxHighest.doorInTheSky(sl, you, centre, 400);
            Later.run(sl, 40, () -> EverlastingFxHighest.ravingSentence(sl, centre, 0, 64));
            Later.run(sl, 50, () -> EverlastingFxHighest.ravingEnds(sl, centre, 64));
        }));
        shows.add(new Show("raving_takes", 40, (sl, you, t) -> EverlastingFxHighest.ravingTakes(sl, t, false)));
        shows.add(new Show("raving_ends_it", 50, (sl, you, t) -> EverlastingFxHighest.ravingTakes(sl, t, true)));
    }

    // =========================
    // The command
    // =========================

    static Vec3 ahead(ServerPlayer you, double blocks) {
        return Spells.groundAt(you, you.level(), you.position().add(Spells.flatLook(you).scale(blocks)));
    }

    private static List<LivingEntity> near(ServerPlayer you) {
        List<LivingEntity> all = new ArrayList<>(you.level().getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(12), one -> one != you && one.isAlive()));
        all.sort(Comparator.comparingDouble(you::distanceToSqr));
        return all;
    }

    private static List<String> names() {
        List<String> names = new ArrayList<>(List.of("all"));
        for (Show show : SHOWS) names.add(show.name());
        return names;
    }

    /** All of them, the one of that name, or all whose names begin like it (letters: letter_...). */
    private static List<Show> called(String name) {
        if (name.equals("all")) return SHOWS;
        List<Show> one = SHOWS.stream().filter(show -> show.name().equals(name)).toList();
        if (!one.isEmpty()) return one;
        String start = name.endsWith("ies") ? name.substring(0, name.length() - 3) + "y" : name.endsWith("s") ? name.substring(0, name.length() - 1) : name;
        return SHOWS.stream().filter(show -> show.name().startsWith(start)).toList();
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
    public static void onRegisterEverlastingFxHighest(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("everlastingfxhighest")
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
