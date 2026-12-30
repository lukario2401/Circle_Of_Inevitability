package net.lukario.circleofinevitability.structure;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The rule of the Catacombs: a candle has to burn in your hand. Without one, after a few seconds, a CatacombShade comes. Now and then a draught
 * makes the flame shiver: stand still or crouch until it is calm, or it goes out.
 *
 * Where the rule holds is marked in the structure files: a marker entity tagged coi_zone.candle, with coi_size.N (blocks to each side) and
 * coi_height.N (up and down). In tools/structure_gen/catacombs.py every cell has one, so a single room placed with /place has the rule too.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class CandleDark {

    static final String ZONE = "coi_zone.candle", SIZE = "coi_size.", HEIGHT = "coi_height.";
    /** The largest zone a single marker may have. */
    private static final double LARGEST = 16;

    /** Ticks without a light before the shade comes, and how far away it rises. */
    static final int GRACE = 80;
    private static final double RISES = 15;
    /** Ticks between two draughts (at least, and up to so many more), how long one lasts, and when moving begins to matter. */
    private static final int CALM = 700, CALM_MORE = 900, DRAUGHT = 60, WARNING = 15;
    /** So many ticks of walking in a draught put the flame out. */
    private static final int WALKED = 6;
    private static final int LIGHT = 13;

    private static final class State {
        boolean inside, warned;
        int dark, calm = CALM, draught, walked;
        Vec3 last = Vec3.ZERO;
        @Nullable CatacombShade shade;
        @Nullable BlockPos light;
        @Nullable ServerLevel lightLevel;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private CandleDark() {}

    /** Whether the rule holds there. */
    public static boolean ruled(ServerLevel level, Vec3 at) {
        for (Marker zone : level.getEntitiesOfClass(Marker.class, net.minecraft.world.phys.AABB.ofSize(at, LARGEST * 2, LARGEST * 2, LARGEST * 2), m -> m.entityTags().contains(ZONE))) {
            double size = number(zone, SIZE, 6), height = number(zone, HEIGHT, 5);
            if (Math.abs(at.x - zone.getX()) <= size && Math.abs(at.z - zone.getZ()) <= size && Math.abs(at.y - zone.getY()) <= height) return true;
        }
        return false;
    }

    private static double number(Marker zone, String tag, double usual) {
        for (String each : zone.entityTags()) if (each.startsWith(tag)) return Double.parseDouble(each.substring(tag.length()));
        return usual;
    }

    static boolean wet(ServerPlayer player) {
        return player.isUnderWater() || player.level().isRainingAt(BlockPos.containing(player.getEyePosition()));
    }

    /** The shade that hunts this player now, or null. */
    static @Nullable CatacombShade shadeOf(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        return s == null ? null : s.shade;
    }

    @SubscribeEvent
    public static void onCandlePlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player)) return;
        ServerLevel level = player.level();
        ItemStack candle = CandleItem.burning(player);
        if (candle != null && wet(player)) {
            CandleItem.putOut(player, candle);
            candle = null;
        }
        State s = STATES.computeIfAbsent(player.getUUID(), id -> new State());
        moveLight(player, s, candle != null && player.isAlive());
        if (player.tickCount % 10 == 0) {
            boolean inside = player.isAlive() && !player.isSpectator() && ruled(level, player.position());
            if (inside && !s.inside && !s.warned) {
                s.warned = true;
                tell(player, candle == null ? "enter_dark" : "enter");
            }
            s.inside = inside;
        }
        Vec3 now = player.position();
        boolean walks = now.subtract(s.last).horizontalDistanceSqr() > .02 * .02 && !player.isShiftKeyDown();
        s.last = now;
        if (!s.inside) {
            s.dark = s.draught = 0;
            dismiss(s);
        } else if (candle == null) {
            s.draught = 0;
            if (++s.dark == GRACE / 4) tell(player, "dark");
            if (s.dark >= GRACE && (s.shade == null || s.shade.isRemoved())) {
                s.shade = CatacombShade.rise(level, player, RISES);
                tell(player, "hunted");
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_NEARBY_CLOSEST, SoundSource.HOSTILE, 1.4f, .6f);
            }
        } else {
            if (s.shade != null) {
                dismiss(s);
                tell(player, "safe");
            }
            s.dark = 0;
            draught(player, level, candle, s, walks);
        }
    }

    private static void draught(ServerPlayer player, ServerLevel level, ItemStack candle, State s, boolean walks) {
        if (s.draught == 0) {
            if (--s.calm > 0) return;
            s.calm = CALM + player.getRandom().nextInt(CALM_MORE);
            s.draught = DRAUGHT + WARNING;
            s.walked = 0;
            tell(player, "draught");
            level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.AMBIENT, .8f, .5f);
            return;
        }
        s.draught--;
        if (s.draught % 5 == 0) level.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getEyeY() - .3, player.getZ(), 2, .25, .1, .25, .01);
        if (s.draught < DRAUGHT && walks && ++s.walked >= WALKED) {
            s.draught = 0;
            CandleItem.putOut(player, candle);
            tell(player, "blown_out");
        } else if (s.draught == 0) {
            tell(player, "calm");
        }
    }

    private static void tell(ServerPlayer player, String what) {
        player.sendOverlayMessage(Component.translatable("message.circle_of_inevitability.candle." + what));
    }

    private static void dismiss(State s) {
        if (s.shade != null) s.shade.leave();
        s.shade = null;
    }

    // =========================
    // The light it gives: an invisible light block that goes where they go
    // =========================

    private static void moveLight(ServerPlayer player, State s, boolean on) {
        ServerLevel level = player.level();
        BlockPos at = on ? BlockPos.containing(player.getEyePosition()) : null;
        if (s.light != null && (!s.light.equals(at) || s.lightLevel != level)) {
            // it stays where it is while the head is in something else than air, unless it is left behind
            if (at != null && s.lightLevel == level && !level.getBlockState(at).isAir() && s.light.closerThan(at, 3)) return;
            removeLight(s);
        }
        if (at != null && s.light == null && level.getBlockState(at).isAir()) {
            level.setBlock(at, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, LIGHT), 2);
            s.light = at;
            s.lightLevel = level;
        }
    }

    private static void removeLight(State s) {
        if (s.light != null && s.lightLevel != null && s.lightLevel.getBlockState(s.light).is(Blocks.LIGHT)) s.lightLevel.setBlock(s.light, Blocks.AIR.defaultBlockState(), 2);
        s.light = null;
        s.lightLevel = null;
    }

    private static void forget(State s) {
        if (s == null) return;
        dismiss(s);
        removeLight(s);
    }

    @SubscribeEvent
    public static void onCandlePlayerLeaves(PlayerEvent.PlayerLoggedOutEvent event) {
        forget(STATES.remove(event.getEntity().getUUID()));
    }

    /** Before the worlds are saved, so that no light is left behind. */
    @SubscribeEvent
    public static void onCandleServerStopping(ServerStoppingEvent event) {
        STATES.values().forEach(CandleDark::forget);
        STATES.clear();
    }
}
