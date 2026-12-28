package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * /patriarchfx: the models of the Patriarch Pathway in front of you, before any of its abilities exist. Game masters only.
 *
 *   /patriarchfx coin          just that one, for ten seconds (TAB lists the names)
 *   /patriarchfx street        every model of a shelf one after another, named in chat: street, stage, grove, ends, heart, forms
 *   /patriarchfx all           all of them
 *
 * What an actor wears (role_...) goes on the nearest mob within 12 blocks, or on you when there is none (F5 to see it).
 * Everything else stands on the ground ahead, as far off as its size asks for.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class PatriarchFxPreview {

    private static final String TAG = "patriarchfx";
    private static final int LIFE = 200, STEP = 8, ONE_OF_MANY = 60;
    private static final float PLAYER_SCALE = 0.9375f;

    /** Laid over a model for a moment while it is shown: the Patriarch's closed eyes open. Asking for the eyes shows both. */
    private static final Map<String, String> OVERLAYS = Map.of("form_patriarch", "patriarch_eyes");

    private PatriarchFxPreview() {}

    /** Through its frames and back again, as long as it stays. */
    private static ModelFx moving(PatriarchModels.Entry entry, int ticks) {
        ModelFx fx = entry.fx().lifetime(ticks).fade(4, 4).tag(TAG);
        int last = entry.frames() - 1;
        for (int k = 1; last > 0 && k * STEP <= ticks; k++) {
            int at = k % (2 * last);
            fx = fx.key(k * STEP, ModelFx.pose().frame(at <= last ? at : 2 * last - at));
        }
        return fx;
    }

    private static void play(ServerLevel sl, ServerPlayer you, PatriarchModels.Entry entry, int ticks) {
        for (Map.Entry<String, String> over : OVERLAYS.entrySet()) {
            if (over.getValue().equals(entry.name())) entry = PatriarchModels.entry(over.getKey());
        }
        LivingEntity target = nearest(you);
        ParticleShapes.clearModels(sl, you.position(), TAG + you.getId());
        ParticleShapes.clearModels(sl, target, TAG);
        if (entry.name().startsWith("role_")) {
            ModelFx fx = moving(entry, ticks).scale(PLAYER_SCALE);
            if (entry.name().endsWith("_head")) ParticleShapes.modelOnHead(sl, fx, target, 0, 0f, 0f, 0f);
            else ParticleShapes.modelOnTurning(sl, fx, target, Vec3.ZERO, 0f, 0f, 0f);
            return;
        }
        boolean sideOn = entry.depth() > 3 && entry.depth() > 1.5f * entry.width();      // long things show their side
        float across = sideOn ? entry.depth() : entry.width(), back = sideOn ? entry.width() : entry.depth();
        double far = 2 + Math.max(across, entry.height()) + back / 2;
        double lift = Math.max(0, -entry.bottom()) + (Math.max(across, entry.height()) < 1.5f ? 1 : 0);
        Vec3 at = Spells.groundAt(you, sl, you.position().add(Spells.flatLook(you).scale(far))).add(0, lift, 0);
        float yaw = you.getYRot() + (sideOn ? 90 : 180);                                  // its front towards you
        ParticleShapes.model(sl, moving(entry, ticks).tag(TAG + you.getId()), at, yaw, 0f, 0f);
        String over = OVERLAYS.get(entry.name());
        if (over != null && PatriarchModels.entry(over) != null) {             // half way through: a slit, wide, a slit
            ModelFx eyes = PatriarchModels.of(over).glow().delay(ticks / 2).lifetime(Math.min(40, ticks / 2)).fade(4, 4).tag(TAG + you.getId())
                    .key(8, ModelFx.pose().frame(1)).key(28, ModelFx.pose().frame(1)).key(36, ModelFx.pose().frame(0));
            ParticleShapes.model(sl, eyes, at, yaw, 0f, 0f);
        }
    }

    private static LivingEntity nearest(ServerPlayer you) {
        return you.level().getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(12), one -> one != you && one.isAlive())
                .stream().min(Comparator.comparingDouble(you::distanceToSqr)).orElse(you);
    }

    private static List<String> names() {
        List<String> names = new ArrayList<>(List.of("all"));
        PatriarchModels.all().stream().map(PatriarchModels.Entry::shelf).distinct().forEach(names::add);
        PatriarchModels.all().forEach(entry -> names.add(entry.name()));
        return names;
    }

    /** All of them, a shelf, or the one of that name. */
    private static List<PatriarchModels.Entry> called(String name) {
        PatriarchModels.Entry one = PatriarchModels.entry(name);
        if (one != null) return List.of(one);
        return PatriarchModels.all().stream().filter(entry -> name.equals("all") || entry.shelf().equals(name)).toList();
    }

    private static void oneByOne(ServerLevel sl, ServerPlayer you, List<PatriarchModels.Entry> entries) {
        int at = 0;
        for (PatriarchModels.Entry entry : entries) {
            Later.run(sl, at, () -> {
                if (you.hasDisconnected() || you.level() != sl) return;
                you.sendSystemMessage(Component.literal(entry.name()));
                play(sl, you, entry, ONE_OF_MANY);
            });
            at += ONE_OF_MANY + 5;
        }
    }

    @SubscribeEvent
    public static void onRegisterPatriarchFx(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("patriarchfx")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("name", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(names(), builder))
                        .executes(ctx -> {
                            ServerPlayer you = ctx.getSource().getPlayerOrException();
                            ServerLevel sl = ctx.getSource().getLevel();
                            String name = StringArgumentType.getString(ctx, "name");
                            List<PatriarchModels.Entry> entries = called(name);
                            if (entries.isEmpty()) {
                                ctx.getSource().sendFailure(Component.literal("No Patriarch model called " + name + " (TAB lists them)"));
                                return 0;
                            }
                            if (entries.size() == 1) play(sl, you, entries.getFirst(), LIFE);
                            else oneByOne(sl, you, entries);
                            return entries.size();
                        })));
    }
}
