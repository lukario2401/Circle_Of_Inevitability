package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Resonance;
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
 * /everlastingfx: every look and sound of Resonance, the Ravings, the gates and keys 1 to 4 of the Everlasting Pathway in front of
 * you, without casting anything or winning anyone over. Game masters only.
 *
 *   /everlastingfx all            every display one after another, each named in chat (about seven minutes)
 *   /everlastingfx gates          every display whose name begins like that: gates, words, remarks, critiques, songs, intentions ...
 *   /everlastingfx song_lead      just that one (TAB lists the names)
 *
 * What stands on a target uses the nearest mob within 12 blocks, or you when there is none. To add one, add a Show to SHOWS.
 * The same list is filmed without the game by tools/model_gen/everlasting/film.py.
 */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability")
public final class EverlastingFxPreview {

    private EverlastingFxPreview() {}

    @FunctionalInterface
    interface Play {
        void play(ServerLevel sl, ServerPlayer you, LivingEntity target);
    }

    record Show(String name, int ticks, Play play) {}

    private static final int BAR = 40;
    private static final double SONG_RADIUS = 20;
    /** The names a whole group goes by: all displays that begin with the word before the s. */
    private static final List<String> GROUPS = List.of("gates", "words", "intentions", "remarks", "critiques", "persuades", "songs");
    private static final List<String> TAUNTS = List.of("casts", "runs", "burns", "wounded", "airborne", "wades", "missed", "armed", "great", "alone", "crowd", "hunts", "still", "dull");

    static final List<Show> SHOWS = shows();

