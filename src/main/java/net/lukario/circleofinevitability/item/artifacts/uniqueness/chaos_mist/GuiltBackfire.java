package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpirituality;
import net.lukario.circleofinevitability.combat.DamageFx;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.DoublePredicate;

/**
 * A guilty Beyonder's power turns on itself (part 4 of the Chaos Mist). When a Beyonder mob that is guilty toward a
 * Chaos Mist holder casts an ability (any cast through MobCasting: its own, a commanded one, a test cast), it may
 * backfire: chance BACKFIRE_CHANCE_PER_STACK (15%) per stack toward that holder, BACKFIRE_CHANCE_MAX (45%) at most, times
 * the holder's ChaosMist.power. The holder it is most guilty toward (of those who still hold the Mist) is the accuser.
 *
 * A backfire: the ability goes off as usual (it is paid for and waits its cooldown), but every hit it makes on anyone
 * else, while it runs and for BACKFIRE_WINDOW_TICKS (2 s) after (shots still in flight, a blast a moment later), does
 * not land there: it lands on the caster instead (BACKFIRE_DAMAGE_SCALE of it, as magic credited to the accuser), up
 * to BACKFIRE_MAX_HEALTH_SHARE (35%) of the caster's max health for the whole backfire. A backfire that turned no hit
 * (a buff, a summon, a blink) costs the caster BACKFIRE_FIZZLE_HEALTH_SHARE (8%) of its max health and
 * BACKFIRE_FIZZLE_SPIRITUALITY when the window closes. Either way it pays off BACKFIRE_SPENDS_STACKS of its guilt and
 * the accuser gets GRAY_PER_BACKFIRE Gray (times rate) and a line over the hotbar.
 *
 * Its melee blows inside the window turn too (its power is turned on it for that moment). A cast that refused (false
 * from cast()) costs nothing and turns nothing.
 *
 * Hooked into MobCasting by hookIntoCasting() (from ChaosMistWiring). Tests: ChaosMistGuiltGameTests.
 *
 *   GuiltBackfire.chance(mob)            // how likely its next cast is to backfire now (0 = it is not guilty enough)
 *   GuiltBackfire.backfiring(mob)        // true while a backfire is open on it
 *   GuiltBackfire.onBackfire((mob, accuser, ability) -> ...)   // when one starts (part 9's looks, or another power)
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class GuiltBackfire {
    private GuiltBackfire() {}

    /** Test seam: decides a roll of this chance (true = it backfires). */
    public static final class Hooks {
        private Hooks() {}

        public static DoublePredicate roll = chance -> chance > 0 && java.util.concurrent.ThreadLocalRandom.current().nextDouble() < chance;
    }

    /** A backfire that started. */
    @FunctionalInterface
    public interface Listener {
        void backfired(Mob mob, ServerPlayer accuser, MobAbility ability);
    }

    private static final java.util.List<Listener> LISTENERS = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Once, in ChaosMistWiring or a static block. */
    public static void onBackfire(Listener listener) {
        LISTENERS.add(listener);
    }

    /** One open backfire. until = Long.MAX_VALUE while the cast still runs. */
    private static final class Window {
        final UUID accuser;
        final String ability;
        final float cap;
        long until = Long.MAX_VALUE;
        float turned;
        int hits;

        Window(UUID accuser, String ability, float cap) {
            this.accuser = accuser;
            this.ability = ability;
            this.cap = cap;
        }
    }

    /** Open backfires by caster UUID (server thread only). */
    private static final Map<UUID, Window> OPEN = new HashMap<>();

    private static boolean hooked;

    /** The watcher MobCasting calls on every cast. */
    public static final MobCasting.CastWatcher WATCHER = new MobCasting.CastWatcher() {
        @Override
        public void before(Mob mob, MobAbility ability, LivingEntity target, ServerLevel sl) {
            maybeOpen(mob, ability, sl);
        }

        @Override
        public void after(Mob mob, MobAbility ability, LivingEntity target, ServerLevel sl, boolean wentOff) {
            afterCast(mob, ability, sl, wentOff);
        }
    };

    /** Puts the watcher on MobCasting. Safe to call more than once. */
    public static synchronized void hookIntoCasting() {
        if (hooked) return;
        hooked = true;
        MobCasting.addWatcher(WATCHER);
    }

    public static boolean hooked() {
        return hooked;
    }

    // =========================
    // Asking
    // =========================

    /** The holder this mob is most guilty toward, among those online in its world who still hold the Mist; null if none. */
    public static @Nullable ServerPlayer accuserOf(LivingEntity mob) {
        if (!(mob.level() instanceof ServerLevel sl)) return null;
        ServerPlayer best = null;
        int most = 0;
        for (UUID id : Guilt.accusers(mob)) {
            ServerPlayer p = sl.getServer().getPlayerList().getPlayer(id);
            if (p == null || p.level() != sl || !Accusation.holds(p)) continue;
            int s = Guilt.stacks(mob, id);
            if (s > most) {
                most = s;
                best = p;
            }
        }
        return best;
    }

    /** How likely this mob's next cast is to backfire now. */
    public static double chance(LivingEntity mob) {
        ServerPlayer accuser = accuserOf(mob);
        if (accuser == null) return 0;
        double c = Math.min(ChaosMistTuning.BACKFIRE_CHANCE_MAX, ChaosMistTuning.BACKFIRE_CHANCE_PER_STACK * Guilt.stacks(mob, accuser));
        return Math.max(0, c * Accusation.Hooks.power.applyAsDouble(accuser));
    }

    /** True while a backfire is open on this mob (its hits on others land on itself). */
    public static boolean backfiring(LivingEntity mob) {
        Window w = OPEN.get(mob.getUUID());
        return w != null && mob.level().getGameTime() <= w.until;
    }

    /** What the open backfire on this mob has turned onto it so far (0 when none is open). */
    public static float turned(LivingEntity mob) {
        Window w = OPEN.get(mob.getUUID());
        return w == null ? 0 : w.turned;
    }

    // =========================
    // A cast
    // =========================

    private static void maybeOpen(Mob mob, MobAbility ability, ServerLevel sl) {
        if (OPEN.containsKey(mob.getUUID())) return;               // a cast inside a backfiring cast: one backfire
        ServerPlayer accuser = accuserOf(mob);
        if (accuser == null) return;
        if (!Hooks.roll.test(chance(mob))) return;
        float cap = (float) (mob.getMaxHealth() * Math.max(0, ChaosMistTuning.BACKFIRE_MAX_HEALTH_SHARE));
        OPEN.put(mob.getUUID(), new Window(accuser.getUUID(), ability.name(), cap));
        sl.sendParticles(ParticleTypes.WITCH, mob.getX(), mob.getY() + mob.getBbHeight() * .7, mob.getZ(), 14, .35, .45, .35, .05);
        Spells.sound(sl, mob.position(), SoundEvents.ILLUSIONER_CAST_SPELL, .8f, .6f);
    }

    private static void afterCast(Mob mob, MobAbility ability, ServerLevel sl, boolean wentOff) {
        Window w = OPEN.get(mob.getUUID());
        if (w == null || w.until != Long.MAX_VALUE) return;        // not ours, or already closing
        if (!wentOff) {                                             // it refused: nothing went off, nothing to turn
            OPEN.remove(mob.getUUID());
            return;
        }
        int tail = Math.max(0, ChaosMistTuning.BACKFIRE_WINDOW_TICKS);
        w.until = sl.getGameTime() + tail;
        ServerPlayer accuser = sl.getServer().getPlayerList().getPlayer(w.accuser);
        Guilt.spend(mob, accuser, Math.max(0, ChaosMistTuning.BACKFIRE_SPENDS_STACKS));
        if (accuser != null) {
            Accusation.gray(accuser, ChaosMistTuning.GRAY_PER_BACKFIRE);
            accuser.sendOverlayMessage(Component.literal(mob.getDisplayName().getString() + "'s " + w.ability + " turns on it"));
            for (Listener listener : LISTENERS) listener.backfired(mob, accuser, ability);
        }
        UUID id = mob.getUUID();
        Later.run(sl, tail + 1, () -> close(sl, id));
    }

    /** The window ends: a backfire that turned nothing still costs the caster. */
    private static void close(ServerLevel sl, UUID id) {
        Window w = OPEN.remove(id);
        if (w == null) return;
        if (w.hits > 0) return;
        if (!(sl.getEntity(id) instanceof Mob mob) || !mob.isAlive()) return;
        float hurt = (float) (mob.getMaxHealth() * Math.max(0, ChaosMistTuning.BACKFIRE_FIZZLE_HEALTH_SHARE));
        ServerPlayer accuser = sl.getServer().getPlayerList().getPlayer(w.accuser);
        if (hurt > 0) {
            if (accuser != null) DamageFx.credit(accuser, mob);
            mob.invulnerableTime = 0;
            mob.hurtServer(sl, sl.damageSources().magic(), hurt);
        }
        if (ChaosMistTuning.BACKFIRE_FIZZLE_SPIRITUALITY > 0)
            MobSpirituality.set(mob, Math.max(0, MobSpirituality.get(mob) - ChaosMistTuning.BACKFIRE_FIZZLE_SPIRITUALITY));
        sl.sendParticles(ParticleTypes.SMOKE, mob.getX(), mob.getY() + mob.getBbHeight() * .5, mob.getZ(), 12, .3, .4, .3, .02);
    }

    // =========================
    // Events
    // =========================

    /** A backfiring caster's hit on anyone else lands on the caster instead. First of all, before any ward. */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onChaosMistBackfireAttack(LivingAttackEvent event) {
        if (OPEN.isEmpty() || event.getAmount() <= 0) return false;
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl)) return false;
        if (!(event.getSource().getEntity() instanceof Mob caster) || caster == victim) return false;
        Window w = OPEN.get(caster.getUUID());
        if (w == null || sl.getGameTime() > w.until || caster.level() != sl) return false;

        w.hits++;
        float dealt = (float) Math.min(event.getAmount() * ChaosMistTuning.BACKFIRE_DAMAGE_SCALE, Math.max(0, w.cap - w.turned));
        if (dealt > 0 && caster.isAlive()) {
            w.turned += dealt;
            ServerPlayer accuser = sl.getServer().getPlayerList().getPlayer(w.accuser);
            if (accuser != null) DamageFx.credit(accuser, caster);
            caster.invulnerableTime = 0;
            caster.hurtServer(sl, sl.damageSources().magic(), dealt);
        }
        sl.sendParticles(ParticleTypes.WHITE_ASH, victim.getX(), victim.getY() + victim.getBbHeight() * .5, victim.getZ(), 6, .2, .3, .2, .01);
        sl.sendParticles(ParticleTypes.CRIT, caster.getX(), caster.getY() + caster.getBbHeight() * .5, caster.getZ(), 6, .2, .3, .2, .1);
        return true;
    }

    @SubscribeEvent
    public static void onChaosMistBackfireLevelUnload(LevelEvent.Unload event) {
        OPEN.clear();
    }
}
