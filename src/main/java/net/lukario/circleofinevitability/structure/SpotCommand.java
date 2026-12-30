package net.lukario.circleofinevitability.structure;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** For building a structure in the game: /structurespot ROLE [chance] puts a sleeping marker at your feet, /structurespot clear takes the near ones away. */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class SpotCommand {

    private SpotCommand() {}

    @SubscribeEvent
    public static void onSpotCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("structurespot").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("clear").executes(c -> clear(c.getSource())))
                .then(Commands.argument("role", StringArgumentType.word()).suggests((c, builder) -> SharedSuggestionProvider.suggest(Spots.names(), builder))
                        .executes(c -> put(c.getSource(), StringArgumentType.getString(c, "role"), 100))
                        .then(Commands.argument("chance", IntegerArgumentType.integer(1, 100))
                                .executes(c -> put(c.getSource(), StringArgumentType.getString(c, "role"), IntegerArgumentType.getInteger(c, "chance"))))));
    }

    private static int put(CommandSourceStack source, String role, int chance) {
        ServerLevel level = source.getLevel();
        Marker marker = EntityTypes.MARKER.create(level, EntitySpawnReason.COMMAND);
        if (marker == null) return 0;
        Vec3 at = Vec3.atBottomCenterOf(net.minecraft.core.BlockPos.containing(source.getPosition()));
        marker.snapTo(at.x, at.y, at.z, source.getRotation().y, 0);
        marker.addTag(Spots.TAG + role + (chance < 100 ? ":" + chance + "%" : ""));
        marker.addTag(Spots.ASLEEP + marker.getStringUUID());
        level.addFreshEntity(marker);
        source.sendSuccess(() -> Component.translatable("message.circle_of_inevitability.structure_spot.put", role, chance), false);
        return 1;
    }

    private static int clear(CommandSourceStack source) {
        int gone = 0;
        for (Marker marker : source.getLevel().getEntitiesOfClass(Marker.class, net.minecraft.world.phys.AABB.ofSize(source.getPosition(), 10, 10, 10), Spots::asleep)) {
            marker.discard();
            gone++;
        }
        int count = gone;
        source.sendSuccess(() -> Component.translatable("message.circle_of_inevitability.structure_spot.cleared", count), false);
        return gone;
    }

    /** Somebody who builds sees where the sleeping ones are. */
    @SubscribeEvent
    public static void onSpotShown(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || !player.isCreative() || player.tickCount % 20 != 0) return;
        for (Marker marker : player.level().getEntitiesOfClass(Marker.class, player.getBoundingBox().inflate(16), Spots::asleep))
            player.level().sendParticles(player, ParticleTypes.END_ROD, false, true, marker.getX(), marker.getY() + .6, marker.getZ(), 4, .1, .3, .1, 0);
    }
}
