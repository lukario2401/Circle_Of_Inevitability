package net.lukario.circleofinevitability.particles.fx;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * A command that shows what a Pathway looks like, before (or without) any of its abilities: its displays with their sounds, and every
 * single model of its {@link ModelShelf}. Game masters only.
 * <pre>
 * static final FxGallery GALLERY = FxGallery.named("doorpathwayfx").models(DoorModels.SHELF)
 *         .group("key1")
 *         .show("peephole", 60, s -&gt; DoorsFx.peephole(s.eyes(), s.spot().add(0, 1, 0), s.back(), 60, s.tag()))
 *         .group("key3")
 *         .show("slam", 40, s -&gt; DoorsFx.slam(s.eyes(), s.target(), ...));
 *
 * &#64;SubscribeEvent static void onRegisterDoorGallery(RegisterCommandsEvent event) { GALLERY.register(event); }
 *
 * /doorpathwayfx slam             one display (TAB lists the names)
 * /doorpathwayfx key1             a group of them, one after the other, named in the chat; "all" for all of them
 * /doorpathwayfx model star_key   a single model; or a shelf of models, a set, "all"
 * /doorpathwayfx stop             ends it, and takes away what still stands (the next display does so too)
 * </pre>
 * A display gets a {@link Scene}: who looks, the nearest creature within 32 blocks (or the viewer), and a spot six blocks ahead.
 */
public final class FxGallery {

    private static final int MODEL_ALONE = 200, MODEL_OF_MANY = 60;

    /** What a display is shown with. 'yaw' is the way the viewer looks, 'tag' a name of its own for whatever has to be taken away again. */
    public record Scene(ServerLevel level, ServerPlayer you, LivingEntity target, Vec3 spot, String tag, AtomicBoolean over) {
        public Eyes eyes() { return Eyes.all(level); }
        public float yaw() { return you.getYRot(); }
        /** Turned towards the viewer. */
        public float back() { return you.getYRot() + 180f; }
        /** 'forward' blocks further than the spot and 'right' blocks to its side, on the same height. */
        public Vec3 near(double forward, double right) {
            return spot.add(Spells.flatLook(you).scale(forward)).add(Spells.rightOf(you).scale(right));
        }
        /** ...unless the display has been stopped by then. */
        public void later(int ticks, Runnable action) {
            Later.run(level, ticks, () -> {
                if (!over.get()) action.run();
            });
        }

        /** Nothing more of it comes, and whatever carries its tag is gone. */
        private void end() {
            if (over.getAndSet(true)) return;
            eyes().clear(spot, tag);
            for (LivingEntity one : List.of(you, target)) eyes().clear(one, tag);
        }
    }

    /** One display, as it is shown. */
    @FunctionalInterface
    public interface Display {
        void play(Scene scene);
    }

    private record Case(String name, String group, int ticks, Display display) {}

    private final String command;
    private final Map<String, Case> cases = new LinkedHashMap<>();
    private final List<ModelShelf> shelves = new ArrayList<>();
    private String group = "";
    /** The last command of each player: a show that is still running notices and stops. */
    private final Map<UUID, Integer> shows = new HashMap<>();
    /** The last display of each player. */
    private final Map<UUID, Scene> scenes = new HashMap<>();

    private FxGallery(String command) {
        this.command = command;
    }

    /** The command's name, without the slash. */
    public static FxGallery named(String command) {
        return new FxGallery(command);
    }

    /** Its models, for "/command model ...". */
    public FxGallery models(ModelShelf shelf) {
        shelves.add(shelf);
        return this;
    }

    /** The displays that follow belong to this group. */
    public FxGallery group(String name) {
        group = name;
        return this;
    }

    /** A display: its name (one word), how long it takes until the next may start, and what it does. */
    public FxGallery show(String name, int ticks, Display display) {
        if (cases.put(name, new Case(name, group, ticks, display)) != null) throw new IllegalArgumentException("Two displays called " + name + " in /" + command);
        return this;
    }

    /** Every name after the command, besides "model". */
    public List<String> names() {
        List<String> names = new ArrayList<>(List.of("all", "stop"));
        cases.values().stream().map(Case::group).filter(g -> !g.isEmpty()).distinct().forEach(names::add);
        names.addAll(cases.keySet());
        return names;
    }

    /** Only the single displays. */
    public List<String> displays() {
        return List.copyOf(cases.keySet());
    }

    /** Every name after "model". */
    public List<String> modelNames() {
        List<String> names = new ArrayList<>(List.of("all"));
        for (ModelShelf shelf : shelves) {
            names.addAll(shelf.shelves());
            shelf.sets().forEach(set -> names.add(set.name()));
            shelf.all().forEach(entry -> names.add(entry.name()));
        }
        return names;
    }

    // =========================
    // Showing
    // =========================

