package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.Contracts;
import net.lukario.circleofinevitability.ritual.Worship;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Crimes: what a creature has really done, player or mob. The game remembers deeds, and each deed can be answered for
 * once: charge(...) uses it up, and the creature has to do it again before it can be charged again (no double jeopardy).
 *
 *   Set<Crime> open = Crimes.open(target, accuser);          // what this accuser could charge it with now
 *   if (Crimes.charge(target, Crime.THEFT, accuser)) ...     // true once per deed
 *   Crimes.commit(entity, Crime.FRAUD);                      // your power broke a rule: write the deed down
 *   Crimes.addInnate(Crime.ARSON, e -> e is a fire spirit);  // part of what it is: chargeable once per creature
 *   Crimes.lastHit(entity)   lastVictim(entity)   victims(entity)     // what it did last, whom it killed
 *
 * Assault belongs to whoever is attacked: only the victim and the victim's friends can charge it, for ASSAULT_TICKS after
 * a blow (or once, while the creature is after them). Everything else anybody can.
 *
 * What is noticed by itself: blows and kills, fire set on creatures and places, stealing powers (Casts whose name says
 * so), summoned dead, broken and crooked deals (the Mist Sphere's and SoulPact's), harm done to someone near their
 * Ritual Table. Saved with the creature; a player's crimes outlive the player. Guide: docs/pathways/chaos_mist/CHAOS_MIST.md.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Crimes {

    public enum Severity { PETTY, SERIOUS, GRAVE }

    public enum Crime {
        ASSAULT("Assault", Severity.PETTY, "It attacked you or someone with you."),
        THEFT("Theft", Severity.PETTY, "It took what was not its own."),
        FRAUD("Fraud", Severity.SERIOUS, "It broke a deal, or made a crooked one."),
        ARSON("Arson", Severity.SERIOUS, "It set a creature or a place on fire."),
        DESECRATION("Desecration", Severity.SERIOUS, "The dead are not left in peace."),
        MURDER("Murder", Severity.GRAVE, "It killed someone who should have lived."),
        BLASPHEMY("Blasphemy", Severity.GRAVE, "It serves what must not be served, or harmed someone at prayer.");

        public final String label, words;
        public final Severity severity;

        Crime(String label, Severity severity, String words) {
            this.label = label;
            this.severity = severity;
            this.words = words;
        }

        /** "assault": its icon and its mark carry this name. */
        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** How long a blow stays an Assault in progress. */
    public static int ASSAULT_TICKS = 200;
    /** How many of its dead a creature carries with it. */
    public static int VICTIMS_KEPT = 9;
    /** Harm within this many blocks of a Ritual Table the victim worships at is Blasphemy. */
    public static int PRAYER_RADIUS = 4;

    private static final String KEY = "circle_of_inevitability_crimes";
    private static final String HIT_AT = "HitAt", HIT_WHO = "HitWho", HIT_AMOUNT = "HitAmount", AIM_DONE = "AimDone";
    private static final String VICTIMS = "Victims", VICTIM_HEALTH = "VictimHealth", BETRAYED_BY = "BetrayedBy";
    /** A cast with one of these in its name took something from someone. */
    private static final List<String> STEALING = List.of("steal", "theft", "thief", "appropriat", "graz", "pickpocket", "swindle");
    /** Deities outside the order of the world. */
    private static final Set<String> OUTER_DEITIES = Set.of("circle_of_inevitability:circle_of_inevitability");

    private static final Map<Crime, List<Predicate<LivingEntity>>> INNATE = new EnumMap<>(Crime.class);

    static {
        addInnate(Crime.DESECRATION, e -> e.getType().builtInRegistryHolder().is(EntityTypeTags.UNDEAD));
        addInnate(Crime.DESECRATION, e -> Marionette.of(e).stream()
                .anyMatch(servant -> servant.getType().builtInRegistryHolder().is(EntityTypeTags.UNDEAD)));
        addInnate(Crime.ARSON, e -> e instanceof Blaze || e instanceof Ghast);
        addInnate(Crime.THEFT, e -> e instanceof EnderMan || e instanceof Fox fox && !fox.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty());
        addInnate(Crime.BLASPHEMY, e -> Beyonders.pathwayOf(e).equals("Eternal Aeon")
                || e instanceof ServerPlayer player && OUTER_DEITIES.contains(Worship.deityOf(player)));
        Casts.addAnyCasterListener((caster, sl, cast) -> {
            String name = cast.name().toLowerCase(Locale.ROOT);
            if (STEALING.stream().anyMatch(name::contains)) commit(caster, Crime.THEFT);
        });
        Contracts.onBroken((player, contract) -> {
            commit(player, Crime.FRAUD);
            if (player.level() instanceof ServerLevel sl && sl.getEntity(contract.mob()) instanceof LivingEntity mob) betrayed(mob, player);
        });
        Contracts.onSwindled((player, mob, tookEverything) -> commit(mob, Crime.FRAUD));
        Contracts.onCaught((player, mob, contract) -> commit(mob, Crime.FRAUD));
        Contracts.onMade((player, contract) -> {
            if (player.level() instanceof ServerLevel sl && sl.getEntity(contract.mob()) instanceof LivingEntity mob) Shade.raise(mob, Shade.PER_DEAL);
        });
        SoulPact.onMade((sl, pact, maker, signer) -> Shade.raise(signer, Shade.PER_DEAL));
    }

    private Crimes() {}

    /** Part of what it is: always a crime of it, charged once per creature. */
    public static void addInnate(Crime crime, Predicate<LivingEntity> rule) {
        INNATE.computeIfAbsent(crime, c -> new ArrayList<>()).add(rule);
    }

    // =========================
    // Reading
    // =========================

    private static CompoundTag record(LivingEntity entity) {
        return Shade.kept(entity).getCompoundOrEmpty(KEY);
    }

    private static void write(LivingEntity entity, java.util.function.Consumer<CompoundTag> change) {
        Shade.edit(entity, tag -> {
            CompoundTag crimes = tag.getCompoundOrEmpty(KEY);
            change.accept(crimes);
            tag.put(KEY, crimes);
        });
    }

    /** Everything it has done and is, answered for or not (Assault only while it is going on, whoever it is on). */
    public static Set<Crime> all(LivingEntity entity) {
        EnumSet<Crime> found = EnumSet.noneOf(Crime.class);
        for (Crime crime : Crime.values()) {
            if (crime == Crime.ASSAULT ? hitAge(entity) <= ASSAULT_TICKS : record(entity).getIntOr(crime.name(), 0) > 0 || innate(entity, crime))
                found.add(crime);
        }
        return found;
    }

    /** What 'accuser' could charge it with now, the gravest last. */
    public static Set<Crime> open(LivingEntity entity, @Nullable LivingEntity accuser) {
        EnumSet<Crime> found = EnumSet.noneOf(Crime.class);
        for (Crime crime : Crime.values()) if (isOpen(entity, crime, accuser)) found.add(crime);
        return found;
    }

    /** It did something it has not answered for, apart from fighting right now. */
    public static boolean isGuilty(LivingEntity entity) {
        for (Crime crime : Crime.values()) if (crime != Crime.ASSAULT && isOpen(entity, crime, null)) return true;
        return false;
    }

    public static boolean isOpen(LivingEntity entity, Crime crime, @Nullable LivingEntity accuser) {
        CompoundTag tag = record(entity);
        if (crime == Crime.ASSAULT) return assaults(entity, tag, accuser);
        if (tag.getIntOr(crime.name(), 0) > tag.getIntOr(crime.name() + "Done", 0)) return true;
        return innate(entity, crime) && !tag.getBooleanOr(crime.name() + "Innate", false);
    }

    private static boolean assaults(LivingEntity entity, CompoundTag tag, @Nullable LivingEntity accuser) {
        if (accuser == null) return false;
        if (tag.getIntOr(Crime.ASSAULT.name(), 0) > tag.getIntOr(Crime.ASSAULT.name() + "Done", 0) && hitAge(entity) <= ASSAULT_TICKS
                && sides(accuser, lastVictim(entity))) return true;
        return entity instanceof Mob mob && mob.getTarget() != null && !tag.getBooleanOr(AIM_DONE, false) && sides(accuser, mob.getTarget());
    }

    private static boolean sides(LivingEntity accuser, @Nullable LivingEntity victim) {
        return victim != null && (victim == accuser || Spells.isFriend(accuser, victim));
    }

    private static boolean innate(LivingEntity entity, Crime crime) {
        for (Predicate<LivingEntity> rule : INNATE.getOrDefault(crime, List.of())) if (rule.test(entity)) return true;
        return false;
    }

    /** Ticks since it last landed a blow (huge if never). */
    public static long hitAge(LivingEntity entity) {
        CompoundTag tag = record(entity);
        if (!tag.contains(HIT_AT)) return Long.MAX_VALUE;
        long age = entity.level().getGameTime() - tag.getLongOr(HIT_AT, 0L);
        return age < 0 ? Long.MAX_VALUE : age;
    }

    /** How hard its last blow was. */
    public static float lastHit(LivingEntity entity) {
        return record(entity).getFloatOr(HIT_AMOUNT, 0f);
    }

    /** Whom its last blow hit, or null when they are not here. */
    public static @Nullable LivingEntity lastVictim(LivingEntity entity) {
        UUID id = record(entity).read(HIT_WHO, UUIDUtil.CODEC).orElse(null);
        return id != null && entity.level() instanceof ServerLevel sl && sl.getEntity(id) instanceof LivingEntity victim ? victim : null;
    }

    /** The kinds of the last creatures it killed, newest last (at most VICTIMS_KEPT). */
    public static List<EntityType<?>> victims(LivingEntity entity) {
        List<EntityType<?>> out = new ArrayList<>();
        ListTag list = record(entity).getListOrEmpty(VICTIMS);
        for (int i = 0; i < list.size(); i++) {
            Identifier id = Identifier.tryParse(list.getStringOr(i, ""));
            if (id != null) BuiltInRegistries.ENTITY_TYPE.getOptional(id).ifPresent(out::add);
        }
        return out;
    }

    /** How much life the last one it killed had: what it took from them. */
    public static float lastVictimHealth(LivingEntity entity) {
        return record(entity).getFloatOr(VICTIM_HEALTH, 0f);
    }

    // =========================
    // Writing
    // =========================

    /** It did it (again). */
    public static void commit(LivingEntity entity, Crime crime) {
        if (entity.level().isClientSide()) return;
        write(entity, tag -> tag.putInt(crime.name(), tag.getIntOr(crime.name(), 0) + 1));
    }

    /** It answers for this crime now. False when there is nothing (left) to answer for. */
    public static boolean charge(LivingEntity entity, Crime crime, @Nullable LivingEntity accuser) {
        if (!isOpen(entity, crime, accuser)) return false;
        write(entity, tag -> {
            int done = tag.getIntOr(crime.name(), 0);
            boolean deed = done > tag.getIntOr(crime.name() + "Done", 0);
            tag.putInt(crime.name() + "Done", done);
            if (crime == Crime.ASSAULT) tag.putBoolean(AIM_DONE, true);
            else if (!deed) tag.putBoolean(crime.name() + "Innate", true);
        });
        return true;
    }

    /** 'by' broke a deal with 'victim': should they kill it too, that is Murder. */
    public static void betrayed(LivingEntity victim, LivingEntity by) {
        write(victim, tag -> tag.store(BETRAYED_BY, UUIDUtil.CODEC, by.getUUID()));
    }

    /** A clean record. */
    public static void forgive(LivingEntity entity) {
        Shade.edit(entity, tag -> tag.remove(KEY));
    }

    // =========================
    // What is noticed by itself
    // =========================

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onCrimesDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl) || !(event.getSource().getEntity() instanceof LivingEntity attacker)
                || attacker == victim || event.getAmount() <= 0) return;
        boolean fire = event.getSource().is(DamageTypeTags.IS_FIRE);
        boolean prayer = victim instanceof ServerPlayer praying && !(attacker instanceof Player p && p.isCreative())
                && !Worship.deityOf(praying).isEmpty() && Worship.tableNear(praying, PRAYER_RADIUS) != null;
        write(attacker, tag -> {
            tag.putLong(HIT_AT, sl.getGameTime());
            tag.putFloat(HIT_AMOUNT, event.getAmount());
            tag.store(HIT_WHO, UUIDUtil.CODEC, victim.getUUID());
            tag.putInt(Crime.ASSAULT.name(), tag.getIntOr(Crime.ASSAULT.name(), 0) + 1);
            if (fire) tag.putInt(Crime.ARSON.name(), tag.getIntOr(Crime.ARSON.name(), 0) + 1);
            if (prayer) tag.putInt(Crime.BLASPHEMY.name(), tag.getIntOr(Crime.BLASPHEMY.name(), 0) + 1);
        });
    }

    @SubscribeEvent
    public static void onCrimesFire(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof LivingEntity who && event.getPlacedBlock().getBlock() instanceof BaseFireBlock) commit(who, Crime.ARSON);
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onCrimesDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide() || !(event.getSource().getEntity() instanceof LivingEntity killer) || killer == dead) return;
        write(killer, tag -> {
            ListTag list = tag.getListOrEmpty(VICTIMS);
            list.add(StringTag.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType()).toString()));
            while (list.size() > VICTIMS_KEPT) list.remove(0);
            tag.put(VICTIMS, list);
            tag.putFloat(VICTIM_HEALTH, dead.getMaxHealth());
        });
        if (isMurder(killer, dead)) commit(killer, Crime.MURDER);
    }

    private static boolean isMurder(LivingEntity killer, LivingEntity dead) {
        if (dead instanceof Player || dead instanceof AbstractVillager) return true;
        if (dead instanceof OwnableEntity pet && pet.getOwnerReference() != null && pet.getOwner() != killer) return true;
        return killer.getUUID().equals(record(dead).read(BETRAYED_BY, UUIDUtil.CODEC).orElse(null));
    }

}
