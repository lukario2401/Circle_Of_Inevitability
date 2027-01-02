package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Shot;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.network.CForgedSwingPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The shurikens' two throws. Left click: three, one after another. Right click: three at once, one ahead and one to either side.
 * A set holds SIZE; once it is empty a new one is ready after RELOAD_TICKS. Every shuriken that lands is a strike of the weapon, so
 * spirit damage, temper and cost work as for any other blow. The numbers are here.
 */
public final class Shurikens {
    public static final int SIZE = 9, VOLLEY = 3;
    /** Between the three of a left click: 0.2 seconds. */
    public static final int GAP_TICKS = 4;
    /** 3 seconds. */
    public static final int RELOAD_TICKS = 60;
    /** From one click until the next throws. */
    public static final int BURST_LOCK = 14, SPREAD_LOCK = 10;
    /** Degrees the two side ones of a right click turn away. */
    public static final double SPREAD_DEGREES = 12;
    public static final double RANGE = 24, SPEED = 1.8, WIDTH = .35;

    // it lies flat in the air and turns about its middle: a roll while it flies ("spin" would tumble it over), over by the time it sticks in a wall
    private static final ModelFx STAR = ModelFx.of("spirit_forge/shuriken_flight").pivot(8, 8, 8).scale(.6f)
            .during(0, (int) Math.ceil(RANGE / SPEED), ModelFx.pose().roll(40 * (int) Math.ceil(RANGE / SPEED)));
    private static final Shot SHOT = Shot.of(STAR).speed(SPEED).range(RANGE).width(WIDTH).stick(30);

