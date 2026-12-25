package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCommand;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingUseTotemEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * OneWay: for some, for a while, nothing can be undone. Whatever a rule here holds does not heal, is not cleansed or
 * purified, gets no new absorption hearts, is not rewound and does not come back from death, whoever tries and whatever they try it with.
 *
 *   OneWay.addRule(new OneWay.Rule() {                          // once, in a static block or a setUp
 *       public boolean holds(LivingEntity entity) { return isInMyField(entity); }
 *       public void refused(LivingEntity entity) { MyFx.no(entity); }        // its look, once a second at most
 *   });
 *   OneWay.holds(entity)                  // is it held now
 *   if (OneWay.stops(entity, by)) return; // in a power of your own that turns something back: refused here
 *   OneWay.moved(entity, health)          // this much health came to it from others: nothing was undone (Healing.transfer)
 *
 * Two layers. What asks first is refused and costs nothing: Forge's heal event, a totem, Rot.purify, a harmful effect taken off.
 * What does not ask (health set back by a rewind, a second life of some Pathway) is caught afterwards: every tick
 * nobody's health or absorption is higher than it was, their Rot is not lower, no harmful effect is gone before its time,
 * and whoever cheated death dies in the next tick, wherever they are by then.
 *
 * A place somebody is put back to is only stopped where the power asks 'stops' itself. Endless effects may be taken
 * off (gear that puts them on takes them off too), fire goes out, and creative players and spectators are never held.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class OneWay {

    public interface Rule {
        /** Asked often, for the dying too: keep it cheap. */
        boolean holds(LivingEntity entity);

        /** Whether it gives way to this one's power to turn 'entity' back (two powers of the same rank). */
        default boolean yields(LivingEntity entity, LivingEntity to) { return false; }

        /** Something would have been undone and was not. Once a second for one entity at most. */
        default void refused(LivingEntity entity) {}
    }

    /** A new body settles first (its Beyonder health is given on its first tick). */
    private static final int SETTLES = 5;
    private static final int REFUSED_EVERY = 20;
    /** It was held so few ticks ago: a save that carried it out of reach does not help. */
    private static final int JUST_HELD = 2;

    private static final List<Rule> RULES = new ArrayList<>();
    private static final Map<UUID, Mark> MARKS = new HashMap<>();
    private static final Map<UUID, Long> REFUSED = new HashMap<>(), PARDONED = new HashMap<>();
    private static final List<Cheat> CHEATS = new ArrayList<>();
    private static boolean finishing;

    /** Someone who should be dead, and whose blow it was. */
    private record Cheat(LivingEntity who, @Nullable Entity by) {}

    static {
        Rot.addPurifyRule((target, purifier) -> !stops(target, purifier));
    }

    private OneWay() {}

    // =========================
    // API
    // =========================

    public static void addRule(Rule rule) {
        RULES.add(rule);
    }

    public static boolean holds(@Nullable LivingEntity entity) {
        if (RULES.isEmpty() || entity == null || entity.level().isClientSide() || entity.isSpectator()
                || entity instanceof Player player && player.getAbilities().instabuild) return false;
        for (Rule rule : RULES) if (rule.holds(entity)) return true;
        return false;
    }

    /** Someone ('by', if known) tries to turn this one back: true, and it is seen, if that is not to be. */
    public static boolean stops(LivingEntity entity, @Nullable LivingEntity by) {
        if (!holds(entity)) return false;
        for (Rule rule : RULES) {
            if (!rule.holds(entity) || by != null && rule.yields(entity, by)) continue;
            refuse(entity);
            return true;
        }
        MARKS.remove(entity.getUUID());                         // given way to: how it is after this is how it is
        PARDONED.put(entity.getUUID(), entity.level().getGameTime());
        return false;
    }

    /**
     * So much health has just come to it from somebody else: it moved, nothing was undone, and it stays. For
     * Healing.transfer, which is how a power moves health; call that instead.
     */
    static void moved(LivingEntity entity, float health) {
        Mark mark = MARKS.get(entity.getUUID());
        if (mark != null && mark.who == entity) mark.health += health;
    }

    /** For status/Decree: what is banned for whoever is held, without any Decree. */
    public static boolean bans(LivingEntity entity, Decree.Rule rule) {
        return (rule == Decree.Rule.RESURRECTION || rule == Decree.Rule.HEALING) && holds(entity) && !isPardoned(entity);
    }

    /** One look at whether anything about it was undone since the last. Runs every tick by itself; for tests. */
    public static void check(LivingEntity entity) {
        if (!holds(entity) || !entity.isAlive()) {
            MARKS.remove(entity.getUUID());
            return;
        }
        Mark mark = MARKS.get(entity.getUUID());
        if (mark == null || mark.who != entity) MARKS.put(entity.getUUID(), new Mark(entity));
        else if (mark.keep()) refuse(entity);
    }

    private static void refuse(LivingEntity entity) {
        long now = entity.level().getGameTime();
        Long last = REFUSED.get(entity.getUUID());
        if (last != null && now >= last && now - last < REFUSED_EVERY) return;
        REFUSED.put(entity.getUUID(), now);
        for (Rule rule : RULES) if (rule.holds(entity)) rule.refused(entity);
    }

    private static boolean isPardoned(LivingEntity entity) {
        Long at = PARDONED.get(entity.getUUID());
        return at != null && at == entity.level().getGameTime();
    }

    // =========================
    // What it was a moment ago
    // =========================

    private static final class Mark {
        final LivingEntity who;
        float health, absorption, rot;
        /** The harmful effects on it, and how long each still had. */
        Map<Holder<MobEffect>, MobEffectInstance> harmful = new HashMap<>();
        long at;

        Mark(LivingEntity who) {
            this.who = who;
            health = who.getHealth();
            absorption = who.getAbsorptionAmount();
            rot = Rot.of(who);
            note();
        }

        /** Puts back whatever went the wrong way. True if anything had. */
        boolean keep() {
            boolean undone = false;
            if (who.getHealth() > health + 0.01f) {
                who.setHealth(health);
                undone = true;
            }
            if (who.getAbsorptionAmount() > absorption + 0.01f) {
                who.setAbsorptionAmount(absorption);
                undone = true;
            }
            if (Rot.of(who) < rot - 0.01f) {
                Rot.addExactly(who, null, rot - Rot.of(who));
                undone = true;
            }
            for (var effect : harmful.entrySet()) {
                if (effect.getValue().getDuration() <= SETTLES || who.hasEffect(effect.getKey())) continue;
                who.addEffect(new MobEffectInstance(effect.getValue()));
                undone = true;
            }
            health = who.getHealth();
            absorption = who.getAbsorptionAmount();
            rot = Rot.of(who);
            note();
            return undone;
        }

        private void note() {
            at = who.level().getGameTime();
            harmful.clear();
            for (MobEffectInstance effect : Spells.harmfulEffects(who))
                if (!effect.isInfiniteDuration()) harmful.put(effect.getEffect(), new MobEffectInstance(effect));
        }
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onOneWayTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (RULES.isEmpty() || entity.level().isClientSide() || entity.tickCount < SETTLES) return;
        check(entity);
    }

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onOneWayHeal(LivingHealEvent event) {
        if (!holds(event.getEntity())) return false;
        if (event.getEntity().getHealth() < event.getEntity().getMaxHealth()) refuse(event.getEntity());
        return true;
    }

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onOneWayEffectRemoved(MobEffectEvent.Remove event) {
        MobEffectInstance effect = event.getEffectInstance();
        if (effect == null || effect.isInfiniteDuration() || effect.getEffect().value().isBeneficial() || !holds(event.getEntity())) return false;
        refuse(event.getEntity());
        return true;
    }

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onOneWayTotem(LivingUseTotemEvent event) {
        if (!holds(event.getEntity())) return false;
        refuse(event.getEntity());
        return true;
    }

    /** Last of all: a death that something undid. */
    @SubscribeEvent(priority = Priority.MONITOR)
    public static void onOneWayDeath(LivingDeathEvent event, boolean wasCancelled) {
        LivingEntity who = event.getEntity();
        if (RULES.isEmpty() || who.level().isClientSide()) return;
        Mark mark = MARKS.remove(who.getUUID());
        if (!wasCancelled || finishing || isPardoned(who) || MobCommand.locked(who, MobCommand.Lock.UNKILLABLE)) return;
        boolean justHeld = mark != null && mark.who == who && who.level().getGameTime() - mark.at <= JUST_HELD;
        if (!justHeld && !holds(who)) return;
        refuse(who);
        CHEATS.add(new Cheat(who, event.getSource().getEntity()));
    }

    @SubscribeEvent
    public static void onOneWayServerTick(TickEvent.ServerTickEvent.Post event) {
        if (event.server().getTickCount() % 200 == 0) {
            MARKS.values().removeIf(mark -> mark.who.isRemoved());
            REFUSED.clear();
            PARDONED.clear();
        }
        if (CHEATS.isEmpty()) return;
        List<Cheat> now = List.copyOf(CHEATS);
        CHEATS.clear();
        finishing = true;
        try {
            now.forEach(OneWay::finish);
        } finally {
            finishing = false;
        }
    }

    private static void finish(Cheat cheat) {
        LivingEntity who = cheat.who;
        if (!who.isAlive() || who.isRemoved() || !(who.level() instanceof ServerLevel sl)) return;
        if (cheat.by instanceof LivingEntity by && by != who && by.level() == sl) Spells.execute(by, who);
        else who.kill(sl);
    }

    @SubscribeEvent
    public static void onOneWayServerStops(ServerStoppingEvent event) {
        MARKS.clear();
        REFUSED.clear();
        PARDONED.clear();
        CHEATS.clear();
    }
}
