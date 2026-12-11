package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx.Form;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx.Fragment;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.screen.ScreenAnchor;
import net.lukario.circleofinevitability.screen.ScreenImages;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.ChatFormatting;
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

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx.*;

/**
 * /angelofredemptionfx: every Angel Of Redemption model, picture, icon, particle and sound shown (or played) in front of you,
 * so they can be checked without casting anything. Game masters only.
 *
 *   /angelofredemptionfx all            every display one after another
 *   /angelofredemptionfx lineup         every box model at once, in rows in front of you (30 s)
 *   /angelofredemptionfx circle_ring    just that one (TAB lists the names)
 *   /angelofredemptionfx particles      every particle at once, in two rows in front of you (10 s, names in chat)
 *   /angelofredemptionfx looks          the shared particle looks (thorn burst, petals, loop, River...) one after another
 *   /angelofredemptionfx sound loop     one of the pathway's sounds (TAB lists the 72 names)
 *   /angelofredemptionfx sounds         every sound one after another, each named in chat (about 4 minutes)
 *
 * Displays on a target use the nearest mob within 12 blocks, or you when there is none. To add one, add a Case; a new
 * particle goes in PARTICLES, a new shared look in LOOKS, and a new sound needs nothing here (it is read from ModSounds).
 */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability")
public final class AngelOfRedemptionFxGallery {

    private AngelOfRedemptionFxGallery() {}

    @FunctionalInterface
    private interface Show {
        void play(ServerLevel sl, Player viewer, LivingEntity target, Vec3 spot, float facing);
    }

    private record Case(String name, int ticks, Show show) {}

    private static final int T = 100;

    private static Case still(String name, ModelFx model, float scale, double up) {
        return new Case(name, T, (sl, v, t, spot, yaw) ->
                ParticleShapes.model(sl, model.scale(scale).lifetime(T).fade(6, 10), spot.add(0, up, 0), yaw, 0f, 0f));
    }

    private static Case frames(String name, ModelFx model, float scale, double up) {
        return new Case(name, T, (sl, v, t, spot, yaw) -> unfold(sl, model, spot.add(0, up, 0), yaw, scale, 40, T));
    }

    private static Case flat(String name, ModelFx picture, double radius, int color) {
        return new Case(name, T, (sl, v, t, spot, yaw) -> floor(sl, picture, spot, radius, color, T, 1f, null));
    }

    private static Case standing(String name, ModelFx picture, int color, float size) {
        return new Case(name, T, (sl, v, t, spot, yaw) -> flash(sl, picture, spot.add(0, 1.5, 0), yaw, color, size, T));
    }

    private static final List<Case> CASES = buildCases();