    /** Plays one display for somebody, right now (also for game tests). False if there is none of that name. */
    public boolean play(ServerPlayer you, String name) {
        Case one = cases.get(name);
        if (one == null) return false;
        ServerLevel sl = you.level();
        Vec3 spot = Spells.groundAt(you, sl, you.position().add(Spells.flatLook(you).scale(6)));
        LivingEntity target = sl.getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(32), e -> e != you && e.isAlive()).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(you))).orElse(you);
        Scene scene = new Scene(sl, you, target, spot, command + "_" + name + "_" + UUID.randomUUID(), new AtomicBoolean());
        end(scenes.put(you.getUUID(), scene));
        one.display().play(scene);
        return true;
    }

    private static void end(Scene scene) {
        if (scene != null) scene.end();
    }

    private int show(ServerPlayer you, String name) {
        int mine = shows.merge(you.getUUID(), 1, Integer::sum);
        if (name.equals("stop")) {
            Eyes.all(you.level()).clear(you.position(), modelTag(you));
            end(scenes.remove(you.getUUID()));
            return 1;
        }
        if (cases.containsKey(name)) return play(you, name) ? 1 : 0;
        List<Case> found = cases.values().stream().filter(c -> name.equals("all") || c.group().equals(name)).toList();
        int at = 0;
        for (Case one : found) {
            later(you, mine, at, () -> {
                you.sendSystemMessage(Component.literal(one.name()));
                play(you, one.name());
            });
            at += one.ticks() + 10;
        }
        return found.size();
    }

    private void later(ServerPlayer you, int mine, int ticks, Runnable action) {
        ServerLevel sl = you.level();
        Later.run(sl, ticks, () -> {
            if (mine == shows.get(you.getUUID()) && !you.hasDisconnected() && you.level() == sl) action.run();
        });
    }

    private String modelTag(ServerPlayer you) {
        return command + you.getId();
    }

    /** One model or one set, on the ground ahead, as far off as its size asks for, going through its frames. */
    private void showModel(ServerPlayer you, List<ModelShelf.Part> parts, float scale, boolean still, int ticks) {
        Eyes eyes = Eyes.all(you.level());
        eyes.clear(you.position(), modelTag(you));
        float across = 0, back = 0, tall = 0, bottom = 0;
        for (ModelShelf.Part part : parts) {
            across = Math.max(across, part.entry().width() * scale);
            back = Math.max(back, part.entry().depth() * scale);
            tall = Math.max(tall, (part.entry().height() + Math.max(0, part.entry().bottom())) * scale);
            bottom = Math.min(bottom, part.entry().bottom() * scale);
        }
        boolean sideOn = back > 3 && back > 1.5f * across;                                          // long things show their side
        double far = 2 + Math.max(sideOn ? back : across, tall) + (sideOn ? across : back) / 2;
        double lift = -bottom + (Math.max(Math.max(across, back), tall) < 1.5f ? 1 : 0);
        Vec3 at = Spells.groundAt(you, you.level(), you.position().add(Spells.flatLook(you).scale(far))).add(0, lift, 0);
        for (ModelShelf.Part part : parts) {
            ModelFx fx = (still ? part.fx() : part.entry().fx().swings(8)).scale(scale).lifetime(ticks).fade(4, 4).tag(modelTag(you));
            eyes.at(fx, at, you.getYRot() + (sideOn ? 90 : 180));
        }
    }

    private int showModels(ServerPlayer you, String name) {
        int mine = shows.merge(you.getUUID(), 1, Integer::sum), at = 0, count = 0;
        for (ModelShelf shelf : shelves) {
            if (shelf.has(name)) {
                showModel(you, List.of(new ModelShelf.Part(shelf.entry(name), 0)), 1, false, MODEL_ALONE);
                return 1;
            }
            if (shelf.hasSet(name)) {
                ModelShelf.Together set = shelf.set(name);
                showModel(you, set.parts(), set.scale(), false, MODEL_ALONE);
                return 1;
            }
            for (ModelShelf.Entry entry : shelf.all()) {
                if (!name.equals("all") && !entry.shelf().equals(name)) continue;
                later(you, mine, at, () -> {
                    you.sendSystemMessage(Component.literal(entry.name()));
                    showModel(you, List.of(new ModelShelf.Part(entry, 0)), 1, false, MODEL_OF_MANY);
                });
                at += MODEL_OF_MANY + 5;
                count++;
            }
        }
        return count;
    }

    // =========================
    // The command
    // =========================

    @FunctionalInterface
    private interface Shower {
        int show(ServerPlayer you, String name);
    }

    private int run(CommandContext<CommandSourceStack> ctx, Shower shower) throws CommandSyntaxException {
        String name = StringArgumentType.getString(ctx, "name");
        int shown = shower.show(ctx.getSource().getPlayerOrException(), name);
        if (shown == 0) ctx.getSource().sendFailure(Component.literal("Nothing called " + name + " in /" + command + " (TAB lists the names)"));
        return shown;
    }

    /** Call it from a handler of RegisterCommandsEvent. */
    public void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(command)
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("model").then(Commands.argument("name", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(modelNames(), builder))
                        .executes(ctx -> run(ctx, this::showModels))))
                .then(Commands.argument("name", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(names(), builder))
                        .executes(ctx -> run(ctx, this::show))));
    }
}
