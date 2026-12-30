package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Territory;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.Disordered;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Key 7 of the Chaos Mist Pathway, the blasphemies (Sequence 2): Deconstruct (a pair of opposites stops being different for
 * everyone in the area, the caster too) and Profane the Sacred (one creature loses what holds it above you).
 *
 *   ChaosMistPathwayOpposites.dissolved(entity, Pair.FRIEND_FOE)    that pair is no pair where it stands
 *
 * A new pair: one line in Pair and its meaning in tick(...) or an event below.
 */
final class ChaosMistPathwayOpposites {

    static final int DECONSTRUCT_COST = 30000, DECONSTRUCT_TICKS = 400;
    static final double DECONSTRUCT_RADIUS = 32;
    static final float LIGHT_DARK_LEFT = 0.5f;
    static final int PROFANE_COST = 25000, PROFANE_TICKS = 300;
    static final double PROFANE_RANGE = 32;

    /** The Pathways whose spells are light or darkness. */
    static final Set<String> LIGHT_AND_DARK = Set.of("Sun", "Twilight Giant", "Darkness", "Servant Of Concealment", "Hanged Man", "Moon");

    enum Pair {
        LIGHT_SHADOW("Light and Shadow", "Nobody can be hidden or revealed, and spells of the Pathways of light and darkness do half their damage."),
        SACRED_PROFANE("Sacred and Profane", "Blessings and curses both fall away and none take hold. Nobody's corruption rises or falls."),
        FRIEND_FOE("Friend and Foe", "Nobody has a side. Area abilities hit their caster's allies too, and mobs attack whatever is nearest."),
        ATTACK_DEFENCE("Attack and Defence", "Armour, wards and damage bonuses all count for nothing: every blow does exactly its plain damage."),
        ORDER_DISORDER("Order and Disorder", "Decrees, laws, domains and fields of disorder all stop working.");

        final String title, words;

        Pair(String title, String words) {
            this.title = title;
            this.words = words;
        }

        String icon() {
            return ChaosMistPathwayFx.SMALL + "pair_" + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static final class Field {
        final UUID caster;
        final ServerLevel level;
        final Vec3 center;
        final Pair pair;
        final long until;
        final Map<UUID, Integer> corruption = new HashMap<>();

        Field(UUID caster, ServerLevel level, Vec3 center, Pair pair, long until) {
            this.caster = caster;
            this.level = level;
            this.center = center;
            this.pair = pair;
            this.until = until;
        }
    }

    private static final List<Field> FIELDS = new ArrayList<>();
    /** The plain damage of the blow being dealt now, by victim. */
    private static final Map<UUID, Float> PLAIN = new HashMap<>();

    static {
        Spells.addSidelessCheck(entity -> dissolved(entity, Pair.FRIEND_FOE));
        Decree.addImmunity((owner, entity, rule) -> dissolved(entity, Pair.ORDER_DISORDER));
        Disordered.addImmunity(entity -> dissolved(entity, Pair.ORDER_DISORDER));
    }

    private ChaosMistPathwayOpposites() {}

    // =========================
    // Deconstruct
    // =========================

    static AbilityWheel.Result deconstruct(ServerPlayer player, ServerLevel sl) {
        AbilityList list = AbilityList.create("truth_deconstruct").title("Deconstruct").hint("Within " + (int) DECONSTRUCT_RADIUS + " blocks, for everyone");
        for (Pair pair : Pair.values()) list.row(pair.icon(), pair.title, DECONSTRUCT_TICKS / 20 + " s").description(pair.words);
        list.onPick((p, picks) -> {
            if (!picks.isEmpty() && Spells.paySpirituality(p, DECONSTRUCT_COST)) dissolve(p, (ServerLevel) p.level(), Pair.values()[picks.getFirst()]);
        }).open(player);
        return AbilityWheel.Result.FREE;
    }

    static void dissolve(LivingEntity caster, ServerLevel sl, Pair pair) {
        FIELDS.removeIf(f -> f.caster.equals(caster.getUUID()) && f.pair == pair);
        Field field = new Field(caster.getUUID(), sl, caster.position(), pair, sl.getGameTime() + DECONSTRUCT_TICKS);
        FIELDS.add(field);
        ChaosMistPathwayFxHighest.deconstruct(sl, caster, pair, DECONSTRUCT_RADIUS, DECONSTRUCT_TICKS);
        if (caster instanceof ServerPlayer player) HudTimer.show(player, "truth_" + pair.name(), pair.title.replace(" and", ","), DECONSTRUCT_TICKS, ChaosMistPathwayFx.PALE);
        for (LivingEntity one : inside(field)) {
            if (one instanceof ServerPlayer player) Spells.tell(player, Component.literal(pair.title + ": there is no difference here."));
            if (pair == Pair.ATTACK_DEFENCE) Dispel.statuses(one);
        }
        if (pair == Pair.ORDER_DISORDER) Zone.closeNear(sl, field.center, DECONSTRUCT_RADIUS, owner -> true);
        tick(field);
    }

    static boolean dissolved(@Nullable Entity entity, Pair pair) {
        if (FIELDS.isEmpty() || entity == null) return false;
        for (Field field : FIELDS) if (field.pair == pair && field.level == entity.level()
                && field.center.distanceToSqr(entity.position()) <= DECONSTRUCT_RADIUS * DECONSTRUCT_RADIUS) return true;
        return false;
    }

    private static List<LivingEntity> inside(Field field) {
        return field.level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(field.center, DECONSTRUCT_RADIUS * 2, DECONSTRUCT_RADIUS * 2, DECONSTRUCT_RADIUS * 2),
                e -> e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand) && e.position().distanceToSqr(field.center) <= DECONSTRUCT_RADIUS * DECONSTRUCT_RADIUS);
    }

