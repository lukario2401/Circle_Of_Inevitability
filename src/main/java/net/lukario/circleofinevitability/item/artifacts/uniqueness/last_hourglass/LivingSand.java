package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Case;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Cases;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLaw;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Strain;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Living Sand: the bearer's hits spread a disease (The Last Hourglass, part 2). Whose it is:
 *
 *  - A Second Law player gives their own Strain, exactly as they built it, and it bites 1.5 times as hard while the glass is
 *    in a hand (1.25 times while it is only carried: 1 + (OWN_STRAIN - 1) x LastHourglass.power).
 *  - Anyone else gives the glass's own disease, Living Sand, with the first SAND_SYMPTOMS of HourglassTuning.SAND_ORDER.
 *    It is lent (Strain.Rule): nothing of it is saved with the player, it feeds no Colonies, and it bites half as hard while
 *    the glass is only carried. Like every Strain it bites harder the stronger its bearer's Sequence is, whatever their Pathway.
 *
 * Either shows in the undead, golems and spirits too, or it would do nothing to a zombie. The rest is the Pathway's own
 * (second_law/Cases): Incubation 8 s, Symptoms 16 s, Crisis 10 s, then immune for 60 s; the sick infect whom they touch.
 *
 *   LivingSand.infect(player, victim)         // it catches it now. False: it can't, it has it, it is immune, or no glass
 *   LivingSand.isSick(player, entity)         // has this player's disease, the glass's or their own Strain
 *   LivingSand.sick(player, 24)               // everyone near who has, the nearest first
 *   LivingSand.toCrisis(player, entity)       // straight to Crisis. False if it isn't sick or is there already
 *   LivingSand.onInfected((player, victim) -> ...)             // someone new caught it, in any way: a hit, a touch, a spell
 *   LivingSand.onSickDeath((player, victim, source) -> ...)    // someone who had it died, of anything
 *
 * The listeners hear only of bearers: players with the glass on them. Add them once, from HourglassWiring.
 *
 * When it ends: the glass's own disease leaves everyone when its bearer dies, logs out, changes worlds or has been without
 * the glass for SAND_GRACE_TICKS (moving it about in the inventory is not that). Of a Second Law player only the boost ends:
 * their Strain was theirs before.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LivingSand {

    /** What the glass's own disease is called: "Zombie died of Living Sand". */
    static final String GLASS_DISEASE = "Living Sand";
    /** How often it is looked at whether the glass is still there (ticks). */
    private static final int LOOK_EVERY = 10;

    /** Hears that a bearer's disease took hold of someone new. */
    @FunctionalInterface
    public interface InfectedListener {
        void infected(ServerPlayer player, LivingEntity victim);
    }

    /** Hears of a sick creature's death. */
    @FunctionalInterface
    public interface SickDeathListener {
        /** 'victim' died of 'source' while it had 'player's disease. */
        void died(ServerPlayer player, LivingEntity victim, DamageSource source);
    }

    private static final List<InfectedListener> INFECTED = new CopyOnWriteArrayList<>();
    private static final List<SickDeathListener> SICK_DEATHS = new CopyOnWriteArrayList<>();
    /** Bearers whose glass has made someone ill with its own disease: when it was last seen on them (game time). */
    private static final PlayerMap<Long> LENT = PlayerMap.untilLogout();

    static {
        Strain.addRule(new Strain.Rule() {
            @Override public @Nullable Strain instead(LivingEntity owner) {
                return owner instanceof ServerPlayer player && lends(player) ? glassDisease() : null;
            }

            @Override public float strength(LivingEntity owner) {
                return owner instanceof ServerPlayer player ? LivingSand.strength(player) : 1f;
            }

            @Override public boolean showsInAll(LivingEntity owner) {
                return owner instanceof ServerPlayer player && bears(player);
            }
        });
        Cases.addListener(new Cases.Listener() {
            @Override public void caught(Case c) {
                if (!(c.owner() instanceof ServerPlayer player) || !bears(player)) return;
                if (c.isLent()) LENT.put(player, player.level().getGameTime());
                HourglassFx.infected(player, c.victim);
                for (InfectedListener listener : INFECTED) tell(() -> listener.infected(player, c.victim));
            }

            @Override public void victimDied(Case c, DamageSource source) {
                if (!(c.owner() instanceof ServerPlayer player) || !bears(player)) return;
                for (SickDeathListener listener : SICK_DEATHS) tell(() -> listener.died(player, c.victim, source));
            }
        });
    }

    private LivingSand() {}

    /** From HourglassWiring, once: the rules above are in place, and the disease ends with its bearer. PUT_AWAY is look's business. */
    static void connect() {
        LastHourglass.onEnd((player, why) -> {
            if (why != LastHourglass.End.SEALED && why != LastHourglass.End.PUT_AWAY) release(player);
        });
    }

    // =========================
    // API
    // =========================

    /**
     * 'victim' catches the disease of 'player's glass now, on purpose, so animals and villagers do too. False: they have no
     * glass on them, or it can't catch it (a friend, a Second Law Beyonder player, creative, immune, ill with it already).
     */
    public static boolean infect(@Nullable ServerPlayer player, @Nullable LivingEntity victim) {
        return player != null && victim != null && bears(player) && Cases.infect(victim, player, true);
    }

    /** Whether it has this player's disease: the glass's, or for a Second Law player their own Strain, with the glass or without. */
    public static boolean isSick(@Nullable ServerPlayer player, @Nullable LivingEntity entity) {
        return caseOf(player, entity) != null;
    }

    /** Everyone alive within 'radius' of the player who has their disease, the nearest first. A list of its own: change it freely. */
    public static List<LivingEntity> sick(@Nullable ServerPlayer player, double radius) {
        List<LivingEntity> found = new ArrayList<>();
        if (player == null || !(player.level() instanceof ServerLevel sl)) return found;
        for (Case c : Cases.near(player, sl, player.position(), radius)) if (c.victim.isAlive() && !c.victim.isRemoved()) found.add(c.victim);
        found.sort(Comparator.comparingDouble(player::distanceToSqr));
        return found;
    }

    /** Its disease goes straight to Crisis. False if it isn't sick, or is there already. */
    public static boolean toCrisis(@Nullable ServerPlayer player, @Nullable LivingEntity entity) {
        Case c = caseOf(player, entity);
        if (c == null || !c.victim.isAlive() || c.stage() == Case.Stage.CRISIS) return false;
        Cases.toCrisis(c);
        return true;
    }

    /** Someone new caught a bearer's disease. */
    public static void onInfected(InfectedListener listener) {
        INFECTED.add(listener);
    }

    /** Someone who had a bearer's disease died. Told while it still counts as sick. */
    public static void onSickDeath(SickDeathListener listener) {
        SICK_DEATHS.add(listener);
    }

    /** The case itself (its stage, its symptoms), or null. */
    static @Nullable Case caseOf(@Nullable ServerPlayer player, @Nullable LivingEntity entity) {
        return player == null || entity == null || entity.level().isClientSide() ? null : Cases.of(entity, player);
    }

    // =========================
    // Whose disease it is
    // =========================

    /** The glass is on them, awake or dormant. */
    static boolean bears(ServerPlayer player) {
        return LastHourglass.power(player) > 0;
    }

    /** The glass's own disease, sealed. */
    static Strain glassDisease() {
        return Strain.lent(GLASS_DISEASE, HourglassTuning.SAND_ORDER.subList(0, HourglassTuning.SAND_SYMPTOMS));
    }

    static boolean ofThePathway(ServerPlayer player) {
        return SecondLaw.isSecondLaw(player, Beyonder.WEAKEST_SEQUENCE);
    }

    /**
     * Whether the disease this player gives is the glass's own. For the short while after the glass is gone too, or whoever
     * the sick infect meanwhile would get, and save, a Strain of the player's own.
     */
    static boolean lends(ServerPlayer player) {
        return !ofThePathway(player) && (bears(player) || LENT.has(player));
    }

    /** How many times as hard this player's disease bites because of the glass (1 without it). */
    static float strength(ServerPlayer player) {
        float power = LastHourglass.power(player);
        if (ofThePathway(player)) return 1f + (HourglassTuning.OWN_STRAIN - 1f) * power;
        if (power > 0) return power;
        return LENT.has(player) ? 0f : 1f;                                  // just put away: it does no more harm
    }

    // =========================
    // The end of the glass's own disease
    // =========================

    /** The glass's own disease leaves everyone who has it from this player: no immunity, nothing bursts. Their own Strain stays. */
    static void release(ServerPlayer player) {
        LENT.remove(player);
        for (Case c : Cases.all(player)) if (c.isLent()) Cases.end(c, Cases.End.GONE);
    }

    /** Is the glass still there? Called every LOOK_EVERY ticks for whoever has made someone ill with it. */
    static void look(ServerPlayer player, long now) {
        Long seen = LENT.get(player);
        if (seen == null) return;
        if (ofThePathway(player)) release(player);                          // they have a Strain of their own now
        else if (bears(player) || LastHourglass.isHourglass(player.containerMenu.getCarried())) LENT.put(player, now);
        else if (now - seen >= HourglassTuning.SAND_GRACE_TICKS || now < seen) release(player);
    }

    private static void tell(Runnable listener) {
        try {
            listener.run();
        } catch (Exception e) {
            CircleOfInevitability.LOGGER.error("A Living Sand listener failed", e);
        }
    }

    /** Its line among the glass's powers. The work is done by the events below. */
    static final class Boon implements UniquenessBoon {
        @Override public Component describe() {
            // the names are written out: this runs while the items are being registered, too early to load the symptoms
            return Component.literal("Living Sand: your blows and abilities spread a disease (Fever, Sores, Cough and Delirium) that"
                    + " takes the living, the undead and golems alike. A Second Law Beyonder spreads their own Strain instead, "
                    + HourglassTuning.OWN_STRAIN + "x as strong.");
        }
    }

    // =========================
    // Events
    // =========================

    /**
     * A blow, a shot or an ability of the bearer's that really hurt someone infects them, just before the harm is done: what it
     * kills has died sick. Not what a disease does in their name, or it would spread itself for ever.
     */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onLastHourglassSandHit(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        if (event.getAmount() <= 0 || !(source.getEntity() instanceof ServerPlayer player) || player == victim || HourglassFoes.isSlowDeath(source, victim)) return;
        if (Spells.isMelee(source, victim) || Spells.isSpellHit(victim) || source.getDirectEntity() instanceof Projectile) infect(player, victim);
    }

    @SubscribeEvent
    public static void onLastHourglassSandTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player() instanceof ServerPlayer player && player.tickCount % LOOK_EVERY == 0 && LENT.has(player)) look(player, player.level().getGameTime());
    }

    /** Who leaves right after the glass left them (LastHourglass.onEnd was PUT_AWAY, look still waits). */
    @SubscribeEvent(priority = Priority.LOW)
    public static void onLastHourglassSandLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && LENT.has(player)) release(player);
    }

    @SubscribeEvent
    public static void onLastHourglassSandServerStops(ServerStoppingEvent event) {
        LENT.clear();                                                        // Cases ends every case itself
    }
}