    private static List<Case> buildCases() {
        List<Case> cases = new ArrayList<>(List.of(
                // ---------- key 1: Dance
                new Case("dance_spirit", T, (sl, v, t, spot, yaw) -> {
                    ParticleShapes.model(sl, DANCE_SPIRIT.lifetime(T).fade(6, 20)
                            .key(0, ModelFx.pose().up(1.5f)).key(T, ModelFx.pose().scale(0.3f).alpha(0f)), spot, yaw, 0f, 0f);
                    sigilOnChest(sl, t, T, tagFor("sigil"));
                }),
                flat("dance_ring", DANCE_RING, 3, PATHWAY_COLOR),
                new Case("spirit_wall", T, (sl, v, t, spot, yaw) -> {
                    ParticleShapes.model(sl, SPIRIT_WALL.color(PATHWAY_COLOR).scale(6f, 2.5f, 6f).lifetime(T).fade(10, 10), spot, 0f, 0f, 0f);
                    floor(sl, SPIRIT_WALL_FLOOR, spot, 3, PATHWAY_COLOR, T, 0f, null);
                }),
                standing("memory_glimpse", MEMORY_GLIMPSE, 0xFFFFFFFF, 1.5f),
                standing("thorn_sigil", THORN_SIGIL, 0xFFFFFFFF, 1.5f),
                // ---------- key 2: Ritual Spells
                still("tulip_bundle", TULIP_BUNDLE, 1.2f, 1.0),
                still("gray_amber", GRAY_AMBER_LUMP, 1.4f, 0.5),
                new Case("animal_hide", T, (sl, v, t, spot, yaw) -> ParticleShapes.model(sl, ANIMAL_HIDE.scale(Math.max(1f, t.getBbWidth() * 1.4f))
                        .lifetime(T).fade(4, 10).key(0, ModelFx.pose().up(2f)).key(12, ModelFx.pose(), ModelFx.Ease.OUT_BOUNCE), t.position(), t.getYRot(), 0f, 0f)),
                new Case("luck_halo", T, (sl, v, t, spot, yaw) -> {
                    int[] colors = {LUCK_GOLD, MISFORTUNE_RED, THORN_BLACK, LOVE_PINK};
                    for (int i = 0; i < colors.length; i++) {
                        int color = colors[i];
                        Later.run(sl, i * 25, () -> ParticleShapes.modelOnHead(sl, LUCK_HALO.color(color).scale(0.7f).lifetime(25).fade(4, 4), t, 0.3, 0f, 0f, 0f));
                    }
                }),
                // ---------- key 3: Contract Book
                frames("contract_book", CONTRACT_BOOK, 1.4f, 1.0),
                still("contract_quill", CONTRACT_QUILL, 1.0f, 1.0),
                standing("fate_glyphs", FATE_GLYPHS, GRAY_AMBER, 2f),
                // ---------- key 4: Endurance
                frames("compression_core", COMPRESSION_CORE, 1.2f, 1.5),
                flat("erupt_ring", ERUPT_RING, 4, PATHWAY_COLOR),
                // ---------- key 5: River of Fate
                new Case("river_of_fate", T, (sl, v, t, spot, yaw) -> river(sl, t, T, tagFor("river"))),
                flat("fate_symbol", FATE_SYMBOL, 2, TULIP_CRIMSON),
                new Case("fixed_fate_line", T, (sl, v, t, spot, yaw) -> {
                    int[] colors = {LUCK_GOLD, PATHWAY_COLOR, TULIP_CRIMSON};
                    for (int i = 0; i < 3; i++) {
                        Vec3 to = spot.add((i - 1) * 2.0, 1.0, 0);
                        fateLine(sl, v.position().add(0, 1.2, 0), to, 0.3f, colors[i], T);
                    }
                }),
                // ---------- key 6: The Circle
                new Case("circle_ring", T, (sl, v, t, spot, yaw) -> {
                    circleRound(sl, t, T, tagFor("circle"));
                    Later.run(sl, 40, () -> flash(sl, LOOP_ARROW, t.position().add(0, t.getBbHeight() + 0.8, 0), yaw, PATHWAY_COLOR, 1f, 20));
                    Later.run(sl, 75, () -> flash(sl, DESTINED_FATE, t.position().add(0, t.getBbHeight() + 0.8, 0), yaw, 0xFFFFFFFF, 1.2f, 25));
                }),
                still("trinity_beads", TRINITY_BEADS.spin(4f), 1.5f, 1.5),
                new Case("circle_of_place", T, (sl, v, t, spot, yaw) -> {
                    floor(sl, CIRCLE_OF_PLACE, spot, 6, PATHWAY_COLOR, T, 0.3f, null);
                    ParticleShapes.model(sl, CIRCLE_WALL.color(PATHWAY_COLOR).scale(12f, 3f, 12f).lifetime(T).fade(10, 10), spot, 0f, 0f, 0f);
                }),
                standing("loop_arrow", LOOP_ARROW, PATHWAY_COLOR, 1.2f),
                standing("destined_fate", DESTINED_FATE, 0xFFFFFFFF, 1.5f),
                // ---------- key 7: Past, Present, Future
                frames("suffering_ledger", SUFFERING_LEDGER, 1.4f, 1.0),
                still("past_self", PAST_SELF, 1.0f, 0.0),
                standing("false_cause", FALSE_CAUSE, 0xFFFFFFFF, 1.5f),
                still("holy_pillar", HOLY_PILLAR.scale(1.5f, 4f, 1.5f), 1f, 0.0),
                new Case("redemption_bell", T, (sl, v, t, spot, yaw) -> ParticleShapes.model(sl, REDEMPTION_BELL.scale(1.2f).lifetime(T).fade(6, 10)
                        .during(0, T, ModelFx.pose().roll(40f), ModelFx.Ease.IN_OUT), spot.add(0, 2.0, 0), yaw, 0f, 0f)),
                new Case("inevitable", T, (sl, v, t, spot, yaw) -> {
                    ParticleShapes.modelOnHead(sl, INEVITABLE_CROWN.spin(1f).lifetime(T).fade(6, 10), t, 0.4, 0f, 0f, 0f);
                    floor(sl, INEVITABLE_SEAL, t.position(), 1.5, 0xFFFFFFFF, T, 1f, null);
                }),
                flat("great_cycle", GREAT_CYCLE, 6, PATHWAY_COLOR),
                // ---------- pictures for the HUD
                new Case("icons", 120, (sl, v, t, spot, yaw) -> {
                    int columns = 10, size = 24, gap = 4;
                    List<String> all = new ArrayList<>(WHEEL_ICONS);
                    for (Fragment f : Fragment.values()) all.add(f.icon().substring(WHEEL.length()));
                    for (int i = 0; i < all.size(); i++) {
                        int x = (i % columns - (columns - 1) / 2) * (size + gap);
                        int y = (i / columns) * (size + gap) - 70;
                        ScreenImages.show(v, "ea_gallery_icon_" + i, icon(all.get(i)), ScreenAnchor.CENTER, x, y, size, 110);
                    }
                    ScreenImages.show(v, "ea_gallery_pathway", PATHWAY_ICON, ScreenAnchor.CENTER, 0, 80, 32, 110);
                })));
        for (Fragment f : Fragment.values()) {
            cases.add(new Case("fragment_" + f.name().toLowerCase(Locale.ROOT), T,
                    (sl, v, t, spot, yaw) -> fragment(sl, f, spot.add(0, 1.2, 0), T)));
        }
        for (Form f : Form.values()) {
            cases.add(new Case("giant_" + f.name().toLowerCase(Locale.ROOT), T,
                    (sl, v, t, spot, yaw) -> giant(sl, t, f, T, tagFor("giant"))));
        }
        return List.copyOf(cases);
    }

