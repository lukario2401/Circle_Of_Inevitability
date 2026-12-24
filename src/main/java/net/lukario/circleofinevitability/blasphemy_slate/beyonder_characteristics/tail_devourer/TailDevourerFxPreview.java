package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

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
 * /taildevourerfx: every look and sound of the hunger and of keys 1 to 4 of the Tail Devourer Pathway in front of you, without casting
 * anything or eating anyone. Game masters only.
 *
 *   /taildevourerfx all          every display one after another, each named in chat (about four minutes)
 *   /taildevourerfx chef         every display of a group: hunger, tramp, glutton, gourmet, chef, shared (the pieces other Fx classes borrow)
 *   /taildevourerfx bite         just that one (TAB lists the names)
 *
 * What stands on a target uses the nearest mob within 12 blocks, or you when there is none. To add one, add a Show to SHOWS.
 * The same list is filmed without the game by tools/model_gen/tail_devourer/scenes.py.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class TailDevourerFxPreview {

    private TailDevourerFxPreview() {}

    @FunctionalInterface
    interface Play {
        void play(ServerLevel sl, ServerPlayer you, LivingEntity target);
    }

    /** One display: the group it belongs to, its name, how long it takes, what it does. */
    record Show(String group, String name, int ticks, Play play) {}

    /** The colours of a few dishes, to see that every one of them reads: blaze, slime, enderman. */
    private static final int BLAZE = 0xFFA030, SLIME = 0x7CD860, ENDER = 0xB060E0;

    static final List<Show> SHOWS = shows();

    private static List<Show> shows() {
        List<Show> shows = new ArrayList<>();
        for (TailDevourerHunger.State state : TailDevourerHunger.State.values())
            shows.add(new Show("hunger", "hunger_" + state.name().toLowerCase(java.util.Locale.ROOT), 60, (sl, you, t) -> TailDevourerFx.hungerState(you, state)));
        shows.addAll(List.of(
                new Show("hunger", "starving_bite", 30, (sl, you, t) -> TailDevourerFx.starvingBite(you, sl)),
                new Show("hunger", "loses_itself", 100, (sl, you, t) -> TailDevourerFx.losesItself(t, sl, 80)),
                new Show("hunger", "loses_itself_you", 100, (sl, you, t) -> TailDevourerFx.losesItself(you, sl, 80)),
                new Show("hunger", "taste", 40, (sl, you, t) -> TailDevourerFx.taste(you, sl, BLAZE)),

                new Show("tramp", "dirty_blow_kick", 30, (sl, you, t) -> TailDevourerFx.dirtyBlow(you, t, sl, 0)),
                new Show("tramp", "dirty_blow_sand", 50, (sl, you, t) -> TailDevourerFx.dirtyBlow(you, t, sl, 1)),
                new Show("tramp", "dirty_blow_headbutt", 50, (sl, you, t) -> TailDevourerFx.dirtyBlow(you, t, sl, 2)),
                new Show("tramp", "hungry_look", 60, (sl, you, t) -> TailDevourerFx.hungryLook(you, t, sl))));
        for (String place : List.of("water", "cold", "heat", "dark", "heights")) shows.add(new Show("tramp", "adapt_" + place, 100, (sl, you, t) -> {
            TailDevourerFx.adapt(you, sl, place, 60);
            Later.run(sl, 60, () -> TailDevourerFx.adapted(you, sl, place));
        }));
        shows.addAll(List.of(
                new Show("tramp", "scrounge", 40, (sl, you, t) -> TailDevourerFx.scrounge(you, sl, ahead(you, 2.5), false)),
                new Show("tramp", "scrounge_ingredient", 40, (sl, you, t) -> TailDevourerFx.scrounge(you, sl, ahead(you, 2.5), true)),
                new Show("tramp", "gnaw", 35, (sl, you, t) -> TailDevourerFx.gnaw(you, sl)),

                new Show("glutton", "bite", 40, (sl, you, t) -> TailDevourerFx.bite(you, t, sl)),
                new Show("glutton", "crunch", 35, (sl, you, t) -> TailDevourerFx.crunch(you, t, sl)),
                new Show("glutton", "crunch_block", 35, (sl, you, t) -> TailDevourerFx.crunchBlock(you, sl, BlockPos.containing(ahead(you, 3).add(0, 1, 0)))),
                new Show("glutton", "finish_the_plate", 80, (sl, you, t) -> TailDevourerFx.finishThePlate(you, t, sl)),
                new Show("glutton", "binge", 75, (sl, you, t) -> TailDevourerFx.binge(you, sl, 60)),
                new Show("glutton", "belch", 45, (sl, you, t) -> TailDevourerFx.belch(you, sl, 0)),
                new Show("glutton", "belch_foul", 50, (sl, you, t) -> TailDevourerFx.belch(you, sl, 5)),

                new Show("gourmet", "read_the_menu", 80, (sl, you, t) -> TailDevourerFx.readTheMenu(you, sl, 400)),
                new Show("gourmet", "memory", 70, (sl, you, t) -> TailDevourerFx.memory(you, sl, you.getEyePosition())),
                new Show("gourmet", "memory_leads", 70, (sl, you, t) -> TailDevourerFx.memory(you, sl, you.getEyePosition().add(Spells.flatLook(you).scale(300))))));
        for (String spice : List.of("salt", "pepper", "ice", "chili", "vinegar")) shows.add(new Show("gourmet", "season_" + spice, 95, (sl, you, t) -> {
            TailDevourerFx.season(you, t, sl, spice);
            Later.times(sl, 45, 20, 2, i -> TailDevourerFx.seasoned(t, sl, spice));
        }));
        for (String what : List.of("steam", "fumes", "bleed", "sleep", "turn", "plain", "friend")) shows.add(new Show("gourmet", "pairing_" + what, 60, (sl, you, t) -> TailDevourerFx.pairing(you, t, sl, what)));
        shows.addAll(List.of(
                new Show("gourmet", "send_it_back", 50, (sl, you, t) -> TailDevourerFx.sendItBack(you, t, sl)),

                new Show("chef", "stove", 190, (sl, you, t) -> stove(sl, ahead(you, 3.5), false)),
                new Show("chef", "stove_for_good", 190, (sl, you, t) -> stove(sl, ahead(you, 3.5), true)),
                new Show("chef", "carve", 45, (sl, you, t) -> Later.times(sl, 0, 6, 5, i -> TailDevourerFx.carve(you, t, sl, i))),
                new Show("chef", "carve_shot", 25, (sl, you, t) -> TailDevourerFx.carveShot(you, sl, you.getEyePosition().add(you.getLookAngle().scale(2.4)))),
                new Show("chef", "flambe", 45, (sl, you, t) -> TailDevourerFx.flambe(you, sl)),
                new Show("chef", "dish_eaten", 65, (sl, you, t) -> TailDevourerFx.dishEaten(you, sl, SLIME, false)),
                new Show("chef", "dish_eaten_for_good", 85, (sl, you, t) -> TailDevourerFx.dishEaten(you, sl, ENDER, true)),
                new Show("chef", "serve", 65, (sl, you, t) -> {
                    TailDevourerFx.dishEaten(t, sl, BLAZE, false);
                    TailDevourerFx.serve(you, t, sl, BLAZE);
                }),
                new Show("chef", "cocktail", 60, (sl, you, t) -> {
                    Vec3 to = ahead(you, 9);
                    TailDevourerFx.cocktailFlies(you, sl, to, 8, ENDER);
                    Later.run(sl, 8, () -> TailDevourerFx.cocktailBreaks(sl, to, 5, ENDER));
                }),
                new Show("chef", "bait", 150, (sl, you, t) -> {
                    Vec3 at = ahead(you, 3);
                    UUID id = UUID.randomUUID();
                    TailDevourerFx.bait(sl, at, 100, id);
                    Later.run(sl, 100, () -> TailDevourerFx.baitGone(sl, at, id));
                }),

                new Show("shared", "shared_teeth", 60, (sl, you, t) -> TailDevourerFx.teeth(sl, ahead(you, 5), 3, 1.3f, 40, 0, "")),
                new Show("shared", "shared_teeth_ring", 60, (sl, you, t) -> {
                    TailDevourerFx.teethRing(sl, you.position(), 10, 1.4f, 50, 0);
                    TailDevourerFx.dark(sl, ahead(you, 5), 2.5, 50, 0);
                }),
                new Show("shared", "shared_sheen", 50, (sl, you, t) -> TailDevourerFx.sheen(sl, you.position(), 5, 30, 0)),
                new Show("shared", "shared_sheen_wide", 50, (sl, you, t) -> TailDevourerFx.sheen(sl, you.position(), 14, 30, 0)),
                new Show("shared", "shared_mask", 50, (sl, you, t) -> TailDevourerFx.mask(sl, t, 0.8f, 40, 0))));
        return List.copyOf(shows);
    }

    /** It is set down, boils, a dish is ready, it goes. */
    private static void stove(ServerLevel sl, Vec3 at, boolean forGood) {
        UUID id = UUID.randomUUID();
        TailDevourerFx.stoveBegins(sl, at, 400, id);
        Later.times(sl, 20, 40, 3, i -> TailDevourerFx.stoveWorks(sl, at));
        Later.run(sl, 80, () -> TailDevourerFx.cooked(sl, at, forGood ? ENDER : BLAZE, forGood));
        Later.run(sl, 160, () -> TailDevourerFx.stoveEnds(sl, at, id));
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
    public static void onRegisterTailDevourerFx(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("taildevourerfx")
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
