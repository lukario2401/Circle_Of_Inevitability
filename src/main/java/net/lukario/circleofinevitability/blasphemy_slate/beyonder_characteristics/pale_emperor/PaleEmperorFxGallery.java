package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor.PaleEmperorFx.SerpentStage;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor.PaleEmperorFx.Status;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.screen.ScreenAnchor;
import net.lukario.circleofinevitability.screen.ScreenImages;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor.PaleEmperorFx.*;

/**
 * /paleemperorfx: every Pale Emperor (Death pathway) look and sound played in front of you, so they can be checked
 * before (and after) the ability code exists. Game masters only.
 *
 *   /paleemperorfx all                    every display one after another (/paleemperorfx all 2 = twice over)
 *   /paleemperorfx door_to_the_underworld just that one (TAB lists the names)
 *
 * Displays that need a target use the nearest mob within 12 blocks, or you when there is none. Each display is a
 * Case: a name, how long it runs, whether it is shown on you, and what it plays. To add one, add a Case to CASES.
 * The same calls are what the ability code will make, so each Case is also a worked example of one ability.
 */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability")
public final class PaleEmperorFxGallery {

    private PaleEmperorFxGallery() {}

    @FunctionalInterface
    private interface Show {
        void play(ServerLevel sl, Player viewer, LivingEntity target, Vec3 spot);
    }

    /** onViewer = it is shown on the viewer (worn), not on a spot or a target. */
    private record Case(String name, int ticks, boolean onViewer, Show show) {}

    /** The 36 wheel pictures, in the order of the design doc (for the wheel_icons display). */
    private static final String[] WHEEL_PICTURES = {
            WHEEL_SPIRIT_VISION, WHEEL_EYE_OF_DEATH,
            WHEEL_GRASPING_SPIRITS, WHEEL_ILLUSORY_EYE, WHEEL_FROST_SHADOW, WHEEL_EARTH_SPIRIT, WHEEL_GODDESS_OF_THE_LAKE, WHEEL_PALE_GIRL,
            WHEEL_RESURRECTION, WHEEL_LANGUAGE_OF_THE_DEAD, WHEEL_SPIRIT_SWAP, WHEEL_WITHERING_WIND,
            WHEEL_DOOR_TO_THE_UNDERWORLD, WHEEL_INTERNAL_UNDERWORLD, WHEEL_DEATH_ENVOY, WHEEL_SEALING, WHEEL_SPIRIT_STEP,
            WHEEL_ZOMBIE_DISGUISE, WHEEL_SPIRIT_BODY, WHEEL_REINCARNATION, WHEEL_FEATHERED_SERPENT,
            WHEEL_FERRYMANS_GAZE, WHEEL_HANDS_OF_THE_FERRYMAN, WHEEL_FERRY_ACROSS_THE_STYX, WHEEL_ABSOLUTE_DEATH,
            WHEEL_NATION_OF_THE_DEAD, WHEEL_PALE_WHITE_FLAME, WHEEL_KING_OF_THE_DEAD,
            WHEEL_DEATH_DECREE, WHEEL_PALE_WORLD, WHEEL_SOUL_CONTROL, WHEEL_FEATHER_SEAL, WHEEL_PALE_DEATH, WHEEL_ETERNAL_SLEEP,
            WHEEL_ENDPOINT, WHEEL_CYCLE_OF_REINCARNATION,
    };

    /** The yaw from a spot back toward the viewer (a door or a boat put down facing them). */
    private static float facing(Vec3 spot, LivingEntity viewer) {
        return yawToward(spot, viewer.position());
    }

