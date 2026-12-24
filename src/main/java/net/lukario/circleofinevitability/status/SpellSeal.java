package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.combat.CastContext;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.HeldActions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * SpellSeal: ONE ability of someone cannot be used for a while: one entry of one wheel, not the whole key (that is
 * KeySeal) and not all of them (AbilityLock, Silence). For players and Beyonder mobs, by what they cast before:
 *
 *   Casts.Cast last = Casts.last(target);            // what it cast last
 *   if (last != null) SpellSeal.seal(target, last, 1200);
 *   SpellSeal.ticksLeft(target, last)    SpellSeal.unsealAll(target)
 *
 * A player who tries it is told how long it takes, and pays nothing. An ability that has a key of its own is sealed
 * with KeySeal; a combo cannot be sealed (canSeal). Logging out does not help. Forgotten when the server stops.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SpellSeal {

    private record Sealed(Casts.Cast cast, long until) {}

    private static final Map<UUID, List<Sealed>> SEALED = new HashMap<>();

    static {
        // a wheel asks HeldActions right before it casts, with its entry's name in CastContext
        HeldActions.addRule(entity -> {
            if (SEALED.isEmpty() || !(entity instanceof ServerPlayer player)) return 0;
            Sealed sealed = find(player, CastContext.id(player));
            if (sealed == null) return 0;
            Spells.tell(player, Component.literal(sealed.cast.name() + " does not work any more (" + (left(player, sealed) + 19) / 20 + "s)."));
            Later.run(player.level(), 1, () -> HeldActions.clear(player));              // it is refused, not put off
            return 20;
        });
        MobCasting.addBlocker((mob, ability) -> !SEALED.isEmpty() && of(mob).stream().anyMatch(sealed -> isSame(sealed.cast, ability)));
    }

    private SpellSeal() {}

    // =========================
    // API
    // =========================

    /** Whether this kind of cast can be sealed at all: everything but a combo of two keys. */
    public static boolean canSeal(Casts.Cast cast) {
        return cast.combo() == null && (cast.entry() != null && cast.wheel() != null || cast.key() > 0);
    }

    /** It cannot cast this one for so many ticks. False if it cannot be sealed. */
    public static boolean seal(LivingEntity target, Casts.Cast cast, int ticks) {
        if (target.level().isClientSide() || ticks <= 0 || !canSeal(cast)) return false;
        if (target instanceof Player player && cast.entry() == null) {
            KeySeal.seal(player, cast.key(), ticks);
            return true;
        }
        List<Sealed> its = SEALED.computeIfAbsent(target.getUUID(), id -> new ArrayList<>());
        its.removeIf(old -> nameOf(old.cast).equals(nameOf(cast)));
        its.add(new Sealed(cast, target.level().getGameTime() + ticks));
        return true;
    }

    /** Ticks until it can cast this one again (0: it can). */
    public static int ticksLeft(LivingEntity entity, Casts.Cast cast) {
        if (entity instanceof Player player && cast.entry() == null) return KeySeal.ticksLeft(player, cast.key());
        for (Sealed sealed : of(entity)) if (nameOf(sealed.cast).equals(nameOf(cast))) return left(entity, sealed);
        return 0;
    }

    /** This one works again. */
    public static void unseal(LivingEntity target, Casts.Cast cast) {
        if (target instanceof Player player && cast.entry() == null) KeySeal.unseal(player, cast.key());
        else if (SEALED.containsKey(target.getUUID())) SEALED.get(target.getUUID()).removeIf(old -> nameOf(old.cast).equals(nameOf(cast)));
    }

    /** Every ability it has works again (sealed keys are KeySeal's). */
    public static void unsealAll(LivingEntity entity) {
        SEALED.remove(entity.getUUID());
    }

    // =========================
    // Internals
    // =========================

    /** As AbilityWheel names it in CastContext. */
    private static String nameOf(Casts.Cast cast) {
        return cast.entry() != null && cast.wheel() != null ? "wheel/" + cast.wheel().id() + "/" + cast.entry().key()
                : "key/" + cast.pathway() + "/" + cast.key() + "/" + cast.sneak();
    }

    private static boolean isSame(Casts.Cast cast, MobAbility ability) {
        if (!cast.pathway().equals(ability.pathway())) return false;
        if (cast.entry() != null) return cast.entry().key().equals(ability.entry());
        return ability.entry().isEmpty() && cast.key() == ability.key() && cast.sneak() == ability.sneak();
    }

    private static List<Sealed> of(LivingEntity entity) {
        List<Sealed> its = SEALED.get(entity.getUUID());
        if (its == null) return List.of();
        its.removeIf(sealed -> left(entity, sealed) <= 0);
        if (its.isEmpty()) SEALED.remove(entity.getUUID());
        return its;
    }

    private static Sealed find(LivingEntity entity, String name) {
        if (name.isEmpty()) return null;
        for (Sealed sealed : of(entity)) if (nameOf(sealed.cast).equals(name)) return sealed;
        return null;
    }

    private static int left(LivingEntity entity, Sealed sealed) {
        return (int) Math.max(0, sealed.until - entity.level().getGameTime());
    }

    @SubscribeEvent
    public static void onSpellSealServerStopped(ServerStoppedEvent event) {
        SEALED.clear();
    }
}
