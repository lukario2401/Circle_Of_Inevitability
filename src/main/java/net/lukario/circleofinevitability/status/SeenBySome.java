package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * SeenBySome: a creature that is there for some players and for nobody else. A wandering spirit, a ghost only its murderer sees, a guide only the
 * lost one follows. For everybody else it has no body, no name and no sound, no ability picks it, and their blows and shots go through it.
 *
 *   SeenBySome.kind("my_pathway_ghost", 40, player -> isMedium(player), (eyes, ghost) -> MyFx.ghost(eyes, ghost, 44));       // once, in a static block
 *           // 40: how often its look is drawn again (ticks); let the look last a little longer. eyes: exactly those who see it now
 *   SeenBySome.make(mob, "my_pathway_ghost");           // a mob you have just spawned: its own body is hidden, the look is yours
 *   SeenBySome.sees(player, mob)        // true for whatever is no such creature
 *   SeenBySome.is(mob)      SeenBySome.seers(mob, 48)
 *
 * Creatures do not care who sees it: keep them away with a target rule of your own if they should. Saved with the mob.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = EventBusSubscriber.Bus.FORGE)
public final class SeenBySome {

    /** How far away it is drawn. */
    public static double RANGE = 64;
    private static final String TAG = "circle_of_inevitability_seen_by_some";

    @FunctionalInterface public interface Look { void show(Eyes eyes, LivingEntity one); }

    private record Kind(int every, Predicate<ServerPlayer> sees, Look look) {}

    private static final Map<String, Kind> KINDS = new HashMap<>();

    static { Spells.addUnchoosableCheck((chooser, target) -> chooser != null && !sees(chooser, target)); }

    private SeenBySome() {}

    public static void kind(String id, int every, Predicate<ServerPlayer> sees, Look look) { KINDS.put(id, new Kind(Math.max(1, every), sees, look)); }

    public static void make(Mob mob, String kind) {
        mob.getPersistentData().putString(TAG, kind);
        mob.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0, false, false));
        mob.setSilent(true);
    }

    private static @Nullable Kind of(@Nullable Entity one) { return one == null || KINDS.isEmpty() ? null : KINDS.get(one.getPersistentData().getStringOr(TAG, "")); }

    public static boolean is(@Nullable Entity one) { return of(one) != null; }

    /** Can this player see it? True for every ordinary creature. */
    public static boolean sees(Entity viewer, Entity one) {
        Kind kind = of(one);
        return kind == null || viewer instanceof ServerPlayer player && kind.sees.test(player);
    }

    /** Every player within so many blocks who sees it. */
    public static List<ServerPlayer> seers(LivingEntity one, double radius) {
        List<ServerPlayer> all = new ArrayList<>();
        Kind kind = of(one);
        if (kind != null && one.level() instanceof ServerLevel sl) for (ServerPlayer player : sl.players()) if (player.distanceTo(one) < radius && kind.sees.test(player)) all.add(player);
        return all;
    }

    @SubscribeEvent
    public static void onSeenBySomeTick(LivingEvent.LivingTickEvent event) {
        LivingEntity one = event.getEntity();
        if (one instanceof Player || !(one.level() instanceof ServerLevel sl) || !(of(one) instanceof Kind kind) || one.tickCount % kind.every != 1 % kind.every) return;
        List<ServerPlayer> seers = seers(one, RANGE);
        if (!seers.isEmpty()) kind.look.show(Eyes.only(sl, seers), one);
    }

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onSeenBySomeAttacked(LivingAttackEvent event) {
        return event.getSource().getEntity() instanceof ServerPlayer player && player != event.getEntity() && !sees(player, event.getEntity());
    }
}
