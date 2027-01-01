package net.lukario.circleofinevitability.item.spirit_forge;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.PathwayNames;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.Locale;

/**
 * /spiritforge, for operators:
 *
 *   /spiritforge give katana 5                        /spiritforge give spear 2 masterwork "Red Priest"      (the temper is of the weapon's Sequence)
 *   /spiritforge numbers                              how long a full bar of your own Sequence lasts with each weapon
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class SpiritForgeCommand {

    private SpiritForgeCommand() {}

    @SubscribeEvent
    public static void onRegisterSpiritForgeCommand(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("spiritforge")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("numbers").executes(SpiritForgeCommand::numbers))
                .then(Commands.literal("give")
                        .then(Commands.argument("type", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(WeaponType.values()).map(WeaponType::id), builder))
                                .then(Commands.argument("sequence", IntegerArgumentType.integer(0, 9))
                                        .executes(ctx -> give(ctx, "sound", null))
                                        .then(Commands.argument("quality", StringArgumentType.word())
                                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(Quality.values()).map(Quality::id), builder))
                                                .executes(ctx -> give(ctx, StringArgumentType.getString(ctx, "quality"), null))
                                                .then(Commands.argument("temper", StringArgumentType.string())
                                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                                                SequenceCommands.PATHWAYS.stream().map(name -> "\"" + name + "\""), builder))
                                                        .executes(ctx -> give(ctx, StringArgumentType.getString(ctx, "quality"),
                                                                StringArgumentType.getString(ctx, "temper")))))))));
    }

    private static int give(CommandContext<CommandSourceStack> ctx, String qualityId, @Nullable String temper) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        WeaponType type = WeaponType.byId(StringArgumentType.getString(ctx, "type"));
        if (type == null) return fails(ctx, "no_weapon", StringArgumentType.getString(ctx, "type"));
        Quality quality = Quality.byId(qualityId);
        if (!quality.id().equals(qualityId)) return fails(ctx, "no_quality", qualityId);
        int sequence = IntegerArgumentType.getInteger(ctx, "sequence");
        String pathway = temper == null ? null : PathwayNames.current(temper);
        if (pathway != null && !SequenceCommands.PATHWAYS.contains(pathway)) return fails(ctx, "no_pathway", temper);
        ItemStack stack = SpiritWeapons.make(type, sequence, quality, pathway == null ? null : new ForgedWeapon.Temper(pathway, sequence), Hilt.LEATHER,
                quality == Quality.MASTERWORK ? player.getGameProfile().name() : "");
        Component name = stack.getHoverName();
        if (!player.getInventory().add(stack)) player.drop(stack, false);
        ctx.getSource().sendSuccess(() -> Component.translatable("message.circle_of_inevitability.spirit_forge.given", name, sequence), true);
        return 1;
    }

    private static int fails(CommandContext<CommandSourceStack> ctx, String what, String given) {
        ctx.getSource().sendFailure(Component.translatable("message.circle_of_inevitability.spirit_forge." + what, given));
        return 0;
    }

    private static int numbers(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        int sequence = SoulCore.getSequence(ctx.getSource().getPlayerOrException());
        ctx.getSource().sendSuccess(() -> Component.translatable("message.circle_of_inevitability.spirit_forge.numbers", sequence,
                seconds(SpiritWeapons.secondsIdle(sequence))), false);
        for (WeaponType type : WeaponType.values())
            ctx.getSource().sendSuccess(() -> Component.translatable("message.circle_of_inevitability.spirit_forge.numbers_weapon",
                    Component.translatable("item.circle_of_inevitability." + type.itemId()), seconds(SpiritWeapons.secondsFighting(sequence, type))), false);
        return 1;
    }

    private static String seconds(float value) { return String.format(Locale.ROOT, "%.0f", value); }
}
