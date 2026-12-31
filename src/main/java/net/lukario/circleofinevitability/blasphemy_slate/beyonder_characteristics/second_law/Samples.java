package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Where the rare symptoms are found: 6 mobs and the Beyonders of 9 Pathways. The owner of a Strain takes a sample by staying
 * within RANGE of the creature until its case reaches Crisis, or until it dies sick. What is not alive also gives its sample
 * when they kill it at ROT or more. Each is found once and kept through death (Strain).
 *
 *   Samples.all()     Samples.found(player)     Samples.giveFrom(player, victim)
 *
 * One more: an entry in ALL here and a chain of the same id in RareSymptoms. The Samples book and My Strain show it by themselves.
 */
public final class Samples {

    /** How near its owner must be (blocks), and how rotten what is not alive must be when they kill it. */
    static final double RANGE = 32;
    static final float ROT = 50f;

    private static final String BEYONDERS = "Any hostile mob has a small chance to be a Beyonder, and bosses have the best. "
            + "The name above its head shows its Pathway. A player of this Pathway will do too, and loses nothing by it.";

    /**
     * 'id' is the rare symptom's (Trait.byId), 'source' the creature's or the Pathway's name ('pathway' says which), 'where'
     * the sentence the book shows, 'from' whether this one gives it.
     */
    public record Sample(String id, String source, boolean pathway, String where, Predicate<LivingEntity> from) {
        /** The rare symptom it is of: its name, what it does and its picture. */
        public Trait trait() {
            return Trait.byId(id);
        }
    }

    private static final List<Sample> ALL = List.of(
            mob("deafness", "Warden", "In ancient cities in the deep dark, where it digs itself out when it is disturbed too often.", EntityTypes.WARDEN),
            mob("sleeplessness", "Phantom", "In the night sky, after three nights without sleep.", EntityTypes.PHANTOM),
            mob("weightlessness", "Shulker", "In end cities.", EntityTypes.SHULKER),
            mob("displacement", "Enderman", "In the End, in warped forests, and in the Overworld at night.", EntityTypes.ENDERMAN),
            mob("black_blood", "Cave Spider", "In mineshafts, around its spawners.", EntityTypes.CAVE_SPIDER),
            mob("lead_limbs", "Guardian", "In and around ocean monuments.", EntityTypes.GUARDIAN, EntityTypes.ELDER_GUARDIAN),
            pathway("photophobia", "Sun"),
            pathway("sleeping_sickness", "Servant Of Concealment"),
            pathway("burning_blood", "Red Priest"),
            pathway("relapse", "Demoness"),
            pathway("grave_call", "Death"),
            pathway("stolen_vigour", "Error"),
            pathway("puppet_limbs", "Miracle Invoker"),
            pathway("ill_luck", "Wheel Of Fortune"),
            pathway("storm_in_the_lungs", "Tyrant"));

    private Samples() {}

    private static Sample mob(String id, String name, String where, EntityType<?>... types) {
        List<EntityType<?>> kinds = List.of(types);
        return new Sample(id, name, false, where, entity -> kinds.contains(entity.getType()));
    }

    private static Sample pathway(String id, String pathway) {
        return new Sample(id, pathway, true, BEYONDERS, entity ->
                pathway.equals(entity instanceof Player player ? SoulCore.getPathway(player) : Beyonders.pathwayOf(entity)));
    }

    // =========================
    // API
    // =========================

    public static List<Sample> all() {
        return ALL;
    }

    public static int found(Player player) {
        List<String> has = Strain.of(player).samples();
        return (int) ALL.stream().filter(sample -> has.contains(sample.id())).count();
    }

    /** Takes whatever samples this creature has that the owner has not found yet. True if there was a new one. */
    public static boolean giveFrom(LivingEntity owner, LivingEntity victim) {
        if (!(owner instanceof ServerPlayer player) || !(victim.level() instanceof ServerLevel sl) || !SecondLaw.isSecondLaw(player, SecondLaw.PATIENT)) return false;
        boolean any = false;
        for (Sample sample : ALL) {
            if (!sample.from().test(victim)) continue;
            Strain strain = Strain.own(player);
            if (!strain.addSample(sample.id())) continue;
            strain.save(player);
            any = true;
            Spells.tell(player, Component.literal("You have taken a sample of " + sample.trait().name + ". Put it into your disease with My Strain."));
            SecondLawFx.sample(sl, player, victim, sample.id());
        }
        return any;
    }

    // =========================
    // Taking one
    // =========================

    static void setUp() {
        Cases.addListener(new Cases.Listener() {
            @Override public void stage(Case c, Case.Stage now) {
                if (now == Case.Stage.CRISIS) fromSick(c);
            }

            @Override public void victimDied(Case c, DamageSource source) {
                fromSick(c);
            }
        });
    }

    private static void fromSick(Case c) {
        LivingEntity owner = c.owner();
        if (!c.silent && owner != null && near(owner, c.victim)) giveFrom(owner, c.victim);
    }

    private static boolean near(LivingEntity owner, LivingEntity victim) {
        return owner.level() == victim.level() && owner.distanceToSqr(victim) <= RANGE * RANGE;
    }

    /** What is not alive, killed by the owner while it is rotten enough. */
    static void killed(LivingEntity victim, LivingEntity killer, float rot) {
        if (rot >= ROT && !Cases.isLiving(victim) && near(killer, victim)) giveFrom(killer, victim);
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Events {
        private Events() {}

        /** Who is dying, and how rotten it was: by the time the death is certain its Rot is gone. */
        private static UUID dying;
        private static float rot;

        @SubscribeEvent
        public static void onSampleDying(LivingDeathEvent event) {
            if (event.getEntity().level().isClientSide()) return;
            dying = event.getEntity().getUUID();
            rot = Rot.of(event.getEntity());
        }

        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onSampleDied(LivingDeathEvent event) {
            LivingEntity dead = event.getEntity();
            if (dead.level().isClientSide() || !dead.getUUID().equals(dying)) return;
            dying = null;
            if (event.getSource().getEntity() instanceof LivingEntity killer) killed(dead, killer, rot);
        }
    }
}
