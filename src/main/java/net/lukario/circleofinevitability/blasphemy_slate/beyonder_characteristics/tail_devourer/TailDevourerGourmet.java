package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Cases;
import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.network.CMobStatsPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Corrosion;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Marks;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Soaked;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.lukario.circleofinevitability.status.WeaknessTable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Key 3, Gourmet (Sequence 7): knows what everything is and what it goes with. What creatures remember: Memories. What two harmful
 * effects make of each other: Pairings.
 * Rules and numbers: docs/pathways/tail_devourer/TAIL_DEVOURER.md.
 */
final class TailDevourerGourmet implements TailDevourerPart {

    static final int MENU_COST = 150;
    static final int MEMORY_COST = 200;
    static final int SEASON_COST = 250;
    static final int PAIRING_COST = 300;
    static final int BACK_COST = 200;

    // Read the Menu
    static final int MENU_TICKS = 400, MENU_EVERY = 5;
    static final double MENU_RANGE = 32, MENU_ANGLE = 4;
    /** So long after it was last looked at it is still read (ticks), and so much more it takes from the reader. */
    static final int READ_TICKS = 600;
    static final float READ_BONUS = 0.15f;
    private static final int CARD_TICKS = 30, HEAVY = 12;
    private static final String READ = "tail_devourer_read", MENU_TIMER = "tail_devourer_menu";

    // Season
    static final double SEASON_RANGE = 16;
    static final int SEASON_TICKS = 240;
    static final String SALT = "salt", PEPPER = "pepper", ICE = "ice", CHILI = "chili", VINEGAR = "vinegar";
    static final int SNEEZE_EVERY = 60, FIRST_SNEEZE = 20, SNEEZE_HUSH = 10;
    static final double ICE_SLOW = -0.2, VINEGAR_ARMOUR = 0.5;
    static final float CHILI_DAMAGE = 2;
    private static final Identifier ICED = Physique.id("tail_devourer_iced"), SOURED = Physique.id("tail_devourer_vinegar");

    // Pairing, Send It Back
    static final double PAIRING_RANGE = 20, PAIRING_ANGLE = 5, BACK_RANGE = 20;
    private static final int BACK_CORRODES = 200;

    /** What hurts it most, for the card: the first that fits. */
    private static final WeaknessTable HURTS_MOST = WeaknessTable.otherwise("plain steel")
            .rule("cold and water", one -> one.is(EntityTypeTags.FREEZE_HURTS_EXTRA_TYPES))
            .rule("water", LivingEntity::isSensitiveToWater)
            .rule("holy light, sunlight, a Smite blade", one -> one.is(EntityTypeTags.SENSITIVE_TO_SMITE))
            .rule("a Bane of Arthropods blade", one -> one.is(EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS))
            .rule("a trident with Impaling", one -> one.is(EntityTypeTags.SENSITIVE_TO_IMPALING))
            .rule("whatever ignores armour (Crunch, vinegar)", one -> one.getArmorValue() >= HEAVY || BodyKind.of(one) == BodyKind.CONSTRUCT)
            .rule("fire", TailDevourerGourmet::isColdOrWet);

    /** Which spice goes on whom: the first that fits. */
    private static final WeaknessTable SPICES = WeaknessTable.otherwise(PEPPER)
            .rule(SALT, one -> BodyKind.of(one) == BodyKind.UNDEAD)
            .rule(ICE, TailDevourerGourmet::burns)
            .rule(SALT, one -> BodyKind.of(one) == BodyKind.SPIRIT)
            .rule(VINEGAR, one -> BodyKind.of(one) == BodyKind.CONSTRUCT)
            .rule(CHILI, TailDevourerGourmet::isColdOrWet)
            .rule(VINEGAR, one -> one.getArmorValue() >= HEAVY);

    private record Seasoned(LivingEntity one, LivingEntity cook, ServerLevel sl, String spice, long begins, int ticks) {}

    private static final Map<UUID, Seasoned> SEASONED = new HashMap<>();
    /** Until when each reader's menu is open. */
    private static final Map<UUID, Long> READING = PlayerMap.untilLogout();

    // =========================
    // Read the Menu
    // =========================

    static AbilityWheel.Result readTheMenu(ServerPlayer player, ServerLevel sl) {
        long until = sl.getGameTime() + MENU_TICKS;
        READING.put(player.getUUID(), until);
        TailDevourerFx.readTheMenu(player, sl, MENU_TICKS);
        HudTimer.show(player, MENU_TIMER, "Menu", MENU_TICKS, TailDevourerFx.COPPER & 0xFFFFFF);
        Later.repeat(sl, MENU_EVERY, MENU_TICKS, tick -> {
            if (READING.getOrDefault(player.getUUID(), 0L) != until || !Spells.casterStillHere(player, sl)) return false;
            LivingEntity target = AimCreature.pick(player, sl, MENU_RANGE, MENU_ANGLE);
            if (target != null && !Information.blocked(player, target)) read(player, target);
            return true;
        });
        return AbilityWheel.Result.DONE;
    }