    private static List<Show> shows() {
        List<Show> shows = new ArrayList<>(List.of(
                new Show("voice_rings", 30, (sl, you, t) -> EverlastingFx.voiceRings(sl, you, EverlastingFx.LILAC, false)),
                new Show("voice_rings_loud", 30, (sl, you, t) -> EverlastingFx.voiceRings(sl, you, EverlastingFx.LILAC, true)),
                new Show("ripple", 40, (sl, you, t) -> EverlastingFx.ripple(sl, you.position(), 6, EverlastingFx.LILAC, 20)),
                new Show("ripple_wide", 50, (sl, you, t) -> EverlastingFx.ripple(sl, you.position(), 20, EverlastingFx.LILAC, 24)),
                new Show("reaches", 30, (sl, you, t) -> EverlastingFx.reaches(sl, you, t, EverlastingFx.VOICE)),
                new Show("resonance", 220, (sl, you, t) -> {
                    Resonance.Stage[] stages = Resonance.Stage.values();
                    Later.times(sl, 0, 10, 20, i -> {
                        Resonance.Stage now = stages[1 + i / 5];
                        if (i % 5 == 0) EverlastingFx.resonanceStage(sl, you, t, now);
                        EverlastingFx.resonance(you, t, now);
                    });
                }),
                new Show("mouthpiece", 200, (sl, you, t) -> {
                    EverlastingFx.mouthpiece(sl, you, t, 400);
                    Later.run(sl, 180, () -> EverlastingFx.mouthpieceGone(sl, t));
                }),
                new Show("ravings_loud", 200, (sl, you, t) -> {
                    int[] loud = {60, 85, 92, 99};
                    Later.times(sl, 0, 45, loud.length, i -> EverlastingFx.ravingsLoud(you, loud[i]));
                }),
                new Show("ravings_burst", 80, (sl, you, t) -> EverlastingFx.ravingsBurst(sl, you, 12, true)),
                new Show("ravings_burst_messenger", 80, (sl, you, t) -> EverlastingFx.ravingsBurst(sl, t, 12, false)),
                new Show("irresistible", 130, (sl, you, t) -> {
                    EverlastingFx.irresistible(sl, t);
                    Later.run(sl, 110, () -> EverlastingFx.irresistibleGone(sl, t));
                }),
                new Show("worship", 110, (sl, you, t) -> {
                    EverlastingFx.worship(sl, you, 60);
                    Later.run(sl, 85, () -> EverlastingFx.worshipEnds(sl, you));
                }),
                new Show("contemplation", 80, (sl, you, t) -> EverlastingFx.contemplation(sl, you)),
                new Show("insight_shared", 50, (sl, you, t) -> EverlastingFx.insightShared(sl, t, Heaven.GOLD))));
        for (Heaven heaven : Heaven.all()) {
            shows.add(new Show("gate_" + heaven.id, 90, (sl, you, t) -> EverlastingFx.gate(sl, ahead(you, 6), you.getYRot() + 180, heaven, 1.05f, 80, true, "")));      // in front, to look at
        }
        shows.addAll(List.of(
                new Show("gate_shuts", 45, (sl, you, t) -> EverlastingFx.gate(sl, ahead(you, 6), you.getYRot() + 180, Heaven.SILVER, 1.05f, 36, false, "")),
                new Show("gate_opens", 80, (sl, you, t) -> EverlastingFx.gateOpens(sl, you, Heaven.TIN)),                                                            // behind you, as on the ladder
                new Show("gate_closes", 45, (sl, you, t) -> EverlastingFx.gateCloses(sl, you, Heaven.LEAD)),
                new Show("word_lead", 90, (sl, you, t) -> EverlastingFx.leadenWord(sl, you, t, 80)),
                new Show("word_tin_enemy", 50, (sl, you, t) -> EverlastingFx.sweetWord(sl, you, t, false)),
                new Show("word_tin_friend", 50, (sl, you, t) -> EverlastingFx.sweetWord(sl, you, t, true)),
                new Show("word_bronze", 30, (sl, you, t) -> EverlastingFx.thunderousWord(sl, you, you.getLookAngle(), 10)),
                new Show("word_iron", 40, (sl, you, t) -> EverlastingFx.quicksilverWord(sl, you, you.position(), ahead(you, 9))),
                new Show("word_mixed", 40, (sl, you, t) -> EverlastingFx.cuttingWord(sl, you, t)),
                new Show("word_silver", 90, (sl, you, t) -> EverlastingFx.hushedWord(sl, you, t, 80)),
                new Show("word_gold", 40, (sl, you, t) -> EverlastingFx.radiantWord(sl, you, ahead(you, 6), 4)),
                new Show("word_formless", 70, (sl, you, t) -> EverlastingFx.unspokenWord(sl, you, ahead(you, 7), 5))));
        for (Intentions.Kind kind : Intentions.Kind.values()) {
            shows.add(new Show("intention_" + kind.name().toLowerCase(java.util.Locale.ROOT), 60, (sl, you, t) -> Later.times(sl, 0, 10, 6, i -> EverlastingFx.intention(you, t, kind, i >= 3))));      // then it means you
        }
        for (String id : TAUNTS) shows.add(new Show("remark_" + id, 44, (sl, you, t) -> EverlastingFx.remark(sl, you, t, id)));
        shows.add(new Show("praise", 90, (sl, you, t) -> EverlastingFx.praise(sl, you, t, "strikes")));
        for (String kind : List.of("melee", "shot", "fire", "blast", "spell", "fall")) shows.add(new Show("critique_" + kind, 60, (sl, you, t) -> EverlastingFx.critique(sl, you, kind, 200)));
        shows.addAll(List.of(
                new Show("critique_helps", 30, (sl, you, t) -> EverlastingFx.critiqueHelps(sl, t, "melee")),
                new Show("running_commentary", 80, (sl, you, t) -> Later.times(sl, 0, 20, 4, i -> EverlastingFx.runningCommentary(sl, you))),
                new Show("warned", 90, (sl, you, t) -> Later.times(sl, 0, 22, 4, i -> EverlastingFx.warned(you, you.getEyePosition().add(Vec3.directionFromRotation(0, you.getYRot() + 90 * i).scale(6))))),
                new Show("review", 70, (sl, you, t) -> EverlastingFx.review(sl, you, t, 3, false)),
                new Show("review_dies", 70, (sl, you, t) -> EverlastingFx.review(sl, you, t, 5, true)),

                new Show("address", 170, (sl, you, t) -> {
                    Later.times(sl, 0, 40, 3, i -> EverlastingFx.address(sl, you, i, 16));
                    Later.run(sl, 120, () -> EverlastingFx.addressEnds(sl, you, false));
                }),
                new Show("address_broken", 80, (sl, you, t) -> {
                    EverlastingFx.address(sl, you, 0, 16);
                    Later.run(sl, 50, () -> EverlastingFx.addressEnds(sl, you, true));
                }),
                new Show("lays_down_arms", 60, (sl, you, t) -> EverlastingFx.laysDownArms(sl, t, 60)),
                new Show("let_me_finish", 100, (sl, you, t) -> EverlastingFx.letMeFinish(sl, you, 90)),
                new Show("cut_off", 30, (sl, you, t) -> EverlastingFx.cutOff(sl, you, t)),
                new Show("eyes_on_me", 70, (sl, you, t) -> EverlastingFx.eyesOnMe(sl, t, 16)),
                new Show("doubt", 110, (sl, you, t) -> EverlastingFx.sowDoubt(sl, you, 12, 100)),
                new Show("hesitates", 35, (sl, you, t) -> EverlastingFx.hesitates(sl, t))));
        for (String choice : List.of("away", "drop", "lie_down", "with_me", "tell_me")) shows.add(new Show("persuade_" + choice, 60, (sl, you, t) -> EverlastingFx.persuade(sl, you, t, choice, true)));
        shows.add(new Show("persuade_refused", 50, (sl, you, t) -> EverlastingFx.persuade(sl, you, t, "drop", false)));
        for (Heaven heaven : Heaven.all()) shows.add(new Show("song_" + heaven.id, BAR * 6 + 20, (sl, you, t) -> song(sl, you, t, heaven)));
        shows.add(new Show("song_broken", 110, (sl, you, t) -> {
            EverlastingFx.songStarts(sl, you, Heaven.MIXED);
            Later.times(sl, 0, BAR, 2, i -> EverlastingFx.songBar(sl, you, Heaven.MIXED, i, 0, SONG_RADIUS, false));
            Later.run(sl, 70, () -> EverlastingFx.songEnds(sl, you, Heaven.MIXED, true));
        }));
        return List.copyOf(shows);
    }