    /** Every 5 ticks. */
    static void serverTick(long time) {
        PLAIN.clear();
        if (FIELDS.isEmpty() || time % 5 != 0) return;
        FIELDS.removeIf(f -> f.until <= f.level.getGameTime());
        for (Field field : List.copyOf(FIELDS)) tick(field);
    }

    private static void tick(Field field) {
        boolean second = field.level.getGameTime() % 20 < 5;
        List<LivingEntity> all = inside(field);
        switch (field.pair) {
            case LIGHT_SHADOW -> {
                for (LivingEntity one : all) {
                    if (Concealment.isHidden(one)) Concealment.reveal(one);
                    one.removeEffect(MobEffects.INVISIBILITY);
                    one.removeEffect(MobEffects.GLOWING);
                }
            }
            case SACRED_PROFANE -> {
                field.corruption.keySet().retainAll(all.stream().map(Entity::getUUID).toList());       // out there it changes again
                for (LivingEntity one : all) {
                    one.removeAllEffects();
                    if (!(one instanceof ServerPlayer player)) continue;
                    int first = field.corruption.computeIfAbsent(player.getUUID(), id -> SoulCore.getCorruption(player));
                    if (SoulCore.getCorruption(player) != first) SoulCore.setCorruption(player, first);
                }
            }
            case FRIEND_FOE -> {
                if (!second) break;
                for (LivingEntity one : all) {
                    if (!(one instanceof Mob mob)) continue;
                    List<LivingEntity> others = new ArrayList<>(all);
                    others.remove(mob);
                    others.removeIf(o -> o instanceof Player p && p.isCreative());
                    LivingEntity nearest = Spells.nearest(others, mob);
                    if (nearest != null) Taunt.apply(mob, nearest, 40);
                }
            }
            case ORDER_DISORDER -> {
                Zone.closeNear(field.level, field.center, DECONSTRUCT_RADIUS, owner -> true);
                for (LivingEntity one : all) Disordered.clear(one);
            }
            default -> { }
        }
    }

    /** Before anything changes the blow: how much it is by itself. A raised shield is a defence like any other. */
    static void attacked(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (FIELDS.isEmpty() || !dissolved(victim, Pair.ATTACK_DEFENCE)) return;
        if (victim.isBlocking()) victim.stopUsingItem();
        if (victim.invulnerableTime > 10 && !event.getSource().is(DamageTypeTags.BYPASSES_COOLDOWN)) PLAIN.remove(victim.getUUID());   // the rest of the last blow
        else PLAIN.put(victim.getUUID(), event.getAmount());
    }

    /** Where blessings and curses are the same, neither takes hold. */
    static void applicable(MobEffectEvent.Applicable event) {
        if (!FIELDS.isEmpty() && dissolved(event.getEntity(), Pair.SACRED_PROFANE)) event.setResult(Result.DENY);
    }

    static void hurt(LivingHurtEvent event) {
        if (FIELDS.isEmpty() || !(event.getSource().getEntity() instanceof LivingEntity attacker) || !Spells.isSpellHit(event.getEntity())
                || !dissolved(event.getEntity(), Pair.LIGHT_SHADOW)) return;
        String pathway = attacker instanceof Player player ? SoulCore.getPathway(player) : Beyonders.pathwayOf(attacker);
        if (pathway != null && LIGHT_AND_DARK.contains(pathway)) event.setAmount(event.getAmount() * LIGHT_DARK_LEFT);
    }

    /** After armour, wards and bonuses: exactly the plain damage again. */
    static void damaged(LivingDamageEvent event) {
        Float plain = PLAIN.remove(event.getEntity().getUUID());
        if (plain != null && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) event.setAmount(plain);
    }

    // =========================
    // Profane the Sacred
    // =========================

    static AbilityWheel.Result profane(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, PROFANE_RANGE);
        if (target == null) target = AimCreature.pick(player, sl, PROFANE_RANGE, 5);
        if (target == null) return ChaosMistPathway.refuse(player, "Look at the one who thinks itself above you.");
        profane(player, sl, target);
        return AbilityWheel.Result.DONE;
    }

    static void profane(LivingEntity caster, ServerLevel sl, LivingEntity target) {
        int fallen = Dispel.boons(target) + Dispel.statuses(target);
        if (target instanceof Player other) {
            if (Form.current(other) != null) {
                Form.end(other);
                fallen++;
            }
            if (ChaosMistPathwayOverseer.oversees(other)) {
                ChaosMistPathwayOverseer.end(other);
                fallen++;
            }
        }
        if (GiantForm.isGiant(target)) {
            GiantForm.end(target);
            fallen++;
        }
        if (Territory.isOpen(target)) {
            Territory.close(target);
            fallen++;
        }
        fallen += Zone.closeNear(sl, target.position(), 48, owner -> owner == target);
        SequenceGap.level(target, SequenceGap.sequenceOf(caster), PROFANE_TICKS);
        ChaosMistPathwayFxHighest.profaned(sl, caster, target);
        Spells.tell(caster, Component.literal(ChaosMistPathwayTable.name(target) + " is no better than you."
                + (fallen == 0 ? "" : " " + fallen + (fallen == 1 ? " thing" : " things") + " that held it up fell.")));
        if (target instanceof ServerPlayer other) Spells.tell(other, Component.literal("What was sacred about you is gone."));
    }

    static void clear() {
        FIELDS.clear();
        PLAIN.clear();
    }

    static void clearState(Player player) {
        FIELDS.removeIf(f -> f.caster.equals(player.getUUID()));
    }
}
