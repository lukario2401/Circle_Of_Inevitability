package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.FxGallery;
import net.lukario.circleofinevitability.particles.fx.FxGallery.Scene;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * /doorpathwayfx: every display of the Door Pathway with its sounds, without any ability behind it, and every single model. Game masters only.
 * Stand in the open with a creature before you. Each display is one line here; the lines also show how the display is meant to be called.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class DoorFxPreview {

    static final FxGallery GALLERY = FxGallery.named("doorpathwayfx").models(DoorModels.SHELF);

    static {
        doors();
        locks();
        tricks();
        position();
        replication();
        space();
        concealment();
        seals();
        forms();
    }

    private DoorFxPreview() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        GALLERY.register(event);
    }

    private static Vec3 chest(Scene s) {
        return DoorLook.chest(s.target());
    }

    private static Vec3 up(Vec3 at, double by) {
        return at.add(0, by, 0);
    }

    // =========================
    // Key 1, the Slam, the locks
    // =========================

    private static void doors() {
        GALLERY.group("doors");
        for (int sequence : new int[]{9, 7, 5, 4, 2, 0}) {
            GALLERY.show("door_of_sequence_" + sequence, 90, s -> {
                String model = DoorsFx.standing(sequence, s.tag().hashCode());
                DoorsFx.stands(s.eyes(), model, s.spot(), s.back(), 90, s.tag());
                s.later(30, () -> DoorsFx.swings(s.eyes(), model, s.spot(), s.back(), 60, s.tag()));
                s.later(DoorsFx.PASSES + 30, () -> DoorsFx.comesOut(s.eyes(), s.spot()));
            });
        }
        GALLERY.show("three_doors", 60, s -> {
                    for (int i = -1; i <= 1; i++) DoorsFx.stands(s.eyes(), DoorsFx.standing(4, i + 4), s.near(0, 3 * i), s.back(), 60, s.tag());
                })
                .show("door_glows", 50, s -> {
                    DoorsFx.stands(s.eyes(), DoorsFx.standing(6, 1), s.spot(), s.back(), 50, s.tag());
                    for (int t = 10; t < 50; t += 10) s.later(t, () -> DoorsFx.glows(Eyes.only(s.you()), s.spot(), s.back()));
                })
                .show("door_ends", 40, s -> {
                    DoorsFx.stands(s.eyes(), DoorsFx.standing(9, 2), s.spot(), s.back(), 60, s.tag());
                    s.later(20, () -> DoorsFx.ends(s.eyes(), DoorsFx.standing(9, 2), s.spot(), s.back(), s.tag()));
                })
                .show("door_breaks", 45, s -> {
                    DoorsFx.stands(s.eyes(), DoorsFx.standing(9, 3), s.spot(), s.back(), 60, s.tag());
                    s.later(20, () -> DoorsFx.breaks(s.eyes(), DoorsFx.standing(9, 3), s.spot(), s.back(), s.tag()));
                })
                .show("emblem", 60, s -> {
                    DoorsFx.stands(s.eyes(), DoorsFx.standing(0, 1), s.spot(), s.back(), 60, s.tag());
                    DoorsFx.emblem(s.eyes(), "black_emperor", s.spot(), s.back(), 60, s.tag());
                })
                .group("key1")
                .show("door_opening", 40, s -> DoorsFx.opening(s.eyes(), DoorsFx.standing(9, s.tag().hashCode()), s.spot(), s.near(3, 0), s.yaw()))
                .show("passage", 60, s -> DoorsFx.passage(s.eyes(), s.spot(), s.back(), 60, s.tag()))
                .show("wall_opens", 30, s -> DoorsFx.wallOpens(s.eyes(), s.spot(), s.back()))
                .show("thing_opens", 30, s -> DoorsFx.thingOpens(s.eyes(), s.spot(), s.back()))
                .show("thing_shut", 60, s -> DoorsFx.thingShut(s.eyes(), s.spot(), s.back(), true, 60, s.tag()))
                .show("refused", 20, s -> DoorsFx.refused(s.eyes(), up(s.spot(), 1)))
                .show("ban", 80, s -> DoorsFx.banOpens(s.eyes(), s.spot(), s.back(), s.tag()))
                .show("great_key", 40, s -> DoorsFx.greatKey(s.eyes(), up(s.spot(), 1.4), s.yaw()));
        for (DoorsFx.Rides rides : DoorsFx.Rides.values()) {
            GALLERY.show("keyhole" + (rides == DoorsFx.Rides.NOTHING ? "" : "_" + rides.name().toLowerCase(java.util.Locale.ROOT)), 30, s -> {
                Vec3 from = DoorLook.hand(s.you(), s.eyes());
                DoorsFx.keyhole(s.eyes(), from, chest(s), rides);
                DoorsFx.keyholeHits(s.eyes(), chest(s), from, rides);
            });
        }
        GALLERY.show("keyhole_mark", 60, s -> DoorsFx.keyholeMark(s.eyes(), s.target(), s.you(), 60, s.tag()))
                .show("open_yourself", 50, s -> {
                    DoorsFx.openYourself(s.eyes(), s.target(), 40, s.tag());
                    s.later(15, () -> DoorsFx.goesThrough(s.eyes(), chest(s).add(DoorLook.ahead(s.back(), 1)), chest(s).add(DoorLook.ahead(s.yaw(), 1))));
                    s.later(25, () -> DoorsFx.fallsOut(s.eyes(), s.target()));
                })
                .show("peephole", 60, s -> {
                    DoorsFx.peephole(s.eyes(), up(s.spot(), .1), Direction.UP, 60, s.tag());
                    s.later(25, () -> DoorsFx.peepholeHand(s.eyes(), up(s.spot(), .1), Direction.UP));
                })
                .show("wooden_door", 90, s -> {
                    DoorsFx.woodenDoorMade(s.eyes(), s.spot(), s.back(), 90, s.tag());
                    s.later(40, () -> DoorsFx.woodenDoorOpens(s.eyes(), s.spot(), s.back(), 50, s.tag()));
                })
                .show("wooden_door_stays", 40, s -> DoorsFx.woodenDoor(s.eyes(), s.spot(), s.back(), 40, s.tag()))
                .show("open_everything", 70, s -> DoorsFx.openEverything(s.eyes(), s.you()))
                .show("close_everything", 60, s -> DoorsFx.closeEverything(s.eyes(), s.you()))
                .group("slam")
                .show("slam", 50, s -> DoorsFx.slam(s.eyes(), s.target().position(), s.back(), DoorsFx.slamSize(s.target())))
                .show("slam_that_follows", 50, s -> DoorsFx.slamOn(s.eyes(), s.target(), s.back(), DoorsFx.slamSize(s.target())))
                .show("slam_stays", 80, s -> {
                    DoorsFx.slam(s.eyes(), s.spot(), s.back(), 1);
                    s.later(DoorsFx.SLAM_SHUTS + 14, () -> DoorsFx.slamStays(s.eyes(), s.spot(), s.back(), 1, 50, s.tag()));
                })
                .show("slam_again", 60, s -> {
                    DoorsFx.slam(s.eyes(), s.spot(), s.back(), 1);
                    s.later(DoorsFx.SLAM_SHUTS + 10, () -> DoorsFx.slamAgain(s.eyes(), s.spot(), s.back(), 1));
                });
    }

    private static void locks() {
        GALLERY.group("locks").show("lock_row", 160, s -> {
            // they open one after the other; then the Slam bangs them shut
            for (int t = 0; t < 160; t += LocksFx.ROW_EVERY) {
                int open = t / 20;
                s.later(t, () -> {
                    LocksFx.row(s.you(), s.target(), open >= 7 ? Set.of() : EnumSet.copyOf(java.util.stream.Stream.concat(java.util.Arrays.stream(Authority.values()).limit(open),
                            java.util.stream.Stream.of(Authority.values()[0])).toList()));
                    if (open >= 3 && open < 7) LocksFx.control(s.you(), s.target());
                });
            }
            s.later(141, () -> LocksFx.bangShut(s.eyes(), s.target(), s.you()));
        });
        for (Authority authority : Authority.values()) {
            GALLERY.show("opens_" + authority.id, 25, s -> LocksFx.opens(s.eyes(), s.target(), authority, s.you()));
        }
        GALLERY.show("all_open", 40, s -> LocksFx.allOpen(s.eyes(), s.target()))
                .show("bang_shut", 30, s -> LocksFx.bangShut(s.eyes(), s.target(), s.you()))
                .show("once_bitten", 60, s -> LocksFx.onceBitten(s.you(), s.target(), 60))
                .group("permissions");
        for (Authority authority : Authority.values()) {
            GALLERY.show("permission_" + authority.id, 30, s -> LocksFx.permission(s.eyes(), s.target(), authority));
        }
        GALLERY.show("permission_begins", 70, s -> LocksFx.permissionBegins(s.eyes(), s.you(), Authority.SPACE))
                .show("permission_reach", 60, s -> LocksFx.reach(s.you(), 16, 60));
    }

    // =========================
    // Key 2: tricks and Acts
    // =========================

    private static void tricks() {
        GALLERY.group("key2")
                .show("flash", 50, s -> {
                    TricksFx.flash(s.eyes(), s.you());
                    TricksFx.blinded(s.eyes(), s.target(), 40, s.tag());
                })
                .show("loud_noise", 50, s -> {
                    TricksFx.loudNoise(s.eyes(), up(s.spot(), 1.5));
                    TricksFx.deafened(s.eyes(), s.target(), 40, s.tag());
                })
                .show("black_screen", 70, s -> {
                    TricksFx.blackScreen(s.eyes(), s.spot(), s.back(), 80, s.tag());
                    s.later(25, () -> TricksFx.curtainSwallows(s.eyes(), up(s.spot(), 2), DoorLook.ahead(s.back(), 1)));
                    s.later(50, () -> TricksFx.blackScreenEnd(s.eyes(), s.spot(), s.back(), s.tag()));
                })
                .show("night_falls", 80, s -> TricksFx.nightFalls(s.eyes(), s.you().position(), 16, 80, s.tag()))
                .show("fog", 100, s -> TricksFx.fog(s.eyes(), s.spot(), 6, 100, s.tag()))
                .show("gas", 90, s -> TricksFx.gas(s.eyes(), DoorLook.hand(s.you(), s.eyes()), s.spot(), 3, 80, s.tag()))
                .show("lungs_empty", 25, s -> TricksFx.lungsEmpty(s.eyes(), s.target()))
                .show("strings", 40, s -> TricksFx.strings(s.eyes(), up(s.spot(), .5), DoorLook.ahead(s.yaw() + 90, 3)))
                .show("escape", 40, s -> TricksFx.escape(s.eyes(), s.spot(), s.near(3, 3)))
                .show("image_struck", 30, s -> TricksFx.imageStruck(s.eyes(), s.spot()))
                .show("freezing", 60, s -> {
                    TricksFx.freezing(s.eyes(), DoorLook.hand(s.you(), s.eyes()), chest(s));
                    TricksFx.frozenFeet(s.eyes(), s.target(), 50, s.tag());
                })
                .show("frozen_solid", 70, s -> {
                    TricksFx.frozenSolid(s.eyes(), s.target(), 60, s.tag());
                    s.later(50, () -> TricksFx.thaws(s.eyes(), s.target(), s.tag()));
                })
                .show("tumble", 40, s -> TricksFx.slips(s.eyes(), s.target(), 30, s.tag()))
                .show("grease", 60, s -> TricksFx.grease(s.eyes(), s.spot(), 3, 60, s.tag()))
                .show("ground_gives", 60, s -> TricksFx.groundGives(s.eyes(), s.spot(), 5))
                .show("wind", 30, s -> TricksFx.wind(s.eyes(), s.you(), 12))
                .show("gale_eye", 60, s -> TricksFx.galeEye(s.eyes(), s.you(), 8, 60, s.tag()))
                .show("shock", 50, s -> {
                    TricksFx.shock(s.eyes(), DoorLook.hand(s.you(), s.eyes()), chest(s));
                    TricksFx.shocked(s.eyes(), s.target(), 40, s.tag());
                })
                .show("ignition", 40, s -> {
                    TricksFx.snap(s.eyes(), s.you());
                    s.later(TricksFx.SNAPS, () -> TricksFx.ignites(s.eyes(), s.target().position(), DoorLook.bodySize(s.target())));
                })
                .show("audience", 40, s -> TricksFx.audience(s.you(), s.target()))
                .group("acts");
        for (TricksFx.Act act : TricksFx.Act.values()) {
            GALLERY.show("act_" + act.id, 70, s -> {
                TricksFx.bill(s.eyes(), up(s.spot(), 2.6), s.back(), act);
                switch (act) {
                    case SHATTER -> TricksFx.shatter(s.eyes(), chest(s), 1);
                    case BURNING_MIST -> TricksFx.burningMist(s.eyes(), s.spot(), 6);
                    case STORM_IN_A_JAR -> TricksFx.stormInAJar(s.eyes(), s.spot(), 6);
                    case FIREDAMP -> TricksFx.firedamp(s.eyes(), up(s.spot(), 1), 4);
                    case FIRE_BREATH -> TricksFx.fireBreath(s.eyes(), s.you(), 8);
                    case GREASE_FIRE -> TricksFx.greaseFire(s.eyes(), s.spot(), 3, 60, s.tag());
                    case GRAPESHOT -> TricksFx.grapeshot(s.eyes(), s.you(), 12);
                    case CURTAIN_CALL -> TricksFx.curtainCall(s.eyes(), s.spot(), s.back(), 60, s.tag());
                    case VANISHING_ACT -> TricksFx.vanishingAct(s.eyes(), s.spot(), s.back());
                    case ENCORE -> TricksFx.encore(s.eyes(), s.spot(), s.back());
                }
            });
        }
    }

    // =========================
    // Key 3: Position
    // =========================

    private static void position() {
        GALLERY.group("key3")
                .show("crystal_ball", 70, s -> {
                    PositionFx.crystalBall(s.eyes(), s.you(), 40, s.tag());
                    s.later(40, () -> PositionFx.ballAnswers(s.eyes(), s.you()));
                })
                .show("ball_silent", 50, s -> PositionFx.ballSilent(s.eyes(), s.you()))
                .show("sky_answers", 70, s -> PositionFx.skyAnswers(s.eyes(), s.you(), 60, s.tag()))
                .show("trail", 80, s -> {
                    PositionFx.trail(Eyes.only(s.you()), s.you().position(), s.near(10, 4), 80, s.tag());
                    PositionFx.trailEnd(Eyes.only(s.you()), s.near(10, 4), 80, s.tag());
                })
                .show("pin", 30, s -> PositionFx.pin(s.you(), s.target()))
                .show("silhouettes", 60, s -> PositionFx.silhouettes(s.eyes(), s.spot(), s.back(), false))
                .show("blow_ahead", 30, s -> PositionFx.blowAhead(Eyes.only(s.you()), s.target()))
                .show("shot_ahead", 30, s -> PositionFx.shotAhead(Eyes.only(s.you()), chest(s), s.you().getEyePosition(), 25))
                .show("happened_here", 70, s -> PositionFx.happenedHere(s.eyes(), s.spot()))
                .show("interference", 70, s -> {
                    PositionFx.interference(s.eyes(), s.target(), 80, s.tag());
                    s.later(50, () -> PositionFx.interferenceEnds(s.eyes(), s.target(), s.tag()));
                })
                .show("misled", 30, s -> PositionFx.misled(s.eyes(), up(s.spot(), 1.5)))
                .show("signpost", 60, s -> PositionFx.signpost(s.eyes(), s.spot(), s.back(), 60, s.tag()))
                .show("found_out", 50, s -> PositionFx.foundOut(s.eyes(), s.target(), s.you()))
                .show("dimension_sight", 80, s -> {
                    PositionFx.veil(s.eyes(), up(s.spot(), 1.2), s.back(), 80, s.tag());
                    s.later(40, () -> PositionFx.throughVeil(s.eyes(), up(s.spot(), 1.2)));
                })
                .show("star_key", 80, s -> PositionFx.starKey(s.eyes(), s.you(), s.you().getLookAngle(), 80, s.tag()))
                .show("exchange", 30, s -> PositionFx.exchange(s.eyes(), s.you(), s.target()))
                .show("same_place", 40, s -> PositionFx.samePlace(s.eyes(), s.spot(), s.yaw() + 90))
                .show("lost", 70, s -> PositionFx.lost(s.eyes(), s.target(), 70, s.tag()))
                .show("where_it_was", 50, s -> PositionFx.whereItWas(s.eyes(), s.target(), s.near(4, 4), PositionFx.Stance.WALKS))
                .show("where_it_will_be", 150, s -> {
                    PositionFx.whereItWillBe(s.eyes(), s.target(), s.spot(), s.back(), s.tag());
                    s.later(PositionFx.ARRIVES_AFTER * 20, () -> PositionFx.arrives(s.eyes(), s.spot(), s.tag()));
                })
                .show("tomorrow", 20, s -> PositionFx.tomorrow(Eyes.only(s.you()), s.target(), s.near(1, 2), s.back(), PositionFx.Stance.STRIKES))
                .show("where_its_mind_is", 90, s -> {
                    PositionFx.whereItsMindIs(s.eyes(), s.target(), s.near(6, 3).add(0, 4, 0), 80, s.tag());
                    s.later(60, () -> PositionFx.mindReturns(s.eyes(), s.target(), s.tag()));
                });
    }

    // =========================
    // Key 4: Replication
    // =========================

    private static void replication() {
        GALLERY.group("key4");
        for (ReplicationFx.Page page : ReplicationFx.Page.values()) {
            GALLERY.show("record_" + page.id, 80, s -> {
                ReplicationFx.records(s.eyes(), s.you(), 100, s.tag());
                s.later(15, () -> ReplicationFx.recorded(s.eyes(), s.you(), chest(s), page));
                s.later(60, () -> ReplicationFx.bookShuts(s.eyes(), s.you(), s.tag()));
            });
        }
        GALLERY.show("record_fails", 40, s -> ReplicationFx.recordFails(s.eyes(), s.you()))
                .show("book_floats", 60, s -> ReplicationFx.bookFloats(s.eyes(), s.you(), 60, s.tag()))
                .show("read_a_page", 30, s -> ReplicationFx.readPage(s.eyes(), s.you(), ReplicationFx.Page.YELLOW, false))
                .show("last_reading", 40, s -> ReplicationFx.readPage(s.eyes(), s.you(), ReplicationFx.Page.BROWN, true))
                .show("page_burns", 30, s -> ReplicationFx.pageBurns(s.eyes(), up(s.spot(), 1), s.back(), ReplicationFx.Page.WHITE))
                .show("loose_page", 60, s -> ReplicationFx.loosePage(s.eyes(), up(s.spot(), 1), s.back(), ReplicationFx.Page.BLACK, 60, s.tag()))
                .show("copy_a_state", 50, s -> ReplicationFx.copiesState(s.eyes(), s.target(), 40));
        for (ReplicationFx.State state : ReplicationFx.State.values()) {
            GALLERY.show("state_" + state.id, 70, s -> {
                ReplicationFx.state(s.eyes(), s.target(), state, 90, s.tag());
                if (state == ReplicationFx.State.SHULKER) s.later(25, () -> ReplicationFx.shulkerShell(s.eyes(), s.target(), true, 60, s.tag()));
                s.later(65, () -> ReplicationFx.stateEnds(s.eyes(), s.target(), s.tag()));
            });
        }
        GALLERY.show("replicate_a_person", 60, s -> {
                    ReplicationFx.person(s.eyes(), s.spot(), s.back(), 1);
                    s.later(40, () -> ReplicationFx.personGone(s.eyes(), s.spot(), 1));
                })
                .show("copy_ring", 60, s -> ReplicationFx.copyRing(s.eyes(), s.target(), 60, s.tag()))
                .show("scene_go", 60, s -> ReplicationFx.sceneGo(s.eyes(), s.spot(), s.back(), 60, s.tag()))
                .show("scene_bring", 100, s -> {
                    ReplicationFx.sceneBring(s.eyes(), s.you().position(), 12, 100, s.tag());
                    s.later(75, () -> ReplicationFx.sceneEnds(s.eyes(), s.you().position(), 12, s.tag()));
                })
                .show("replicate_yourself", 30, s -> ReplicationFx.yourself(s.eyes(), s.you(), List.of(s.near(0, 3), s.near(0, -3), s.near(3, 0))))
                .show("replicate_an_authority", 70, s -> {
                    ReplicationFx.authority(s.eyes(), s.target(), 80, s.tag());
                    s.later(55, () -> ReplicationFx.authorityEnds(s.eyes(), s.target(), s.tag()));
                });
    }

    // =========================
    // Key 5: Space
    // =========================

    private static void space() {
        GALLERY.group("key5")
                .show("blink", 25, s -> SpaceFx.blink(s.eyes(), s.spot(), s.near(2, 4)))
                .show("blink_of_many", 40, s -> SpaceFx.blinkOfMany(s.eyes(), s.spot(), List.of(s.near(2, 4), s.near(4, 0), s.near(2, -4), s.near(-2, 3), s.near(-2, -3)), 0))
                .show("blink_tears", 30, s -> SpaceFx.blinkTears(s.eyes(), s.spot(), 3))
                .show("travelers_door", 80, s -> SpaceFx.travelersDoor(s.eyes(), DoorsFx.standing(5, 2), s.spot(), s.back(), 80, s.tag()))
                .show("coordinate", 80, s -> SpaceFx.coordinate(s.eyes(), s.spot(), 80, s.tag()))
                .show("coordinate_far", 25, s -> SpaceFx.coordinateFar(s.you(), s.near(200, 60), 24))
                .show("invisible_hand", 70, s -> {
                    SpaceFx.hand(s.eyes(), s.you(), s.target(), 60, s.tag());
                    s.later(12, () -> SpaceFx.handArm(s.eyes(), DoorLook.hand(s.you(), s.eyes()), chest(s), 30));
                    s.later(45, () -> SpaceFx.handThrows(s.eyes(), s.target(), s.you().getLookAngle(), s.tag()));
                })
                .show("hand_fetches", 25, s -> SpaceFx.handFetches(s.eyes(), up(s.spot(), .3), s.you().getEyePosition()));
        for (SpaceFx.ExileDoor door : SpaceFx.ExileDoor.values()) {
            GALLERY.show("exile_" + door.id, 110, s -> {
                float yaw = s.yaw();
                Vec3 behind = s.target().position().add(DoorLook.ahead(yaw, SpaceFx.EXILE_BEHIND));
                SpaceFx.exile(s.eyes(), s.target(), yaw, door);
                s.later(SpaceFx.EXILED, () -> SpaceFx.exileClock(s.eyes(), behind, yaw + 180, 60, s.tag()));
                s.later(80, () -> SpaceFx.exileBack(s.eyes(), behind, yaw + 180, door, s.tag()));
            });
        }
        GALLERY.show("space_tearing", 80, s -> {
                    SpaceFx.tears(s.eyes(), up(s.spot(), 1.2), s.back(), 5, 60, s.tag());
                    for (int t = SpaceFx.TEARS; t < 60; t += 4) s.later(t, () -> SpaceFx.riftDrags(s.eyes(), up(s.spot(), 1.2), 5));
                })
                .show("space_cut", 80, s -> SpaceFx.cut(s.eyes(), s.you().position(), Spells.flatLook(s.you()), 32, 80, s.tag()));
        for (SpaceFx.Way way : SpaceFx.Way.values()) {
            GALLERY.show("wander_" + way.id, 60, s -> {
                SpaceFx.wander(s.eyes(), s.spot(), s.back(), way, 80, s.tag());
                s.later(50, () -> SpaceFx.wanderEnds(s.eyes(), s.spot(), s.back(), way, s.tag()));
            });
        }
        GALLERY.show("astral_self", 60, s -> SpaceFx.astralSelf(s.eyes(), s.target(), 60, s.tag()))
                .show("mirror_pane", 60, s -> SpaceFx.mirrorPane(s.eyes(), s.spot(), s.back(), 60, s.tag()))
                .show("underworld", 80, s -> {
                    SpaceFx.underworld(s.eyes(), s.spot(), 6, 80, s.tag());
                    s.later(30, () -> SpaceFx.sinksAway(s.eyes(), s.target()));
                })
                .show("dream", 60, s -> SpaceFx.dream(s.eyes(), s.target(), 60, s.tag()))
                .show("cosmos_lands", 30, s -> SpaceFx.cosmosLands(s.eyes(), s.spot()))
                .show("make_them_wander", 100, s -> {
                    SpaceFx.starlightFalls(s.eyes(), s.spot(), 8);
                    SpaceFx.crowdGate(s.eyes(), s.near(6, 0), s.back(), 90, s.tag());
                })
                .show("nine_planets", 120, s -> SpaceFx.ninePlanets(s.eyes(), s.you(), 6, 120, s.tag()))
                .show("planet_behind", 60, s -> {
                    SpaceFx.planetBehind(s.eyes(), s.target(), 7, 80, s.tag());
                    s.later(40, () -> SpaceFx.planetLost(s.eyes(), s.target(), s.tag()));
                })
                .show("planet_falls", 80, s -> SpaceFx.planetFalls(s.eyes(), s.near(6, 0), 3, 6))
                .show("collapse", 60, s -> SpaceFx.collapse(s.eyes(), up(s.near(2, 0), 2), 5))
                .show("another_world", 200, s -> {
                    Vec3 centre = s.you().position();
                    SpaceFx.anotherWorld(s.eyes(), centre, 24, List.of(SpaceFx.Rule.NO_WAY_OUT, SpaceFx.Rule.NO_GROUND, SpaceFx.Rule.NO_LIGHT), s.near(8, 6), 200, s.tag());
                    s.later(120, () -> SpaceFx.worldDoorOpens(s.eyes(), s.near(8, 6), s.back()));
                    s.later(170, () -> SpaceFx.worldEnds(s.eyes(), centre, 24, s.tag()));
                })
                .show("everywhere", 80, s -> {
                    SpaceFx.everywhere(s.eyes(), s.you(), 80, s.tag());
                    SpaceFx.everywhereAt(s.eyes(), s.target(), 80, s.tag());
                })
                .group("rules");
        for (SpaceFx.Rule rule : SpaceFx.Rule.values()) {
            GALLERY.show("rule_" + rule.id, 50, s -> SpaceFx.anotherWorld(s.eyes(), s.spot(), 6, List.of(rule), null, 60, s.tag()));
        }
    }

    // =========================
    // Key 6: Concealment and Conceptualization
    // =========================

    private static void concealment() {
        GALLERY.group("key6")
                .show("conceal_a_place", 110, s -> {
                    Eyes you = Eyes.only(s.you());
                    ConcealmentFx.concealPlace(s.eyes(), s.spot(), 6);
                    s.later(ConcealmentFx.CONCEALED, () -> {
                        ConcealmentFx.placeEdge(you, s.spot(), 6, 80, s.tag());
                        ConcealmentFx.hiddenDoor(you, s.near(-3, 0), s.back(), 80, s.tag());
                    });
                    s.later(50, () -> ConcealmentFx.hiddenDoorOpens(you, s.near(-3, 0), s.back(), 46, s.tag()));
                    s.later(94, () -> ConcealmentFx.revealed(s.eyes(), s.spot(), 6));
                })
                .show("window", 50, s -> ConcealmentFx.window(s.eyes(), up(s.spot(), .5), s.back(), 50, s.tag()))
                .show("keep_a_secret", 60, s -> {
                    ConcealmentFx.secret(s.eyes(), s.you(), s.target());
                    ConcealmentFx.secretDome(s.eyes(), s.target(), 50, s.tag());
                    s.later(30, () -> ConcealmentFx.secretMark(s.you(), s.target()));
                })
                .show("strike_out_a_name", 80, s -> ConcealmentFx.strikeName(s.eyes(), s.target(), s.you(), 60, s.tag()))
                .show("transfiguration", 90, s -> {
                    ConcealmentFx.transfiguration(s.eyes(), s.target());
                    ConcealmentFx.shell(Eyes.only(s.you()), s.target(), 30, s.tag());
                    s.later(35, () -> ConcealmentFx.doorsWithinDoors(s.eyes(), s.target(), 4, 6, 50, s.tag()));
                    s.later(60, () -> {
                        ConcealmentFx.layerBreaks(s.eyes(), s.target(), 4, s.you().position());
                        ConcealmentFx.doorsWithinDoors(s.eyes(), s.target(), 4, 5, 25, s.tag());
                    });
                })
                .show("worms", 80, s -> {
                    ConcealmentFx.worms(s.eyes(), s.target());
                    ConcealmentFx.worm(s.eyes(), s.target().position(), s.near(0, 3), 30);
                    s.later(45, () -> ConcealmentFx.wormsGather(s.eyes(), s.near(0, 3), s.back()));
                })
                .show("star_charm", 60, s -> {
                    ConcealmentFx.charmMade(s.eyes(), s.you());
                    s.later(35, () -> ConcealmentFx.charmBurns(s.eyes(), s.target()));
                })
                .show("turn_into_a_toy", 90, s -> {
                    ConcealmentFx.toy(s.eyes(), s.target());
                    s.later(ConcealmentFx.TOY, () -> ConcealmentFx.toyLook(s.eyes(), s.target(), 70, s.tag()));
                    s.later(50, () -> ConcealmentFx.toyWinds(s.eyes(), s.target()));
                })
                .show("snow_globe", 90, s -> {
                    ConcealmentFx.placeIntoGlobe(s.eyes(), s.spot(), 6, s.you());
                    s.later(40, () -> ConcealmentFx.globe(s.eyes(), up(s.spot(), .1), 50, s.tag()));
                });
        for (ConcealmentFx.Symbol symbol : ConcealmentFx.Symbol.values()) {
            GALLERY.show("symbol_" + symbol.id, 50, s -> ConcealmentFx.symbolization(s.eyes(), s.target(), symbol, 50, s.tag()));
        }
        GALLERY.show("flown_through", 20, s -> ConcealmentFx.flownThrough(s.eyes(), s.target(), s.you().getLookAngle()))
                .show("conceptualize_yourself", 70, s -> ConcealmentFx.conceptSelf(s.eyes(), s.target(), 70, s.tag()))
                .show("conceptualize_them", 110, s -> ConcealmentFx.conceptThem(s.eyes(), List.of(s.target()), up(s.near(0, 3), 1.5), 70, s.tag()))
                .show("unspeakable", 25, s -> ConcealmentFx.unspeakable(s.eyes(), s.target()));
    }

    // =========================
    // Key 7: Seals
    // =========================

    private static void seals() {
        GALLERY.group("key7")
                .show("spatial_cage", 100, s -> {
                    Vec3 centre = s.target().position();
                    SealsFx.cage(s.eyes(), centre, s.back(), 4, 110, s.tag());
                    s.later(35, () -> SealsFx.cageTurns(s.eyes(), centre, s.back() + 90, 4, 80, s.tag()));
                    s.later(50, () -> {
                        SealsFx.cageCreeps(s.eyes(), centre);
                        SealsFx.cageTurns(s.eyes(), centre, s.back(), 3, 60, s.tag());
                        SealsFx.cageExit(s.eyes(), centre, s.back() + 180, 3, 25);
                    });
                    s.later(85, () -> SealsFx.cageEnds(s.eyes(), centre, s.back(), 3, s.tag()));
                });
        for (SealsFx.BodySeal seal : SealsFx.BodySeal.values()) {
            GALLERY.show("seal_" + seal.id, 80, s -> {
                SealsFx.starlightSeal(s.eyes(), s.you(), s.target(), seal, 80, s.tag());
                s.later(70, () -> SealsFx.sealEnds(s.eyes(), s.target(), s.tag()));
            });
        }
        GALLERY.show("labyrinth", 140, s -> {
                    SealsFx.labyrinth(s.eyes(), s.spot(), 8, 130, s.tag());
                    for (int i = 0; i < 4; i++) {
                        SealsFx.mazeWall(s.eyes(), s.near(4, 2 * i - 3), s.back(), 130, s.tag());
                        if (i > 0) SealsFx.mazePost(s.eyes(), s.near(4, 2 * i - 4), 130, s.tag());
                    }
                    SealsFx.mazeDoor(s.eyes(), s.near(3.4, 1), s.back(), 60, s.tag());
                    s.later(60, () -> SealsFx.loops(s.eyes(), s.target()));
                    s.later(80, () -> SealsFx.mazeLeft(s.eyes(), s.near(3.4, 1), s.back()));
                })
                .show("starry_sky", 130, s -> {
                    Vec3 centre = s.you().position();
                    SealsFx.starrySky(s.eyes(), null, centre, 12, 150, s.tag());
                    Vec3 hit = centre.add(Spells.flatLook(s.you()).scale(9)).add(0, 7, 0);
                    s.later(30, () -> SealsFx.skyStruck(s.eyes(), centre, hit, 1, 60, s.tag()));
                    s.later(50, () -> SealsFx.shotFalls(s.eyes(), hit));
                    s.later(60, () -> SealsFx.skyStruck(s.eyes(), centre, hit.add(DoorLook.ahead(s.yaw() + 90, 3)), .2, 60, s.tag()));
                    s.later(90, () -> SealsFx.skyTears(s.eyes(), null, centre, 12, s.tag()));
                });
        for (SealsFx.Away away : SealsFx.Away.values()) {
            GALLERY.show(away.icon, 60, s -> {
                if (away.law()) SealsFx.lawGone(s.eyes(), s.spot(), 8, away, 55, s.tag());
                else SealsFx.sealAway(s.eyes(), s.target(), s.you(), away);
            });
        }
        GALLERY.show("law_back", 30, s -> SealsFx.lawBack(s.eyes(), s.spot(), 8, s.tag()))
                .show("never_happens", 30, s -> SealsFx.neverHappens(s.eyes(), s.target()))
                .show("dark_sphere", 130, s -> {
                    SealsFx.darkSphere(s.eyes(), s.you(), List.of(s.target()));
                    s.later(SealsFx.IN_THE_BALL + 9, () -> SealsFx.sphereHeld(s.eyes(), s.you(), 20, s.tag()));
                    Vec3 to = up(s.near(8, 0), 1);
                    s.later(55, () -> SealsFx.sphereThrown(s.eyes(), DoorLook.hand(s.you(), s.eyes()), to));
                    s.later(55 + SealsFx.sphereFlies(DoorLook.hand(s.you(), s.eyes()), to), () -> SealsFx.sphereBursts(s.eyes(), to, 8));
                });
    }

    // =========================
    // Forms, passives, the screen
    // =========================

    private static void forms() {
        GALLERY.group("forms");
        for (int sequence = 4; sequence >= 0; sequence--) {
            int one = sequence;
            GALLERY.show("form_" + one, 120, s -> {
                FormsFx.form(s.eyes(), s.target(), one, 140, s.tag());
                if (one == 3) s.later(50, () -> FormsFx.mantleOpens(s.eyes(), s.target()));
                s.later(110, () -> FormsFx.formEnds(s.eyes(), s.target(), one, s.tag()));
            });
        }
        GALLERY.show("image_of_form_1", 60, s -> FormsFx.formLook(s.eyes(), s.target(), 1, false, 60, s.tag()))
                .show("ascension", 200, s -> FormsFx.ascension(s.eyes(), s.target(), s.tag()))
                .show("night_of_doors", 120, s -> FormsFx.worldIsDoor(s.eyes(), up(s.near(40, 0), 30), 120, s.tag()))
                .group("passives")
                .show("hard_to_keep", 20, s -> FormsFx.slipsFree(s.eyes(), s.target()))
                .show("readers_eye", 30, s -> FormsFx.readersEye(s.you(), s.target(), "black_emperor"))
                .show("sign", 60, s -> FormsFx.sign(s.eyes(), Authority.REPLICATION, s.target(), s.you(), 60))
                .show("starry_eyes", 20, s -> FormsFx.glimmers(s.you(), s.target()))
                .show("prayer", 60, s -> FormsFx.prayer(s.you(), s.target()))
                .show("premonition", 90, s -> {
                    for (int i = 0; i < 4; i++) {
                        Vec3 from = s.you().getEyePosition().add(DoorLook.ahead(s.yaw() + 90 * i, 6));
                        s.later(20 * i, () -> DoorHud.premonition(s.you(), from, 18));
                    }
                })
                .show("seven_stars", 120, s -> {
                    DoorHud.stars(s.you(), 2, EnumSet.allOf(Authority.class));
                    s.later(50, () -> DoorHud.locks(s.you(), EnumSet.of(Authority.DOOR, Authority.SPACE)));
                    s.later(110, () -> DoorHud.hideStars(s.you()));
                });
    }
}