    /** The Feathered Serpent at one stage, its hiss, a look met, and the end (the Crowned one leaves its aftermath). */
    private static Case serpent(SerpentStage stage) {
        return new Case("feathered_serpent_" + stage.name().toLowerCase(Locale.ROOT), 130, true, (sl, v, t, spot) -> {
            String tag = tagFor("serpent");
            featheredSerpent(sl, v, stage, 110, tag);
            Later.run(sl, SERPENT_FORMED + 20, () -> serpentHiss(sl, v));
            if (t != v) Later.run(sl, SERPENT_FORMED + 40, () -> serpentGaze(sl, t));
            Later.run(sl, 110, () -> featheredSerpentEnd(sl, v, stage == SerpentStage.CROWNED, 60, tag));
        });
    }

    private static final List<Case> CASES = buildCases();

    private static List<Case> buildCases() {
        List<Case> cases = new ArrayList<>(List.of(

                // ---------- What the whole pathway shares
                new Case("pallor", 140, true, (sl, v, t, spot) -> {
                    for (int lv = 1; lv <= 5; lv++) {
                        int level = lv;
                        Later.run(sl, (lv - 1) * 20, () -> pallor(sl, v, level, 30));
                    }
                    Later.run(sl, 100, () -> pallorDead(sl, v, 30));
                    Later.run(sl, 130, () -> pallorEnd(v));
                }),
                new Case("legion", 110, false, (sl, v, t, spot) -> {
                    String tag = tagFor("legion");
                    legionJoin(sl, t);
                    legionMark(sl, t, 90, tag);
                    for (int i = 1; i <= 4; i++) {
                        int count = i;
                        Later.run(sl, (i - 1) * 15, () -> legionCounter(v, count, 6));
                    }
                    Later.run(sl, 70, () -> legionRebel(sl, t));
                    Later.run(sl, 100, () -> legionCounterHide(v));
                }),
                new Case("withering", 50, false, (sl, v, t, spot) -> {
                    for (int i = 0; i < 4; i++) Later.run(sl, i * 10, () -> withering(sl, t));
                    Later.run(sl, 40, () -> spiritFade(sl, spot.add(0, 1, 0)));
                }),

                // ---------- Key 1: Spirit Vision, Eye of Death
                new Case("spirit_vision", 110, true, (sl, v, t, spot) -> {
                    if (!(v instanceof ServerPlayer viewer)) return;
                    String tag = tagFor("spirit_vision");
                    spiritVision(sl, viewer, 100, tag);
                    if (t != v) for (int i = 0; i < 9; i++) Later.run(sl, 10 + i * 10, () -> spiritVisionSees(viewer, t, true));
                    Later.run(sl, 100, () -> spiritVisionEnd(sl, viewer, tag));
                }),
                new Case("eye_of_death", 110, true, (sl, v, t, spot) -> {
                    if (!(v instanceof ServerPlayer viewer)) return;
                    String tag = tagFor("eye_of_death");
                    eyeOfDeath(sl, viewer, 100, tag);
                    if (t != v) Later.run(sl, 20, () -> deathRead(viewer, t, 70));
                    Later.run(sl, 100, () -> eyeOfDeathEnd(sl, viewer, tag));
                }),

                // ---------- Key 2: the spirits that answer
                new Case("grasping_spirits", GRASP_TICKS + 10, false, (sl, v, t, spot) -> graspingSpirits(sl, t, 6)),
                new Case("illusory_eye", 130, false, (sl, v, t, spot) -> {
                    String tag = tagFor("illusory_eye");
                    illusoryEye(sl, spot.add(0, 4, 0), 6, 120, tag);
                    if (v instanceof ServerPlayer viewer && t != v) {
                        for (int i = 0; i < 9; i++) Later.run(sl, EYE_OPENS + i * 10, () -> illusoryEyeSees(viewer, t));
                        Later.run(sl, 30, () -> eyeChime(viewer, t.position()));
                    }
                    Later.run(sl, 120, () -> illusoryEyeEnd(sl, spot.add(0, 4, 0), tag));
                }),
                new Case("frost_shadow", 150, true, (sl, v, t, spot) -> {
                    String tag = tagFor("frost_shadow");
                    frostShadow(sl, v, 5, 140, tag);
                    for (int swing : new int[] {30, 65, 100}) {
                        Later.run(sl, swing, () -> frostScytheSwing(sl, v, 140 - swing - SCYTHE_SWING, tag));
                        if (t != v) Later.run(sl, swing + SCYTHE_HITS, () -> frozen(sl, t));
                    }
                    Later.run(sl, 140, () -> frostShadowEnd(sl, v, tag));
                }),
                new Case("earth_spirit", 130, false, (sl, v, t, spot) -> {
                    String tag = tagFor("earth_spirit");
                    LivingEntity held = t == v ? null : t;
                    earthSpirit(sl, v, spot, held, 3, 120, tag);
                    if (held != null) for (int i = 0; i < 4; i++) Later.run(sl, EARTH_GRASPS + 10 + i * 20, () -> swampDrag(sl, held));
                    Later.run(sl, 120, () -> earthSpiritEnd(sl, spot, tag));
                }),
                new Case("goddess_of_the_lake", 150, false, (sl, v, t, spot) -> {
                    String tag = tagFor("lake");
                    goddessOfTheLake(sl, spot, 5, 140, tag);
                    for (int i = 1; i <= 3; i++) Later.run(sl, LAKE_SPREAD + i * 30, () -> lakeRipple(sl, spot, 5));
                    if (t != v) for (int i = 0; i < 3; i++) Later.run(sl, 40 + i * 25, () -> lakeDraws(sl, t, spot));
                    Later.run(sl, 140, () -> lakeEnd(sl, spot, tag));
                }),
                new Case("pale_girl", 130, true, (sl, v, t, spot) -> {
                    String tag = tagFor("pale_girl");
                    paleGirl(sl, v, 120, tag);
                    if (t != v) {
                        Later.run(sl, 40, () -> paleGirlChill(sl, t));
                        Later.run(sl, 80, () -> paleGirlChill(sl, t));
                    }
                    Later.run(sl, 120, () -> paleGirlEnd(sl, v, tag));
                }),

                // ---------- Key 3: the dead
                new Case("resurrection", RESURRECTION_RISES + 40, false, (sl, v, t, spot) -> {
                    resurrection(sl, t == v ? spot : t.position());
                    Later.run(sl, RESURRECTION_RISES, () -> {
                        if (t != v) {
                            rise(sl, t);
                            legionJoin(sl, t);
                        }
                    });
                }),
                new Case("language_of_the_dead", CHANT_TICKS + PULL_TICKS + 70, false, (sl, v, t, spot) -> {
                    String tag = tagFor("language");
                    languageOfTheDead(sl, v, t, CHANT_TICKS, tag);
                    Later.run(sl, CHANT_TICKS, () -> spiritPulled(sl, v, t, false));                // half out, snaps back
                    Later.run(sl, CHANT_TICKS + PULL_TICKS + 20, () -> languageOfTheDead(sl, v, t, CHANT_TICKS / 2, tag));
                    Later.run(sl, CHANT_TICKS + PULL_TICKS + 20 + CHANT_TICKS / 2, () -> spiritPulled(sl, v, t, true));
                }),
                new Case("spirit_swap", 110, false, (sl, v, t, spot) -> {
                    String tag = tagFor("spirit_swap");
                    spiritSwap(sl, v, t, 100, tag);
                    Later.run(sl, 20, () -> spiritSwapTakes(sl, t));
                    Later.run(sl, 100, () -> spiritSwapEnd(sl, v, t, tag));
                }),
                new Case("withering_wind", 50, false, (sl, v, t, spot) -> {
                    witheringWind(sl, v, 10, 30);
                    if (t != v) Later.run(sl, 15, () -> crumble(sl, t));
                }),

                // ---------- Key 4: the Underworld
                new Case("door_to_the_underworld", 170, false, (sl, v, t, spot) -> {
                    String tag = tagFor("door");
                    doorMark(sl, v);
                    float yaw = facing(spot, v);
                    Later.run(sl, DOOR_MARK_SLAMS, () -> doorToTheUnderworld(sl, spot, yaw, 150, false, tag));
                    for (int i = 0; i < 12; i++) Later.run(sl, DOOR_MARK_SLAMS + DOOR_OPEN + i * 10, () -> doorPull(sl, spot, 6));
                    if (t != v) {
                        Later.run(sl, 60, () -> pulledIn(sl, t, spot, 40));
                        Later.run(sl, 100, () -> spatOut(sl, t));
                    }
                }),
                new Case("door_battlefield", 130, false, (sl, v, t, spot) -> {
                    String tag = tagFor("door_battlefield");
                    float yaw = facing(spot, v);
                    doorToTheUnderworld(sl, spot, yaw, 200, true, tag);
                    for (int i = 0; i < 9; i++) Later.run(sl, DOOR_OPEN + i * 10, () -> doorPull(sl, spot, 10));
                    Later.run(sl, 110, () -> doorEnd(sl, spot, yaw, true, tag));               // shut early
                }),
                new Case("internal_underworld", 100, false, (sl, v, t, spot) -> {
                    for (int i = 1; i <= 3; i++) {
                        int held = i;
                        Later.run(sl, (i - 1) * 15, () -> {
                            if (t != v) internalStow(sl, v, t);
                            internalUnderworld(v, held, 5);
                        });
                    }
                    Later.run(sl, 60, () -> internalUnleash(sl, v, spot));
                    Later.run(sl, 80, () -> internalUnderworld(v, 0, 5));
                }),
                new Case("death_envoy", 70, false, (sl, v, t, spot) -> {
                    deathEnvoy(sl, v, t);
                    Later.run(sl, ENVOY_REACHES + 4, () -> envoyExtract(sl, v, t, false));
                    Later.run(sl, 40, () -> deathEnvoy(sl, v, t));
                    Later.run(sl, 40 + ENVOY_REACHES + 4, () -> envoyExtract(sl, v, t, true));   // the squashed spirit
                }),
                new Case("sealing", 110, false, (sl, v, t, spot) -> {
                    String tag = tagFor("sealing");
                    sealing(sl, t, 100, tag);
                    Later.run(sl, 100, () -> sealingEnd(sl, t, tag));
                }),
                new Case("spirit_step", 30, true, (sl, v, t, spot) -> spiritStep(sl, v, v.position(), spot)),

                // ---------- Key 5: the body of the dead
                new Case("zombie_disguise", 90, true, (sl, v, t, spot) -> {
                    String tag = tagFor("zombie_disguise");
                    zombieDisguise(sl, v, 80, tag);
                    Later.run(sl, 80, () -> zombieDisguiseEnd(sl, v, tag));
                }),
                new Case("spirit_body", 90, true, (sl, v, t, spot) -> {
                    String tag = tagFor("spirit_body");
                    spiritBody(sl, v, 80, tag);
                    Later.run(sl, 80, () -> spiritBodyEnd(sl, v, tag));
                }),
                new Case("reincarnation", 100, true, (sl, v, t, spot) -> {
                    reincarnation(sl, v, 40);
                    Later.run(sl, 40, () -> dieAndRise(sl, v, 3));
                })));

        for (SerpentStage stage : SerpentStage.values()) cases.add(serpent(stage));

        cases.addAll(List.of(
                // ---------- Key 6: the Ferryman and the Consul
                new Case("ferrymans_gaze", 110, true, (sl, v, t, spot) -> {
                    String tag = tagFor("gaze");
                    ferrymansGaze(sl, v, 100, tag);
                    if (t != v) {
                        Later.run(sl, 25, () -> gazeWithers(sl, v, t));
                        Later.run(sl, 45, () -> gazeWithers(sl, v, t));
                        Later.run(sl, 70, () -> gazeMet(sl, v, t));
                    }
                    Later.run(sl, 100, () -> ferrymansGazeEnd(sl, v, tag));
                }),
                new Case("hands_of_the_ferryman", 120, false, (sl, v, t, spot) -> {
                    for (int i = 1; i <= 3; i++) {
                        int touches = i;
                        Later.run(sl, (i - 1) * 20, () -> handLeft(sl, v, t, touches, 60));
                    }
                    Later.run(sl, 60, () -> claimed(sl, t));
                    Later.run(sl, 85, () -> handRight(sl, v));
                    Later.run(sl, 105, () -> servantRestored(sl, t));
                }),
                new Case("ferry_across_the_styx", FERRY_ARRIVES + 50, false, (sl, v, t, spot) -> {
                    String tag = tagFor("ferry");
                    Vec3 to = spot.add(ahead(v.getYRot() + 90f).scale(7));
                    ferryAcrossTheStyx(sl, spot, to, List.of(v), FERRY_ARRIVES + 30, tag);
                }),
                new Case("styx_pool", 110, false, (sl, v, t, spot) -> {
                    String tag = tagFor("styx_pool");
                    styxPool(sl, spot, 3, 100, tag);
                    Later.run(sl, 100, () -> styxPoolEnd(sl, spot, tag));
                }),
                new Case("absolute_death", 130, false, (sl, v, t, spot) -> {
                    String tag = tagFor("absolute_death");
                    absoluteDeath(sl, spot.add(0, 1, 0), spot, 6, 120, tag);
                    for (int i = 1; i < 6; i++) Later.run(sl, i * 20, () -> absoluteDeathPulse(sl, spot.add(0, 1, 0), 6));
                    Later.run(sl, 120, () -> absoluteDeathEnd(sl, spot, tag));
                }),
                new Case("nation_of_the_dead", 170, false, (sl, v, t, spot) -> {
                    String tag = tagFor("nation");
                    nationOfTheDead(sl, spot, 8, 160, tag);
                    if (t != v) Later.run(sl, 40, () -> nationRise(sl, t));
                    Later.run(sl, 160, () -> nationEnd(sl, spot, 8, tag));
                }),
                new Case("pale_white_flame", 70, true, (sl, v, t, spot) -> {
                    paleWhiteFlame(sl, v, 10, 25, false);
                    if (t != v) Later.run(sl, FLAME_REACHES, () -> flameStruck(sl, t));
                    Later.run(sl, 35, () -> paleWhiteFlame(sl, v, 14, 30, true));               // from the serpent's jaws
                }),
                new Case("pale_fire", 110, false, (sl, v, t, spot) -> {
                    String tag = tagFor("pale_fire");
                    paleFire(sl, spot, 3, 100, tag);
                    Later.run(sl, 100, () -> paleFireEnd(sl, spot, tag));
                }),
                new Case("king_of_the_dead", 130, true, (sl, v, t, spot) -> {
                    String tag = tagFor("king");
                    kingOfTheDead(sl, v, 120, tag);
                    if (t != v) Later.run(sl, 20, () -> kingMark(sl, t, 100, tag + "_mark"));
                    float yaw = v.getYRot();
                    Later.run(sl, 10, () -> deathKnightRises(sl, v.position().add(ahead(yaw + 50f).scale(3)), yaw));
                    Later.run(sl, 14, () -> deathKnightRises(sl, v.position().add(ahead(yaw - 50f).scale(3)), yaw));
                }),
                new Case("death_knight", KNIGHT_RISES + 80, false, (sl, v, t, spot) -> {
                    String tag = tagFor("knight");
                    deathKnightRises(sl, spot, facing(spot, v));
                    if (t != v) {
                        Later.run(sl, KNIGHT_RISES, () -> deathKnight(sl, t, 70, tag));
                        Later.run(sl, KNIGHT_RISES + 30, () -> deathKnightStrike(sl, t, 40, tag));
                    }
                }),
                new Case("styx_servant", KNIGHT_RISES + 80, false, (sl, v, t, spot) -> {
                    String tag = tagFor("styx_servant");
                    styxServantRises(sl, spot, facing(spot, v), tag);
                    if (t != v) {
                        Later.run(sl, KNIGHT_RISES, () -> styxServant(sl, t, 70, tag + "_worn"));
                        Later.run(sl, KNIGHT_RISES + 30, () -> styxServantGaze(sl, t, v));
                    }
                }),

                // ---------- Key 7: the Pale Emperor
                new Case("death_decree", 40, false, (sl, v, t, spot) -> {
                    Vec3 from = v.getEyePosition();
                    Vec3 to = t != v ? t.getEyePosition() : from.add(v.getLookAngle().scale(24));
                    decreeWarn(sl, from, to);
                    Later.run(sl, DECREE_WARN, () -> {
                        decree(sl, from, to);
                        if (t != v) decreeStruck(sl, t);
                    });
                }),
                new Case("pale_world", 170, false, (sl, v, t, spot) -> {
                    String tag = tagFor("pale_world");
                    paleWorld(sl, spot, 10, 160, tag);
                    Later.run(sl, 160, () -> paleWorldEnd(sl, spot, tag));
                }),
                new Case("soul_control", SOUL_TAKEN * 2 + 60, false, (sl, v, t, spot) -> {
                    soulControl(sl, v, t, false);                                              // torn and snapped back
                    Later.run(sl, SOUL_TAKEN + 40, () -> soulControl(sl, v, t, true));          // taken
                }),
                new Case("feather_seal_bird", FEATHER_SEAL_FUSES + 90, false, (sl, v, t, spot) -> {
                    String tag = tagFor("feather_seal");
                    featherSeal(sl, v, List.of(t), true);
                    Later.run(sl, FEATHER_SEAL_FUSES, () -> featherSealed(sl, t, true, 80, tag));
                    Later.run(sl, FEATHER_SEAL_FUSES + 80, () -> featherSealEnd(sl, t, tag));
                }),
                new Case("feather_seal_serpent", FEATHER_SEAL_FUSES + 90, false, (sl, v, t, spot) -> {
                    String tag = tagFor("feather_seal");
                    featherSeal(sl, v, List.of(t), false);
                    Later.run(sl, FEATHER_SEAL_FUSES, () -> featherSealed(sl, t, false, 80, tag));
                    Later.run(sl, FEATHER_SEAL_FUSES + 80, () -> featherSealEnd(sl, t, tag));
                }),
                new Case("pale_death", 40, false, (sl, v, t, spot) -> {
                    paleDeath(sl, t);
                    Later.run(sl, 8, () -> unmade(sl, t));
                }),
                new Case("eternal_sleep", 110, false, (sl, v, t, spot) -> {
                    String tag = tagFor("sleep");
                    eternalSleep(sl, t, 100, tag);
                    Later.run(sl, 100, () -> eternalSleepEnd(sl, t, tag));
                }),
                new Case("endpoint", 150, false, (sl, v, t, spot) -> {
                    String tag = tagFor("endpoint");
                    endpoint(sl, spot, 8, 140, tag);
                    for (int i = 1; i < 7; i++) Later.run(sl, i * 20, () -> endpointPulse(sl, spot, 8));
                    if (t != v) Later.run(sl, 60, () -> endpointRise(sl, t));
                    Later.run(sl, 140, () -> endpointEnd(sl, spot, tag));
                }),
                new Case("cycle_of_reincarnation", 40 + CYCLE_RISES + 20, true, (sl, v, t, spot) -> {
                    String tag = tagFor("cycle");
                    LivingEntity ally = t;
                    cycleOfReincarnation(sl, v, List.of(ally), 40 + CYCLE_RISES, tag);
                    Vec3 door = v.position().add(ahead(v.getYRot()).scale(2));
                    Later.run(sl, 40, () -> cycleReturn(sl, ally, door, v.getYRot() + 180f));
                    Later.run(sl, 40 + CYCLE_RISES, () -> cycleRise(sl, ally));
                }),

                // ---------- Passives
                new Case("passives", 60, true, (sl, v, t, spot) -> {
                    if (v instanceof ServerPlayer viewer) huntedChime(viewer, t != v ? t.position() : spot);
                    Later.run(sl, 20, () -> undying(sl, v));
                    Later.run(sl, 40, () -> freshDead(sl, spot));
                }),

                // ---------- Pictures
                new Case("statuses", 100, true, (sl, v, t, spot) -> {
                    for (Status s : Status.values()) status(v, s, 90);
                }),
                new Case("wheel_icons", 120, true, (sl, v, t, spot) -> {
                    int columns = 9, size = 24, gap = 4;
                    for (int i = 0; i < WHEEL_PICTURES.length; i++) {
                        int x = (i % columns - (columns - 1) / 2) * (size + gap);
                        int y = (i / columns) * (size + gap) - 60;
                        ScreenImages.show(v, "pe_gallery_wheel_" + i, WHEEL_PICTURES[i], ScreenAnchor.CENTER, x, y, size, 110);
                    }
                    ScreenImages.show(v, "pe_gallery_pathway", "pathway_icons/pale_emperor", ScreenAnchor.CENTER, 0, 70, 32, 110);
                })));
        return List.copyOf(cases);
    }

