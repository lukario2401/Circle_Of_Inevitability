package net.lukario.circleofinevitability.client.mixin;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorPermissions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.FilteredText;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

/** A name that cannot be written turns into stars on a sign: DoorPermissions.written(). Runs on the server, as the sign is finished. */
@Mixin(SignBlockEntity.class)
abstract class WrittenNamesMixin {
    @ModifyVariable(method = "updateSignText", at = @At("HEAD"), argsOnly = true, require = 0)
    private List<FilteredText> coi$stars(List<FilteredText> lines, Player player) {
        if (!(player instanceof ServerPlayer writer)) return lines;
        return lines.stream().map(line -> {
            String now = DoorPermissions.written(line.raw(), writer, writer.level().getServer());
            return now.equals(line.raw()) ? line : FilteredText.passThrough(now);
        }).toList();
    }
}
