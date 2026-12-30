package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Unspoken: the next ability somebody uses comes to nothing. It is paid for, and nothing happens. For a finger laid on a sentence before it is said, a
 * law struck out before it is read, a spell that fizzles. For players (every entry of every ability wheel that costs something) and Beyonder mobs:
 *
 *   Unspoken.next(target, 1, 200)                                    // the next one within 10 seconds
 *   Unspoken.next(target, 2, 200, 2, (who, ability) -> ...)          // the next two, each costs double, and this runs each time
 *   Unspoken.known(target, 600)                                      // for 30 seconds nothing works that they have used within the last minute
 *   Unspoken.left(target)      Unspoken.end(target)
 *
 * A new one takes the place of the old one. What one gets for free (ending something that is on) is never lost. Not saved.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = EventBusSubscriber.Bus.FORGE)
public final class Unspoken {

    /** How far back 'known' looks. */
    public static final int SEEN = 1200;

    private static final class Finger {
        int left;
        final long until;
        final float price;
        final BiConsumer<LivingEntity, String> then;

        Finger(int left, long until, float price, BiConsumer<LivingEntity, String> then) {
            this.left = left;
            this.until = until;
            this.price = price;
            this.then = then;
        }
    }

    private static final Map<UUID, Finger> NEXT = new HashMap<>();
    private static final Map<UUID, Long> KNOWN = new HashMap<>();
    /** What each of them has used, and when last. */
    private static final Map<UUID, Map<String, Long>> USED = new HashMap<>();

    static {
        AbilityWheel.addTwist((player, sl, wheel, wanted) -> {
            Finger finger = comesToNothing(player, wanted.name());
            if (finger == null) return wanted;
            if (finger.price > 1) Spells.takeSpirituality(player, wanted.costFor(player, finger.price - 1));
            player.sendOverlayMessage(Component.literal(wanted.name() + ": it is not there any more."));
            return null;
        });
        MobCasting.addFizzle((mob, ability, target, sl) -> comesToNothing(mob, ability.name()) != null);
        Casts.addAnyCasterListener((caster, sl, cast) -> USED.computeIfAbsent(caster.getUUID(), id -> new HashMap<>()).put(cast.name(), sl.getServer().overworld().getGameTime()));
    }

    private Unspoken() {}

    /** Called once by the mod, so that the hooks above are there. */
    public static void init() {}

    public static void next(LivingEntity target, int count, int ticks) { next(target, count, ticks, 1, (who, ability) -> {}); }

    public static void next(LivingEntity target, int count, int ticks, float price, BiConsumer<LivingEntity, String> then) { NEXT.put(target.getUUID(), new Finger(count, now(target) + ticks, price, then)); }

    public static void known(LivingEntity target, int ticks) { KNOWN.merge(target.getUUID(), now(target) + ticks, Math::max); }

    public static int left(LivingEntity target) { return NEXT.get(target.getUUID()) instanceof Finger finger && finger.until > now(target) ? finger.left : 0; }

    public static void end(LivingEntity target) {
        NEXT.remove(target.getUUID());
        KNOWN.remove(target.getUUID());
    }

    private static long now(LivingEntity who) { return who.level().getServer().overworld().getGameTime(); }

    private static Finger comesToNothing(LivingEntity who, String ability) {
        if (NEXT.isEmpty() && KNOWN.isEmpty()) return null;
        long now = now(who);
        Finger finger = NEXT.get(who.getUUID());
        if (finger != null && finger.until <= now) NEXT.remove(who.getUUID());
        else if (finger != null) {
            if (--finger.left <= 0) NEXT.remove(who.getUUID());
            USED.computeIfAbsent(who.getUUID(), id -> new HashMap<>()).put(ability, now);
            finger.then.accept(who, ability);
            return finger;
        }
        Long known = KNOWN.get(who.getUUID());
        if (known == null) return null;
        if (known <= now) {
            KNOWN.remove(who.getUUID());
            return null;
        }
        Long used = USED.getOrDefault(who.getUUID(), Map.of()).get(ability);
        return used != null && now - used < SEEN ? new Finger(0, known, 1, null) : null;
    }

    @SubscribeEvent
    public static void onUnspokenDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        UUID who = event.getEntity().getUUID();
        NEXT.remove(who);
        KNOWN.remove(who);
        if (!(event.getEntity() instanceof ServerPlayer)) USED.remove(who);
    }

    @SubscribeEvent
    public static void onUnspokenStopped(ServerStoppedEvent event) {
        NEXT.clear();
        KNOWN.clear();
        USED.clear();
    }
}