    /** The names /angelofredemptionfx knows. */
    public static List<String> names() {
        List<String> names = new ArrayList<>();
        names.add("all");
        names.add("lineup");
        names.add("particles");
        names.add("looks");
        names.add("sounds");
        for (Case c : CASES) names.add(c.name());
        return names;
    }

    private static Vec3 ahead(float yaw) {
        double a = Math.toRadians(yaw);
        return new Vec3(-Math.sin(a), 0, Math.cos(a));
    }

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

    private static boolean show(ServerLevel sl, Player viewer, String name) {
        for (Case c : CASES) {
            if (!c.name().equals(name)) continue;
            Vec3 spot = viewer.position().add(ahead(viewer.getYRot()).scale(6));
            c.show().play(sl, viewer, nearestTarget(sl, viewer), spot, viewer.getYRot() + 180f);
            return true;
        }
        return false;
    }

    private static void all(ServerLevel sl, Player viewer) {
        int at = 0;
        for (Case c : CASES) {
            Later.run(sl, at, () -> {
                if (viewer.isAlive() && viewer.level() == sl) show(sl, viewer, c.name());
            });
            at += c.ticks() + 10;
        }
    }

    /** Every box model at once, in rows 5 to 11 blocks ahead, facing the viewer, for 30 s. */
    private static void lineup(ServerLevel sl, Player viewer) {
        int ticks = 600;
        List<ModelFx> row1 = List.of(DANCE_SPIRIT, TULIP_BUNDLE.scale(1.5f), GRAY_AMBER_LUMP.scale(1.5f), ANIMAL_HIDE,
                CONTRACT_BOOK.key(0, ModelFx.pose().frame(2f)).scale(1.5f), SUFFERING_LEDGER.key(0, ModelFx.pose().frame(2f)).scale(1.5f),
                CONTRACT_QUILL.scale(1.5f), COMPRESSION_CORE.scale(1.2f), TRINITY_BEADS.scale(2f), INEVITABLE_CROWN.scale(2f),
                REDEMPTION_BELL.scale(1.4f));
        List<ModelFx> row2 = new ArrayList<>();
        for (Fragment f : Fragment.values()) row2.add(f.model().scale(1.4f));
        row2.add(CIRCLE_RING);
        row2.add(PAST_SELF);
        row2.add(HOLY_PILLAR.scale(1f, 2f, 1f));
        List<ModelFx> row3 = new ArrayList<>();
        for (Form f : Form.values()) row3.add(f.model());
        row3.add(RIVER_OF_FATE);
        float yaw = viewer.getYRot();
        Vec3 fwd = ahead(yaw), right = new Vec3(-fwd.z, 0, fwd.x);
        List<List<ModelFx>> rows = List.of(row1, row2, row3);
        double[] distances = {5, 8, 12};
        double[] spacing = {1.6, 1.8, 2.8};
        for (int r = 0; r < rows.size(); r++) {
            List<ModelFx> row = rows.get(r);
            for (int i = 0; i < row.size(); i++) {
                double side = (i - (row.size() - 1) / 2.0) * spacing[r];
                Vec3 at = viewer.position().add(fwd.scale(distances[r])).add(right.scale(side));
                ModelFx m = row.get(i).lifetime(ticks).fade(6, 10);
                ParticleShapes.model(sl, m, at, yaw + 180f, 0f, 0f);
            }
        }
    }

