package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Statue;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * What envies what. A new one is one line in ALL (name, what comes of it, what it does), a model "envy_<id>" and an icon "envy_<id>"
 * (tools/model_gen/patriarch_icons.py). It appears in the list by itself. The act answers false when there is nothing to envy.
 */
record EnviousThing(String id, String name, String description, Act act) {

    interface Act {
        boolean on(ServerPlayer caster, ServerLevel sl, LivingEntity target);
    }

    /** Whose shots fly away, and until when. */
    static final Map<UUID, Long> BIRDS = new HashMap<>();
    /** How each friend was, second by second (health, x, y, z), for "the end envies the beginning". */
    static final Map<UUID, Deque<double[]>> BEFORE = new HashMap<>();
    private static final Map<LivingEntity, Long> CHANGED = new HashMap<>();
    private static final Identifier MODIFIER = Identifier.fromNamespaceAndPath("circle_of_inevitability", "patriarch_envy_thing");

    static final List<EnviousThing> ALL = List.of(
            new EnviousThing("armour", "Its armour envies its sword", "Every piece turns inwards and cuts, 4 a second each, and protects nobody.",
                    (caster, sl, target) -> {
                        int pieces = 0;
                        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET})
                            if (!target.getItemBySlot(slot).isEmpty()) pieces++;
                        if (pieces == 0 && target.getArmorValue() <= 0) return false;
                        float cut = 4f * Math.max(1, pieces);
                        change(target, Attributes.ARMOR, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, 120);
                        Later.times(sl, 0, 20, 6, step -> {
                            if (!target.isAlive() || target.level() != sl) return;
                            target.invulnerableTime = 0;
                            Spells.strikeTrue(caster, target, cut);
                        });
                        PatriarchFx.on(sl, "envy_armour", target, 0.5, 120);
                        return true;
                    }),
            new EnviousThing("shadow", "Its shadow envies its body", "The shadow gets up with half its health and strength and wants its place.",
                    (caster, sl, target) -> {
                        float strength = target.getAttribute(Attributes.ATTACK_DAMAGE) == null ? 3f : (float) target.getAttributeValue(Attributes.ATTACK_DAMAGE);
                        Mob shadow = Construct.of(EntityTypes.ZOMBIE).health(Math.min(1000, target.getMaxHealth() / 2)).damage(Math.max(3f, strength / 2))
                                .lasts(400).limit("patriarch_shadow_self", 3).build(caster, sl, target.position().add(1.2, 0, 0), target.getYRot());
                        if (shadow == null) return false;
                        shadow.setTarget(target);
                        Taunt.apply(shadow, target, 400);
                        PatriarchFx.on(sl, "envy_shadow", shadow, 0.5, 400);
                        return true;
                    }),
            new EnviousThing("arrows", "Its arrows envy the birds", "For 15 seconds whatever it shoots flies away and is never seen again.",
                    (caster, sl, target) -> {
                        BIRDS.put(target.getUUID(), sl.getGameTime() + 300);
                        PatriarchFx.on(sl, "envy_wings", target, 1.1, 300);
                        return true;
                    }),
            new EnviousThing("small", "The small envies the great", "It shrinks to half and does half. The smallest creature near it grows to twice its size.",
                    (caster, sl, target) -> {
                        change(target, Attributes.SCALE, -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, 400);
                        change(target, Attributes.ATTACK_DAMAGE, -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, 400);
                        LivingEntity small = sl.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(10),
                                        one -> one != target && one != caster && one.isAlive() && one.getBbHeight() < target.getBbHeight()).stream()
                                .min(Comparator.comparingDouble(LivingEntity::getBbHeight)).orElse(null);
                        if (small != null) {
                            change(small, Attributes.SCALE, 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, 400);
                            PatriarchFx.on(sl, "envy_scales", small, 1.2, 40);
                        }
                        PatriarchFx.on(sl, "envy_scales", target, 1.2, 40);
                        return true;
                    }),
            new EnviousThing("ground", "Stone envies water", "The ground under it flows. It sinks in and is held for 5 seconds.",
                    (caster, sl, target) -> {
                        if (!Statue.hold(target, "patriarch_sunk", Spells.isBoss(target) ? 50 : 100, 0f)) return false;
                        PatriarchFx.on(sl, "envy_ground", target, 0.0, 100);
                        return true;
                    }),
            new EnviousThing("sky", "Night envies day", "For 30 seconds, within 64 blocks: at night the undead burn, by day nobody sees far.",
                    (caster, sl, target) -> {
                        boolean night = !sl.isBrightOutside();
                        Vec3 middle = target.position();
                        Later.times(sl, 0, 20, 30, step -> {
                            for (LivingEntity one : Spells.enemiesAround(caster, sl, middle, 64)) {
                                if (night) {
                                    if (BodyKind.of(one) == BodyKind.UNDEAD) one.setRemainingFireTicks(40);
                                } else {
                                    one.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false));
                                    if (one instanceof Mob mob && mob.getTarget() != null && mob.distanceToSqr(mob.getTarget()) > 36) mob.setTarget(null);
                                }
                            }
                        });
                        PatriarchFx.at(sl, "envy_sky", middle.add(0, 8, 0), 0f, 600);
                        return true;
                    }),
            new EnviousThing("hourglass", "The end envies the beginning",
                    "An enemy has to start over: blessings and whatever it was doing are gone. A friend is as they were 10 seconds ago.",
                    (caster, sl, target) -> {
                        if (Spells.isFriend(caster, target) || target == caster) {
                            Deque<double[]> was = BEFORE.get(target.getUUID());
                            if (was == null || was.isEmpty()) return false;
                            double[] then = was.peekFirst();
                            target.teleportTo(then[1], then[2], then[3]);
                            target.setHealth((float) Math.max(target.getHealth(), Math.min(then[0], target.getMaxHealth())));
                            for (MobEffectInstance effect : Spells.harmfulEffects(target)) target.removeEffect(effect.getEffect());
                        } else {
                            for (MobEffectInstance effect : List.copyOf(target.getActiveEffects()))
                                if (effect.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) target.removeEffect(effect.getEffect());
                            target.stopUsingItem();
                            target.setAbsorptionAmount(0);
                            Silence.apply(target, 20);
                            if (target instanceof Mob mob) mob.setTarget(null);
                        }
                        PatriarchFx.on(sl, "envy_hourglass", target, 1.2, 40);
                        return true;
                    }));

    static EnviousThing of(String id) {
        return ALL.stream().filter(one -> one.id.equals(id)).findFirst().orElse(ALL.get(0));
    }

    private static void change(LivingEntity one, Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation, int ticks) {
        AttributeInstance instance = one.getAttribute(attribute);
        if (instance == null) return;
        instance.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER, amount, operation));
        CHANGED.put(one, one.level().getGameTime() + ticks);
    }

    /** Once a second. */
    static void second(net.minecraft.server.MinecraftServer server) {
        for (Iterator<Map.Entry<LivingEntity, Long>> all = CHANGED.entrySet().iterator(); all.hasNext(); ) {
            Map.Entry<LivingEntity, Long> one = all.next();
            if (!one.getKey().isRemoved() && one.getKey().level().getGameTime() < one.getValue()) continue;
            restore(one.getKey());
            all.remove();
        }
        // how each Patriarch of Sequence 1 and whoever stands with them was
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!Patriarch.isPatriarch(player, Patriarch.LEVIATHAN) || !(player.level() instanceof ServerLevel sl)) continue;
            List<LivingEntity> friends = new ArrayList<>(Spells.alliesAround(player, sl, player.position(), 64));
            if (!friends.contains(player)) friends.add(player);
            for (LivingEntity one : friends) {
                Deque<double[]> was = BEFORE.computeIfAbsent(one.getUUID(), id -> new ArrayDeque<>());
                was.addLast(new double[]{one.getHealth(), one.getX(), one.getY(), one.getZ()});
                while (was.size() > 10) was.removeFirst();
            }
        }
    }

    private static void restore(LivingEntity one) {
        for (Holder<Attribute> attribute : List.of(Attributes.ARMOR, Attributes.SCALE, Attributes.ATTACK_DAMAGE)) {
            AttributeInstance instance = one.getAttribute(attribute);
            if (instance != null) instance.removeModifier(MODIFIER);
        }
    }

    static void forget(LivingEntity one) {
        BIRDS.remove(one.getUUID());
        BEFORE.remove(one.getUUID());
        if (CHANGED.remove(one) != null) restore(one);
    }

    static void stops() {
        CHANGED.keySet().forEach(EnviousThing::restore);
        CHANGED.clear();
        BIRDS.clear();
        BEFORE.clear();
    }
}
