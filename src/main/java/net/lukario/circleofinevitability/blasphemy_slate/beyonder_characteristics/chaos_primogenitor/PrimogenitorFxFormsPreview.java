package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorFxPreview.Show;
import net.lukario.circleofinevitability.combat.Later;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;
import java.util.List;

/**
 * /chaosprimogenitorfxforms: the five Mythical Forms of the Chaos Primogenitor Pathway, worn by you, without being one of them. Only the look: your
 * own body stays as small as it is. Game masters only. Look at them in third person (F5) or with a second player; walk and fly while you wear them.
 *
 *   /chaosprimogenitorfxforms all        every display one after another, each named in chat (about a minute and a half)
 *   /chaosprimogenitorfxforms form_1     just that one (TAB lists the names): it comes, lives, and lets you go
 *
 * To add one, add a Show to SHOWS. The same list is filmed without the game by tools/model_gen/chaos_primogenitor/scenes.py.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class PrimogenitorFxFormsPreview {

    private PrimogenitorFxFormsPreview() {}

    /** How long a form is worn. The Primogenitor longer: it turns over at 200. */
    private static final int WORN = 200, SLEEPS = 300, GOES = 60;

    static final List<Show> SHOWS = List.of(
            new Show("forms", "form_4", WORN + GOES, (sl, you, t) -> wears(sl, you, 4, WORN)),
            new Show("forms", "form_3", WORN + GOES, (sl, you, t) -> wears(sl, you, 3, WORN)),
            new Show("forms", "form_2", WORN + GOES, (sl, you, t) -> wears(sl, you, 2, WORN)),
            new Show("forms", "form_1", WORN + GOES + 40, (sl, you, t) -> wears(sl, you, 1, WORN)),
            new Show("forms", "form_0", SLEEPS + GOES, (sl, you, t) -> wears(sl, you, 0, SLEEPS)),
            new Show("forms", "seed_falls", 130, (sl, you, t) -> {
                wears(sl, you, 3, 110);
                Later.times(sl, 64, 16, 3, i -> PrimogenitorFxForms.seedFalls(you, t, sl));
            }));

    private static void wears(ServerLevel sl, ServerPlayer you, int shape, int ticks) {
        PrimogenitorFxForms.becomes(you, sl, shape);
        Later.repeat(sl, 1, ticks, t -> {
            if (you.level() != sl || !you.isAlive()) return false;
            PrimogenitorFxForms.form(you, sl, shape, t + 1);
            return true;
        }, () -> PrimogenitorFxForms.formEnds(you, sl, shape));
    }

    /** The nearest mob within 24 blocks, or you. */
    private static LivingEntity target(ServerPlayer you, ServerLevel sl) {
        return sl.getEntitiesOfClass(Mob.class, you.getBoundingBox().inflate(24), Mob::isAlive).stream().min(Comparator.comparingDouble(one -> one.distanceToSqr(you))).map(one -> (LivingEntity) one).orElse(you);
    }

    private static int run(ServerPlayer you, String name) {
        if (!(you.level() instanceof ServerLevel sl)) return 0;
        List<Show> chosen = SHOWS.stream().filter(show -> name.equals("all") || show.name().equals(name)).toList();
        if (chosen.isEmpty()) {
            you.sendSystemMessage(Component.literal("There is no display called " + name + "."));
            return 0;
        }
        int at = 0;
        for (Show show : chosen) {
            Later.run(sl, at, () -> {
                if (you.level() != sl || !you.isAlive()) return;
                you.sendSystemMessage(Component.literal(show.name()));
                show.play().play(sl, you, target(you, sl));
            });
            at += show.ticks() + 10;
        }
        return chosen.size();
    }

    @SubscribeEvent
    public static void onPrimogenitorFxFormsPreviewCommand(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("chaosprimogenitorfxforms").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("name", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(java.util.stream.Stream.concat(java.util.stream.Stream.of("all"), SHOWS.stream().map(Show::name)), builder))
                        .executes(context -> run(context.getSource().getPlayerOrException(), StringArgumentType.getString(context, "name")))));
    }
}