    // =====================================================================================
    // Particles, shared looks and sounds
    // =====================================================================================

    private record Named<T>(String name, T value) {}

    /** Every particle of the pathway, in the order /angelofredemptionfx particles shows them (left to right). */
    private static final List<Named<ParticleFx>> PARTICLES = List.of(
            new Named<>("thorn", THORN), new Named<>("sigil", SIGIL), new Named<>("petal", PETAL), new Named<>("tulip", TULIP),
            new Named<>("bead", BEAD), new Named<>("loop", LOOP), new Named<>("thread", THREAD), new Named<>("drop", DROP),
            new Named<>("shard", SHARD), new Named<>("seal", SEAL), new Named<>("scrap", SCRAP), new Named<>("spirit", SPIRIT),
            new Named<>("clover", CLOVER), new Named<>("crack", CRACK), new Named<>("memory", MEMORY), new Named<>("clock", CLOCK),
            new Named<>("bell", BELL), new Named<>("ripple", RIPPLE), new Named<>("mark", MARK), new Named<>("mote", MOTE),
            new Named<>("holy_mote", HOLY_MOTE), new Named<>("ash", ASH));

    @FunctionalInterface
    private interface Look {
        void play(ServerLevel sl, Player viewer, LivingEntity target, Vec3 spot);
    }

    /** The shared looks in AngelOfRedemptionFx, one after another at the spot ahead (or on the nearest mob). */
    private static final List<Named<Look>> LOOKS = List.of(
            new Named<>("thornBurst", (sl, v, t, spot) -> thornBurst(sl, spot.add(0, 1, 0), 24, 0.4)),
            new Named<>("petals", (sl, v, t, spot) -> petals(sl, spot, 2, 3, 30)),
            new Named<>("beadRing", (sl, v, t, spot) -> beadRing(sl, t, 9, SLATE_LIGHT)),
            new Named<>("loopBack (with its sound)", (sl, v, t, spot) -> loopBack(t)),
            new Named<>("fateStream", (sl, v, t, spot) -> fateStream(sl, v.getEyePosition().add(0, -0.4, 0), spot.add(0, 1, 0), RIVER_BLUE, 5)),
            new Named<>("scriptRise", (sl, v, t, spot) -> scriptRise(sl, spot.add(0, 1, 0), 16, 0.8, GRAY_AMBER)),
            new Named<>("spiritSwirl in", (sl, v, t, spot) -> spiritSwirl(sl, spot.add(0, 1, 0), 10, 1.6, true)),
            new Named<>("spiritSwirl out", (sl, v, t, spot) -> spiritSwirl(sl, spot.add(0, 1, 0), 10, 1.6, false)),
            new Named<>("holyColumn", (sl, v, t, spot) -> holyColumn(sl, spot, 1.2, 5, 50)),
            new Named<>("shards (each Fate Fragment's color)", (sl, v, t, spot) -> {
                Fragment[] all = Fragment.values();
                for (int i = 0; i < all.length; i++) shards(sl, spot.add((i - 2.5) * 0.8, 1.2, 0), all[i].color(), 8, 0.2);
            }),
            new Named<>("cracks", (sl, v, t, spot) -> cracks(sl, spot.add(0, 1, 0), MISFORTUNE_RED, 8, 0.6)),
            new Named<>("memories", (sl, v, t, spot) -> memories(sl, spot.add(0, 1, 0), 10, 0.8)),
            new Named<>("ripples", (sl, v, t, spot) -> ripples(sl, spot.add(0, 1, 0), SLATE_LIGHT, 3)),
            new Named<>("bells", (sl, v, t, spot) -> bells(sl, spot.add(0, 1, 0), 10, 0.6)));

