package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

/** How the disease, the Colonies and the Rot hang together: what every case and every death gives back. */
final class SecondLawCore implements SecondLawPart {

    /** Contagious (9): the chance that whoever hits you by hand catches it. */
    private static final float CONTAGIOUS = 0.25f;
    /** How often a Beyonder's own touch is looked at (ticks), and how near that is. */
    private static final int TOUCH_EVERY = 10;
    private static final double TOUCH = 0.35;
    private static final String CASE_TIMER = "second_law_case";
    private static final int RGB = 0xB7C23A;

    @Override public void setUp() {
        Cases.addSafe(entity -> entity instanceof Player && SecondLaw.isSecondLaw(entity, SecondLaw.PATIENT));                   // Disease Constitution
        Cases.addPace(c -> c.showing && c.has("short_course") ? Symptoms.SHORT_COURSE_PACE : 1);
        Cases.addListener(new Cases.Listener() {
            @Override public void caught(Case c) {
                LivingEntity owner = c.owner();
                if (owner != null && !c.isLent()) Colonies.add(owner, Colonies.PER_CASE);
                SecondLawFx.caught(c.level(), owner, c.victim);
            }

            @Override public void stage(Case c, Case.Stage now) {
                if (c.silent) return;
                if (now == Case.Stage.SYMPTOMS) SecondLawFx.fallsIll(c.level(), c.victim);
                if (now == Case.Stage.CRISIS) SecondLawFx.crisis(c.level(), c.victim);
                if (c.victim instanceof Player player && now != Case.Stage.INCUBATION) {
                    int left = Cases.CRISIS + (now == Case.Stage.SYMPTOMS ? Cases.SYMPTOMS : 0);
                    HudTimer.show(player, CASE_TIMER, c.name(), c.has("short_course") ? Math.round(left / Symptoms.SHORT_COURSE_PACE) : left, RGB);
                }
            }

            @Override public void ended(Case c, Cases.End why) {
                if (c.victim instanceof Player player) HudTimer.hide(player, CASE_TIMER);
                if (why == Cases.End.CURED || why == Cases.End.BURNED) SecondLawFx.cured(c.level(), c.victim, why == Cases.End.BURNED);
            }

            @Override public void victimDied(Case c, DamageSource source) {
                LivingEntity owner = c.owner();
                if (owner != null && !c.isLent()) Colonies.add(owner, Colonies.PER_DEATH);
                SecondLawFx.sickDeath(c.level(), c.victim);
            }
        });
        Rot.addListener(new Rot.Listener() {
            @Override public void stage(LivingEntity target, Rot.Stage before, Rot.Stage now) {
                if (target.level() instanceof ServerLevel sl) SecondLawFx.rotStage(sl, target, before, now);
            }

            @Override public void rotting(LivingEntity target, float rot) {
                if (target.level() instanceof ServerLevel sl) SecondLawFx.rotting(sl, target, rot);
            }

            @Override public void purified(LivingEntity target, @Nullable LivingEntity purifier, float taken) {
                if (taken > 0 && target.level() instanceof ServerLevel sl) SecondLawFx.purified(sl, target);
            }
        });
        // The Most Terrible Pathogen (1): only a purifier as strong as the one who caused it can lower it
        Rot.addPurifyRule((target, purifier) -> {
            LivingEntity source = Rot.sourceOf(target);
            return source == null || !SecondLaw.isSecondLaw(source, SecondLaw.GOD_OF_DECAY)
                    || purifier != null && SequenceGap.sequenceOf(purifier) <= SequenceGap.sequenceOf(source);
        });
        Samples.setUp();
    }

    /** Contact: the Beyonder's own body passes it on. */
    @Override public void tick(ServerPlayer player, ServerLevel sl) {
        if (player.tickCount % TOUCH_EVERY != 0) return;
        for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(TOUCH))) {
            if (near != player) Cases.infect(near, player, false);
        }
    }

    @Override public void second(ServerPlayer player, ServerLevel sl) {
        Colonies.second(player);
    }

    @Override public void damaged(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        if (event.getAmount() <= 0) return;
        if (SecondLaw.isSecondLaw(victim, SecondLaw.PATIENT)) {
            Colonies.bled(victim, Math.min(event.getAmount(), victim.getHealth()), source.is(DamageTypeTags.IS_FIRE));
            if (source.getEntity() instanceof LivingEntity attacker && Spells.isMelee(source, victim)
                    && victim.getRandom().nextFloat() < CONTAGIOUS) Cases.infect(attacker, victim, true);
        }
        // Contact: a blow of the Beyonder's own
        if (source.getEntity() instanceof LivingEntity attacker && Spells.isMelee(source, victim) && !Spells.isSpellHit(victim)
                && SecondLaw.isSecondLaw(attacker, SecondLaw.PATIENT)) Cases.infect(victim, attacker, true);
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Meals {
        private Meals() {}

        /** Rotten food is safe and feeds the Colonies (the hunger it gives does not take: SecondLawPassives). */
        @SubscribeEvent
        public static void onSecondLawAte(LivingEntityUseItemEvent.Finish event) {
            if (event.getEntity() instanceof ServerPlayer player && SecondLaw.isSecondLaw(player, SecondLaw.PATIENT)
                    && (event.getItem().is(Items.ROTTEN_FLESH) || event.getItem().is(Items.SPIDER_EYE) || event.getItem().is(Items.POISONOUS_POTATO)
                    || SecondLawPatient.isTainted(event.getItem()))) Colonies.add(player, Colonies.PER_ROTTEN_MEAL);
        }
    }
}