    /** The game time from which their next click throws again. */
    private static final Map<UUID, Long> NEXT = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);

    private Shurikens() {}

    /** What is left in this set; a new one is full. Fills it when its reload is over. */
    public static int left(ItemStack stack, long now) {
        Quiver quiver = stack.get(ModDataComponents.QUIVER.get());
        if (quiver == null) return SIZE;
        return quiver.left() <= 0 && now >= quiver.readyAt() ? SIZE : quiver.left();
    }

    /** From the item's tick: an empty set that has waited long enough is full again. */
    static void reloads(ServerPlayer player, ItemStack stack) {
        Quiver quiver = stack.get(ModDataComponents.QUIVER.get());
        if (quiver == null || quiver.left() > 0 || player.level().getGameTime() < quiver.readyAt()) return;
        stack.remove(ModDataComponents.QUIVER.get());
        Spells.sound(player.level(), player.position(), SoundEvents.ARMOR_EQUIP_IRON.value(), .8f, 1.6f);
        player.sendOverlayMessage(Component.translatable("message.circle_of_inevitability.shuriken.ready", SIZE).withStyle(ChatFormatting.AQUA));
    }

    /** Takes one from the set and says how many are left, or starts the reload. */
    private static void take(ServerPlayer player, ItemStack stack) {
        if (player.isCreative()) return;
        int left = left(stack, player.level().getGameTime()) - 1;
        if (left > 0) {
            stack.set(ModDataComponents.QUIVER.get(), new Quiver(left, 0));
            player.sendOverlayMessage(Component.translatable("message.circle_of_inevitability.shuriken.left", left, SIZE).withStyle(ChatFormatting.GRAY));
            return;
        }
        stack.set(ModDataComponents.QUIVER.get(), new Quiver(0, player.level().getGameTime() + RELOAD_TICKS));
        player.getCooldowns().addCooldown(stack, RELOAD_TICKS);
        player.sendOverlayMessage(Component.translatable("message.circle_of_inevitability.shuriken.reloading").withStyle(ChatFormatting.YELLOW));
    }

    /** The shurikens in the main hand, ready to be thrown now, or null. */
    private static ItemStack ready(ServerPlayer player) {
        ItemStack stack = SpiritWeapons.held(player);
        ForgedWeapon weapon = SpiritWeapons.of(stack);
        if (weapon == null || weapon.type() != WeaponType.SHURIKEN || !player.isAlive() || player.isSpectator() || SignatureMoves.busy(player)) return null;
        long now = player.level().getGameTime();
        return now >= NEXT.getOrDefault(player.getUUID(), 0L) && left(stack, now) > 0 ? stack : null;
    }

    /** Left click: three, one after another. */
    public static void burst(ServerPlayer player) {
        ItemStack stack = ready(player);
        if (stack == null) return;
        NEXT.put(player.getUUID(), player.level().getGameTime() + BURST_LOCK);
        next(player, player.level(), stack, 0);
    }

    private static void next(ServerPlayer player, ServerLevel level, ItemStack stack, int thrown) {
        // put away, dead, gone, or the set ran out: the rest is not thrown
        if (!player.isAlive() || player.level() != level || SpiritWeapons.held(player) != stack || left(stack, level.getGameTime()) <= 0) return;
        shows(player, level, stack);
        fly(player, level, stack, player.getLookAngle());
        take(player, stack);
        if (thrown + 1 < VOLLEY) Later.run(level, GAP_TICKS, () -> next(player, level, stack, thrown + 1));
    }

    /** Right click: three at once. */
    public static void spread(ServerPlayer player) {
        ItemStack stack = ready(player);
        if (stack == null) return;
        ServerLevel level = player.level();
        long now = level.getGameTime();
        NEXT.put(player.getUUID(), now + SPREAD_LOCK);
        shows(player, level, stack);
        int count = player.isCreative() ? VOLLEY : Math.min(VOLLEY, left(stack, now));
        Vec3 look = player.getLookAngle();
        Vec3 up = player.getUpVector(1);
        double[] angles = {0, -SPREAD_DEGREES, SPREAD_DEGREES};
        for (int i = 0; i < count; i++) {
            // turned about the player's own up, so the three stay side by side however far up or down they look
            double a = Math.toRadians(angles[i]);
            fly(player, level, stack, look.scale(Math.cos(a)).add(up.cross(look).scale(Math.sin(a))));
            take(player, stack);
        }
    }

    private static void shows(ServerPlayer player, ServerLevel level, ItemStack stack) {
        ForgedWeapon weapon = SpiritWeapons.of(stack);
        PacketHandler.sendToTrackingAndSelf(new CForgedSwingPacket(player.getId(), WeaponType.SHURIKEN.ordinal(), 0), player);
        SpiritForgeSounds.swing(level, player, WeaponType.SHURIKEN, 0, weapon.awake());
        ChainTrails.play(level, player, WeaponType.SHURIKEN, 0, weapon, weapon.awake(), 0);
    }

    // ---- the signature move: Ring of Stars

    /** Ticks after the cast at which the two rings leave, and how many stars each has. */
    public static final int RING_AT = 4, SECOND_RING_AT = 9, RING_STARS = 12;
    public static final float RING_SHARE = .9f;

    /** Two rings of stars all around, the second turned between the first. Each ring hits everybody once. The set is not touched. */
    static boolean ring(SignatureMoves.Cast cast, int tick) {
        if (tick == RING_AT || tick == SECOND_RING_AT) {
            ServerPlayer player = cast.player;
            ForgedWeapon weapon = SpiritWeapons.of(player.getMainHandItem());
            Set<LivingEntity> struck = new HashSet<>();
            double turn = tick == RING_AT ? 0 : Math.PI / RING_STARS;
            Vec3 ahead = Spells.flatLook(player), right = Spells.rightOf(player);
            for (int i = 0; i < RING_STARS; i++) {
                double a = turn + Math.PI * 2 * i / RING_STARS;
                Vec3 way = ahead.scale(Math.cos(a)).add(right.scale(Math.sin(a)));
                Vec3 from = player.position().add(0, 1.1, 0).add(way.scale(.5));
                SHOT.model(tinted(weapon))
                        .onHit((target, at) -> {
                            if (struck.add(target) && cast.strike(target, RING_SHARE)) SpiritForgeSounds.hit(cast.level, target, WeaponType.SHURIKEN, SpiritWeapons.awake(player.getMainHandItem()), false);
                        })
                        .fire(player, cast.level, from, way);
            }
            SpiritForgeSounds.swing(cast.level, player, WeaponType.SHURIKEN, 0, weapon.awake());
        }
        return tick < SECOND_RING_AT;
    }

    private static ModelFx tinted(ForgedWeapon weapon) {
        return STAR.color(0xFF000000 | SpiritForgeLook.vein(weapon.sequence()) | (weapon.awake() ? 0 : 0x808080));
    }

    private static void fly(ServerPlayer player, ServerLevel level, ItemStack stack, Vec3 direction) {
        ForgedWeapon weapon = SpiritWeapons.of(stack);
        Vec3 from = player.getEyePosition().add(0, -.18, 0).add(direction.scale(.5));
        SHOT.model(tinted(weapon))
                .onHit((target, at) -> {
                    if (player.isRemoved() || !player.isAlive() || !SpiritWeapons.strike(player, target, stack, 1)) return;
                    ChainTrails.impact(level, player, target, WeaponType.SHURIKEN, 0, weapon, SpiritWeapons.awake(stack));
                    SpiritForgeSounds.hit(level, target, WeaponType.SHURIKEN, SpiritWeapons.awake(stack), false);
                })
                .fire(player, level, from, direction);
    }
}
