package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.FxGallery;
import net.lukario.circleofinevitability.particles.fx.FxGallery.Scene;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/**
 * /darknesspathwayfx: every display of the new Darkness Pathway with its sounds, without any ability behind it, and every single model. Game masters only.
 * Stand in the open with a creature before you. Each display is one line here; the lines also show how the display is meant to be called.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class DarknessFxPreview {

    static final FxGallery GALLERY = FxGallery.named("darknesspathwayfx").models(DarknessModels.SHELF);

    static {
        tide();
        screen();
        night();
        poems();
        dreams();
        spirits();
        concealment();
        misfortune();
        horror();
        forms();
    }

    private DarknessFxPreview() {}

    @SubscribeEvent
    public static void onRegisterDarknessGallery(RegisterCommandsEvent event) {
        GALLERY.register(event);
    }

    private static Vec3 up(Vec3 at, double by) {
        return at.add(0, by, 0);
    }

    private static Vec3 look(Scene s) {
        return s.you().getLookAngle();
    }

    /** From you to the target, on one height. */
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

    // =========================
    // The Tide, Calm and Horror
    // =========================

    private static void tide() {
        GALLERY.group("tide").show("tide", 200, s -> {
                    for (TideFx.Level level : TideFx.Level.values()) {
                        s.later(level.ordinal() * 36, () -> {
                            TideFx.stands(s.eyes(), s.target(), level, 60, s.tag());
                            TideFx.rises(s.eyes(), s.target(), level.from);
                        });
                    }
                })
                .show("tide_gauge", 130, s -> {
                    for (int t = 0; t < 120; t += TideFx.GAUGE) {
                        int tide = t / 11;
                        s.later(t, () -> TideFx.gauge(s.you(), s.target(), tide));
                    }
                })
                .show("tide_falls", 30, s -> TideFx.falls(s.eyes(), s.target()))
                .show("goes_under", 110, s -> {
                    TideFx.goesUnder(s.eyes(), s.target(), 90, s.tag());
                    s.later(80, () -> TideFx.comesUp(s.eyes(), s.target(), s.tag()));
                })
                .show("melts", 90, s -> {
                    TideFx.melts(s.eyes(), s.spot(), s.back(), 1);
                    s.later(TideFx.MELTS, () -> TideFx.runsOver(s.eyes(), s.spot(), s.target()));
                })
                .show("footprints", 60, s -> {
                    for (int i = 0; i < 8; i++) {
                        boolean left = i % 2 == 0;
                        s.later(i * 4, () -> TideFx.footprint(s.eyes(), s.target(), left));
                    }
                    TideFx.drip(s.eyes(), s.spot());
                    s.later(20, () -> TideFx.splash(s.eyes(), s.spot(), 1));
                    s.later(30, () -> TideFx.ripple(s.eyes(), s.spot(), 1));
                });
        for (TideFx.Mood mood : TideFx.Mood.values()) {
            GALLERY.show(mood.name().toLowerCase(Locale.ROOT), 60, s -> TideFx.mood(s.eyes(), s.target(), mood, 50, s.tag()));
        }
    }

    // =========================
    // On your own screen
    // =========================

    private static void screen() {
        GALLERY.group("screen").show("emblem_row", 150, s -> {
                    for (int i = 0; i <= 10; i++) {
                        int night = i;
                        s.later(i * 12, () -> DarknessHud.emblem(s.you(), night, 9 - Math.min(9, night)));
                    }
                    s.later(140, () -> DarknessHud.hideEmblem(s.you()));
                })
                .show("water_on_screen", 170, s -> {
                    for (int i = 1; i <= 10; i++) {
                        int tide = i;
                        s.later(i * 10, () -> DarknessHud.water(s.you(), tide, true));
                    }
                    s.later(110, () -> DarknessHud.under(s.you(), 50, true));
                    s.later(150, () -> {
                        DarknessHud.surfaces(s.you());
                        DarknessHud.water(s.you(), 0, true);
                    });
                })
                .show("water_as_a_sign", 130, s -> {
                    for (int i = 1; i <= 10; i++) {
                        int tide = i;
                        s.later(i * 8, () -> DarknessHud.water(s.you(), tide, false));
                    }
                    s.later(88, () -> DarknessHud.under(s.you(), 30, false));
                    s.later(118, () -> DarknessHud.water(s.you(), 0, false));
                })
                .show("verses_and_teeth", 70, s -> {
                    for (int i = 0; i <= 4; i++) {
                        int said = i;
                        s.later(i * 12, () -> {
                            DarknessHud.verses(s.you(), said, 4);
                            DarknessHud.teeth(s.you(), said, 5);
                        });
                    }
                    s.later(64, () -> {
                        DarknessHud.hideVerses(s.you());
                        DarknessHud.hideTeeth(s.you());
                    });
                })
                .show("eyelids", 30, s -> DarknessHud.eyesFallShut(s.you(), 24))
                .show("dream_veil", 50, s -> DarknessHud.dreams(s.you(), 45))
                .show("dread_veil", 50, s -> DarknessHud.dread(s.you(), 45))
                .show("unseeing_veil", 50, s -> DarknessHud.unseeing(s.you(), 45))
                .show("grey_veil", 50, s -> {
                    DarknessHud.grey(s.you(), 80);
                    s.later(40, () -> DarknessHud.noVeils(s.you()));
                })
                .show("signs", 60, s -> {
                    for (DarknessHud.Sign sign : DarknessHud.Sign.values()) DarknessHud.sign(s.you(), sign, 50);
                })
                .show("danger", 90, s -> {
                    DarknessHud.danger(s.you(), s.you().position().add(ahead(s.yaw() - 90, 8)), 24);
                    s.later(30, () -> DarknessHud.danger(s.you(), s.you().position().add(ahead(s.yaw() + 90, 8)), 24));
                    s.later(60, () -> {
                        DarknessHud.danger(s.you(), s.you().position().add(ahead(s.yaw(), 8)), 24);
                        FormsFx.danger(Eyes.only(s.you()), s.you(), s.spot());
                    });
                });
    }

    // =========================
    // Key 1: Night
    // =========================

    private static void night() {
        GALLERY.group("key1").show("crescent", 50, s -> {
                    Vec3 from = s.you().getEyePosition().add(0, -.4, 0), way = toTarget(s);
                    double far = 18;
                    NightFx.crescent(s.eyes(), from, way, far, 0);
                    s.later(NightFx.crescentTicks(way.length()), () -> NightFx.crescentHits(s.eyes(), s.target(), way));
                    s.later(NightFx.crescentTicks(far) + 2, () -> NightFx.crescentBack(s.eyes(), from.add(way.normalize().scale(far)), from, 0));
                })
                .show("crescent_of_midnight", 30, s -> NightFx.crescent(s.eyes(), s.you().getEyePosition().add(0, -.4, 0), look(s), 24, 10))
                .show("crescent_led", 40, s -> NightFx.crescentLed(s.eyes(), List.of(up(s.near(-5, 0), 1.2), up(s.near(1, 0), 1.2), up(s.near(6, 4), 1.2), up(s.near(12, 2), 1.2)), 6))
                .show("crescent_rises", 30, s -> NightFx.crescentRises(s.eyes(), beside(s.target(), s.yaw(), 1.4, 0), s.target(), 10))
                .show("crescents_everywhere", 30, s -> NightFx.crescentsEverywhere(s.eyes(), all(s)))
                .show("hidden_wounds", 70, s -> {
                    for (int i = 1; i <= 3; i++) {
                        int wounds = i;
                        s.later(i * 12, () -> NightFx.hiddenWound(s.you(), s.target(), wounds, 60, s.tag()));
                    }
                    s.later(50, () -> {
                        Eyes.only(s.you()).clear(s.target(), s.tag());
                        NightFx.woundsOpen(s.eyes(), s.target(), s.you(), 3);
                    });
                })
                .show("lights_out", 90, s -> {
                    NightFx.lightOut(s.eyes(), up(s.spot(), .7));
                    s.later(NightFx.LIGHT_GONE, () -> NightFx.darkPatch(s.eyes(), s.spot(), 60, s.tag()));
                    s.later(74, () -> NightFx.lightReturns(s.eyes(), up(s.spot(), .7)));
                })
                .show("lights_of_a_house", 50, s -> {
                    List<Vec3> lamps = new ArrayList<>();
                    for (int x = -8; x <= 8; x += 4) for (int z = 0; z <= 12; z += 4) lamps.add(up(s.near(z, x), 1));
                    NightFx.lightsOut(s.eyes(), s.spot(), lamps);
                })
                .show("light_watch", 80, s -> {
                    NightFx.lightWatch(s.eyes(), up(s.spot(), .8), 44, s.tag());
                    s.later(44, () -> NightFx.lightWatchLooks(s.eyes(), up(s.spot(), .8), up(s.near(3, 3), .8)));
                })
                .show("ask_the_night", 70, s -> {
                    NightFx.asksTheNight(s.eyes(), s.you());
                    s.later(20, () -> {
                        int[] n = {0};
                        for (LivingEntity one : all(s)) NightFx.shows(s.you(), one, n[0]++ % 2 == 0, 45, s.tag());
                    });
                    for (int t = 20; t < 60; t += 10) s.later(t, () -> NightFx.intent(s.you(), s.target(), s.you()));
                })
                .show("black_hair", 90, s -> {
                    NightFx.hair(s.eyes(), s.target(), 60, s.tag());
                    for (int t = 24; t < 64; t += 20) s.later(t, () -> NightFx.hairTightens(s.eyes(), s.target()));
                    s.later(70, () -> NightFx.hairLetsGo(s.eyes(), s.target(), s.tag()));
                })
                .show("hair_pulls", 30, s -> {
                    for (int t = 0; t < 24; t += 3) s.later(t, () -> NightFx.hairPulls(s.eyes(), chest(s.you()), up(s.near(4, 0), 3)));
                })
                .show("wolfs_jaws", 60, s -> {
                    NightFx.jaws(s.eyes(), s.target(), NightFx.jawsSize(s.target()), 20, s.tag());
                    s.later(NightFx.JAWS_SHUT + 22, () -> NightFx.jawsFeed(s.eyes(), s.target().position(), s.you()));
                })
                .show("howl", 40, s -> NightFx.howl(s.eyes(), up(s.spot(), 1), 8))
                .show("night_domain", 170, s -> {
                    NightFx.domainOpens(s.eyes(), s.spot(), 12, NightFx.Water.BLACK, 140, s.tag());
                    s.later(80, () -> NightFx.domainTurns(s.eyes(), s.spot(), 12, NightFx.Water.CALM, 60, s.tag()));
                    s.later(100, () -> NightFx.swallows(s.eyes(), up(s.near(-8, 0), 1.5), look(s)));
                    s.later(145, () -> NightFx.domainEnds(s.eyes(), s.spot(), 12, s.tag()));
                })
                .show("sinks_and_surfaces", 50, s -> {
                    NightFx.sinks(s.eyes(), s.target());
                    s.later(NightFx.SUNK, () -> NightFx.surfaces(s.eyes(), s.target(), s.near(2, 3)));
                })
                .show("sword_drawn", 80, s -> {
                    NightFx.swordDrawn(s.eyes(), s.target(), false);
                    s.later(NightFx.SWORD_DRAWN + 4, () -> NightFx.swordHeld(s.eyes(), s.target(), 50, s.tag()));
                })
                .show("sword_wave", 40, s -> NightFx.swordWave(s.eyes(), s.you(), look(s), 12, 24))
                .show("sword_ring", 50, s -> NightFx.swordRing(s.eyes(), s.you(), 48))
                .show("sword_meanings", 90, s -> {
                    for (NightFx.Meaning meaning : NightFx.Meaning.values()) s.later(meaning.ordinal() * 30, () -> NightFx.swordMeans(s.eyes(), s.target(), meaning));
                })
                .show("nightfall", 220, s -> {
                    NightFx.nightfall(s.eyes(), s.you(), 96, 160, s.tag());
                    s.later(NightFx.NIGHT_FALLS, () -> NightFx.lampSpark(s.eyes(), up(s.spot(), 1), 120, s.tag()));
                    s.later(200, () -> NightFx.nightEnds(s.eyes(), s.you().position(), s.tag()));
                })
                .show("eternal_rest", 130, s -> {
                    for (int t = 0; t < 40; t += 4) {
                        double part = t / 40.0;
                        s.later(t, () -> NightFx.restComes(s.eyes(), s.target(), part));
                    }
                    s.later(40, () -> NightFx.eternalRest(s.eyes(), s.target(), s.yaw() + 90, 80, s.tag()));
                    s.later(118, () -> NightFx.restEnds(s.eyes(), s.target().position(), s.tag()));
                })
                .show("reap", 70, s -> {
                    NightFx.reapWindup(s.eyes(), s.you());
                    s.later(NightFx.REAP_SWINGS, () -> NightFx.reap(s.eyes(), s.you(), 48));
                    s.later(NightFx.REAP_SWINGS + NightFx.REAPS, () -> NightFx.reaped(s.eyes(), s.target()));
                })
                .show("scythe", 60, s -> NightFx.scytheHeld(s.eyes(), s.target(), .5f, .4f, 55, s.tag()))
                .show("destination", 150, s -> {
                    NightFx.destination(s.eyes(), up(s.near(16, 0), 2), 4, 14, 120, s.tag());
                    for (int t = 20; t < 110; t += 10) {
                        int side = t % 20 == 0 ? 1 : -1;
                        s.later(t, () -> NightFx.destinationEats(s.eyes(), up(s.near(2, side * 4), 1), up(s.near(16, 0), 2)));
                    }
                    s.later(122, () -> NightFx.destinationEnds(s.eyes(), up(s.near(16, 0), 2), NightFx.destinationRadius(4, 14, 120, 120), s.tag()));
                });
    }

    // =========================
    // Key 2: Midnight Poems
    // =========================

    private static void poems() {
        GALLERY.group("key2");
        for (PoemsFx.Poem poem : PoemsFx.Poem.values()) {
            GALLERY.show("poem_" + poem.id, 110, s -> {
                PoemsFx.begins(s.eyes(), s.you(), poem, 20, s.tag());
                for (int i = 0; i < PoemsFx.Poem.LINES; i++) {
                    int line = i;
                    s.later(i * 20, () -> {
                        PoemsFx.line(s.eyes(), s.you(), poem, line, 12);
                        s.later(PoemsFx.waveTicks(12, 6), () -> does(s, poem, line));
                    });
                }
            });
        }
        GALLERY.show("poem_stops", 60, s -> {
                    PoemsFx.begins(s.eyes(), s.target(), PoemsFx.Poem.LULLABY, 12, s.tag());
                    s.later(36, () -> PoemsFx.stops(s.eyes(), s.target(), s.tag()));
                })
                .show("sings", 60, s -> {
                    PoemsFx.sings(s.eyes(), s.target(), 50, s.tag());
                    PoemsFx.singer(s.eyes(), s.target(), 50, s.tag());
                })
                .show("resists", 20, s -> PoemsFx.resists(s.eyes(), s.target()))
                .show("the_dead_help", 130, s -> {
                    PoemsFx.deadRises(s.eyes(), s.near(0, 2), s.back());
                    PoemsFx.wreath(s.eyes(), s.target(), 90, s.tag());
                    s.later(PoemsFx.DEAD_RISE, () -> PoemsFx.deadShade(s.eyes(), s.target(), 60, s.tag()));
                    s.later(95, () -> PoemsFx.deadTakesTheirPlace(s.eyes(), s.target(), s.tag()));
                })
                .show("evening", 130, s -> {
                    PoemsFx.evening(s.eyes(), s.target(), 110, s.tag());
                    for (int i = 1; i <= 4; i++) {
                        int plates = i;
                        s.later(i * 16, () -> PoemsFx.duskShield(s.eyes(), s.target(), plates, 60, s.tag() + "shield"));
                    }
                });
        for (int sequence : new int[]{8, 4, 0}) {
            GALLERY.show("crimson_cry_" + sequence, 60, s -> {
                PoemsFx.cry(s.eyes(), s.eyes(), s.you(), all(s), PoemsFx.wordsAt(sequence));
                if (sequence == 0) s.later(PoemsFx.wordHits(9, 6), () -> PoemsFx.cryForAll(s.eyes(), s.you().position(), 48));
            });
        }
        GALLERY.show("single_line", 40, s -> PoemsFx.singleLine(s.eyes(), s.you(), s.target(), true));
    }

    /** What a line of a poem does to whoever hears it. */
    private static void does(Scene s, PoemsFx.Poem poem, int line) {
        LivingEntity target = s.target();
        boolean last = line == PoemsFx.Poem.LINES - 1;
        switch (poem) {
            case TRANQUILIZE -> {
                PoemsFx.sunSinks(s.eyes(), target, s.you());
                if (last) PoemsFx.trueShape(s.eyes(), target);
            }
            case LULLABY -> {
                if (line == 0) PoemsFx.cradle(s.eyes(), target, s.you(), 90, s.tag());
                if (last) TideFx.rises(s.eyes(), target, 8);
            }
            case PACIFY -> {
                PoemsFx.withers(s.eyes(), target, line);
                if (last) PoemsFx.limp(s.eyes(), target, 40, s.tag());
            }
            case THREAT_OF_HORROR -> {
                if (line == 0 || last) PoemsFx.bloomDies(s.eyes(), target);
                else TideFx.mood(s.eyes(), target, TideFx.Mood.HORROR, 20, s.tag());
            }
            case AGITATE -> {
                if (!last) PoemsFx.agitated(s.eyes(), target, 20, s.tag());
                else {
                    PoemsFx.soulCrack(s.eyes(), target, 4, 40, s.tag());
                    s.later(16, () -> PoemsFx.soulCrackHit(s.eyes(), target, s.you()));
                }
            }
            case ELEGY -> {
                NightFx.reaped(s.eyes(), target);
                if (last) PoemsFx.wreath(s.eyes(), s.you(), 40, s.tag());
            }
            case EVENSONG -> {
                if (!last) PoemsFx.duskShield(s.eyes(), s.you(), line + 1, 60, s.tag() + "shield");
                else PoemsFx.growsOld(s.eyes(), target, 50, s.tag());
            }
        }
    }

    // =========================
    // Key 3: Dreams
    // =========================

    private static void dreams() {
        GALLERY.group("key3").show("undertow", 60, s -> DreamsFx.undertow(s.eyes(), s.spot(), 5, all(s)))
                .show("undertow_spits_out", 30, s -> DreamsFx.spitsOut(s.eyes(), s.spot()));
        for (DreamsFx.Limbs limbs : DreamsFx.Limbs.values()) {
            GALLERY.show("limbs_" + limbs.id, 130, s -> {
                DreamsFx.limbs(s.eyes(), s.target(), limbs, 120, s.tag());
                for (int i = 0; i < 4; i++) {
                    int limb = i;
                    s.later(24 + i * 16, () -> DreamsFx.limbStrikes(s.eyes(), s.target(), limbs, limb, s.you(), s.tag()));
                }
                s.later(92, () -> {
                    DreamsFx.limbsCarry(s.target(), limbs, 16, s.tag());
                    DreamsFx.limbHolds(s.eyes(), s.target(), limbs, 1, up(s.near(-2, -2), .5));
                });
                s.later(112, () -> {
                    DreamsFx.limbTorn(s.eyes(), s.target());
                    DreamsFx.limbsEnd(s.eyes(), s.target(), s.tag());
                });
            });
        }
        GALLERY.show("pull_into_a_dream", 120, s -> {
                    for (int t = 0; t < DreamsFx.PULLS; t += 4) s.later(t, () -> DreamsFx.pulls(s.eyes(), s.you(), s.target()));
                    s.later(DreamsFx.PULLS, () -> {
                        DreamsFx.fallsAsleep(s.eyes(), s.target(), 60, s.tag());
                        DreamsFx.dreamLight(Eyes.only(s.you()), s.target(), null, s.you(), 60, s.tag() + "light");
                    });
                    s.later(96, () -> DreamsFx.wakesUp(s.eyes(), s.target(), s.tag()));
                });
        for (DreamsFx.Dream dream : DreamsFx.Dream.values()) {
            GALLERY.show("dream_" + dream.id, 90, s -> {
                DreamsFx.dreamLight(Eyes.only(s.you()), s.target(), dream, s.you(), 30, s.tag() + "light");
                s.later(16, () -> DreamsFx.shaped(s.eyes(), s.target(), dream, 50, s.tag()));
                s.later(76, () -> DreamsFx.dreamBreaks(s.eyes(), s.target(), s.you(), s.tag()));
            });
        }
        GALLERY.show("dream_follows_out", 80, s -> {
                    DreamsFx.followsOut(s.eyes(), s.target(), 60, s.tag());
                    s.later(50, () -> DreamsFx.followerStrikes(s.eyes(), s.target(), s.tag()));
                })
                .show("walk_in_dreams", 110, s -> {
                    Vec3 body = s.target().position();
                    DreamsFx.soulLeaves(s.eyes(), s.target(), 90, s.tag());
                    s.later(DreamsFx.SOUL_OUT, () -> DreamsFx.soul(Eyes.only(s.you()), up(body, 3), ahead(s.yaw() + 90, 1), 70, s.tag() + "soul"));
                    for (int t = DreamsFx.SOUL_OUT; t < 80; t += 2) {
                        Vec3 at = up(body, 3).add(ahead(s.yaw() + 90, (t - DreamsFx.SOUL_OUT) * .12));
                        s.later(t, () -> Eyes.only(s.you()).move(s.tag() + "soul", at, ahead(s.yaw() + 90, 1)));
                        if (t % 5 == 0) s.later(t, () -> DreamsFx.soulCord(Eyes.only(s.you()), at, up(body, .5)));
                    }
                    s.later(92, () -> DreamsFx.soulReturns(s.eyes(), s.target(), s.tag()));
                })
                .show("not_there", 60, s -> DreamsFx.notThere(s.you()))
                .show("nightmare_world", 170, s -> {
                    DreamsFx.nightmareWorld(s.eyes(), s.you().position(), 24, 110, s.tag());
                    s.later(DreamsFx.WORLD_FOLDED, () -> DarknessHud.grey(s.you(), 110));
                    s.later(140, () -> DreamsFx.worldUnfolds(s.eyes(), s.you().position(), 24, s.tag()));
                })
                .show("only_a_dream", 60, s -> DreamsFx.onlyADream(s.eyes(), List.of(s.target(), s.you())));
    }

    // =========================
    // Key 4: Spirits
    // =========================

    private static void spirits() {
        GALLERY.group("spirits");
        for (SpiritsFx.Spirit spirit : SpiritsFx.Spirit.values()) {
            GALLERY.show("spirit_" + spirit.id, 80, s -> {
                SpiritsFx.taps(s.eyes(), s.you(), spirit, up(s.near(0, 3), 1));
                s.later(SpiritsFx.TOOTH_ANSWERS, () -> SpiritsFx.spiritAt(s.eyes(), s.near(0, 3), s.back(), spirit, 60, s.tag()));
                s.later(14, () -> does(s, spirit));
                s.later(70, () -> SpiritsFx.spiritFades(s.eyes(), s.near(0, 3)));
            });
        }
        GALLERY.group("key4").show("requiem", 100, s -> {
                    SpiritsFx.requiem(s.eyes(), s.you(), s.target(), 3);
                    s.later(8, () -> SpiritsFx.atRest(s.eyes(), s.target(), 80, s.tag()));
                })
                .show("requiem_ball", 130, s -> SpiritsFx.requiemBall(s.eyes(), s.you(), up(s.near(6, 0), 3), 5, 110, s.tag()))
                .show("knell", 50, s -> {
                    SpiritsFx.knell(s.eyes(), s.target(), 4);
                    s.later(SpiritsFx.KNELL_STRIKES, () -> {
                        for (LivingEntity one : all(s)) if (one != s.target()) SpiritsFx.knellAnswers(s.eyes(), one);
                        SpiritsFx.soulLightOut(s.eyes(), s.target());
                    });
                })
                .show("seal_a_spirit", 70, s -> {
                    SpiritsFx.showsTeeth(s.you(), 60, s.tag());
                    for (int t = 0; t < 24; t += 4) s.later(t, () -> SpiritsFx.drawsIn(s.eyes(), s.you(), chest(s.target())));
                    s.later(24, () -> SpiritsFx.sealed(s.eyes(), s.you(), chest(s.target())));
                })
                .show("break_a_tooth", 50, s -> SpiritsFx.breaksTooth(s.eyes(), s.you(), s.spot(), 8))
                .show("wild_hunt", 70, s -> {
                    List<SpiritsFx.Spirit> riders = new ArrayList<>(Arrays.asList(SpiritsFx.Spirit.values()).subList(0, 5));
                    riders.add(null);
                    riders.add(null);
                    SpiritsFx.hunt(s.eyes(), s.near(-4, 0), s.yaw(), 20, 5, riders);
                    s.later(SpiritsFx.huntAt(0, 6), () -> SpiritsFx.riderStrikes(s.eyes(), s.target(), s.yaw()));
                });
        for (SpiritsFx.Blood blood : SpiritsFx.Blood.values()) {
            GALLERY.show("blood_of_" + blood.id, 60, s -> {
                SpiritsFx.blood(s.eyes(), s.you(), blood);
                s.later(12, () -> does(s, blood));
            });
        }
        GALLERY.show("commander", 120, s -> {
                    SpiritsFx.commander(s.eyes(), s.you(), 24);
                    for (LivingEntity one : all(s)) SpiritsFx.commanded(s.eyes(), one, 110, s.tag());
                })
                .show("call_the_spirit_out", 100, s -> {
                    float yaw = yaw(s.target().position(), s.you().position());
                    SpiritsFx.spiritOut(s.eyes(), s.target(), yaw, 60, s.tag());
                    s.later(84, () -> SpiritsFx.spiritReturns(s.eyes(), s.target(), SpiritsFx.spiritSpot(s.target(), yaw), s.tag()));
                });
    }

    private static void does(Scene s, SpiritsFx.Spirit spirit) {
        LivingEntity target = s.target();
        switch (spirit) {
            case SEVERED_HANDS -> {
                SpiritsFx.handsHold(s.eyes(), target, 40, s.tag());
                SpiritsFx.handsHold(s.eyes(), up(s.near(0, -2), 1), s.back(), 1, 40, s.tag());
                s.later(20, () -> SpiritsFx.handsBring(s.eyes(), up(s.near(3, 1), 1), chest(s.you()), 16));
            }
            case MUD_SPIRIT -> {
                SpiritsFx.mudCloses(s.eyes(), target.position());
                SpiritsFx.mudCarries(s.eyes(), target, 40, s.tag());
            }
            case FEATHER_SPIRIT -> SpiritsFx.wings(s.eyes(), target, 45, s.tag());
            case SHAPESHIFTING_SPIRIT -> {
                SpiritsFx.shapeshifts(s.eyes(), target);
                s.later(26, () -> SpiritsFx.shapeshifterFades(s.eyes(), target.position(), target.yBodyRot, bodySize(target)));
            }
            case TERROR_BANSHEE -> {
                for (int t = 0; t < 40; t += 10) s.later(t, () -> SpiritsFx.bansheeDrinks(s.eyes(), up(s.near(0, 3), 2), target));
            }
            case SHADOW -> SpiritsFx.shadowLies(s.eyes(), target, 45, s.tag());
            case WRAITH -> SpiritsFx.wraithIn(s.eyes(), target, 40, s.tag());
            case LAMPLIGHTER -> {
                for (int i = 0; i < 6; i++) SpiritsFx.lampCollected(s.eyes(), up(s.near(i - 2, 6 - i), 1), up(s.near(0, 3), 2));
                s.later(16, () -> SpiritsFx.lampsThrown(s.eyes(), up(s.near(0, 3), 2), target, 8));
            }
            case EVIL_SPIRIT -> SpiritsFx.riderStrikes(s.eyes(), target, s.yaw());
            case INTANGIBLE_SPIRIT -> SpiritsFx.mirrorOpens(s.eyes(), target.position(), target.yBodyRot);
        }
    }

    private static void does(Scene s, SpiritsFx.Blood blood) {
        LivingEntity target = s.target();
        switch (blood) {
            case EVERNIGHT -> SpiritsFx.bloodOfEvernight(s.eyes(), s.you(), 12);
            case DEATH -> SpiritsFx.bloodCollar(s.eyes(), target, 40, s.tag());
            case ETERNAL_BLAZING_SUN -> SpiritsFx.bloodBeam(s.eyes(), s.you(), chest(target));
            case LORD_OF_STORMS -> SpiritsFx.bloodBolts(s.eyes(), List.of(hand(s.you(), s.eyes()), chest(target), up(s.near(3, 2), 1), up(s.near(1, -3), 1), up(s.near(5, 0), 1)));
            case GOD_OF_KNOWLEDGE -> SpiritsFx.bloodName(s.eyes(), target, s.you(), 45, s.tag());
            case GOD_OF_STEAM -> SpiritsFx.bloodNail(s.eyes(), s.you(), chest(target));
            case EARTH_MOTHER -> SpiritsFx.bloodRoots(s.eyes(), target, 45, s.tag());
            case GOD_OF_COMBAT -> SpiritsFx.bloodHand(s.eyes(), target, 45, s.tag());
        }
    }

    // =========================
    // Key 5: Concealment
    // =========================

    private static void concealment() {
        GALLERY.group("key5").show("dark_mist", 90, s -> {
                    ConcealmentFx.mist(s.eyes(), s.target(), 70, s.tag());
                    s.later(60, () -> ConcealmentFx.mistStrikes(s.eyes(), s.target(), s.you(), s.tag()));
                })
                .show("cut_the_ties", 50, s -> {
                    for (int t = 0; t < 20; t += 10) s.later(t, () -> ConcealmentFx.tie(s.eyes(), chest(s.target()), up(s.near(6, 5), 5)));
                    s.later(16, () -> ConcealmentFx.cutsTies(s.eyes(), s.target()));
                })
                .show("cross_out", 60, s -> {
                    Vec3 last = up(s.near(0, -4), 1.6);
                    for (int i = 1; i <= 12; i++) {
                        Vec3 from = last, to = up(s.near(0, -4 + i * .7), 1.6 + Math.sin(i * .7) * .3);
                        s.later(i, () -> ConcealmentFx.draws(s.eyes(), from, to, s.tag()));
                        last = to;
                    }
                    s.later(14, () -> {
                        ConcealmentFx.crossedOut(s.eyes(), s.target(), s.you());
                        ConcealmentFx.crossedOut(s.eyes(), up(s.near(0, 3), 1.5), s.back(), 1);
                    });
                    s.later(34, () -> ConcealmentFx.crossedTwice(s.eyes(), s.target(), s.you()));
                })
                .show("erase", 100, s -> {
                    Vec3 at = s.target().position();
                    float yaw = s.target().yBodyRot, size = bodySize(s.target());
                    ConcealmentFx.erase(s.eyes(), s.target());
                    s.later(ConcealmentFx.ERASED, () -> ConcealmentFx.erasedRest(s.you(), at, yaw, size, 60, s.tag()));
                    s.later(74, () -> ConcealmentFx.erasedBack(s.eyes(), at, yaw, size, s.tag()));
                });
        for (ConcealmentFx.Part part : ConcealmentFx.Part.values()) {
            GALLERY.show("erase_the_" + part.id, 60, s -> ConcealmentFx.erasePart(s.eyes(), s.target(), part, 55, s.tag()));
        }
        GALLERY.show("erase_a_shot", 20, s -> ConcealmentFx.eraseShot(s.eyes(), up(s.near(0, 2), 1.4), look(s).scale(-1)))
                .show("erase_the_ground", 80, s -> {
                    ConcealmentFx.eraseGround(s.eyes(), up(s.near(4, 0), .05), 70, s.tag());
                    s.later(66, () -> ConcealmentFx.groundBack(s.eyes(), s.near(4, 0), s.tag()));
                })
                .show("hidden_blocks", 50, s -> {
                    BlockPos at = BlockPos.containing(s.spot());
                    ConcealmentFx.hiddenBlocks(Eyes.only(s.you()), List.of(at, at.above(), at.east(), at.west()), 45, s.tag());
                })
                .show("unwritten", 60, s -> {
                    ConcealmentFx.unwrittenWaits(s.you(), s.target(), 26, s.tag());
                    s.later(28, () -> ConcealmentFx.unwritten(s.eyes(), s.target(), s.you()));
                })
                .show("reveal", 70, s -> {
                    ConcealmentFx.reveal(s.eyes(), s.you(), 20);
                    s.later(ConcealmentFx.revealed(20, 6), () -> ConcealmentFx.isRevealed(s.eyes(), s.target(), 45, s.tag()));
                })
                .show("what_happened_here", 70, s -> ConcealmentFx.scene(s.eyes(), s.spot(), s.back(), 65, s.tag()))
                .show("characteristic_drawn", 50, s -> ConcealmentFx.characteristic(s.eyes(), s.target(), s.you()))
                .show("concealed_world", 240, s -> {
                    ConcealmentFx.worldOpens(s.eyes(), s.spot(), 4);
                    s.later(ConcealmentFx.WORLD_TAKES, () -> ConcealmentFx.monastery(s.eyes(), s.near(14, 0), s.back(), 190, s.tag()));
                    s.later(150, () -> ConcealmentFx.intoTheWell(s.eyes(), s.spot()));
                    s.later(220, () -> ConcealmentFx.worldEnds(s.eyes(), s.near(14, 0), s.tag()));
                })
                .show("buildings", 90, s -> {
                    int i = 0;
                    for (ConcealmentFx.Building building : ConcealmentFx.Building.values()) ConcealmentFx.builds(s.eyes(), building, s.near(4 + 12 * (i / 4), (i++ % 4 - 1.5) * 10), s.back(), 80, s.tag());
                })
                .show("symbols", 170, s -> {
                    ConcealmentFx.symbols(s.eyes(), s.target(), 16, 120, s.tag());
                    s.later(130, () -> ConcealmentFx.symbolsGather(s.eyes(), s.target().position(), s.near(0, 2), s.back(), s.tag()));
                })
                .show("tenebrous_heaven", 170, s -> {
                    ConcealmentFx.heavenTakes(s.eyes(), s.spot(), 24);
                    s.later(60, () -> ConcealmentFx.heavenThrone(s.eyes(), s.near(6, 0), s.back(), 80, s.tag()));
                    s.later(70, () -> ConcealmentFx.heavenGate(s.eyes(), s.near(0, 5), s.back(), 80, s.tag()));
                    s.later(90, () -> ConcealmentFx.heavenSeal(s.eyes(), s.target(), 60, s.tag()));
                });
    }

    // =========================
    // Key 6: Misfortune
    // =========================

    private static void misfortune() {
        GALLERY.group("key6").show("curse_of_misfortune", 90, s -> {
                    MisfortuneFx.star(s.eyes(), s.target(), 80, s.tag());
                    s.later(40, () -> {
                        for (LivingEntity one : all(s)) if (one != s.target()) MisfortuneFx.starCatches(s.eyes(), s.target(), one);
                    });
                })
                .show("let_it_happen", 70, s -> {
                    MisfortuneFx.star(s.eyes(), s.target(), 60, s.tag());
                    s.later(30, () -> MisfortuneFx.happens(s.eyes(), s.you(), s.target(), s.tag()));
                })
                .show("mishap", 20, s -> MisfortuneFx.mishap(s.eyes(), s.target()))
                .show("ill_fated_ground", 110, s -> {
                    MisfortuneFx.illGround(s.eyes(), s.near(4, 0), 10, 100, s.tag());
                    for (MisfortuneFx.Wrong wrong : MisfortuneFx.Wrong.values()) s.later(20 + wrong.ordinal() * 18, () -> MisfortuneFx.goesWrong(s.eyes(), up(s.near(1, wrong.ordinal() * 2 - 3), 1.2), look(s), wrong));
                })
                .show("black_charge", 80, s -> {
                    Vec3 from = s.near(-3, 0), to = s.near(26, 0);
                    MisfortuneFx.trembles(s.eyes(), s.you());
                    s.later(MisfortuneFx.CHARGES, () -> {
                        MisfortuneFx.charge(s.eyes(), from, to);
                        s.later(MisfortuneFx.chargeTicks(4), () -> MisfortuneFx.riddenDown(s.eyes(), s.target(), to.subtract(from)));
                    });
                })
                .show("your_misfortune_is_me", 60, s -> {
                    MisfortuneFx.becomesMisfortune(s.eyes(), s.you());
                    s.later(26, () -> {
                        MisfortuneFx.mishap(s.eyes(), s.target());
                        MisfortuneFx.stepsOut(s.eyes(), s.target());
                    });
                })
                .show("a_nations_misfortune", 170, s -> {
                    MisfortuneFx.nation(s.eyes(), s.you().position(), 128, 150, s.tag());
                    for (int i = 0; i < 12; i++) {
                        int n = i;
                        s.later(30 + i * 3, () -> MisfortuneFx.withered(s.eyes(), s.near(n % 4, n / 4 * 2 - 2), 90, s.tag()));
                    }
                    s.later(165, () -> MisfortuneFx.nationEnds(s.eyes(), s.you().position(), s.tag()));
                });
        for (MisfortuneFx.Disaster disaster : MisfortuneFx.Disaster.values()) {
            GALLERY.show("disaster_" + disaster.id, 120, s -> {
                switch (disaster) {
                    case FLOOD -> MisfortuneFx.flood(s.eyes(), s.near(20, 0), s.back(), 24, 24);
                    case QUAKE -> MisfortuneFx.quake(s.eyes(), s.near(3, 0), s.yaw() + 80, 18);
                    case DROUGHT -> MisfortuneFx.drought(s.eyes(), s.near(4, 0), 8, 110, s.tag());
                    case LONG_WINTER -> {
                        for (int t = 0; t < 100; t += 20) s.later(t, () -> MisfortuneFx.winterWind(s.eyes(), s.spot(), s.yaw() + 90));
                        MisfortuneFx.freezes(s.eyes(), s.target(), 110, s.tag());
                    }
                    case STORM -> {
                        MisfortuneFx.stormCloud(s.eyes(), s.near(6, 0), 12, 110, s.tag());
                        for (int t = 30; t < 100; t += 30) s.later(t, () -> MisfortuneFx.bolt(s.eyes(), s.target().position()));
                    }
                }
            });
        }
        GALLERY.show("catastrophe", 80, s -> MisfortuneFx.addsUp(s.eyes(), s.you(), all(s)))
                .show("the_ground_swallows", 90, s -> MisfortuneFx.maw(s.eyes(), s.target(), 70, s.tag()))
                .show("the_black_flood", 140, s -> MisfortuneFx.blackFlood(s.eyes(), s.near(44, 0), s.back(), 60, 44))
                .show("the_falling_moon", 150, s -> MisfortuneFx.fallingMoon(s.eyes(), s.near(26, 0), s.you().position(), 24));
    }

    // =========================
    // Key 7: Horror
    // =========================

    private static void horror() {
        GALLERY.group("key7").show("horror_aura", 100, s -> {
                    HorrorFx.auraOpens(s.eyes(), s.target(), 8, 90, s.tag());
                    s.later(30, () -> HorrorFx.auraTouches(s.eyes(), s.target(), s.you()));
                })
                .show("the_look", 60, s -> {
                    HorrorFx.look(s.eyes(), s.target(), s.you());
                    s.later(28, () -> HorrorFx.look(s.eyes(), s.you(), s.target()));
                });
        for (HorrorFx.Fear fear : HorrorFx.Fear.values()) {
            GALLERY.show("fear_" + fear.id, 110, s -> {
                Vec3 at = HorrorFx.fearSpot(s.target(), fear);
                HorrorFx.fearComes(s.eyes(), s.target(), fear, 100, s.tag());
                s.later(44, () -> HorrorFx.fearStrikes(s.eyes(), at, s.target(), fear, s.tag()));
                if (fear.ordinal() % 2 == 0) s.later(80, () -> HorrorFx.seenThrough(s.eyes(), at, yaw(at, s.target().position()), fear, s.tag()));
                else s.later(80, () -> HorrorFx.fearGoes(s.eyes(), at, yaw(at, s.target().position()), fear, s.tag()));
            });
        }
        GALLERY.show("something_in_the_dark", 120, s -> {
                    for (int i = 0; i < 6; i++) {
                        int n = i;
                        s.later(i * 9, () -> HorrorFx.unseenStep(s.eyes(), s.near(4 - n * .8, n % 2 == 0 ? 2.4 : 1.8), s.back()));
                    }
                    HorrorFx.unseenEyes(s.eyes(), up(s.near(5, 3), 1.8), s.you());
                    s.later(56, () -> HorrorFx.unseenTouch(s.eyes(), s.target()));
                    s.later(80, () -> HorrorFx.carriesOff(s.eyes(), s.target()));
                })
                .show("dead_of_fright", 70, s -> {
                    HorrorFx.heartStops(s.eyes(), s.target(), s.you());
                    s.later(HorrorFx.HEART_STOPS, () -> HorrorFx.diesOfFright(s.eyes(), s.target()));
                })
                .show("the_night_looks_back", 140, s -> {
                    HorrorFx.skyLooks(s.eyes(), s.near(20, 0), 96, 120, s.tag());
                    s.later(40, () -> HorrorFx.gaze(s.eyes(), s.target()));
                    s.later(56, () -> HorrorFx.gaze(s.eyes(), s.target()));
                    s.later(66, () -> HorrorFx.keepsStill(s.eyes(), s.target(), 40, s.tag()));
                })
                .show("at_the_edge", 60, s -> HorrorFx.atTheEdge(s.you(), s.tag()));
    }

    // =========================
    // Forms, authorities, passives
    // =========================

    private static void forms() {
        GALLERY.group("forms");
        for (int sequence = 4; sequence >= 0; sequence--) {
            int n = sequence;
            GALLERY.show("form_" + n, 170, s -> {
                s.later(12, () -> s.target().addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 128, 0, false, false)));      // a form is worn instead of the body
                FormsFx.form(s.eyes(), s.target(), n, 150, s.tag());
                if (n == 4 || n == 3) s.later(50, () -> FormsFx.formHowls(s.eyes(), s.target(), 24));
                if (n == 1) s.later(60, () -> {
                    FormsFx.giantSwings(s.target(), s.tag());
                    s.later(FormsFx.GIANT_SWINGS, () -> NightFx.swordWave(s.eyes(), s.target(), ahead(s.target().yBodyRot, 1), 12, 24));
                });
                if (n == 0) s.later(60, () -> FormsFx.eyesOpen(s.eyes(), s.target(), 50));
                s.later(140, () -> FormsFx.formEnds(s.eyes(), s.target(), n, s.tag()));
            });
        }
        GALLERY.show("ascension", 220, s -> FormsFx.ascension(s.eyes(), s.target(), s.tag()))
                .show("returns", 60, s -> FormsFx.returns(s.eyes(), s.spot(), s.back()))
                .group("authorities");
        for (Authority authority : Authority.values()) {
            GALLERY.show("permission_" + authority.id, 60, s -> {
                FormsFx.permission(s.eyes(), s.target(), authority, 8);
                s.later(40, () -> FormsFx.refused(s.eyes(), authority, s.target()));
            });
        }
        GALLERY.show("emblem", 80, s -> FormsFx.emblem(s.eyes(), s.target(), 75))
                .show("signs_over_somebody", 60, s -> FormsFx.sign(s.eyes(), Authority.HORROR, s.target(), s.you(), false, 50))
                .show("night_rises", 30, s -> FormsFx.nightRises(s.eyes(), s.target()))
                .show("prayer", 40, s -> FormsFx.prayer(Eyes.only(s.you()), s.you(), s.near(20, 6)));
    }
}