    /** One whole round: four bars, the climax, and what it does to whoever stands in it. */
    private static void song(ServerLevel sl, ServerPlayer you, LivingEntity target, Heaven heaven) {
        EverlastingFx.songStarts(sl, you, heaven);
        for (int bar = 0; bar <= 4; bar++) {
            int now = bar;
            Later.run(sl, bar * BAR, () -> {
                if (now < 4) EverlastingFx.songBar(sl, you, heaven, now, 0, SONG_RADIUS, false);
                else EverlastingFx.songClimax(sl, you, heaven, 0, SONG_RADIUS, false);
                if (now % 2 == 0) EverlastingFx.songStrikes(sl, target, heaven, now == 4);
                else EverlastingFx.songHelps(sl, target, heaven, false);
            });
        }
        Later.run(sl, 4 * BAR + 50, () -> EverlastingFx.songHelps(sl, target, heaven, true));
        Later.run(sl, 5 * BAR + 14, () -> EverlastingFx.songEnds(sl, you, heaven, false));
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
        for (Show show : SHOWS) names.add(show.name);
        return names;
    }

    /** All of them, a group, or the one of that name. */
    private static List<Show> called(String name) {
        if (name.equals("all")) return SHOWS;
        if (GROUPS.contains(name)) return SHOWS.stream().filter(show -> show.name.startsWith(name.substring(0, name.length() - 1) + "_")).toList();
        return SHOWS.stream().filter(show -> show.name.equals(name)).toList();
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
    public static void onRegisterEverlastingFx(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("everlastingfx")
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
