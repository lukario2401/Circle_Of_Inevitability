package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.FxGallery;
import net.lukario.circleofinevitability.particles.fx.FxGallery.Scene;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/**
 * /foolpathwayfx: every display of the new Fool Pathway with its sounds, without any ability behind it, and every single model. Game masters only.
 * Stand in the open with a creature before you. Each display is one line here; the lines also show how the display is meant to be called.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class FoolFxPreview {

    static final FxGallery GALLERY = FxGallery.named("foolpathwayfx").models(FoolModels.SHELF);

    static {
        eyes();
        screen();
        cards();
        fate();
        paper();
        fooling();
        grafting();
        faces();
        threads();
        mysteries();
        kingdom();
        history();
        forms();
        authorities();
    }

    private FoolFxPreview() {}

    @SubscribeEvent
    public static void onRegisterFoolGallery(RegisterCommandsEvent event) {
        GALLERY.register(event);
    }

    private static Vec3 up(Vec3 at, double by) {
        return at.add(0, by, 0);
    }

    private static Vec3 look(Scene s) {
        return s.you().getLookAngle();
    }

    /** From your eyes to the target. */
    private static Vec3 toTarget(Scene s) {
        Vec3 way = chest(s.target()).subtract(s.you().getEyePosition());
        return way.lengthSqr() < 1 ? look(s) : way;
    }

    /** Everybody near the target: for what works on many. */
    private static List<LivingEntity> all(Scene s) {
        List<LivingEntity> all = new ArrayList<>(s.level().getEntitiesOfClass(LivingEntity.class, s.target().getBoundingBox().inflate(12), one -> one != s.you()));
        if (all.isEmpty()) all.add(s.target());
        return all;
    }

    private static String low(Enum<?> one) {
        return one.name().toLowerCase(Locale.ROOT);
    }

    // =========================
    // Lies, the five eyes
    // =========================

    private static void eyes() {
        GALLERY.group("eyes").show("five_eyes", 180, s -> {
                    for (int i = 1; i <= FiveEyesFx.ALL; i++) {
                        int shut = i;
                        s.later((i - 1) * 26, () -> {
                            eyes(s, shut);
                            FiveEyesFx.shuts(s.eyes(), s.target(), shut);
                        });
                    }
                    s.later(136, () -> FiveEyesFx.stares(s.eyes(), s.target(), 40, s.tag()));
                })
                .show("eye_opens", 30, s -> FiveEyesFx.opens(s.eyes(), s.target()))
                .show("stares", 80, s -> {
                    FiveEyesFx.stares(s.eyes(), s.target(), 100, s.tag());
                    s.later(60, () -> FiveEyesFx.staresEnds(s.eyes(), s.target(), s.tag()));
                })
                .show("thinks", 70, s -> FiveEyesFx.thinks(s.eyes(), s.target(), 60, s.tag()))
                .show("thinks_no_more", 50, s -> {
                    FiveEyesFx.thinks(s.eyes(), s.target(), 60, s.tag());
                    s.later(25, () -> FiveEyesFx.thinksNoMore(s.eyes(), s.target(), s.tag()));
                })
                .show("lie_torn", 24, s -> FiveEyesFx.torn(s.eyes(), s.spot(), 1))
                .show("reach", 50, s -> FiveEyesFx.reach(s.you(), s.spot(), 6, 40, s.tag()))
                .show("danger", 40, s -> FiveEyesFx.danger(s.you(), chest(s.target()), 30))
                .show("danger_line", 40, s -> FiveEyesFx.danger(s.you(), s.target().getEyePosition(), chest(s.you()), 30));
        for (FiveEyesFx.Lie lie : FiveEyesFx.Lie.values()) {
            GALLERY.show("lie_" + low(lie), 80, s -> {
                FiveEyesFx.line(s.you(), s.spot(), lie, 1.4f, 50, s.tag());
                s.later(50, () -> FiveEyesFx.believed(s.eyes(), s.spot(), lie, 1.4f));
            });
        }
        GALLERY.show("lie_somebody", 80, s -> {
            FiveEyesFx.line(s.you(), s.target(), 50, s.tag());
            s.later(50, () -> FiveEyesFx.believed(s.eyes(), s.target()));
        });
    }

    private static void eyes(Scene s, int shut) {
        s.eyes().clear(s.target(), s.tag());
        FiveEyesFx.shows(s.you(), s.target(), shut, 60, s.tag());
    }

    // =========================
    // On your own screen
    // =========================

    private static void screen() {
        GALLERY.group("screen").show("emblem_on_screen", 170, s -> {
                    for (int i = 0; i <= 9; i++) {
                        int sequence = 9 - i;
                        s.later(i * 15, () -> FoolHud.emblem(s.you(), sequence));
                    }
                    s.later(160, () -> FoolHud.hideEmblem(s.you()));
                })
                .show("next_cards", 110, s -> {
                    for (int i = 0; i < 4; i++) {
                        int n = i;
                        s.later(i * 20, () -> FoolHud.nextCards(s.you(), CardsFx.Card.values()[n], CardsFx.Card.values()[n + 1]));
                    }
                    s.later(80, () -> FoolHud.deckEmpty(s.you()));
                    s.later(100, () -> FoolHud.hideCards(s.you()));
                })
                .show("rows_on_screen", 120, s -> {
                    FoolHud.sleeve(s.you(), 2, 3);
                    FoolHud.worms(s.you(), 5, 8);
                    s.later(40, () -> {
                        FoolHud.wishes(s.you(), 7, 9);
                        FoolHud.lives(s.you(), 3, 4);
                    });
                    s.later(110, () -> {
                        FoolHud.hideSleeve(s.you());
                        FoolHud.hideWorms(s.you());
                        FoolHud.hideWishes(s.you());
                        FoolHud.hideLives(s.you());
                    });
                })
                .show("bill_on_screen", 90, s -> {
                    for (int i = 0; i <= 10; i++) {
                        double part = i / 10.0;
                        s.later(i * 7, () -> FoolHud.bill(s.you(), part));
                    }
                    s.later(85, () -> FoolHud.hideBill(s.you()));
                })
                .show("own_eyes", 110, s -> {
                    for (int i = 1; i <= 5; i++) {
                        int shut = i;
                        s.later(i * 16, () -> FoolHud.ownEyes(s.you(), shut));
                    }
                    s.later(60, () -> FoolHud.think(s.you(), 30));
                    s.later(105, () -> FoolHud.hideOwnEyes(s.you()));
                })
                .show("danger_on_screen", 80, s -> {
                    FoolHud.danger(s.you(), s.you().position().add(Spells.rightOf(s.you()).scale(5)), 20);
                    s.later(25, () -> FoolHud.danger(s.you(), s.you().position().subtract(Spells.rightOf(s.you()).scale(5)), 20));
                    s.later(50, () -> FoolHud.danger(s.you(), 20));
                })
                .show("signs_on_screen", 20 * FoolHud.Sign.values().length + 20, s -> {
                    for (FoolHud.Sign sign : FoolHud.Sign.values()) s.later(20 * sign.ordinal(), () -> FoolHud.sign(s.you(), sign, 24));
                });
        for (FoolHud.Veil veil : FoolHud.Veil.values()) {
            GALLERY.show("veil_" + low(veil), 50, s -> {
                FoolHud.veil(s.you(), veil, 60);
                s.later(44, () -> FoolHud.noVeil(s.you(), veil));
            });
        }
    }

    // =========================
    // Key 1: cards, divination, fate, the seven lights, sentences
    // =========================

    private static void cards() {
        GALLERY.group("key1").show("choose_a_card", 70, s -> CardsFx.choice(s.you(), CardsFx.Card.values()[0], CardsFx.Card.values()[13], 60, s.tag()))
                .show("whole_deck", 120, s -> {
                    CardsFx.Card[] cards = CardsFx.Card.values();
                    for (int i = 0; i < cards.length; i++) CardsFx.shows(s.eyes(), cards[i], up(s.near(3, (i % 8 - 3.5) * 1.1), .4 + 1.5 * (2 - i / 8)), s.back(), 1, 110, s.tag());
                })
                .show("card_under", 40, s -> CardsFx.under(s.eyes(), s.you()))
                .show("deck_shuffled", 50, s -> CardsFx.shuffles(s.eyes(), s.you()))
                .show("card_fan", 60, s -> CardsFx.fan(s.eyes(), s.you(), 50, s.tag()))
                .show("deck_on_a_table", 60, s -> CardsFx.deck(s.eyes(), up(s.spot(), 1), s.back(), 50, s.tag()))
                .show("card_flies", 40, s -> {
                    Vec3 way = toTarget(s);
                    CardsFx.flies(s.eyes(), CardsFx.Card.values()[6], s.you().getEyePosition(), way, way.length());
                    s.later(CardsFx.ticks(way.length()), () -> CardsFx.hits(s.eyes(), CardsFx.Card.values()[6], s.target(), s.you().position()));
                })
                .show("card_bends", 50, s -> {
                    Vec3 from = s.you().getEyePosition(), to = chest(s.target()), right = Spells.rightOf(s.you()).scale(4);
                    CardsFx.bends(s.eyes(), CardsFx.Card.values()[1], List.of(from, from.lerp(to, .25).add(right), from.lerp(to, .7).add(right), to));
                })
                .show("card_homes", 50, s -> {
                    CardsFx.homes(s.eyes(), CardsFx.Card.values()[8], up(s.near(-2, 3), 2), s.target(), 14);
                    s.later(14, () -> CardsFx.hits(s.eyes(), CardsFx.Card.values()[8], s.target(), s.you().position()));
                    s.later(22, () -> CardsFx.back(s.eyes(), CardsFx.Card.values()[8], chest(s.target()), s.you()));
                })
                .show("card_arrives", 40, s -> CardsFx.arrives(s.eyes(), CardsFx.Card.values()[16], s.you(), s.target()))
                .show("card_remembers", 60, s -> CardsFx.remembers(s.eyes(), CardsFx.Card.values()[4], s.you(), s.target(), s.target()))
                .show("somebody_else", 40, s -> CardsFx.somebodyElseDidIt(s.eyes(), s.target(), s.you()))
                .show("for_everybody", 50, s -> CardsFx.forEverybody(s.eyes(), s.you().position(), 8));
        for (CardsFx.Card card : CardsFx.Card.values()) GALLERY.show("card_" + card.id, 60, s -> CardsFx.comesTrue(s.eyes(), card, s.you(), s.target(), s.you(), 0));
        GALLERY.show("wheel_turns", 170, s -> {
            for (int i = 0; i < 4; i++) {
                int turn = i;
                s.later(i * 40, () -> CardsFx.comesTrue(s.eyes(), CardsFx.Card.values()[10], s.you(), s.target(), s.you(), turn));
            }
        });
    }

    private static void fate() {
        GALLERY.show("spirit_vision", 60, s -> {
                    FateFx.spiritVision(s.eyes(), s.you());
                    FateFx.aura(s.you(), s.target(), FateFx.Aura.of(.8), 50, s.tag());
                })
                .show("auras", 130, s -> {
                    for (FateFx.Aura aura : FateFx.Aura.values()) {
                        s.later(aura.ordinal() * 30, () -> {
                            s.eyes().clear(s.target(), s.tag());
                            FateFx.aura(s.you(), s.target(), aura, 40, s.tag());
                        });
                    }
                })
                .show("moods", 130, s -> {
                    for (FateFx.Mood mood : FateFx.Mood.values()) {
                        s.later(mood.ordinal() * 40, () -> {
                            s.eyes().clear(s.target(), s.tag());
                            FateFx.mood(s.you(), s.target(), mood, 40, s.tag());
                        });
                    }
                })
                .show("moment_ahead", 40, s -> FateFx.momentAhead(s.you(), s.target(), s.target().position().add(ahead(s.target().yBodyRot, 1.5)), s.target().yBodyRot, 30))
                .show("coin_at_once", 40, s -> FateFx.coinAtOnce(s.eyes(), s.you(), FateFx.Side.HEADS))
                .show("coin_spins", 60, s -> FateFx.coinSpins(s.eyes(), up(s.spot(), 1), 50, s.tag()))
                .show("coin_turned", 40, s -> FateFx.coinTurned(s.eyes(), s.target()))
                .show("rod", 100, s -> {
                    FateFx.rod(s.eyes(), s.you(), 30, s.tag());
                    s.later(30, () -> {
                        s.eyes().clear(s.you(), s.tag());
                        FateFx.rodPulls(s.eyes(), s.you(), s.yaw() + 25, .6, 60, s.tag());
                        FateFx.rodWay(s.you(), s.you().position(), s.near(6, 3), 9, 50);
                    });
                    s.later(60, () -> FateFx.rodFound(s.you(), s.near(6, 3), 1, 30, s.tag()));
                })
                .show("dream", 100, s -> {
                    FateFx.dreams(s.eyes(), s.you(), 200, s.tag());
                    s.later(80, () -> FateFx.dreamEnds(s.eyes(), s.you(), s.tag()));
                })
                .show("fate_shapes", 40 * FateFx.Shape.values().length, s -> {
                    for (FateFx.Shape shape : FateFx.Shape.values()) s.later(shape.ordinal() * 36, () -> FateFx.shape(s.you(), s.spot(), s.back(), shape, 34));
                })
                .show("looks_out", 50, s -> FateFx.looksOut(s.eyes(), up(s.spot(), 1.5), ahead(s.back(), 1), 40, s.tag()))
                .show("jam_ends", 60, s -> {
                    FateFx.jams(s.eyes(), s.target(), FateFx.Jam.HITS, 40, s.tag());
                    s.later(30, () -> FateFx.jammed(s.eyes(), s.target()));
                })
                .show("river_of_fate", 90, s -> FateFx.river(s.eyes(), s.near(-3, 0), s.yaw(), 10, 2.5f, 80, s.tag()))
                .show("walk_in_the_spirit_world", 120, s -> {
                    FateFx.leaves(s.eyes(), s.you());
                    s.later(FateFx.SPIRIT_LEAVES, () -> {
                        FateFx.spirit(s.eyes(), s.near(-2, 1), s.yaw(), 80, s.tag());
                        FateFx.spiritGround(s.eyes(), s.near(0, 0), 5, 80, s.tag());
                    });
                    s.later(40, () -> FateFx.spiritStep(s.eyes(), s.near(-2, 1), s.near(4, 1)));
                    s.later(95, () -> FateFx.comesAfter(s.eyes(), s.you()));
                })
                .show("light_star", 40, s -> FateFx.lightStar(s.eyes(), s.target()));
        for (FateFx.Side side : FateFx.Side.values()) GALLERY.show("coin_" + low(side), 50, s -> FateFx.coin(s.eyes(), s.you(), side));
        for (FateFx.Jam jam : FateFx.Jam.values()) GALLERY.show("jam_" + jam.id, 60, s -> FateFx.jams(s.eyes(), s.target(), jam, 50, s.tag()));
        for (FateFx.Light light : FateFx.Light.values()) {
            GALLERY.show("light_" + light.id, 90, s -> {
                Vec3 at = up(s.near(-2, 2), 1);
                FateFx.light(s.eyes(), light, at, s.back(), 100, s.tag());
                s.later(30, () -> FateFx.lightGives(s.eyes(), light, at, s.you()));
                s.later(70, () -> FateFx.lightGoes(s.eyes(), at, s.back(), s.tag()));
            });
        }
        GALLERY.show("you_will_fall", 60, s -> {
                    FateFx.spoken(s.eyes(), s.you());
                    FateFx.falls(s.eyes(), s.target().position(), 2, 50, s.tag());
                })
                .show("nobody_leaves", 100, s -> {
                    FateFx.spoken(s.eyes(), s.you());
                    FateFx.nobodyLeaves(s.eyes(), s.you().position(), 8, 90, s.tag());
                    s.later(50, () -> FateFx.nobodyLeavesStops(s.eyes(), s.target(), s.you().position()));
                })
                .show("nobody_dies", 60, s -> FateFx.nobodyDies(s.eyes(), s.you(), 50, s.tag()))
                .show("ends_badly", 80, s -> {
                    FateFx.endsBadly(s.eyes(), s.target(), 60, s.tag());
                    s.later(30, () -> FateFx.accident(s.eyes(), s.target()));
                })
                .show("my_friend", 60, s -> FateFx.myFriend(s.eyes(), s.target(), 50, s.tag()))
                .show("will_be_back", 100, s -> {
                    FateFx.willBeBack(s.eyes(), s.near(0, 1.5), s.back(), 50, s.tag());
                    s.later(45, () -> FateFx.isBack(s.eyes(), s.you(), s.tag()));
                })
                .show("sentence_ends", 60, s -> {
                    FateFx.nobodyLeaves(s.eyes(), s.you().position(), 6, 100, s.tag());
                    s.later(30, () -> FateFx.ends(s.eyes(), List.of(s.you().position()), s.tag()));
                });
        for (FateFx.Help help : FateFx.Help.values()) GALLERY.show("help_" + low(help), 40, s -> FateFx.helpComes(s.eyes(), help, s.spot(), s.back()));
    }

    // =========================
    // Key 2: paper and Fooling
    // =========================

    private static void paper() {
        GALLERY.group("key2").show("paper_daggers", 50, s -> {
                    PaperFx.outOfTheSleeve(s.eyes(), s.you());
                    Vec3 way = toTarget(s);
                    for (int i = 0; i < 3; i++) {
                        PaperFx.dagger(s.eyes(), up(s.you().getEyePosition(), -.3), way, way.length(), i);
                        s.later(i * PaperFx.APART + PaperFx.ticks(way.length()), () -> PaperFx.cuts(s.eyes(), s.target(), s.you().position()));
                    }
                })
                .show("dagger_steps", 70, s -> {
                    for (int i = 0; i < 3; i++) PaperFx.sticks(s.eyes(), s.you(), up(s.near(1, 0), 1 + i), ahead(s.yaw(), 1), 60, s.tag());
                })
                .show("sheets", 50, s -> {
                    Vec3 way = toTarget(s);
                    for (int i = 0; i < 3; i++) PaperFx.sheet(s.eyes(), up(s.you().getEyePosition(), -.3), way, way.length(), i);
                })
                .show("paper_birds", 60, s -> PaperFx.birds(s.eyes(), s.you(), List.of(s.target(), s.target(), s.target(), s.target()), 24))
                .show("dagger_circle", 40, s -> PaperFx.circle(s.eyes(), s.target()))
                .show("daggers_back", 40, s -> PaperFx.back(s.eyes(), chest(s.target()), s.you()))
                .show("cuts_open", 30, s -> PaperFx.opensAgain(s.eyes(), s.target()))
                .show("cane", 40, s -> PaperFx.cane(s.eyes(), s.you(), s.target()))
                .show("cane_held", 60, s -> PaperFx.caneHeld(s.eyes(), s.you(), 50, s.tag()))
                .show("bricks", 60, s -> {
                    for (int i = 0; i < 3; i++) s.later(i * 7, () -> PaperFx.brick(s.eyes(), s.target(), 8, 12));
                })
                .show("figurine_folds", 60, s -> PaperFx.folds(s.eyes(), s.you()))
                .show("figurine_takes_it", 40, s -> PaperFx.takesTheBlow(s.eyes(), s.spot(), s.back(), 1, s.you()))
                .show("figurine_gets_up", 40, s -> {
                    PaperFx.getsUp(s.eyes(), s.spot(), s.back());
                    s.later(PaperFx.GETS_UP, () -> PaperFx.guise(s.eyes(), s.target()));
                })
                .show("figurine_burns", 90, s -> {
                    PaperFx.figurine(s.eyes(), s.spot(), s.back(), 50, s.tag());
                    s.later(50, () -> PaperFx.burns(s.eyes(), s.spot(), s.back(), 1));
                })
                .show("figurine_heart", 50, s -> PaperFx.heart(s.eyes(), s.target()))
                .show("paper_scraps", 60, s -> PaperFx.scraps(s.eyes(), s.spot(), 40, s.tag()));
    }

    private static void fooling() {
        GALLERY.show("smile", 130, s -> {
                    FoolingFx.smiles(s.eyes(), s.you(), 100, s.tag());
                    for (int i = 1; i <= 5; i++) {
                        double part = i * .15;
                        s.later(i * 14, () -> {
                            FoolingFx.smileTakes(s.eyes(), s.you(), s.target().position());
                            FoolingFx.billGrows(s.you(), part, 40, s.tag() + "_bill");
                        });
                    }
                    s.later(95, () -> {
                        FoolingFx.smileEnds(s.eyes(), s.you(), s.tag());
                        FoolingFx.bill(s.eyes(), s.target(), s.you());
                    });
                })
                .show("bill", 40, s -> FoolingFx.bill(s.eyes(), s.target(), s.target()))
                .show("somersault", 60, s -> {
                    FoolingFx.somersault(s.eyes(), s.you());
                    s.later(8, () -> FoolingFx.laughs(s.eyes(), s.target()));
                })
                .show("image", 90, s -> {
                    FoolingFx.image(s.eyes(), s.spot(), s.back(), 1, 60, s.tag());
                    s.later(50, () -> {
                        s.eyes().clear(s.spot(), s.tag());
                        FoolingFx.imageBursts(s.eyes(), s.spot(), s.back(), 1);
                    });
                })
                .show("confetti", 70, s -> FoolingFx.confettiFalls(s.eyes(), s.spot(), 60, s.tag()))
                .show("hide_a_thing", 110, s -> {
                    FoolingFx.hides(s.eyes(), s.spot(), 1.4f);
                    s.later(FoolingFx.HIDDEN, () -> FoolingFx.hiddenLine(s.you(), s.spot(), 1.4f, 60, s.tag()));
                    s.later(80, () -> FoolingFx.foundAgain(s.eyes(), s.spot(), 1.4f));
                })
                .show("reveal", 70, s -> {
                    FoolingFx.bows(s.eyes(), s.you());
                    s.later(FoolingFx.BOW, () -> FoolingFx.reveal(s.eyes(), s.target(), s.you(), 3));
                    s.later(FoolingFx.BOW + FoolingFx.SEES, () -> FoolingFx.applause(s.eyes(), s.target().position(), 4, 40));
                })
                .show("blind_stupidity", 90, s -> FoolingFx.blindStupidity(s.eyes(), s.you(), all(s)))
                .show("fool_time", 80, s -> {
                    FoolingFx.foolTime(s.eyes(), s.you(), 70, s.tag());
                    s.later(30, () -> FoolingFx.tooLate(s.eyes(), s.near(-3, 1), s.yaw()));
                })
                .show("fool_history", 40, s -> FoolingFx.foolHistory(s.eyes(), s.you()))
                .show("fool_fate", 100, s -> {
                    FoolingFx.foolFate(s.eyes(), s.you(), s.target(), 80, s.tag());
                    s.later(50, () -> FoolingFx.fateStrikes(s.eyes(), s.you(), s.target()));
                });
        for (FoolingFx.Picture picture : FoolingFx.Picture.values()) {
            GALLERY.show("paint_" + picture.id, 110, s -> {
                switch (picture) {
                    case CROWD -> {
                        for (int i = 0; i < 10; i++) FoolingFx.stranger(s.eyes(), s.near((i % 3) * 1.1, (i - 4.5) * .9), s.yaw(), i, 90, s.tag());
                        s.later(50, () -> FoolingFx.strangerStrikes(s.eyes(), s.near(1, 0), s.yaw(), 2));
                    }
                    case END_OF_THE_WORLD -> FoolingFx.skyFalls(s.eyes(), s.spot(), 10);
                    case MADE_UP -> FoolingFx.madeUp(s.eyes(), s.spot(), s.back());
                    default -> FoolingFx.paints(s.eyes(), picture, s.spot(), s.back(), 1, 80, s.tag());
                }
            });
        }
        GALLERY.show("brush", 50, s -> FoolingFx.brushHeld(s.eyes(), s.you(), 40, s.tag()))
                .show("paint_runs", 70, s -> {
                    FoolingFx.painted(s.eyes(), FoolingFx.Picture.WALL, s.spot(), s.back(), 1, 60, s.tag());
                    s.later(30, () -> FoolingFx.runsAway(s.eyes(), s.spot(), s.back(), 1, s.tag()));
                })
                .show("fire_believed", 60, s -> FoolingFx.fireBurns(s.eyes(), s.target(), 50, s.tag()))
                .show("pit_believed", 40, s -> FoolingFx.pitSwallows(s.eyes(), s.target().position(), 1))
                .show("wall_believed", 30, s -> FoolingFx.wallStops(s.eyes(), up(s.spot(), 1.4), ahead(s.back(), 1)))
                .show("beast_believed", 60, s -> {
                    FoolingFx.beastWalks(s.eyes(), s.near(3, 0), s.back(), 1, 3, 24, s.tag());
                    s.later(24, () -> FoolingFx.beastStrikes(s.eyes(), s.spot(), s.back(), 1, s.tag()));
                })
                .show("thunder_believed", 40, s -> FoolingFx.thunderDeafens(s.eyes(), s.target()))
                .show("treasure_believed", 60, s -> FoolingFx.treasureShuts(s.eyes(), s.spot(), s.back(), 1, 50, s.tag()));
        for (FoolingFx.Thought thought : FoolingFx.Thought.values()) GALLERY.show("thought_" + thought.id, 70, s -> FoolingFx.thought(s.eyes(), s.target(), thought, 40, s.tag()));
    }

    // =========================
    // Key 3: Grafting and the Star
    // =========================

    private static void grafting() {
        GALLERY.group("key3");
        for (GraftFx.Shot shot : GraftFx.Shot.values()) {
            GALLERY.show("air_" + low(shot), 40, s -> {
                Vec3 from = s.you().getEyePosition().add(look(s).scale(.6)), way = chest(s.target()).subtract(from);
                GraftFx.snap(s.eyes(), from, way);
                GraftFx.shoots(s.eyes(), from, way, way.length(), shot);
                s.later(shot.ticks(way.length()), () -> GraftFx.hits(s.eyes(), chest(s.target()), way, shot));
            });
        }
        GALLERY.show("air_bounces", 30, s -> GraftFx.bounces(s.eyes(), up(s.spot(), 1.4), ahead(s.back(), 1)))
                .show("wound_moves", 80, s -> GraftFx.woundMoves(s.eyes(), s.target(), false))
                .show("wound_to_a_leg", 80, s -> GraftFx.woundMoves(s.eyes(), s.target(), true))
                .show("wound_given", 50, s -> GraftFx.woundGiven(s.eyes(), s.you(), s.target()))
                .show("flaming_jump", 60, s -> {
                    GraftFx.flameWay(s.you(), up(s.you().position(), .5), up(s.target().position(), .5), 30, s.tag());
                    GraftFx.intoTheFlame(s.eyes(), s.you());
                    s.later(GraftFx.FLAME_GONE, () -> GraftFx.outOfTheFlame(s.eyes(), s.target()));
                })
                .show("flame_rises", 40, s -> GraftFx.flameRises(s.eyes(), s.spot(), 1.2f, true))
                .show("flame_dies", 40, s -> GraftFx.flameDies(s.eyes(), s.spot(), 1))
                .show("whip", 30, s -> GraftFx.whip(s.eyes(), s.you(), chest(s.target())))
                .show("flame_pulled", 60, s -> {
                    GraftFx.flamePulled(s.eyes(), s.target(), s.you());
                    s.later(GraftFx.FIRE_PULLED + 8, () -> GraftFx.flameBall(s.eyes(), hand(s.you(), s.eyes()), up(s.near(4, 3), 1), 9));
                })
                .show("flame_ring", 70, s -> GraftFx.flameRing(s.eyes(), s.you(), 60, s.tag()))
                .show("flame_waits", 60, s -> GraftFx.flameWaits(s.eyes(), up(s.spot(), 1.2), 1.3f, 40, s.tag()))
                .show("cold_flames", 70, s -> GraftFx.coldFlames(s.eyes(), s.spot(), 1.4f, 60, s.tag()))
                .show("sleight", 30, s -> GraftFx.takes(s.eyes(), s.you(), up(s.spot(), .8), false))
                .show("hands_change", 30, s -> GraftFx.handsChange(s.eyes(), s.you(), s.target()))
                .show("out_of_the_hat", 50, s -> GraftFx.outOfTheHat(s.eyes(), s.you()))
                .show("two_places", 170, s -> {
                    GraftFx.twoPlaces(s.eyes(), s.spot(), s.back(), 200, s.tag());
                    s.later(60, () -> GraftFx.goesThrough(s.eyes(), s.target()));
                    s.later(110, () -> GraftFx.seamCloses(s.eyes(), s.spot(), s.back(), s.tag()));
                })
                .show("seam_breaks", 70, s -> {
                    GraftFx.twoPlaces(s.eyes(), s.spot(), s.back(), 100, s.tag());
                    s.later(40, () -> GraftFx.seamBreaks(s.eyes(), s.spot(), s.back(), s.tag()));
                })
                .show("tied", 70, s -> {
                    GraftFx.tied(s.eyes(), up(s.near(0, -3), 1), up(s.near(0, 3), 1), 60, s.tag());
                    GraftFx.seam(s.eyes(), up(s.near(0, -3), .5), s.back(), 60, s.tag());
                    GraftFx.ties(s.eyes(), up(s.near(0, 3), 1.2), s.back(), 60, s.tag());
                    s.later(50, () -> GraftFx.unties(s.eyes(), up(s.near(0, 3), 1.2), s.back()));
                })
                .show("no_way_out", 110, s -> {
                    GraftFx.noWayOut(s.eyes(), s.you().position(), 8, 100, s.tag());
                    s.later(50, () -> GraftFx.wayTurns(s.eyes(), s.target().position(), s.back()));
                })
                .show("skip_the_middle", 50, s -> GraftFx.skips(s.eyes(), top(s.target()), s.back()))
                .show("another_target", 80, s -> GraftFx.otherTarget(s.eyes(), s.target(), s.target(), 70, s.tag()))
                .show("aims_at_a_stone", 80, s -> GraftFx.otherTarget(s.eyes(), s.target(), s.near(0, 3), 70, s.tag()));
        for (GraftFx.Idea idea : GraftFx.Idea.values()) GALLERY.show("idea_" + idea.id, 70, s -> GraftFx.lends(s.eyes(), s.you(), s.target(), idea, 50, s.tag()));
        GALLERY.show("idea_goes", 60, s -> {
                    GraftFx.has(s.eyes(), s.target(), GraftFx.Idea.LIGHT, 60, s.tag());
                    s.later(30, () -> GraftFx.ideaGoes(s.eyes(), s.target(), s.tag()));
                })
                .show("idea_of_a_place", 80, s -> GraftFx.lendsToAPlace(s.eyes(), s.spot(), 5, GraftFx.Idea.SLIPPERY, 70, s.tag()))
                .show("authority_tied", 90, s -> GraftFx.authorityTied(s.eyes(), s.you(), s.target(), 60, s.tag()))
                .show("no_distance", 50, s -> {
                    for (int i = 0; i < 3; i++) GraftFx.noDistance(s.eyes(), s.you(), s.target(), i);
                })
                .show("the_star", 260, s -> {
                    Vec3 at = s.you().position();
                    StarFx.begins(s.eyes(), s.you());
                    s.later(StarFx.STAR, () -> {
                        StarFx.burns(s.eyes(), s.you(), 16, StarFx.BURNS + 10, s.tag());
                        StarFx.burnsThem(s.eyes(), s.target(), s.you(), StarFx.BURNS, s.tag());
                        FoolHud.veil(s.you(), FoolHud.Veil.STAR, StarFx.BURNS);
                    });
                    s.later(StarFx.STAR + StarFx.BURNS, () -> {
                        StarFx.goesOut(s.eyes(), s.you(), 16, s.tag());
                        s.later(StarFx.GOES_OUT, () -> StarFx.groundGlows(s.eyes(), at, 10, 140, s.tag()));
                    });
                })
                .show("star_breaks", 80, s -> {
                    StarFx.burns(s.eyes(), s.target(), 8, 60, s.tag());
                    s.later(30, () -> StarFx.breaks(s.eyes(), s.target(), s.tag()));
                });
    }

    // =========================
    // Key 4: Shapeshifting
    // =========================

    private static void faces() {
        GALLERY.group("key4").show("take_a_face", 110, s -> {
                    FacesFx.learns(s.eyes(), s.target(), s.you(), s.tag());
                    s.later(FacesFx.LEARNT, () -> FacesFx.changes(s.eyes(), s.you()));
                })
                .show("face_changes", 40, s -> FacesFx.changes(s.eyes(), s.target()))
                .show("face_falls", 40, s -> FacesFx.faceFalls(s.eyes(), s.target()))
                .show("mask", 60, s -> FacesFx.mask(s.eyes(), up(s.spot(), 1.4), s.back(), 1, 50, s.tag()))
                .show("no_face", 90, s -> FacesFx.noFace(s.eyes(), s.target(), true, 80, s.tag()))
                .show("new_limbs", 50, s -> {
                    FacesFx.limbGrows(s.eyes(), s.target(), false);
                    FacesFx.limbGrows(s.eyes(), s.target(), true);
                })
                .show("give_a_face", 50, s -> FacesFx.gives(s.eyes(), s.you(), s.target()))
                .show("give_a_thing_a_face", 40, s -> FacesFx.givesToAThing(s.eyes(), s.spot(), 1))
                .show("small_as_a_bookmark", 100, s -> {
                    FacesFx.shrinks(s.eyes(), s.target(), 90, s.tag());
                    s.later(60, () -> FacesFx.growsBack(s.eyes(), s.target(), s.tag()));
                })
                .show("bookmark", 70, s -> {
                    FacesFx.bookmark(s.eyes(), up(s.spot(), 1), s.back(), 60, s.tag());
                    FacesFx.shadow(s.eyes(), up(s.near(0, 1.5), 1), ahead(s.back(), 1), 60, s.tag());
                })
                .show("into_the_book", 110, s -> {
                    FacesFx.bookShuts(s.eyes(), s.target(), 100, s.tag());
                    s.later(70, () -> FacesFx.bookOpens(s.eyes(), s.target().position(), s.target().yBodyRot, 1, s.tag()));
                })
                .show("body_and_spirit", 110, s -> {
                    FacesFx.allSpirit(s.eyes(), s.target(), 100, s.tag());
                    s.later(75, () -> FacesFx.allBody(s.eyes(), s.target(), s.tag()));
                })
                .show("spirit_strikes", 30, s -> FacesFx.spiritStrikes(s.eyes(), s.you(), s.target()))
                .show("shelf_falls", 50, s -> FacesFx.shelfFalls(s.eyes(), s.target()))
                .show("city_looks", 60, s -> FacesFx.cityLooks(s.eyes(), s.target(), 50, s.tag()));
        for (FacesFx.Wiped wiped : FacesFx.Wiped.values()) GALLERY.show("wipe_" + wiped.id, 60, s -> FacesFx.wipes(s.eyes(), s.target(), s.you(), wiped, 50, s.tag()));
        for (FacesFx.Place place : FacesFx.Place.values()) {
            GALLERY.show("place_" + place.id, 170, s -> {
                FacesFx.placeChanges(s.eyes(), s.you().position(), s.yaw(), place, 16, 140, s.tag());
                s.later(130, () -> FacesFx.placeEnds(s.eyes(), s.you().position(), 16, s.tag()));
            });
        }
    }

    // =========================
    // Key 5: Puppetry
    // =========================

    private static void threads() {
        GALLERY.group("key5").show("threads", 70, s -> ThreadsFx.threads(s.you(), s.target(), 60, s.tag()))
                .show("take_the_threads", 170, s -> {
                    String held = s.tag() + "_held";
                    ThreadsFx.reaches(s.eyes(), s.you(), 110, s.tag());
                    for (int i = 1; i <= ThreadsFx.ALL; i++) {
                        int n = i;
                        s.later(i * 9, () -> ThreadsFx.held(s.eyes(), s.target(), s.you(), n, 30, held));
                    }
                    s.later(105, () -> ThreadsFx.rises(s.eyes(), s.target(), held));
                    s.later(125, () -> ThreadsFx.puppet(s.you(), s.target(), 40, s.tag()));
                })
                .show("threads_torn", 50, s -> {
                    ThreadsFx.held(s.eyes(), s.target(), s.you(), 4, 40, s.tag());
                    s.later(20, () -> ThreadsFx.torn(s.eyes(), s.target(), s.you(), s.tag()));
                })
                .show("puppet_falls", 80, s -> {
                    ThreadsFx.puppet(s.you(), s.target(), 60, s.tag());
                    s.later(40, () -> ThreadsFx.falls(s.eyes(), s.target(), s.tag()));
                })
                .show("puppet_let_go", 40, s -> ThreadsFx.letsGo(s.eyes(), s.target()))
                .show("pull_arm", 30, s -> ThreadsFx.pulls(s.eyes(), s.target(), s.you()))
                .show("pull_knot", 30, s -> ThreadsFx.knots(s.eyes(), s.target(), s.you()))
                .show("pull_throw", 40, s -> ThreadsFx.throwsThem(s.eyes(), s.target(), s.yaw()))
                .show("pull_cut", 40, s -> ThreadsFx.cuts(s.eyes(), s.target()))
                .show("order", 30, s -> ThreadsFx.order(s.eyes(), s.target()))
                .show("guard_a_place", 70, s -> ThreadsFx.guards(s.eyes(), s.spot(), 8, 60, s.tag()))
                .show("through_its_eyes", 110, s -> {
                    ThreadsFx.intoItsEyes(s.eyes(), s.you(), s.target(), 100, s.tag());
                    s.later(80, () -> ThreadsFx.intoItsEyesEnds(s.eyes(), s.you(), s.target(), s.tag()));
                })
                .show("worm_of_spirit", 110, s -> {
                    ThreadsFx.wormInHand(s.eyes(), s.you(), 40, s.tag());
                    s.later(40, () -> ThreadsFx.wormGoesIn(s.eyes(), s.you(), s.target()));
                    s.later(60, () -> ThreadsFx.wormShines(s.you(), s.target(), 40, s.tag()));
                })
                .show("worm_dies", 80, s -> {
                    ThreadsFx.worm(s.eyes(), s.spot(), s.back(), 40, s.tag());
                    s.later(40, () -> ThreadsFx.wormDies(s.eyes(), s.spot()));
                })
                .show("change_places", 40, s -> {
                    ThreadsFx.swaps(s.eyes(), s.you(), s.target());
                    s.later(ThreadsFx.CHANGED, () -> ThreadsFx.woundsStay(s.eyes(), s.target()));
                })
                .show("old_bones", 60, s -> {
                    ThreadsFx.oldThreads(s.eyes(), s.spot(), 1);
                    s.later(ThreadsFx.OLD_THREADS, () -> ThreadsFx.bonesRise(s.eyes(), s.spot(), s.back()));
                })
                .show("old_wood", 70, s -> ThreadsFx.woodGrabs(s.eyes(), s.target(), s.near(3, 0), 60, s.tag()))
                .show("old_leather", 70, s -> ThreadsFx.leatherHolds(s.eyes(), s.target(), 60, s.tag()))
                .show("old_field", 70, s -> {
                    for (int i = 0; i < 9; i++) ThreadsFx.fieldCloses(s.eyes(), s.near(i / 3 - 1, i % 3 - 1), s.back(), 60, s.tag());
                    ThreadsFx.fieldRustles(s.eyes(), s.spot());
                })
                .show("old_food", 70, s -> ThreadsFx.breadThread(s.eyes(), s.target(), 60, s.tag()))
                .show("threads_of_a_concept", 80, s -> {
                    ThreadsFx.conceptThreads(s.eyes(), s.spot(), 3, 60, s.tag());
                    s.later(40, () -> ThreadsFx.conceptTaken(s.eyes(), s.spot(), 3, s.target().position(), s.tag()));
                })
                .show("one_word", 30, s -> ThreadsFx.oneWord(s.eyes(), s.target()))
                .show("one_thread", 60, s -> {
                    ThreadsFx.thread(s.eyes(), up(s.near(0, -2), 1), up(s.near(0, 2), 1), false, 50, s.tag());
                    ThreadsFx.thread(s.eyes(), up(s.near(0, -2), 1.5), up(s.near(0, 2), 1.5), true, 50, s.tag());
                });
    }

    // =========================
    // Key 6: Mysteries, Miracles, the kingdom
    // =========================

    private static void mysteries() {
        GALLERY.group("key6").show("something_is_wrong", 120, s -> {
                    MysteriesFx.wrong(s.eyes(), s.spot(), 8, s.tag());
                    FoolHud.veil(s.you(), FoolHud.Veil.WRONG, 100);
                    MysteriesFx.lampWrong(s.eyes(), up(s.near(0, 2), 1), 60, s.tag());
                    MysteriesFx.pictureLooks(s.eyes(), up(s.near(1, -2), 1.5), ahead(s.back(), 1), 90, s.tag());
                    s.later(30, () -> MysteriesFx.doorOpen(s.eyes(), s.near(1, 1), s.back()));
                    s.later(50, () -> MysteriesFx.steps(s.eyes(), s.near(-2, 1), s.yaw()));
                })
                .show("house_looks_back", 80, s -> MysteriesFx.wallLooks(s.eyes(), up(s.spot(), 1.6), ahead(s.back(), 1), 70, s.tag()))
                .show("let_them_out", 60, s -> {
                    MysteriesFx.outOfTheSleeve(s.eyes(), s.you(), toTarget(s), 8);
                    s.later(MysteriesFx.WORMS_THERE, () -> MysteriesFx.bites(s.eyes(), s.target(), 40, s.tag()));
                })
                .show("worms_to_all_sides", 70, s -> MysteriesFx.allSides(s.eyes(), s.you(), 12))
                .show("tentacles", 80, s -> {
                    MysteriesFx.tentacleGrabs(Eyes.only(s.you()), s.target(), 70, s.tag());
                    for (int i = 0; i < 5; i++) MysteriesFx.tentacle(Eyes.only(s.you()), s.target(), i * 72, 3, 70, s.tag());
                })
                .show("you_stand_up", 50, s -> MysteriesFx.youStandUp(s.eyes(), s.target(), s.near(0, 2)))
                .show("go_unseen", 100, s -> {
                    MysteriesFx.goesUnseen(s.eyes(), s.you(), all(s), 90, s.tag());
                    s.later(70, () -> MysteriesFx.seenAgain(s.eyes(), s.you(), s.tag()));
                })
                .show("grant_a_wish", 100, s -> {
                    MysteriesFx.wishSeen(s.you(), s.target(), 50, s.tag());
                    s.later(50, () -> MysteriesFx.wishGranted(s.eyes(), s.target()));
                })
                .show("wishes_held", 70, s -> MysteriesFx.wishesHeld(s.eyes(), s.you(), 21, 36, 60, s.tag()))
                .show("make_a_wish", 50, s -> MysteriesFx.wishes(s.eyes(), s.you()))
                .show("wish_twists", 40, s -> MysteriesFx.twists(s.eyes(), up(s.spot(), 1.6)));
        for (MysteriesFx.Wish wish : MysteriesFx.Wish.values()) {
            GALLERY.show("wish_" + wish.id, 90, s -> {
                switch (wish) {
                    case THERE -> MysteriesFx.isThere(s.eyes(), s.you());
                    case WELL -> MysteriesFx.well(s.eyes(), s.target());
                    case UNSAID -> MysteriesFx.unsaid(s.eyes(), s.target(), s.you());
                    case UNBROKEN -> {
                        for (int i = 0; i < 6; i++) MysteriesFx.mended(s.eyes(), BlockPos.containing(s.near(i / 3, i % 3 - 1)));
                        MysteriesFx.mendedSound(s.eyes(), s.spot());
                    }
                    case NOT_ALONE -> MysteriesFx.friendComes(s.eyes(), s.target());
                    case SMALLER -> MysteriesFx.smaller(s.eyes(), s.target());
                    case NO_GODS -> {
                        MysteriesFx.noGodsHere(s.eyes(), s.spot(), 10, 80, s.tag());
                        MysteriesFx.noGods(s.eyes(), s.target(), 80, s.tag());
                    }
                    case MORE -> MysteriesFx.more(s.eyes(), s.target(), 80, s.tag());
                    case CITY -> MysteriesFx.houseRises(s.eyes(), s.near(3, 0), s.back(), 1);
                }
            });
        }
        for (MysteriesFx.Miracle miracle : MysteriesFx.Miracle.values()) {
            GALLERY.show("miracle_" + miracle.id, 90, s -> MysteriesFx.struck(s.eyes(), s.target(), miracle, s.yaw() + 90));
        }
        GALLERY.show("lightning_jumps", 30, s -> MysteriesFx.jumps(s.eyes(), s.target(), s.you()));
    }

    private static void kingdom() {
        GALLERY.show("the_curtain", 190, s -> {
                    Vec3 at = s.you().position();
                    KingdomFx.curtain(s.eyes(), at, 24, 200, s.tag());
                    s.later(KingdomFx.CURTAIN_DOWN, () -> KingdomFx.inside(s.you(), 120));
                    s.later(40, () -> KingdomFx.eyeBehind(s.eyes(), at, 24));
                    s.later(80, () -> KingdomFx.stops(s.eyes(), up(at.add(ahead(s.yaw(), 11.6)), 1.4), ahead(s.back(), 1)));
                    s.later(100, () -> KingdomFx.opens(s.eyes(), at.add(ahead(s.yaw(), 11.4)), s.back(), 50, s.tag()));
                    s.later(170, () -> KingdomFx.curtainRises(s.eyes(), at, 24, s.tag()));
                })
                .show("velvet_wall", 60, s -> KingdomFx.wall(s.eyes(), s.near(3, 0), s.back(), 5, 50, s.tag()))
                .show("your_kingdom", 230, s -> {
                    Vec3 at = s.you().position();
                    KingdomFx.kingdomComes(s.eyes(), s.you(), 12, s.tag());
                    s.later(KingdomFx.KINGDOM, () -> {
                        KingdomFx.room(s.eyes(), at, s.yaw(), 4, 170, s.tag());
                        KingdomFx.throne(s.eyes(), at.add(ahead(s.back(), 5)), s.yaw(), 170, s.tag());
                        for (int i = 0; i < 4; i++) KingdomFx.door(s.eyes(), beside(at, s.yaw(), 7.4, (i - 1.5) * 4), s.back(), KingdomFx.Door.values()[i * 2 + 1], 170, s.tag());
                    });
                    s.later(210, () -> KingdomFx.kingdomEnds(s.eyes(), at));
                })
                .show("doors_change", 80, s -> {
                    KingdomFx.door(s.eyes(), s.spot(), s.back(), KingdomFx.Door.WET, 60, s.tag());
                    s.later(25, () -> KingdomFx.doorsChange(s.eyes(), s.spot(), s.back(), KingdomFx.Door.RIGHT, 50, s.tag()));
                })
                .show("door_breaks", 50, s -> {
                    KingdomFx.door(s.eyes(), s.spot(), s.back(), KingdomFx.Door.WARM, 60, s.tag());
                    s.later(15, () -> KingdomFx.doorBreaks(s.eyes(), s.spot(), s.back(), s.tag()));
                })
                .show("likeness", 40, s -> KingdomFx.likeness(s.eyes(), s.spot(), s.back(), 1))
                .show("not_found", 50, s -> KingdomFx.notFound(s.eyes(), s.target()));
        for (KingdomFx.Door door : KingdomFx.Door.values()) {
            GALLERY.show("door_" + door.id, 80, s -> {
                KingdomFx.door(s.eyes(), s.spot(), s.back(), door, 60, s.tag());
                s.later(20, () -> KingdomFx.doorOpens(s.eyes(), s.spot(), s.back(), door, 50, s.tag()));
            });
        }
    }

    // =========================
    // Key 7: History
    // =========================

    private static void history() {
        GALLERY.group("key7").show("yesterday", 110, s -> {
                    HistoryFx.yesterday(s.eyes(), s.target(), 100, s.tag());
                    s.later(80, () -> HistoryFx.givenBack(s.eyes(), s.target(), s.tag()));
                })
                .show("tomorrow", 80, s -> HistoryFx.tomorrow(s.eyes(), s.target(), 70, s.tag()))
                .show("call_it_up", 150, s -> {
                    HistoryFx.looksFor(s.you(), 40, s.tag());
                    s.later(30, () -> HistoryFx.calledUp(s.eyes(), s.target().position(), s.back(), 1, false));
                    s.later(30 + HistoryFx.CALLED, () -> HistoryFx.grayMark(s.eyes(), s.target(), 60, s.tag()));
                    s.later(110, () -> HistoryFx.goesBack(s.eyes(), s.target()));
                })
                .show("call_somebody_stronger", 50, s -> HistoryFx.calledUp(s.eyes(), s.spot(), s.back(), 1.4f, true))
                .show("call_a_thing", 40, s -> HistoryFx.thingCalled(s.eyes(), s.you()))
                .show("left_in_the_fog", 40, s -> HistoryFx.leftInTheFog(s.eyes(), s.target()))
                .show("fog_and_frost", 200, s -> {
                    HistoryFx.fogAndFrost(s.eyes(), s.you().position(), 12, 180, s.tag());
                    HistoryFx.thinFog(s.you(), 160);
                    s.later(HistoryFx.FOG_THERE, () -> HistoryFx.cold(s.eyes(), s.target(), 120, s.tag()));
                    s.later(60, () -> HistoryFx.grayPerson(s.eyes(), s.near(2, -4), s.yaw() + 90, 8, 80));
                    s.later(120, () -> HistoryFx.comesOutInIt(s.eyes(), s.target()));
                })
                .show("a_bank_of_fog", 80, s -> HistoryFx.bank(s.eyes(), s.spot(), 1.2f, 70, s.tag()))
                .show("old_wounds", 60, s -> HistoryFx.oldWounds(s.eyes(), s.target()))
                .show("scene_consuls_distort", 40, s -> HistoryFx.distorted(s.eyes(), s.target()))
                .show("scene_silver_finds", 40, s -> HistoryFx.darkFinds(s.eyes(), s.target()))
                .show("scene_harbour_strikes", 40, s -> HistoryFx.weather(s.eyes(), s.target()))
                .show("scene_kept", 60, s -> HistoryFx.sceneKept(s.eyes(), s.you(), 8))
                .show("music_box", 70, s -> HistoryFx.musicBox(s.eyes(), up(s.spot(), .5), s.back(), 60, s.tag()));
        for (HistoryFx.Depth depth : HistoryFx.Depth.values()) {
            GALLERY.show("hide_" + depth.id, 90, s -> {
                HistoryFx.intoTheFog(s.eyes(), s.you(), depth, 70, s.tag());
                s.later(20, () -> HistoryFx.hiddenHere(s.you(), s.spot(), 40, s.tag()));
                s.later(60, () -> HistoryFx.outOfTheFog(s.eyes(), s.you(), s.tag()));
            });
        }
        for (HistoryFx.Scene scene : HistoryFx.Scene.values()) {
            GALLERY.show("scene_" + scene.id, 190, s -> {
                HistoryFx.scene(s.eyes(), s.you().position(), s.yaw(), scene, 16, 160, s.tag());
                s.later(150, () -> HistoryFx.sceneEnds(s.eyes(), s.you().position(), 16, s.tag()));
            });
        }
    }

    // =========================
    // Mythical Forms, death, becoming the Fool
    // =========================

    private static void forms() {
        GALLERY.group("forms");
        for (int i = 4; i >= 0; i--) {
            int sequence = i;
            GALLERY.show("form_" + sequence, 130, s -> {
                FormsFx.form(s.eyes(), s.target(), sequence, 90, s.tag());
                s.later(105, () -> FormsFx.formEnds(s.eyes(), s.target(), sequence, s.tag()));
            });
        }
        GALLERY.show("three_heaps", 90, s -> {
                    FormsFx.heap(s.eyes(), s.near(0, 2), s.back(), 80, s.tag());
                    FormsFx.heap(s.eyes(), s.near(0, -2), s.back(), 80, s.tag());
                    s.later(30, () -> FormsFx.toTheNext(s.eyes(), s.near(0, 2), s.near(0, -2)));
                })
                .show("arms_nobody_sees", 80, s -> FormsFx.arms(Eyes.only(s.you()), s.target(), 70, s.tag()))
                .show("hem", 30, s -> FormsFx.hem(s.eyes(), s.target(), s.you().position()))
                .show("dies", 50, s -> FormsFx.dies(s.eyes(), s.target()))
                .show("comes_back", 60, s -> FormsFx.returns(s.eyes(), s.spot(), s.back(), 1))
                .show("lives_left", 70, s -> FormsFx.lives(s.you(), 3, 60, s.tag()))
                .show("lives_hidden", 10, s -> FoolHud.hideLives(s.you()))
                .show("advance", 90, s -> FormsFx.advance(s.eyes(), s.target(), s.you()))
                .show("world_forgets", 110, s -> {
                    FormsFx.worldForgets(s.eyes(), all(s));
                    s.later(FormsFx.FORGOTTEN, () -> FormsFx.telegram(s.eyes(), s.target()));
                })
                .show("emblem", 80, s -> FormsFx.emblem(s.eyes(), s.target(), s.you(), 70, s.tag()))
                .show("prayer", 70, s -> FormsFx.prays(s.eyes(), s.target(), s.you()))
                .show("mask_without_eyes", 60, s -> FormsFx.mask(s.eyes(), up(s.spot(), 1.5), s.back(), 1, 50, s.tag()));
    }

    // =========================
    // The nine authorities
    // =========================

    private static void authorities() {
        GALLERY.group("authorities");
        for (Authority authority : Authority.values()) {
            GALLERY.show("authority_" + authority.id, 60, s -> {
                FiveEyesFx.comesToLight(s.eyes(), s.you(), authority);
                FiveEyesFx.sign(s.eyes(), up(s.spot(), 1.4), s.back(), authority, 3, 50, s.tag());
                authority.sound(s.eyes(), s.spot(), 1f);
            });
            GALLERY.show("permission_" + authority.id, 50, s -> FiveEyesFx.permission(s.eyes(), s.target(), authority));
        }
        GALLERY.show("refused", 40, s -> FiveEyesFx.refused(s.eyes(), s.target()));
    }
}
