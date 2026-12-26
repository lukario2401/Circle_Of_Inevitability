package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorFxPreview.Show;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * /chaosprimogenitorfxhighest: every look and sound of key 7 of the Chaos Primogenitor Pathway in front of you, without casting anything.
 * Game masters only.
 *
 *   /chaosprimogenitorfxhighest all         every display one after another, each named in chat
 *   /chaosprimogenitorfxhighest laws        every display of a group: reality, giants, laws, life, sin, beasts, unborn, universe
 *   /chaosprimogenitorfxhighest pillar      just that one (TAB lists the names)
 *
 * What stands on a target uses the nearest mob within 12 blocks, or you when there is none; giants and beasts get a hidden body of their own.
 * To add one, add a Show to SHOWS. The same list is filmed without the game by tools/model_gen/chaos_primogenitor/scenes.py.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class PrimogenitorFxHighestPreview {

    private static final List<String> MATTERS = List.of("stone", "earth", "metal", "ice", "wood"), LAWS = List.of("weight", "ground", "distance", "air", "edges", "stone"),
            ELEMENTS = List.of("fire", "lightning", "frost", "dark", "light", "force");
    /** How often it harms before it is all taken, for the display of the mark. */
    private static final int ALL_SINS = 7;
    /** The universe of the display grows as large as the real one, in a third of the time. */
    private static final int GROWS = 260;

    static final List<Show> SHOWS = shows();

    private PrimogenitorFxHighestPreview() {}

    private static List<Show> shows() {
        List<Show> shows = new ArrayList<>(List.of(
                new Show("reality", "pillar", 420, (sl, you, t) -> pillar(sl, you)),
                new Show("reality", "only_real", 40, (sl, you, t) -> PrimogenitorFxHighest.onlyReal(t, sl)),
                new Show("reality", "spirit_wakes", 60, (sl, you, t) -> PrimogenitorFxHighest.spiritWakes(you, sl, t.position().add(0, t.getBbHeight() * 0.5, 0))),
                new Show("reality", "arms_itself", 170, (sl, you, t) -> PrimogenitorFxHighest.armsItself(you, t, sl, 150)),
                new Show("reality", "armour_closes", 135, (sl, you, t) -> PrimogenitorFxHighest.armourCloses(t, sl, 120)),
                new Show("reality", "weapon_learns", 130, (sl, you, t) -> {
                    PrimogenitorFxHighest.weaponLearns(you, sl, 120);
                    Later.times(sl, 40, 20, 3, i -> PrimogenitorFxHighest.weaponStrikes(you, t, sl));
                })));
        for (String matter : MATTERS) shows.add(new Show("giants", "giant_" + matter, 230, (sl, you, t) -> {
            PrimogenitorFxHighest.giant(t, sl, matter, 400);
            Later.times(sl, 60, 40, 2, i -> PrimogenitorFxHighest.giantStrikes(t, you, sl, matter));
            Later.run(sl, 160, () -> PrimogenitorFxHighest.giantFalls(sl, t.position(), matter));
        }));
        for (String law : LAWS) shows.add(new Show("laws", "law_" + law, 90, (sl, you, t) -> PrimogenitorFxHighest.worldStrikesBack(you, t, sl, law)));
        shows.addAll(List.of(
                new Show("life", "proliferates", 80, (sl, you, t) -> PrimogenitorFxHighest.proliferates(you, sl, 48)),
                new Show("life", "twin", 45, (sl, you, t) -> PrimogenitorFxHighest.twin(t, t, sl)),
                new Show("life", "overgrows", 210, (sl, you, t) -> PrimogenitorFxHighest.overgrows(t, sl, 200)),
                new Show("life", "revokes", 120, (sl, you, t) -> {
                    HiddenBody.hide(t, 110);
                    PrimogenitorFxHighest.revokes(you, t, sl);
                }),
                new Show("life", "revoked_partly", 40, (sl, you, t) -> PrimogenitorFxHighest.revokedPartly(you, t, sl)),
                new Show("life", "truly_rises", 110, (sl, you, t) -> PrimogenitorFxHighest.trulyRises(t, sl)),
                new Show("life", "another_self", 80, (sl, you, t) -> PrimogenitorFxHighest.anotherSelf(you, t, sl)),
                new Show("life", "self_sleeps", 50, (sl, you, t) -> PrimogenitorFxHighest.selfSleeps(t, sl)),

                new Show("sin", "attacks_live", 150, (sl, you, t) -> {
                    PrimogenitorFxHighest.attacksLive(you, sl, 140);
                    Later.run(sl, 40, () -> PrimogenitorFxHighest.attackBorn(you, sl, you.position().add(Spells.flatLook(you).scale(1.9)).add(0, 1.5, 0), 0xFF7A3A));
                }),
                new Show("sin", "sword_bites", 45, (sl, you, t) -> PrimogenitorFxHighest.swordBites(t, sl)),
                new Show("sin", "original_sin", 260, (sl, you, t) -> PrimogenitorFxHighest.originalSin(you, sl, 64, 240)),
                new Show("sin", "sins", 7 * 40 + 30, (sl, you, t) -> Later.times(sl, 0, 40, ALL_SINS, i -> PrimogenitorFxHighest.sins(t, sl, i + 1))),
                new Show("sin", "sin_takes_body", 60, (sl, you, t) -> takes(t, sl, 1)),
                new Show("sin", "sin_takes_mind", 60, (sl, you, t) -> takes(t, sl, 3)),
                new Show("sin", "sin_takes_spirit", 60, (sl, you, t) -> takes(t, sl, 5)),
                new Show("sin", "sin_takes_all", 60, (sl, you, t) -> takes(t, sl, ALL_SINS))));
        for (String element : ELEMENTS) shows.add(new Show("beasts", "creature_" + element, 90, (sl, you, t) -> PrimogenitorFxHighest.attackCreature(t, sl, element, 80)));
        shows.addAll(List.of(
                new Show("unborn", "unborn", 290, (sl, you, t) -> unborn(sl, you, t)),
                new Show("unborn", "unborn_breaks", 130, (sl, you, t) -> {
                    PrimogenitorFxHighest.unborn(you, t, sl, 200);
                    Later.times(sl, 10, 40, 2, i -> PrimogenitorFxHighest.younger(t, sl, i + 2));
                    Later.run(sl, 88, () -> PrimogenitorFxHighest.unbornBreaks(t, sl));
                }),

                new Show("universe", "universe", 320, (sl, you, t) -> {
                    grows(sl, you, GROWS, 1);
                    Later.times(sl, 60, 40, 5, i -> PrimogenitorFxHighest.universeEats(you, sl, t.position().add(0, 1, 0).add(PrimogenitorFxGiants.out(i * 0.4).scale(5))));
                    Later.run(sl, 280, () -> PrimogenitorFxHighest.universeDies(you, sl));
                }),
                new Show("universe", "universe_hurt", 100, (sl, you, t) -> {
                    grows(sl, you, 60, 0.6f);
                    Later.run(sl, 50, () -> PrimogenitorFxHighest.universeHurt(you, sl));
                    Later.run(sl, 70, () -> PrimogenitorFxHighest.universeDies(you, sl));
                }),
                new Show("universe", "universe_born", 340, (sl, you, t) -> {
                    grows(sl, you, 60, 1);
                    Later.run(sl, 60, () -> {
                        PrimogenitorFxHighest.universeBorn(you, sl, 64);
                        PrimogenitorFxHighest.newborn(you, sl, 200);
                    });
                }),
                new Show("universe", "newborn", 130, (sl, you, t) -> PrimogenitorFxHighest.newborn(t, sl, 120))));
        return List.copyOf(shows);
    }

    /** It falls, stands for a while, crumbles. */
    private static void pillar(ServerLevel sl, ServerPlayer you) {
        UUID id = UUID.randomUUID();
        Vec3 at = ahead(you, 18);
        PrimogenitorFxHighest.pillarFalls(you, sl, at, 24);
        Later.run(sl, 24, () -> PrimogenitorFxHighest.pillarStands(sl, at, 24, 400, id));
        Later.run(sl, 260, () -> PrimogenitorFxHighest.pillarEnds(sl, at, id));
    }

    /** The mark over it, and what the sin takes. */
    private static void takes(LivingEntity one, ServerLevel sl, int sins) {
        PrimogenitorFxHighest.sins(one, sl, sins);
        Later.run(sl, 4, () -> PrimogenitorFxHighest.sinTakes(one, sl, sins));
    }

    /** Five steps, and an egg where it was. */
    private static void unborn(ServerLevel sl, ServerPlayer you, LivingEntity target) {
        PrimogenitorFxHighest.unborn(you, target, sl, 200);
        Later.times(sl, 40, 40, 5, i -> PrimogenitorFxHighest.younger(target, sl, i + 1));
        Later.run(sl, 226, () -> {
            HiddenBody.hide(target, 60);
            PrimogenitorFxHighest.unbornEgg(sl, target.position(), 60);
        });
    }

    /** From nothing to all it can be in so many ticks. */
    private static void grows(ServerLevel sl, ServerPlayer you, int ticks, float health) {
        Later.times(sl, 0, 20, ticks / 20 + 1, i -> PrimogenitorFxHighest.universe(you, sl, Math.min(1, 20f * i / ticks), i > 1 ? health : 1, i * 40));
    }

    private static Vec3 ahead(ServerPlayer you, double blocks) {
        return Spells.groundAt(you, you.level(), you.position().add(Spells.flatLook(you).scale(blocks)));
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

    /** Whom a display is played on. A giant or a beast gets a hidden body as large as in a fight, that stands there while it lasts. */
    private static LivingEntity target(ServerLevel sl, ServerPlayer you, Show show) {
        boolean giant = show.group().equals("giants");
        if (giant || show.group().equals("beasts")) {
            Mob body = Construct.of(giant ? EntityTypes.IRON_GOLEM : EntityTypes.WOLF).damage(0).scale(giant ? 1.85f : 0.7f).steady().shown().lasts(show.ticks()).build(you, sl, ahead(you, giant ? 7 : 3), you.getYRot() + 180);
            if (body != null) {
                body.setNoAi(true);
                HiddenBody.hide(body, show.ticks() + 20);
                return body;
            }
        }
        return you.level().getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(12), one -> one != you && one.isAlive()).stream()
                .min(Comparator.comparingDouble(you::distanceToSqr)).orElse(you);
    }

    private static void play(ServerLevel sl, ServerPlayer you, Show show) {
        show.play().play(sl, you, target(sl, you, show));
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
    public static void onRegisterPrimogenitorFxHighest(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("chaosprimogenitorfxhighest")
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