    /** Its card at the side of the reader's screen, and from now on they know where to cut. */
    static void read(ServerPlayer player, LivingEntity target) {
        Marks.add(target, player, READ, 1, READ_TICKS);
        PacketHandler.sendToPlayer(new CMobStatsPacket(target.getId(), String.join("\n", card(player, target)), CARD_TICKS), player);
    }

    static boolean hasRead(LivingEntity reader, LivingEntity one) {
        return Marks.count(one, reader, READ) > 0;
    }

    static List<String> card(LivingEntity reader, LivingEntity target) {
        List<String> card = new ArrayList<>();
        card.add("§6" + target.getDisplayName().getString());
        card.add("§7Health: §f" + (int) Math.ceil(target.getHealth()) + " / " + (int) Math.ceil(target.getMaxHealth())
                + (TailDevourerGlutton.isDone(target) && !SequenceGap.stronger(target, reader) ? " §c(ready to be finished)" : ""));
        card.add("§7Hurt most by: §f" + HURTS_MOST.of(target));
        Tastes.Taste taste = Tastes.of(target);
        card.add("§7Taste: §f" + (taste == null ? "nothing special" : taste.name()));
        if (taste != null) card.add("§8  " + taste.gift().text);
        card.add("§7Safe to eat: §f" + safeToEat(reader, target));
        List<String> dishes = dishesWith(target);
        if (!dishes.isEmpty()) card.add("§7Goes into: §f" + String.join(", ", dishes));
        return card;
    }

    private static String safeToEat(LivingEntity reader, LivingEntity target) {
        if (Cases.isIll(target)) return TailDevourer.sequenceOf(reader) > TailDevourer.SEA_MONSTER ? "§cno, it is sick" : "yes, though it is sick";
        if (SequenceGap.stronger(target, reader)) return "§cit may well eat you";
        return switch (BodyKind.of(target)) {
            case UNDEAD -> "yes, but it has been off for a while";
            case SPIRIT -> "yes, there is hardly anything to it";
            case CONSTRUCT -> "yes, mind your teeth";
            default -> "yes";
        };
    }

    /** The dishes a cut of it goes into. */
    static List<String> dishesWith(LivingEntity target) {
        String cut = Cuts.idOf(target);
        if (cut.isEmpty()) return List.of();
        List<String> dishes = new ArrayList<>();
        if (Tastes.byId(cut) != null) dishes.add("field dishes");
        var stack = Cuts.ofId(cut, 1);
        for (Signatures.Signature dish : Signatures.all()) if (dish.needs.stream().anyMatch(need -> need.fits().test(stack))) dishes.add(dish.name);
        return dishes;
    }

