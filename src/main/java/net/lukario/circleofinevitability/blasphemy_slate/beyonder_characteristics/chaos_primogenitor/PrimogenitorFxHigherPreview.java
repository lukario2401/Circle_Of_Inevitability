package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorFxPreview.Show;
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
import java.util.UUID;

/**
 * /chaosprimogenitorfxhigher: every look and sound of keys 5 and 6 of the Chaos Primogenitor Pathway in front of you, without casting anything.
 * Game masters only.
 *
 *   /chaosprimogenitorfxhigher all         every display one after another, each named in chat
 *   /chaosprimogenitorfxhigher summons     every display of a group: banshee, summons, egg, paramita, madame, mother, cries, passives
 *   /chaosprimogenitorfxhigher shriek      just that one (TAB lists the names)
 *
 * What stands on a target uses the nearest mob within 12 blocks, or you when there is none. To add one, add a Show to SHOWS.
 * The same list is filmed without the game by tools/model_gen/chaos_primogenitor/scenes.py.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class PrimogenitorFxHigherPreview {

    private static final List<String> SUMMONS = List.of("devil", "evil_spirit", "wraith", "star_spawn", "demons"), LANDS = List.of("wilderness", "orchard", "underworld", "black_lake", "eyrie"),
            NATURES = List.of("sun", "storm", "winter", "night", "grave", "war", "stars", "fate", "mind");
    /** The land shown by the command is smaller than the real one. */
    private static final double LAND = 20, CRY = 24;

    static final List<Show> SHOWS = shows();

    private PrimogenitorFxHigherPreview() {}

    private static List<Show> shows() {
        List<Show> shows = new ArrayList<>(List.of(
                new Show("banshee", "shriek", 80, (sl, you, t) -> {
                    PrimogenitorFxHigher.breathesIn(you, sl, 30);
                    Later.run(sl, 30, () -> PrimogenitorFxHigher.shriek(you, sl, 20, false));
                    Later.run(sl, 34, () -> PrimogenitorFxHigher.shriekHits(t, sl, false));
                }),
                new Show("banshee", "everywhere_shriek", 45, (sl, you, t) -> PrimogenitorFxHigher.shriek(you, sl, 20, true)),
                new Show("banshee", "deadly_shriek", 50, (sl, you, t) -> PrimogenitorFxHigher.shriekHits(t, sl, true)),
                new Show("banshee", "cracks_of_a_shriek", 30, (sl, you, t) -> PrimogenitorFxHigher.shriekCracks(sl, ahead(you, 4).add(0, 1.5, 0))),
                new Show("banshee", "curse", 150, (sl, you, t) -> {
                    for (int i = 1; i <= 3; i++) {
                        int stacks = i;
                        Later.run(sl, 45 * (i - 1), () -> PrimogenitorFxHigher.curseLaid(you, t, sl, stacks));
                        Later.times(sl, 45 * (i - 1) + 20, 20, 2, k -> PrimogenitorFxHigher.cursed(t, sl, stacks));
                    }
                }),
                new Show("banshee", "wings", 240, (sl, you, t) -> wings(you, sl)),
                new Show("banshee", "feathers", 50, (sl, you, t) -> Later.times(sl, 0, 2, 7, i -> {
                    int flight = Math.max(2, (int) Math.ceil(you.distanceTo(t) / 1.6));
                    PrimogenitorFxHigher.feathers(you, t, sl, i, flight);
                    Later.run(sl, flight, () -> PrimogenitorFxHigher.featherHits(t, sl));
                }))));
        for (String kind : SUMMONS) shows.add(new Show("summons", "summon_" + kind, 165, (sl, you, t) -> summon(sl, you, t, kind)));
        shows.addAll(List.of(
                new Show("summons", "possessed", 110, (sl, you, t) -> PrimogenitorFxHigher.possessed(t, sl, 100)),
                new Show("summons", "possessed_you", 60, (sl, you, t) -> PrimogenitorFxHigher.possessed(you, sl, 50)),
                new Show("summons", "star_lifts", 50, (sl, you, t) -> PrimogenitorFxHigher.starLifts(t, sl, 24)),
                new Show("egg", "egg_hatches", 330, (sl, you, t) -> egg(sl, you)),
                new Show("egg", "egg_breaks", 90, (sl, you, t) -> {
                    UUID id = UUID.randomUUID();
                    Vec3 at = ahead(you, 3);
                    PrimogenitorFxHigher.egg(sl, at, 0.9f, id);
                    Later.run(sl, 40, () -> PrimogenitorFxHigher.eggBreaks(sl, at, id));
                })));
        for (String kind : LANDS) shows.add(new Show("paramita", "paramita_" + kind, 300, (sl, you, t) -> paramita(sl, you, kind)));
        shows.addAll(List.of(
                new Show("paramita", "pulled_in", 40, (sl, you, t) -> PrimogenitorFxHigher.pulledIn(t, sl)),
                new Show("paramita", "dead_rise", 65, (sl, you, t) -> PrimogenitorFxHigher.deadRise(sl, ahead(you, 4))),
                new Show("paramita", "death_knight", 110, (sl, you, t) -> {
                    PrimogenitorFxHigher.deadRise(sl, t.position());
                    PrimogenitorFxHigher.deathKnight(t, sl, 100);
                }),
                new Show("paramita", "orchard_egg", 70, (sl, you, t) -> PrimogenitorFxHigher.orchardEgg(sl, ahead(you, 4).add(0, 6, 0), ahead(you, 4), 14)),
                new Show("paramita", "underworld_takes", 60, (sl, you, t) -> PrimogenitorFxHigher.underworldTakes(t, sl)),
                new Show("paramita", "dragged", 55, (sl, you, t) -> PrimogenitorFxHigher.dragged(t, sl)),
                new Show("paramita", "eyrie_feather", 30, (sl, you, t) -> PrimogenitorFxHigher.eyrieFeather(sl, t.position().add(0, t.getBbHeight() + 7, 0), t)),

                new Show("madame", "carriage", 150, (sl, you, t) -> carriage(sl, you, t)),
                new Show("madame", "carriage_runs_over", 25, (sl, you, t) -> PrimogenitorFxHigher.carriageRunsOver(t, sl)),
                new Show("madame", "pomelo", 180, (sl, you, t) -> {
                    PrimogenitorFxHigher.pomelo(you, sl, 10, 160);
                    Later.times(sl, 30, 20, 6, i -> PrimogenitorFxHigher.dew(t, sl));
                }),
                new Show("madame", "graves_open", 100, (sl, you, t) -> PrimogenitorFxHigher.gravesOpen(sl, ahead(you, 4))),
                new Show("madame", "revenant", 110, (sl, you, t) -> PrimogenitorFxHigher.revenant(t, sl, 100)),
                new Show("madame", "friend_rises", 90, (sl, you, t) -> PrimogenitorFxHigher.friendRises(t, sl)),

                new Show("mother", "conceives", 200, (sl, you, t) -> {
                    PrimogenitorFxHigher.conceives(you, sl, 200);
                    int[] colours = {0xFF8A3A, 0x7FB7FF, 0xC8E8FA};
                    Later.times(sl, 40, 30, 4, i -> PrimogenitorFxHigher.eats(you, sl, you.getEyePosition().add(you.getLookAngle().scale(8)), 0.25f * (i + 1), colours[i % 3]));
                }),
                new Show("mother", "goes_out", 70, (sl, you, t) -> {
                    PrimogenitorFxHigher.conceives(you, sl, 200);
                    Later.run(sl, 40, () -> PrimogenitorFxHigher.goesOut(you, sl));
                })));
        for (String nature : NATURES) {
            shows.add(new Show("mother", "god_" + nature, 90, (sl, you, t) -> {
                PrimogenitorFxHigher.littleGod(you, sl, nature, 85);
                Later.run(sl, 40, () -> PrimogenitorFxHigher.natureWorks(you, t, sl, nature));
            }));
            shows.add(new Show("cries", "cry_" + nature, 140, (sl, you, t) -> {
                PrimogenitorFxHigher.littleGod(you, sl, nature, 200);
                Later.run(sl, 16, () -> PrimogenitorFxHigher.firstCry(you, sl, nature, CRY));
                Later.run(sl, 40, () -> PrimogenitorFxHigher.cryTakes(you, t, sl, nature));
            }));
        }
        shows.addAll(List.of(
                new Show("passives", "shed", 80, (sl, you, t) -> PrimogenitorFxHigher.shed(you, sl)),
                new Show("passives", "carried_on", 80, (sl, you, t) -> PrimogenitorFxHigher.carriedOn(you, sl, ahead(you, 4), you.position()))));
        return List.copyOf(shows);
    }

    /** They open, beat, stand half folded for a while, beat again and fold. */
    private static void wings(LivingEntity one, ServerLevel sl) {
        PrimogenitorFxHigher.wingsOpen(one, sl);
        Later.times(sl, 0, 40, 5, i -> PrimogenitorFxHigher.wings(one, sl, i < 2 || i > 3));
        Later.run(sl, 200, () -> PrimogenitorFxHigher.wingsFold(one, sl));
    }

    /** Its door, its body over the target, a blow, and it leaves. */
    private static void summon(ServerLevel sl, ServerPlayer you, LivingEntity target, String kind) {
        PrimogenitorFxHigher.summoned(you, sl, target.position(), kind);
        Later.times(sl, 10, 40, 3, i -> {
            HiddenBody.hide(target, 60);
            PrimogenitorFxHigher.summonBody(target, sl, kind, i == 2 ? 30 : 50);
        });
        Later.run(sl, 80, () -> PrimogenitorFxHigher.summonStrikes(target, you, sl, kind));
        Later.run(sl, 120, () -> PrimogenitorFxHigher.summonLeaves(sl, target.position(), kind));
    }

    /** It is laid, struck twice, stirs, and somebody steps out. */
    private static void egg(ServerLevel sl, ServerPlayer you) {
        UUID id = UUID.randomUUID();
        Vec3 at = ahead(you, 3);
        PrimogenitorFxHigher.eggLaid(you, sl, you, at);
        PrimogenitorFxHigher.egg(sl, at, 0, id);
        Later.run(sl, 60, () -> PrimogenitorFxHigher.egg(sl, at, 0.3f, id));
        Later.run(sl, 100, () -> PrimogenitorFxHigher.egg(sl, at, 0.6f, id));
        Later.run(sl, 140, () -> PrimogenitorFxHigher.eggStirs(you, sl, at, 100, id));
        Later.run(sl, 240, () -> PrimogenitorFxHigher.hatches(you, sl, at, id));
    }

    private static void paramita(ServerLevel sl, ServerPlayer you, String kind) {
        Vec3 at = you.position();
        PrimogenitorFxHigher.unfolds(you, sl, at, LAND, kind);
        Later.times(sl, 20, 20, 11, i -> PrimogenitorFxHigher.paramita(sl, at, LAND, kind, 240 - 20 * i));
        Later.run(sl, 240, () -> PrimogenitorFxHigher.folds(sl, at, LAND, kind));
    }

    /** It comes, stands, "drives" on the spot, and is gone. */
    private static void carriage(ServerLevel sl, ServerPlayer you, LivingEntity target) {
        PrimogenitorFxHigher.carriageComes(you, sl, target.position());
        Later.times(sl, 0, 10, 11, i -> {
            HiddenBody.hide(target, 30);
            PrimogenitorFxHigher.carriage(target, sl, 20, i < 2 ? 0.3 : i < 5 ? 0 : 0.35);
        });
        Later.run(sl, 110, () -> PrimogenitorFxHigher.carriageLeaves(sl, target.position()));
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
        SHOWS.stream().map(Show::group).distinct().forEach(names::add);
        for (Show show : SHOWS) names.add(show.name());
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
    public static void onRegisterPrimogenitorFxHigher(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("chaosprimogenitorfxhigher")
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
