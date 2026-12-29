package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A web of pain: a hit on any one of a group is split evenly over everyone still in it, made bigger (or smaller) on
 * the way. The other half of DamageLink.share (there each of the others takes a part ON TOP of the hit; here the hit
 * itself is cut up, so one blow on the weakest is felt by the strongest too). The Chaos Mist's Weave the Vortex.
 *
 *   DamageWeb.Web web = DamageWeb.weave(enemies, 1.2f, 400, player);   // 20 s; a hit of 10 on one of 4: each takes 3
 *   DamageWeb.of(entity)                    // the web it is in now, or null
 *   DamageWeb.isWoven(entity)
 *   web.members(sl)                         // everyone still in it, alive, in this dimension
 *   web.remove(entity) / web.end()          // one out (the rest stay woven) / the whole web gone
 *   web.onEnd(() -> ...)                    // runs once when the web ends, however it ends (time, end(), all dead)
 *   DamageWeb.addSpreadListener((victim, web, hit, share, receivers) -> ...)   // each split: its look, a counter
 *
 * How a hit is split. The amount is what the struck one would really lose (after its armour, at LOW priority, so other
 * changes to the hit come first). total = amount x scale; each of the N live members takes total / N: the struck one
 * through the hit itself, the others as magic damage from 'credit' (they get the kill) or from nobody. A web of one
 * still scales the hit.
 *
 * Damage passed on by the web is never split again, so it cannot bounce round forever; damage a DamageLink passes on
 * into a member is split as any other hit. CertainDamage (the "this exact amount, no more, no less" damage) and /kill
 * are never split. A web ends when its time is up, when end() is called, or when none of it is alive; a member that dies leaves
 * it. Not saved: gone after a server restart. An entity joining a new web leaves its old one.
 *
 * The guide with examples: docs/SPELL_KIT.md (DamageWeb).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DamageWeb {

    /** Told each time a hit on 'victim' was split: its 'share' landed on each of 'receivers' (the victim not among them). */
    @FunctionalInterface
    public interface SpreadListener {
        void spread(LivingEntity victim, Web web, float hit, float share, List<LivingEntity> receivers);
    }

    /** One web: who is in it, how much bigger a split hit gets, until when, and who gets the kills. */
    public static final class Web {
        private final Set<UUID> members = new LinkedHashSet<>();
        private final float scale;
        private final long expires;
        private final @Nullable UUID credit;
        private final List<Runnable> onEnd = new ArrayList<>();
        private boolean over;

        private Web(float scale, long expires, @Nullable UUID credit) {
            this.scale = scale;
            this.expires = expires;
            this.credit = credit;
        }

        /** How much a split hit grows in all (1.2 = the shares add up to 20% more than the hit). */
        public float scale() {
            return scale;
        }

        /** The game time it runs out at. */
        public long expires() {
            return expires;
        }

        /** The one who gets the kills from passed-on damage, or null. */
        public @Nullable UUID credit() {
            return credit;
        }

        /** The UUIDs still in it, alive or not loaded. */
        public Set<UUID> ids() {
            return java.util.Collections.unmodifiableSet(members);
        }

        /** True if this entity is in it (and it is not over). */
        public boolean has(Entity entity) {
            return !over && members.contains(entity.getUUID());
        }

        /** Everyone still in it, alive, in this dimension, in the order they were woven. */
        public List<LivingEntity> members(ServerLevel sl) {
            List<LivingEntity> alive = new ArrayList<>();
            if (over) return alive;
            for (UUID id : members)
                if (sl.getEntity(id) instanceof LivingEntity living && living.isAlive() && !living.isRemoved()) alive.add(living);
            return alive;
        }

        /** Ticks left (0 when over). */
        public int ticksLeft(ServerLevel sl) {
            return over ? 0 : (int) Math.max(0, expires - sl.getGameTime());
        }

        /** True once it ended (time, end(), or nobody of it left alive here). Ends it then, if it had not yet. */
        public boolean over(ServerLevel sl) {
            if (over) return true;
            if (sl.getGameTime() >= expires || members(sl).isEmpty()) end();
            return over;
        }

        /** True once it ended, without looking at the world. */
        public boolean ended() {
            return over;
        }

        /** Takes one out; the rest stay woven. The last one out ends it. */
        public void remove(Entity entity) {
            if (over) return;
            if (members.remove(entity.getUUID())) WEBS.remove(entity.getUUID(), this);
            if (members.isEmpty()) end();
        }

        /** Ends it at once: every member is free, the onEnd actions run (once). */
        public void end() {
            if (over) return;
            over = true;
            for (UUID id : members) WEBS.remove(id, this);
            OPEN.remove(this);
            for (Runnable action : onEnd) {
                try {
                    action.run();
                } catch (Exception e) {
                    CircleOfInevitability.LOGGER.error("A damage web's end action failed", e);
                }
            }
            onEnd.clear();
        }

        /** Runs 'action' once when it ends, however it ends. At once if it is already over. */
        public Web onEnd(Runnable action) {
            if (over) action.run();
            else onEnd.add(action);
            return this;
        }
    }

    private static final Map<UUID, Web> WEBS = new HashMap<>();                // each member -> its web
    private static final List<Web> OPEN = new CopyOnWriteArrayList<>();         // every web not over, for the sweep
    private static final List<SpreadListener> LISTENERS = new CopyOnWriteArrayList<>();
    private static int passing;                                                // > 0 while WE deal passed-on damage

    private DamageWeb() {}

    // =========================
    // Making and asking
    // =========================

    /**
     * Ties 'group' into one web for 'ticks' ticks: from now on a hit on any of them is split over all of them, the
     * shares adding up to 'scale' x the hit. 'credit' gets the kills (null: nobody). Members that were in another web
     * leave it. Returns the web, or null when nobody could be woven (empty group, no time, client side).
     */
    public static @Nullable Web weave(Collection<? extends LivingEntity> group, float scale, int ticks, @Nullable LivingEntity credit) {
        if (group.isEmpty() || ticks <= 0) return null;
        Web web = null;
        for (LivingEntity member : group) {
            if (!(member.level() instanceof ServerLevel sl) || !member.isAlive()) continue;
            if (web == null) web = new Web(Math.max(0f, scale), sl.getGameTime() + ticks, credit == null ? null : credit.getUUID());
            Web old = WEBS.get(member.getUUID());
            if (old != null) old.remove(member);
            web.members.add(member.getUUID());
            WEBS.put(member.getUUID(), web);
        }
        if (web != null) OPEN.add(web);
        return web;
    }

    /** The web this entity is in now, or null. */
    public static @Nullable Web of(LivingEntity entity) {
        Web web = WEBS.get(entity.getUUID());
        if (web == null) return null;
        if (entity.level() instanceof ServerLevel sl && web.over(sl)) return null;
        return web.ended() ? null : web;
    }

    public static boolean isWoven(LivingEntity entity) {
        return of(entity) != null;
    }

    /** True while the web is passing a share of a split hit (in a hurt event: this hit came from the web). */
    public static boolean isPassing() {
        return passing > 0;
    }

    /** Runs each time a hit is split (after the shares are dealt): a look, a counter, a hunger cost. */
    public static void addSpreadListener(SpreadListener listener) {
        LISTENERS.add(listener);
    }

    /** What each of 'members' members takes when one of them is hit for 'amount' under 'scale'. For tooltips and tests. */
    public static float shareOf(float amount, float scale, int members) {
        return members <= 0 ? 0f : amount * scale / members;
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent(priority = Priority.LOW)
    public static void onDamageWebDamage(LivingDamageEvent event) {
        if (passing > 0) return;                                      // a share we pass on is never split again
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl)) return;
        if (event.getSource().is(net.lukario.circleofinevitability.combat.CertainDamage.TYPE)) return;
        if (event.getSource().is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)) return;   // /kill means this one only
        Web web = of(victim);
        if (web == null) return;
        float amount = event.getAmount();
        if (amount <= 0f || !Float.isFinite(amount)) return;

        List<LivingEntity> all = web.members(sl);
        if (!all.contains(victim)) all.add(victim);
        float share = shareOf(amount, web.scale(), all.size());
        event.setAmount(share);

        List<LivingEntity> others = new ArrayList<>(all);
        others.remove(victim);
        if (!others.isEmpty()) {
            Player credit = web.credit() == null ? null : sl.getPlayerByUUID(web.credit());
            DamageSource source = credit == null ? sl.damageSources().magic() : sl.damageSources().indirectMagic(credit, credit);
            passing++;
            try {
                for (LivingEntity other : others) {
                    other.invulnerableTime = 0;                       // it lands together with other hits: never swallowed
                    other.hurtServer(sl, source, share);
                }
            } finally {
                passing--;
            }
        }
        for (SpreadListener listener : LISTENERS) {
            try {
                listener.spread(victim, web, amount, share, others);
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("A damage web listener failed", e);
            }
        }
    }

    /** Once a second: webs whose time is up (or whose members are all gone) end, so their onEnd runs on time. */
    @SubscribeEvent
    public static void onDamageWebLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level() instanceof ServerLevel sl) || OPEN.isEmpty() || sl.getGameTime() % 10 != 0) return;
        for (Web web : OPEN) {
            if (web.ended()) {
                OPEN.remove(web);
                continue;
            }
            if (sl.getGameTime() >= web.expires()) web.end();
            else {
                // only the level that holds a member may call it empty
                boolean anyHere = false, anyAlive = false;
                for (UUID id : web.members) {
                    Entity e = sl.getEntity(id);
                    if (e == null) continue;
                    anyHere = true;
                    if (e.isAlive() && !e.isRemoved()) anyAlive = true;
                }
                if (anyHere && !anyAlive) web.end();
            }
        }
    }

    // LOWEST: a death that a ward cancels never reaches here, so the saved one stays woven
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onDamageWebDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide()) return;
        Web web = WEBS.get(dead.getUUID());
        if (web != null) web.remove(dead);
    }

    @SubscribeEvent
    public static void onDamageWebLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Web web = WEBS.get(event.getEntity().getUUID());
        if (web != null) web.remove(event.getEntity());
    }
}
