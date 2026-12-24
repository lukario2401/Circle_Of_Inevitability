package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.OneWay;
import net.lukario.circleofinevitability.combat.Organisations;
import net.lukario.circleofinevitability.combat.Organisations.Organisation;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Keys 1 to 4 of the Second Law Pathway as a Beyonder mob casts them (MobKit), and how one of Sequence 6 or stronger comes back
 * once out of a sick mob nearby. MobAbilities calls register() once; keys 5 to 7 are in SecondLawHigherMobs.
 * What they teach: kill the staff first and carry milk (9 to 7), cure, burn or kill the sick mobs round it (6 and 5).
 * Its Strain is rolled at random the first time anything asks for it (Strain.of).
 */
@EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = EventBusSubscriber.Bus.FORGE)
public final class SecondLawMobs {

    private static final String P = SecondLaw.PATHWAY;

    /** Between the word and the blow (ticks): time to step aside or run. */
    static final int WARNING = 20;

    /** Sickbed only when nobody stands this near. */
    private static final double BED_ALONE = 8;
    private static final double PACK_REACH = 32;
    private static final double SPLASH_REACH = 16;
    /** It hollows villagers and golems, never more than this at once. */
    private static final int HOLLOW_MOST = 6;

    /** The mobs round it that fall ill with each Release: what it comes back out of. */
    static final int HOSTS = 2;
    static final double HOST_REACH = 16;

    // Coming back, once
    static final int RETURNS_FROM = SecondLaw.DISEASE_ENVOY;
    static final double RETURN_REACH = 24;
    static final float RETURN_HEALTH = 0.5f;
    static final String RETURNED = "second_law_mob_returned";