    private static void tellGray(Player viewer, String text) {
        viewer.sendSystemMessage(Component.literal(text).withStyle(ChatFormatting.GRAY));
    }

    /** Every particle at once, each from its own spot in two rows 5 blocks ahead, again and again for 10 s. */
    private static void particles(ServerLevel sl, Player viewer) {
        float yaw = viewer.getYRot();
        Vec3 fwd = ahead(yaw), right = new Vec3(-fwd.z, 0, fwd.x);
        Vec3 middle = viewer.position().add(fwd.scale(5));
        int perRow = (PARTICLES.size() + 1) / 2;
        List<Vec3> spots = new ArrayList<>();
        for (int i = 0; i < PARTICLES.size(); i++)
            spots.add(middle.add(right.scale((i % perRow - (perRow - 1) / 2.0) * 0.8)).add(0, i < perRow ? 2.4 : 1.2, 0));
        for (int tick = 0; tick < 200; tick += 6)
            Later.run(sl, tick, () -> {
                for (int i = 0; i < PARTICLES.size(); i++)
                    ParticleShapes.spawn(sl, PARTICLES.get(i).value(), spots.get(i), new Vec3(0, 0.02, 0));
            });
        List<String> top = new ArrayList<>(), bottom = new ArrayList<>();
        for (int i = 0; i < PARTICLES.size(); i++) (i < perRow ? top : bottom).add(PARTICLES.get(i).name());
        tellGray(viewer, "Top row, left to right: " + String.join(", ", top));
        tellGray(viewer, "Bottom row: " + String.join(", ", bottom));
    }

    /** The shared looks, one every 2.5 s, each named in chat. */
    private static void looks(ServerLevel sl, Player viewer) {
        for (int i = 0; i < LOOKS.size(); i++) {
            Named<Look> one = LOOKS.get(i);
            Later.run(sl, i * 50, () -> {
                if (!viewer.isAlive() || viewer.level() != sl) return;
                tellGray(viewer, one.name());
                one.value().play(sl, viewer, nearestTarget(sl, viewer), viewer.position().add(ahead(viewer.getYRot()).scale(5)));
            });
        }
    }

    /** Every sound one after another (3.5 s apart), each named in chat as it plays. */
    private static void sounds(ServerLevel sl, ServerPlayer viewer) {
        List<String> names = new ArrayList<>(ModSounds.ANGEL_OF_REDEMPTION.keySet());
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            int number = i + 1;
            Later.run(sl, i * 70, () -> {
                if (!viewer.isAlive() || viewer.level() != sl) return;
                tellGray(viewer, number + "/" + names.size() + "  " + name);
                soundFor(viewer, name, 1f, 1f);
            });
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("angelofredemptionfx")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("sound")
                        .then(Commands.argument("sound", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(ModSounds.ANGEL_OF_REDEMPTION.keySet(), builder))
                                .executes(ctx -> {
                                    String sound = StringArgumentType.getString(ctx, "sound");
                                    if (!ModSounds.ANGEL_OF_REDEMPTION.containsKey(sound)) {
                                        ctx.getSource().sendFailure(Component.literal("No sound called " + sound + "."));
                                        return 0;
                                    }
                                    soundFor(ctx.getSource().getPlayerOrException(), sound, 1f, 1f);
                                    return 1;
                                })))
                .then(Commands.argument("name", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(names(), builder))
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            ServerLevel sl = ctx.getSource().getLevel();
                            String name = StringArgumentType.getString(ctx, "name");
                            if (name.equals("all")) {
                                all(sl, player);
                                return 1;
                            }
                            if (name.equals("lineup")) {
                                lineup(sl, player);
                                return 1;
                            }
                            if (name.equals("particles")) {
                                particles(sl, player);
                                return 1;
                            }
                            if (name.equals("looks")) {
                                looks(sl, player);
                                return 1;
                            }
                            if (name.equals("sounds")) {
                                sounds(sl, player);
                                return 1;
                            }
                            if (!show(sl, player, name)) {
                                ctx.getSource().sendFailure(Component.literal("No display called " + name + ". There are: " + String.join(", ", names())));
                                return 0;
                            }
                            return 1;
                        })));
    }
}