    /** The names /paleemperorfx knows. */
    public static List<String> names() {
        List<String> names = new ArrayList<>();
        for (Case c : CASES) names.add(c.name());
        return names;
    }

    /** The nearest living thing within 12 blocks that is not the viewer, or the viewer. */
    private static LivingEntity nearestTarget(ServerLevel sl, Player viewer) {
        LivingEntity best = viewer;
        double bestDistance = 12 * 12;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, viewer.getBoundingBox().inflate(12))) {
            if (e == viewer || !e.isAlive()) continue;
            double d = e.distanceToSqr(viewer);
            if (d < bestDistance) {
                bestDistance = d;
                best = e;
            }
        }
        return best;
    }

    /** One display, 6 blocks in front of the viewer. False if there is none of that name. */
    public static boolean show(ServerLevel sl, Player viewer, String name) {
        for (Case c : CASES) {
            if (!c.name().equals(name)) continue;
            Vec3 spot = viewer.position().add(ahead(viewer.getYRot()).scale(6));
            c.show().play(sl, viewer, nearestTarget(sl, viewer), spot);
            return true;
        }
        return false;
    }

    /** Every display one after the other (those on a spot in a ring 8 blocks out), 'rounds' times over. */
    public static void gallery(ServerLevel sl, Player viewer, int rounds) {
        List<Case> placed = new ArrayList<>();
        for (Case c : CASES) if (!c.onViewer()) placed.add(c);
        int at = 0;
        for (int round = 0; round < rounds; round++) {
            for (Case c : CASES) {
                int place = placed.indexOf(c);
                Later.run(sl, at, () -> {
                    if (!viewer.isAlive() || viewer.level() != sl) return;
                    float out = viewer.getYRot() + Math.max(0, place) * 360f / Math.max(1, placed.size());
                    Vec3 spot = viewer.position().add(ahead(out).scale(8));
                    c.show().play(sl, viewer, nearestTarget(sl, viewer), spot);
                });
                at += c.ticks() + 10;
            }
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("paleemperorfx")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("all")
                        .executes(ctx -> showAll(ctx.getSource(), 1))
                        .then(Commands.argument("rounds", IntegerArgumentType.integer(1, 10))
                                .executes(ctx -> showAll(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "rounds")))))
                .then(Commands.argument("name", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(names(), builder))
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            String name = StringArgumentType.getString(ctx, "name");
                            if (!show(ctx.getSource().getLevel(), player, name)) {
                                ctx.getSource().sendFailure(Component.literal("No display called " + name + ". There are: " + String.join(", ", names())));
                                return 0;
                            }
                            return 1;
                        })));
    }

    private static int showAll(CommandSourceStack source, int rounds) throws CommandSyntaxException {
        gallery(source.getLevel(), source.getPlayerOrException(), rounds);
        return 1;
    }
}
