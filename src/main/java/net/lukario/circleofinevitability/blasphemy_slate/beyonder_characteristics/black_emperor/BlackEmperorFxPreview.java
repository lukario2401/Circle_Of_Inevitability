package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * /blackemperorfx: the models of the new Black Emperor Pathway in front of you, before any of its abilities exist. Game masters only.
 *
 *   /blackemperorfx throne        just that one, for ten seconds (TAB lists the names)
 *   /blackemperorfx duke_tyrant   a whole form out of its parts: duke, prince, emperor, each also _tyrant, _throne, _jailer; shadow
 *   /blackemperorfx mentor        every model of a shelf one after another, named in chat: signs, lawyer, barbarian, briber, baron,
 *                                 mentor, earl, entropy, emperor, forms
 *   /blackemperorfx all           all of them (about twelve minutes), then the whole forms
 *   /blackemperorfx stop          ends a long show, and takes away what stands there
 *
 * Where a shelf and a whole form have the same name (emperor), the form is shown: /blackemperorfx shelf_emperor plays the shelf.
 * They stand on the ground ahead, as far off as their size asks for.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class BlackEmperorFxPreview {

    private static final String TAG = "blackemperorfx", SHELF = "shelf_";
    private static final int LIFE = 200, STEP = 8, ONE_OF_MANY = 60;

    /** The last command of each player, so that a show that is still running notices and stops. */
    private static final Map<UUID, Integer> SHOWS = new HashMap<>();

    private BlackEmperorFxPreview() {}

    /** Through its frames and back again, as long as it stays. */
    private static ModelFx moving(BlackEmperorModels.Entry entry, int ticks, int first) {
        ModelFx fx = entry.fx().lifetime(ticks).fade(4, 4).key(0, ModelFx.pose().frame(first));
        int last = entry.frames() - 1;
        for (int k = 1; last > 0 && k * STEP <= ticks; k++) {
            int at = (first + k) % (2 * last);
            fx = fx.key(k * STEP, ModelFx.pose().frame(at <= last ? at : 2 * last - at));
        }
        return fx;
    }

    /** A part of a whole form: raised fists strike in turn, its body breathes, a robe sways, everything else keeps still. */
    private static ModelFx living(BlackEmperorModels.Part part, int ticks) {
        String name = part.entry().name();
        boolean fist = name.startsWith("duke_arm_") && part.frame() == BlackEmperorModels.ARM_RAISED;
        boolean sways = part.frame() == 0 && (name.equals("form_duke") || name.equals("duke_tail") || name.startsWith("robe_"));
        ModelFx fx = part.fx().lifetime(ticks).fade(4, 4);
        if (sways) for (int k = 1; k * 20 <= ticks; k++) fx = fx.key(k * 20, ModelFx.pose().frame(k % 2));
        if (fist) {
            int turn = 24 + 10 * (name.charAt(name.length() - 1) - '1');
            for (int at = turn; at + 16 <= ticks; at += 90) {
                fx = fx.key(at, ModelFx.pose().frame(BlackEmperorModels.ARM_RAISED)).key(at + 4, ModelFx.pose().frame(BlackEmperorModels.ARM_STRIKES))
                        .key(at + 8, ModelFx.pose().frame(BlackEmperorModels.ARM_STRIKES)).key(at + 16, ModelFx.pose().frame(BlackEmperorModels.ARM_RAISED));
            }
        }
        return fx;
    }

    private static String tag(ServerPlayer you) {
        return TAG + you.getId();
    }

    private static Vec3 ahead(ServerLevel sl, ServerPlayer you, double far, double lift) {
        return Spells.groundAt(you, sl, you.position().add(Spells.flatLook(you).scale(far))).add(0, lift, 0);
    }

    private static void play(ServerLevel sl, ServerPlayer you, BlackEmperorModels.Entry entry, int ticks) {
        ParticleShapes.clearModels(sl, you.position(), tag(you));
        boolean sideOn = entry.depth() > 3 && entry.depth() > 1.5f * entry.width();      // long things show their side
        float across = sideOn ? entry.depth() : entry.width(), back = sideOn ? entry.width() : entry.depth();
        double far = 2 + Math.max(across, entry.height()) + back / 2;
        double lift = Math.max(0, -entry.bottom()) + (Math.max(across, entry.height()) < 1.5f ? 1 : 0);
        float yaw = you.getYRot() + (sideOn ? 90 : 180);                                  // its front towards you
        ParticleShapes.model(sl, moving(entry, ticks, 0).tag(tag(you)), ahead(sl, you, far, lift), yaw, 0f, 0f);
    }

    private static void play(ServerLevel sl, ServerPlayer you, BlackEmperorModels.Together set, int ticks) {
        ParticleShapes.clearModels(sl, you.position(), tag(you));
        float tall = 0;
        for (BlackEmperorModels.Part part : set.parts()) tall = Math.max(tall, part.entry().bottom() + part.entry().height());
        Vec3 at = ahead(sl, you, 2 + 1.2 * tall * set.scale(), 0);
        for (BlackEmperorModels.Part part : set.parts()) {
            ParticleShapes.model(sl, living(part, ticks).scale(set.scale()).tag(tag(you)), at, you.getYRot() + 180, 0f, 0f);
        }
    }

    /** What a name stands for, in the order it is shown: models (Entry) and whole forms (Together). */
    static List<Record> called(String name) {
        List<Record> found = new ArrayList<>();
        BlackEmperorModels.Together set = BlackEmperorModels.together(name);
        BlackEmperorModels.Entry one = BlackEmperorModels.entry(name);
        if (one != null) found.add(one);
        else if (set != null) found.add(set);
        else {
            String shelf = name.startsWith(SHELF) ? name.substring(SHELF.length()) : name;
            for (BlackEmperorModels.Entry entry : BlackEmperorModels.all()) if (name.equals("all") || entry.shelf().equals(shelf)) found.add(entry);
            if (name.equals("all")) found.addAll(BlackEmperorModels.sets());
        }
        return found;
    }

    static List<String> names() {
        List<String> names = new ArrayList<>(List.of("all", "stop"));
        BlackEmperorModels.all().stream().map(BlackEmperorModels.Entry::shelf).distinct()
                .map(shelf -> BlackEmperorModels.together(shelf) == null ? shelf : SHELF + shelf).forEach(names::add);
        BlackEmperorModels.sets().forEach(set -> names.add(set.name()));
        BlackEmperorModels.all().forEach(entry -> names.add(entry.name()));
        return names;
    }

    private static void show(ServerLevel sl, ServerPlayer you, Record what, int ticks) {
        switch (what) {
            case BlackEmperorModels.Entry entry -> play(sl, you, entry, ticks);
            case BlackEmperorModels.Together set -> play(sl, you, set, ticks);
            default -> { }
        }
    }

    private static String nameOf(Record what) {
        return what instanceof BlackEmperorModels.Together set ? set.name() : ((BlackEmperorModels.Entry) what).name();
    }

    private static void oneByOne(ServerLevel sl, ServerPlayer you, List<Record> all) {
        int mine = SHOWS.get(you.getUUID()), at = 0;
        for (Record what : all) {
            Later.run(sl, at, () -> {
                if (mine != SHOWS.get(you.getUUID()) || you.hasDisconnected() || you.level() != sl) return;
                you.sendSystemMessage(Component.literal(nameOf(what)));
                show(sl, you, what, ONE_OF_MANY);
            });
            at += ONE_OF_MANY + 5;
        }
    }

    @SubscribeEvent
    public static void onRegisterBlackEmperorFx(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("blackemperorfx")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("name", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(names(), builder))
                        .executes(ctx -> {
                            ServerPlayer you = ctx.getSource().getPlayerOrException();
                            ServerLevel sl = ctx.getSource().getLevel();
                            String name = StringArgumentType.getString(ctx, "name");
                            SHOWS.merge(you.getUUID(), 1, Integer::sum);
                            if (name.equals("stop")) {
                                ParticleShapes.clearModels(sl, you.position(), tag(you));
                                return 1;
                            }
                            List<Record> found = called(name);
                            if (found.isEmpty()) {
                                ctx.getSource().sendFailure(Component.literal("No Black Emperor model called " + name + " (TAB lists them)"));
                                return 0;
                            }
                            if (found.size() == 1) show(sl, you, found.getFirst(), LIFE);
                            else oneByOne(sl, you, found);
                            return found.size();
                        })));
    }
}