    /** Whoever has read you knows where to cut. */
    @Override public void hurt(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof LivingEntity attacker && hasRead(attacker, event.getEntity())) event.setAmount(event.getAmount() * (1 + READ_BONUS));
    }

    // =========================
    // Taste of Memory
    // =========================

    static AbilityWheel.Result tasteOfMemory(ServerPlayer player, ServerLevel sl) {
        Memories.Memory memory = Memories.of(player);
        if (memory == null) return TailDevourer.refuse(player, "There is no taste left on your tongue. Bite or kill something first.");
        if (!memory.lines().isEmpty()) {
            player.sendSystemMessage(Component.literal(memory.name() + " remembers:"));
            memory.lines().forEach(player::sendSystemMessage);
            TailDevourerFx.memory(player, sl, player.getEyePosition());
        } else {
            List<String> places = Memories.placesOf(memory.type(), sl);
            if (places.isEmpty()) return TailDevourer.refuse(player, memory.name() + " knew nothing of this world.");
            Memories.lead(player, sl, memory, places);
        }
        Memories.forget(player.getUUID());
        return AbilityWheel.Result.DONE;
    }

    /** Teeth closed on it, or it is dead: its memory is on the tongue of a Gourmet. */
    static void tasted(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        if (caster instanceof ServerPlayer player && caster != target && TailDevourer.sequenceOf(player) <= TailDevourer.GOURMET) Memories.taste(player, target, sl);
    }

    @Override public void died(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer killer && event.getEntity().level() instanceof ServerLevel sl && TailDevourer.isTailDevourer(killer, TailDevourer.GOURMET))
            tasted(killer, event.getEntity(), sl);
        Seasoned dead = SEASONED.get(event.getEntity().getUUID());
        if (dead != null) unseason(dead);
    }

    // =========================
    // Season
    // =========================

    static AbilityWheel.Result season(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, SEASON_RANGE);
        if (target == null) return TailDevourer.refuse(player, "Nobody to season.");
        String spice = season(player, target, sl);
        Spells.tell(player, Component.literal(switch (spice) {
            case SALT -> "Salt. It cannot heal.";
            case ICE -> "Ice. Its fire does nothing.";
            case CHILI -> "Chili. It burns, and water does not help.";
            case VINEGAR -> "Vinegar. Its armour counts for half.";
            default -> "Pepper. It cannot stop sneezing.";
        }));
        return AbilityWheel.Result.DONE;
    }

    /** The right spice for it, for 12 seconds. A new pinch replaces the old one. Which one it was. */
    static String season(LivingEntity cook, LivingEntity target, ServerLevel sl) {
        String spice = spiceFor(target);
        season(cook, target, sl, spice, SEASON_TICKS);
        return spice;
    }

    private static void season(LivingEntity cook, LivingEntity target, ServerLevel sl, String spice, int ticks) {
        Seasoned before = SEASONED.get(target.getUUID());
        if (before != null) unseason(before);
        SEASONED.put(target.getUUID(), new Seasoned(target, cook, sl, spice, sl.getGameTime(), ticks));
        TailDevourerFx.season(cook, target, sl, spice);
        switch (spice) {
            case SALT -> NoHeal.apply(target, ticks);
            case ICE -> {
                target.clearFire();
                Physique.keep(target, Attributes.MOVEMENT_SPEED, ICED, ICE_SLOW, Operation.ADD_MULTIPLIED_TOTAL, true);
            }
            case VINEGAR -> TailDevourerGlutton.soften(target, SOURED, VINEGAR_ARMOUR, ticks);
            default -> {}
        }
    }

    static String spiceFor(LivingEntity one) {
        return SPICES.of(one);
    }

    /** Whether it has a spice on it now (Flambé does twice as much to it). */
    static boolean isSeasoned(LivingEntity one) {
        return SEASONED.containsKey(one.getUUID());
    }

    /** The spice on it now, "" for none. */
    static String spiceOn(LivingEntity one) {
        Seasoned seasoned = SEASONED.get(one.getUUID());
        return seasoned == null ? "" : seasoned.spice;
    }

    static void unseason(LivingEntity one) {
        Seasoned seasoned = SEASONED.get(one.getUUID());
        if (seasoned != null) unseason(seasoned);
    }

    private static void unseason(Seasoned seasoned) {
        SEASONED.remove(seasoned.one.getUUID(), seasoned);
        if (seasoned.spice.equals(ICE)) Physique.remove(seasoned.one, Attributes.MOVEMENT_SPEED, ICED);
    }

    /** Fire is what it lives by: on fire, born of it, or a Red Priest. */
    private static boolean burns(LivingEntity one) {
        return one.isOnFire() || one.is(EntityTypeTags.FREEZE_HURTS_EXTRA_TYPES) || one.getType() == EntityTypes.GHAST || "Red Priest".equals(Beyonders.pathwayOf(one));
    }

    private static boolean isColdOrWet(LivingEntity one) {
        return Soaked.isSoaked(one) || one.getTicksFrozen() > 0 || one.is(EntityTypeTags.FREEZE_IMMUNE_ENTITY_TYPES) && !Spells.isBoss(one) || one.is(EntityTypeTags.AQUATIC);
    }

    @Override public void serverTick(long time) {
        if (SEASONED.isEmpty()) return;
        for (Seasoned seasoned : List.copyOf(SEASONED.values())) {
            int age = (int) (seasoned.sl.getGameTime() - seasoned.begins);
            if (age >= seasoned.ticks || !Spells.casterStillHere(seasoned.one, seasoned.sl)) {
                unseason(seasoned);
                continue;
            }
            works(seasoned, age);
        }
    }

    private static void works(Seasoned seasoned, int age) {
        LivingEntity one = seasoned.one;
        boolean sneezes = seasoned.spice.equals(PEPPER) && age % SNEEZE_EVERY == FIRST_SNEEZE;
        if (sneezes) Intentions.breakOff(one, seasoned.sl, SNEEZE_HUSH);
        if (sneezes || !seasoned.spice.equals(PEPPER) && age % 20 == 10) TailDevourerFx.seasoned(one, seasoned.sl, seasoned.spice);
        if (seasoned.spice.equals(ICE) && one.isOnFire()) one.clearFire();
        if (seasoned.spice.equals(CHILI) && age % 20 == 19) eats(seasoned.cook, one, seasoned.sl, CHILI_DAMAGE * TailDevourer.growth(seasoned.cook, TailDevourer.GOURMET));
    }

    /** Harm from within: the cook's, and no armour helps. It never shields from the next blow. */
    static void eats(LivingEntity cook, LivingEntity one, ServerLevel sl, float damage) {
        one.invulnerableTime = 0;
        one.hurtServer(sl, sl.damageSources().indirectMagic(cook, cook), damage);
        one.invulnerableTime = 0;
    }

    /** The fire of whoever has ice on them does nothing. */
    @Override public boolean attacked(LivingAttackEvent event) {
        return !SEASONED.isEmpty() && event.getSource().is(DamageTypeTags.IS_FIRE) && event.getSource().getEntity() instanceof LivingEntity burner && spiceOn(burner).equals(ICE);
    }

    // =========================
    // Pairing
    // =========================

    static AbilityWheel.Result pairing(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = AimCreature.pick(player, sl, PAIRING_RANGE, PAIRING_ANGLE);
        if (target == null) return TailDevourer.refuse(player, "Look at an enemy or a friend.");
        if (Spells.isFriend(player, target)) {
            if (!Pairings.friend(player, target, sl)) return TailDevourer.refuse(player, "A friend needs two good effects for that.");
            return AbilityWheel.Result.DONE;
        }
        if (!Spells.isEnemy(player, target)) return TailDevourer.refuse(player, "Look at an enemy or a friend.");
        if (!Pairings.pair(player, target, sl)) return TailDevourer.refuse(player, "There is only a pairing where two harmful things meet.");
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Send It Back
    // =========================

    static AbilityWheel.Result sendItBack(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, BACK_RANGE);
        if (target == null) return TailDevourer.refuse(player, "Nobody to send it back to.");
        if (sendBack(player, target, sl) == 0) return TailDevourer.refuse(player, "There is nothing on you to complain about.");
        return AbilityWheel.Result.DONE;
    }

    /** Everything harmful on the caster is on the other one instead. How many things that were. */
    static int sendBack(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        int sent = 0;
        if (Blind.isBlind(caster)) {                                        // before the effects: a mob is blinded in its own way
            Blind.apply(target, Blind.ticksLeft(caster));
            Blind.remove(caster);
            sent++;
        }
        if (Fear.isAfraid(caster)) {
            Fear.apply(target, caster, Fear.ticksLeft(caster));
            Fear.end(caster);
            sent++;
        }
        for (MobEffectInstance effect : Spells.harmfulEffects(caster)) {
            caster.removeEffect(effect.getEffect());
            target.addEffect(new MobEffectInstance(effect), caster);
            sent++;
        }
        if (caster.isOnFire()) {
            target.igniteForTicks(Math.max(20, caster.getRemainingFireTicks()));
            caster.clearFire();
            sent++;
        }
        if (caster.getTicksFrozen() > 0) {
            target.setTicksFrozen(Math.max(target.getTicksFrozen(), caster.getTicksFrozen()));
            caster.setTicksFrozen(0);
            sent++;
        }
        if (Bleeding.isBleeding(caster)) {
            Bleeding.apply(target, caster, Bleeding.ticksLeft(caster), Bleeding.perSecond(caster));
            Bleeding.remove(caster);
            sent++;
        }
        if (Corrosion.isCorroding(caster)) {
            Corrosion.apply(target, caster, Corrosion.perSecond(caster), 0, BACK_CORRODES);
            Corrosion.remove(caster);
            sent++;
        }
        if (NoHeal.isApplied(caster)) {
            NoHeal.apply(target, NoHeal.ticksLeft(caster));
            NoHeal.remove(caster);
            sent++;
        }
        if (Vulnerable.extra(caster) > 0) {
            Vulnerable.add(target, Vulnerable.extra(caster), Vulnerable.extra(caster), Vulnerable.ticksLeft(caster));
            Vulnerable.remove(caster);
            sent++;
        }
        if (Misfortune.level(caster) > 0) {
            Misfortune.add(target, caster, Misfortune.level(caster), Misfortune.level(caster), Misfortune.ticksLeft(caster));
            Misfortune.clear(caster);
            sent++;
        }
        Seasoned mine = SEASONED.get(caster.getUUID());
        if (mine != null) {
            season(caster, target, sl, mine.spice, Math.max(20, mine.ticks - (int) (sl.getGameTime() - mine.begins)));
            unseason(mine);
            sent++;
        }
        if (sent > 0) TailDevourerFx.sendItBack(caster, target, sl);
        return sent;
    }

    // =========================
    // Moments
    // =========================

    @Override public void clearState(Player player) {
        READING.remove(player.getUUID());
        HudTimer.hide(player, MENU_TIMER);
        Memories.forget(player.getUUID());
    }

    @Override public void leaves(ServerPlayer player) {
        clearState(player);
        unseason(player);
    }

    @Override public void stops() {
        SEASONED.clear();
        READING.clear();
        Memories.forgetAll();
    }
}