    private SecondLawMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        patient();
        secretary();
        vermin();
        envoy();
        SecondLawHigherMobs.register();
    }

    // =========================
    // 1: Patient
    // =========================

    private static void patient() {
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Spit", 9, 100, SecondLawPatient.SPIT_RANGE).entry("spit").weight(14).sight()
                .when((mob, target, sl) -> Colonies.has(mob, SecondLawPatient.SPIT_COLONIES))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    return SecondLawPatient.spitAt(mob, sl);
                }));
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Open an Ulcer", 9, 400, 5).entry("open_an_ulcer")
                .when((mob, target, sl) -> mob.getHealth() > mob.getMaxHealth() * 0.3f)
                .cast((mob, target, sl) -> SecondLawPatient.burst(mob, sl)));
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Tainted Touch", 9, 500, 16).entry("taint")
                .when((mob, target, sl) -> SecondLawPatient.coatedHits(mob) == 0)
                .cast((mob, target, sl) -> {
                    SecondLawPatient.coat(mob, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.SNEAK, "Sickbed", 9, 900, 32).entry("sickbed")
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.5f) && mob.onGround() && mob.distanceTo(target) > BED_ALONE)
                .cast((mob, target, sl) -> SecondLawPatient.lieDown(mob, sl)));
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.SNEAK, "Name Its Strain", 9, 2400, 24).entry("my_strain").weight(4).sight()
                .cast((mob, target, sl) -> {
                    Spells.tell(target, Component.literal(strainOf(mob)));
                    return true;
                }));
    }

    /** "It carries Grey Fever: Fever, Cough. Milk cures it." */
    static String strainOf(LivingEntity mob) {
        Strain strain = Strain.of(mob);
        return "It carries " + strain.name + ": " + strain.symptoms().stream().map(id -> Trait.byId(id).name).collect(Collectors.joining(", ")) + ". Milk cures it.";
    }

    // =========================
    // 2: Secretary
    // =========================

    private static void secretary() {
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Take Office", 8, 300, PACK_REACH).entry("take_office").weight(12)
                .when((mob, target, sl) -> !idlePack(mob, target).isEmpty())
                .cast((mob, target, sl) -> {
                    List<Mob> pack = idlePack(mob, target);
                    if (pack.isEmpty()) return false;
                    SecondLawFx.takeOffice(sl, mob, List.copyOf(pack));
                    pack.forEach(one -> one.setTarget(target));
                    Spells.tell(target, Component.literal("It speaks for its pack, and the pack turns on you."));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Pending Approval", 8, 600, SecondLawOffice.PENDING_RANGE).entry("pending_approval").sight()
                .cast((mob, target, sl) -> {
                    SecondLawOffice.file(mob, target, sl);
                    Spells.tell(target, Component.literal("Your blows are pending approval: they land 3 seconds late, unless they are denied."));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.SNEAK, "Pass It Down", 8, 500, PACK_REACH).entry("pass_it_down").weight(12)
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.8f) && !SecondLawOffice.staff(mob).isEmpty())
                .cast((mob, target, sl) -> {
                    SecondLawOffice.passDown(mob, sl);
                    Spells.tell(target, Component.literal("It passes its wounds down to its staff. Kill the staff first."));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.SNEAK, "Loophole", 8, 900, 24).entry("loophole")
                .cast((mob, target, sl) -> {
                    SecondLawOffice.findLoophole(mob, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Read the Superior", 8, 900, PACK_REACH).entry("read_the_superior").weight(6)
                .when((mob, target, sl) -> strongerEnemy(mob, target, sl) != null)
                .cast((mob, target, sl) -> {
                    LivingEntity superior = strongerEnemy(mob, target, sl);
                    if (superior == null) return false;
                    MobSpells.face(mob, superior);
                    mob.setTarget(superior);
                    Spells.tell(superior, Component.literal("It has read who gives the orders here: you."));
                    return true;
                }));
    }

    /** Those of its pack who are not after this enemy yet. */
    private static List<Mob> idlePack(Mob mob, LivingEntity target) {
        Organisation its = Organisations.of(mob);
        if (its == null) return List.of();
        return its.members().stream().filter(one -> one instanceof Mob other && other != mob && other != target && other.isAlive()
                && other.getTarget() != target && other.distanceTo(mob) <= PACK_REACH && Spells.isFriend(mob, other)).map(Mob.class::cast).toList();
    }

    private static @Nullable LivingEntity strongerEnemy(Mob mob, LivingEntity target, ServerLevel sl) {
        LivingEntity superior = SecondLawOffice.superior(mob, sl);
        return superior == target || superior == null || !Spells.isEnemy(mob, superior) ? null : superior;
    }

    // =========================
    // 3: Vermin
    // =========================

    private static void vermin() {
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Corrupt", 7, 500, SecondLawCorruption.CORRUPT_RANGE).entry("corrupt").weight(12).sight()
                .when((mob, target, sl) -> !SecondLawCorruption.isCorrupted(target))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    SecondLawCorruption.corrupt(mob, target, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Counterpart", 7, 400, 32).entry("parasitic_counterpart").weight(12)
                .when((mob, target, sl) -> villager(mob, sl) != null)
                .cast((mob, target, sl) -> {
                    LivingEntity host = villager(mob, sl);
                    return host != null && SecondLawCorruption.replace(mob, host, sl);
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.SNEAK, "Live Off the Host", 7, 600, 32).entry("live_off_the_host")
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.8f) && !SecondLawCorruption.isFeeding(mob) && !Hollow.near(mob, SecondLawCorruption.HOST_REACH).isEmpty())
                .cast((mob, target, sl) -> {
                    SecondLawCorruption.startFeeding(mob);
                    Spells.tell(target, Component.literal("The hollow ones feed it. Kill them, and it goes hungry."));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.SNEAK, "Collapse", 7, 900, 32).entry("collapse")
                .when((mob, target, sl) -> ripe(mob, sl) != null && Colonies.has(mob, SecondLawCorruption.COLLAPSE_COLONIES))
                .cast((mob, target, sl) -> {
                    Organisation its = ripe(mob, sl);
                    if (its == null || !Colonies.spend(mob, SecondLawCorruption.COLLAPSE_COLONIES)) return false;
                    SecondLawCorruption.collapse(mob, its, sl);
                    return true;
                }));
    }

    /** The nearest one of a village it could hollow. It leaves the rest of the village alone once it has enough. */
    private static @Nullable LivingEntity villager(Mob mob, ServerLevel sl) {
        if (Hollow.near(mob, SecondLawCorruption.HOST_REACH).size() >= HOLLOW_MOST) return null;
        return Spells.livingAround(mob, sl, mob.position(), SecondLawCorruption.COUNTERPART_RANGE).stream().filter(one -> {
            Organisation its = Hollow.canBe(mob, one) && SecondLawCorruption.whyNotReplace(mob, one) == null ? Organisations.of(one) : null;
            return its != null && its.kind().equals(Organisations.VILLAGE);
        }).min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
    }

    private static @Nullable Organisation ripe(Mob mob, ServerLevel sl) {
        Organisation its = SecondLawCorruption.ripest(mob, sl);
        return its != null && SecondLawCorruption.hollowIn(mob, its).size() >= its.members().size() * SecondLawCorruption.COLLAPSE_NEEDS ? its : null;
    }

    // =========================
    // 4: Disease Envoy
    // =========================

    private static void envoy() {
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "Release", 6, 400, SecondLawDisease.RELEASE_RANGE).entry("release").weight(14)
                .when((mob, target, sl) -> Colonies.has(mob, SecondLawDisease.RELEASE_COLONIES) && (Cases.canCatch(target, mob) || !bystanders(mob, sl).isEmpty()))
                .cast((mob, target, sl) -> {
                    if (!Colonies.spend(mob, SecondLawDisease.RELEASE_COLONIES)) return false;
                    int hosts = 0;
                    for (LivingEntity one : bystanders(mob, sl)) if (hosts < HOSTS && makeIll(mob, one)) hosts++;
                    SecondLawDisease.breathe(mob, sl, mob.distanceTo(target) <= SPLASH_REACH ? mob.position() : target.position());
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.SNEAK, "Let It Sleep", 6, 1200, 32).entry("let_it_sleep").weight(6)
                .when((mob, target, sl) -> Cases.all(mob).stream().anyMatch(c -> c.stage() == Case.Stage.INCUBATION && !c.isAsleep()))
                .cast((mob, target, sl) -> {
                    SecondLawDisease.putToSleep(mob, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "Outbreak", 6, 900, SecondLawDisease.OUTBREAK_REACH).entry("outbreak").weight(12)
                .when((mob, target, sl) -> Cases.of(target, mob) != null)
                .cast((mob, target, sl) -> warn(mob, target, sl, "It raises its hand. All its sickness is about to break out.", () -> SecondLawDisease.breakOut(mob, sl))));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.SNEAK, "Mutate", 6, 1200, 32).entry("mutate").weight(6)
                .when((mob, target, sl) -> Colonies.has(mob, SecondLawDisease.MUTATE_COLONIES) && !Cases.canCatch(target, mob) && Cases.of(target, mob) == null)
                .cast((mob, target, sl) -> {
                    if (!SecondLawDisease.mutateAtRandom(mob)) return false;
                    Spells.tell(target, Component.literal("Its sickness has changed. Nobody is immune to it any more."));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "Patient Zero", 6, 1600, SecondLawDisease.ZERO_RANGE).entry("patient_zero").sight()
                .when((mob, target, sl) -> Colonies.has(mob, SecondLawDisease.ZERO_COLONIES) && (Cases.of(target, mob) == null || !Cases.of(target, mob).isPatientZero()))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    if (!SecondLawDisease.makeZero(mob, target, sl)) return false;
                    Colonies.spend(mob, SecondLawDisease.ZERO_COLONIES);
                    Spells.tell(target, Component.literal("You are Patient Zero. Milk does not cure this: keep away from your friends."));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.SNEAK, "Call It Back", 6, 500, 32).entry("call_it_back")
                .when((mob, target, sl) -> Cases.isIll(mob) || mob.hasEffect(MobEffects.POISON) || mob.hasEffect(MobEffects.WITHER))
                .cast((mob, target, sl) -> SecondLawDisease.drawOut(mob, mob, sl) > 0));
    }

    /** The word now, the deed a second later, if it is still there to do it. */
    static boolean warn(Mob mob, LivingEntity target, ServerLevel sl, String words, Runnable deed) {
        MobSpells.face(mob, target);
        Spells.tell(target, Component.literal(words));
        Later.run(sl, WARNING, () -> {
            if (MobSpells.casterStillHere(mob, sl)) deed.run();
        });
        return true;
    }

    // =========================
    // Hosts among the mobs round it
    // =========================

    /** Other mobs round it that could carry its Strain and do not yet, the nearest first. No bosses, Beyonders or servants. */
    static List<LivingEntity> bystanders(Mob mob, ServerLevel sl) {
        if (Cases.near(mob, sl, mob.position(), RETURN_REACH).stream().filter(c -> isHost(mob, c.victim)).count() >= HOSTS) return List.of();
        return Spells.livingAround(mob, sl, mob.position(), HOST_REACH).stream()
                .filter(one -> isHost(mob, one) && Cases.isLiving(one) && Cases.of(one, mob) == null && !Beyonders.isBeyonder(one))
                .sorted(Comparator.comparingDouble(mob::distanceToSqr)).toList();
    }

    private static boolean isHost(Mob mob, LivingEntity one) {
        return one instanceof Mob && one != mob && one != mob.getTarget() && one.isAlive() && !one.isRemoved() && !Spells.isBoss(one) && !Marionette.isMarionette(one);
    }

    /** Its Strain takes only whom it fights, so for this one moment it fights the mob it wants to live on. */
    static boolean makeIll(Mob mob, LivingEntity host) {
        LivingEntity before = mob.getLastHurtByMob();
        mob.setLastHurtByMob(host);
        try {
            return Cases.infect(host, mob, true);
        } finally {
            mob.setLastHurtByMob(before);
        }
    }

    // =========================
    // Coming back, once
    // =========================

    /** Before its characteristic would drop (BeyonderMobs listens at LOW). */
    @SubscribeEvent
    public static boolean onSecondLawMobDies(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl)) return false;
        if (!SecondLaw.isSecondLaw(mob, RETURNS_FROM) || SecondLawBodies.isAvatar(mob) || Marionette.isSummoned(mob)
                || mob.getPersistentData().getBooleanOr(RETURNED, false) || OneWay.holds(mob)) return false;
        LivingEntity host = hostFor(mob, sl);
        if (host == null || !DeathSaves.check(mob, event.getSource()).rules(Decree.Rule.RESURRECTION).claim()) return false;
        growsOutOf(mob, host, sl);
        if (event.getSource().getEntity() instanceof LivingEntity killer)
            Spells.tell(killer, Component.literal("It grows out of the sick " + host.getDisplayName().getString() + ". It cannot do that again."));
        return true;
    }

    /** The one it hid a part of itself in, else the nearest sick mob. */
    static @Nullable LivingEntity hostFor(Mob mob, ServerLevel sl) {
        LivingEntity hidden = SecondLawBodies.reservoirOf(mob);
        if (hidden != null && hidden.level() == sl && isHost(mob, hidden) && Cases.of(hidden, mob) != null) return hidden;
        return Cases.near(mob, sl, mob.position(), RETURN_REACH).stream().map(c -> c.victim).filter(one -> isHost(mob, one))
                .min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
    }

    private static void growsOutOf(Mob mob, LivingEntity host, ServerLevel sl) {
        Vec3 at = host.position(), spot = Teleport.standNear(mob, sl, at, 3);
        mob.getPersistentData().putBoolean(RETURNED, true);
        mob.setHealth(Math.max(1f, mob.getMaxHealth() * RETURN_HEALTH));
        mob.clearFire();
        mob.stopRiding();
        mob.setDeltaMovement(Vec3.ZERO);
        Teleport.of(mob).ignoringTeleportRoots().go(sl, spot == null ? at : spot);
        DeathSaves.grace(mob, DeathSaves.GRACE);
        SecondLawFxHigher.growsOutOf(sl, mob, at);
        Spells.execute(mob, host);
    }
}
