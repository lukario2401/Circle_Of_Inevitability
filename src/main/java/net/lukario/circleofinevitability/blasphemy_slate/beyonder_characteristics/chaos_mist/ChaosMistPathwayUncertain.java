package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.EternalAeonTrinity;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Leaning;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.item.BeyonderCharacteristic;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.SoulPact;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * Key 7 of the Chaos Mist Pathway, the Chaos Mist (Sequence 0): Nothing Is Certain (what has just happened, or must happen,
 * is a question again), Chaos Mist (a fog in which nothing an enemy does is sure to happen) and Settle the Mist (end it,
 * and one outcome is certain). Also the passive Uncertain Existence.
 *
 * What a Chaos Mist can question is written down as it happens, only near one. To add a way the fog can settle: one line
 * in OUTCOMES.
 */
public final class ChaosMistPathwayUncertain {

    static final int COST = 60000;
    static final double REACH = 48;
    static final int REMEMBERED = 200;
    /** The coin for what an enemy did: even, and this much better or worse for each Sequence between you. */
    static final double COIN = 0.5, COIN_PER_SEQUENCE = 0.1;
    static final float BLOW = 1f;
    static final int BLOW_MERGES = 40;

    static final int FOG_COST = 78400, FOG_TICKS = 800;
    static final double FOG_RADIUS = 48;
    static final float FOG_HAPPENS = 0.4f, FOG_ELSEWHERE = 0.3f, FOG_FINDS_YOU = 1 / 3f, FOG_SCRAMBLES = 0.3f;

    static final float NEVER_HIT = 0.2f, NOT_DEAD = 0.5f;
    static final int NOT_DEAD_AGAIN = 12000;
    private static final String NOT_DEAD_WAIT = "truth_not_dead", FOG_TIMER = "truth_chaos_mist";

    private ChaosMistPathwayUncertain() {}

    // =========================
    // What happened
    // =========================

    enum Kind { DEATH, BLOW, MOVE, WORD, END }

    /** Something that happened, or must: 'against' is the enemy whose doing it is (null: it is asked of nobody). */
    static final class Event {
        final Kind kind;
        final long time;
        final ServerLevel level;
        final Vec3 where;
        final UUID whom;
        final @Nullable LivingEntity by;
        String title;
        float amount;
        @Nullable CompoundTag body;
        final EntityType<?> type;
        /** What a death let fall: it goes back to the body, or the body comes back without it. Never both. */
        final List<Dropped> fell = new ArrayList<>();
        @Nullable BeyonderCharacteristic power;
        boolean asked;
        /** A player's death: when they stood on their feet again. For them it has only just happened. */
        long woke;

        Event(Kind kind, ServerLevel level, LivingEntity whom, @Nullable LivingEntity by, String title) {
            this.kind = kind;
            this.time = level.getGameTime();
            this.level = level;
            this.where = whom.position();
            this.whom = whom.getUUID();
            this.by = by;
            this.type = whom.getType();
            this.title = title;
        }

        boolean near(LivingEntity who) {
            if (asked) return false;
            long now = level.getGameTime();
            if (kind == Kind.DEATH && whom.equals(who.getUUID())) return now - Math.max(time, woke) <= REMEMBERED;      // your own, wherever you woke up
            return now - time <= REMEMBERED && level == who.level() && where.distanceToSqr(who.position()) <= REACH * REACH;
        }

        boolean isOver() {
            if (level.getGameTime() - Math.max(time, woke) <= REMEMBERED) return false;
            ServerPlayer player = kind == Kind.DEATH && body == null ? level.getServer().getPlayerList().getPlayer(whom) : null;
            return player == null || !player.isDeadOrDying() || !ChaosMistPathway.isChaosMistPathway(player, ChaosMistPathway.CHAOS_MIST);
        }
    }

    private record Dropped(ItemEntity item, ItemStack what) {
        Dropped(ItemEntity item) {
            this(item, item.getItem().copy());
        }

        /** All of it still lies there (another stack may have joined it). */
        boolean stillThere() {
            return !item.isRemoved() && ItemStack.isSameItemSameComponents(item.getItem(), what) && item.getItem().getCount() >= what.getCount();
        }

        void takeBack() {
            ItemStack rest = item.getItem().copyWithCount(item.getItem().getCount() - what.getCount());
            if (rest.isEmpty()) item.discard();
            else item.setItem(rest);
        }
    }

    private static final List<Event> HAPPENED = new ArrayList<>();
    /** Coins that have been tossed: the zone, contract or named end, and when. No second toss for the same one. */
    private static final Map<Object, Long> ASKED = new HashMap<>();
    static final int ASKED_FOR = 24000;
    /** Where the enemies round a Chaos Mist stood, a sample a second, newest last. */
    private static final Map<UUID, Map<UUID, List<Vec3>>> STOOD = new HashMap<>();

    /** Whether a Chaos Mist is near enough to remember what happens to this one. */
    private static boolean remembered(LivingEntity one) {
        if (!(one.level() instanceof ServerLevel sl)) return false;
        for (ServerPlayer player : sl.players()) {
            if (player.distanceToSqr(one) <= REACH * REACH && ChaosMistPathway.isChaosMistPathway(player, ChaosMistPathway.CHAOS_MIST)
                    && (player == one || Spells.isFriend(player, one))) return true;
        }
        return false;
    }

    static void damaged(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (event.getAmount() < BLOW || !remembered(victim)) return;
        noteBlow(victim, event.getSource().getEntity() instanceof LivingEntity attacker ? attacker : null, event.getAmount());
    }

    static void noteBlow(LivingEntity victim, @Nullable LivingEntity by, float amount) {
        ServerLevel sl = (ServerLevel) victim.level();
        for (Event event : HAPPENED) {
            if (event.kind == Kind.BLOW && !event.asked && event.by == by && event.whom.equals(victim.getUUID()) && sl.getGameTime() - event.time <= BLOW_MERGES) {
                event.amount += amount;
                return;
            }
        }
        Event event = new Event(Kind.BLOW, sl, victim, by, "");
        event.amount = amount;
        note(event);
    }

    /** After everything that could have saved them has had its say. */
    static void died(LivingDeathEvent event) {
        if (remembered(event.getEntity())) noteDeath(event.getEntity());
    }

    static void noteDeath(LivingEntity dead) {
        ServerLevel sl = (ServerLevel) dead.level();
        if (Dispel.isConjured(dead) || dead.getY() < sl.getMinY()) return;               // nothing to stand up in, or on
        Event event = new Event(Kind.DEATH, sl, dead, null, ChaosMistPathwayTable.name(dead));
        if (!(dead instanceof Player)) {
            TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, dead.registryAccess());
            dead.saveWithoutId(out);
            event.body = out.buildResult();
            for (ItemEntity item : sl.getEntitiesOfClass(ItemEntity.class, dead.getBoundingBox().inflate(2), i -> i.tickCount == 0)) {
                BeyonderCharacteristic power = item.getItem().get(ModDataComponents.CHARACTERISTIC.get());
                if (power == null || event.power != null) continue;
                event.power = power;                                                  // a Beyonder mob's has just left it
                event.fell.add(new Dropped(item));
            }
        }
        note(event);
    }

    /** The last word on what a death leaves: it comes right after died(...). */
    static void dropped(LivingDropsEvent event) {
        if (HAPPENED.isEmpty() || event.getEntity() instanceof Player) return;
        Event death = HAPPENED.getLast();
        if (death.kind != Kind.DEATH || !death.whom.equals(event.getEntity().getUUID()) || death.asked) return;
        for (ItemEntity item : event.getDrops()) death.fell.add(new Dropped(item));
    }

    private static void note(Event event) {
        HAPPENED.add(event);
        if (HAPPENED.size() > 200) HAPPENED.removeFirst();
    }

    private static void forgetOld() {
        HAPPENED.removeIf(Event::isOver);
    }

    /** Once a second for every Chaos Mist: where its enemies are. */
    static void secondTick(ServerPlayer player, ServerLevel sl) {
        if (!ChaosMistPathway.isChaosMistPathway(player, ChaosMistPathway.CHAOS_MIST)) {
            STOOD.remove(player.getUUID());
            return;
        }
        Map<UUID, List<Vec3>> stood = STOOD.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
        for (LivingEntity enemy : Spells.enemiesAround(player, sl, player.position(), REACH)) stood.computeIfAbsent(enemy.getUUID(), id -> new ArrayList<>());
        stood.entrySet().removeIf(entry -> {
            if (!(sl.getEntity(entry.getKey()) instanceof LivingEntity enemy) || !enemy.isAlive()) return true;
            entry.getValue().add(enemy.position());
            if (entry.getValue().size() > REMEMBERED / 20) entry.getValue().removeFirst();
            return entry.getValue().stream().allMatch(at -> at.distanceToSqr(player.position()) > REACH * REACH);
        });
    }

    /** Where it was before it teleported or fled, or null when it did neither. */
    static @Nullable Vec3 leftFrom(ServerPlayer player, LivingEntity enemy) {
        List<Vec3> stood = STOOD.getOrDefault(player.getUUID(), Map.of()).get(enemy.getUUID());
        if (stood == null || stood.isEmpty()) return null;
        for (int i = stood.size() - 1; i > 0; i--)                                    // farther in a second than legs carry
            if (stood.get(i).distanceTo(stood.get(i - 1)) > 10) return stood.get(i - 1);
        Vec3 last = stood.getLast();
        if (last.distanceTo(enemy.position()) > 10) return last;
        Vec3 nearest = null;
        for (Vec3 at : stood) if (nearest == null || at.distanceToSqr(player.position()) < nearest.distanceToSqr(player.position())) nearest = at;
        return enemy.distanceTo(player) > nearest.distanceTo(player.position()) + 16 ? nearest : null;
    }

    // =========================
    // Nothing Is Certain
    // =========================

    /** One line of the list: what it was, how sure the answer is, what happens when it did not (false: too late), and once it is asked. */
    record Question(Kind kind, String title, String words, double chance, @Nullable LivingEntity against, BooleanSupplier undo, Runnable asked) {
        Question(Kind kind, String title, String words, BooleanSupplier undo) {
            this(kind, title, words, 1, null, undo, () -> {});
        }
    }

    static AbilityWheel.Result nothingIsCertain(ServerPlayer player, ServerLevel sl) {
        List<Question> questions = questions(player, sl);
        if (questions.isEmpty()) return ChaosMistPathway.refuse(player, "Nothing has happened here that could be otherwise.");
        AbilityList list = AbilityList.create("truth_nothing_is_certain").title("Nothing Is Certain").hint("Did it really happen?");
        for (Question q : questions) list.row(ChaosMistPathwayFx.SMALL + "event_" + q.kind.name().toLowerCase(java.util.Locale.ROOT), q.title,
                q.chance >= 1 ? "certain" : Math.round(q.chance * 100) + "%").description(q.words);
        list.onPick((p, picks) -> {
            if (!picks.isEmpty() && Spells.paySpirituality(p, COST)) ask(p, questions.get(picks.getFirst()), p.getRandom().nextDouble());
        }).open(player);
        return AbilityWheel.Result.FREE;
    }

    static double chance(LivingEntity asker, @Nullable LivingEntity against) {
        if (against == null) return 1;
        return Math.clamp(COIN + COIN_PER_SEQUENCE * SequenceGap.of(asker, against), 0.1, 0.95);
    }

    static List<Question> questions(ServerPlayer player, ServerLevel sl) {
        List<Question> out = new ArrayList<>();
        forgetOld();
        ASKED.values().removeIf(when -> sl.getGameTime() - when > ASKED_FOR);
        for (int i = HAPPENED.size() - 1; i >= 0; i--) {
            Event e = HAPPENED.get(i);
            if (!e.near(player) || e.kind != Kind.DEATH) continue;
            boolean yours = e.whom.equals(player.getUUID());
            out.add(new Question(Kind.DEATH, (yours ? "You" : e.title) + " died", (yours ? "You did not. You stand up where you" : "They did not. They stand up where they") + " fell, at half health.", () -> undoDeath(e)));
        }
        for (int i = HAPPENED.size() - 1; i >= 0 && out.size() < 24; i--) {
            Event e = HAPPENED.get(i);
            if (!e.near(player) || e.kind != Kind.BLOW || !(sl.getEntity(e.whom) instanceof LivingEntity victim) || !victim.isAlive()) continue;
            String whose = victim == player ? "You were hurt" : ChaosMistPathwayTable.name(victim) + " was hurt";
            out.add(new Question(Kind.BLOW, whose + (e.by == null ? "" : " by " + ChaosMistPathwayTable.name(e.by)),
                    "It never landed: " + Math.round(e.amount) + " health back, and what it left behind is gone.", () -> undoBlow(e, victim)));
        }
        for (UUID id : List.copyOf(STOOD.getOrDefault(player.getUUID(), Map.of()).keySet())) {
            if (!(sl.getEntity(id) instanceof LivingEntity enemy) || !enemy.isAlive()) continue;
            Vec3 from = leftFrom(player, enemy);
            if (from != null) out.add(new Question(Kind.MOVE, ChaosMistPathwayTable.name(enemy) + " got away", "It is still where it was.", chance(player, enemy), enemy, () -> {
                if (!enemy.isAlive() || enemy.isRemoved() || enemy.level() != sl) return false;
                enemy.stopRiding();
                enemy.teleportTo(from.x, from.y, from.z);
                enemy.setDeltaMovement(Vec3.ZERO);
                enemy.hurtMarked = true;
                return true;
            }, () -> {
                Map<UUID, List<Vec3>> stood = STOOD.get(player.getUUID());
                if (stood != null) stood.remove(id);                                  // whatever the coin said, this flight is over
            }));
        }
        words(player, sl, out);
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(REACH), LivingEntity::isAlive)) {
            if (!EternalAeonTrinity.isNamed(one)) continue;
            LivingEntity by = sl.getEntity(uuid(EternalAeonTrinity.namedBy(one))) instanceof LivingEntity namer ? namer : null;
            String end = one.getUUID() + " " + EternalAeonTrinity.namedUntil(one);
            if (by == player || ASKED.containsKey(end)) continue;
            out.add(new Question(Kind.END, "The end of " + (one == player ? "you" : ChaosMistPathwayTable.name(one)), "It is inevitable. Or is it? An even coin that both of you see.",
                    COIN, by, () -> {
                if (!EternalAeonTrinity.isNamed(one)) return false;
                EternalAeonTrinity.unname(one);
                if (one instanceof ServerPlayer p) Spells.tell(p, Component.literal("Your end is no longer certain."));
                return true;
            }, () -> ASKED.put(end, sl.getGameTime())));
        }
        return out;
    }

    /** Decrees, domains, contracts and commands. */
    private static void words(ServerPlayer player, ServerLevel sl, List<Question> out) {
        Map<LivingEntity, List<Zone>> laid = new java.util.LinkedHashMap<>();
        for (Zone zone : Zone.near(sl, player.position(), REACH, o -> Spells.isEnemy(player, o)))
            if (!ASKED.containsKey(zone)) laid.computeIfAbsent(zone.owner(), o -> new ArrayList<>()).add(zone);
        laid.forEach((owner, zones) -> out.add(new Question(Kind.WORD, "What " + ChaosMistPathwayTable.name(owner) + " laid down here", "The decree, law or field was never spoken.",
                chance(player, owner), owner, () -> {
            boolean any = false;
            for (Zone zone : zones) any |= zone.close();
            return any;
        }, () -> zones.forEach(zone -> ASKED.put(zone, sl.getGameTime())))));
        for (SoulPact.Pact pact : SoulPact.of(player)) {
            if (pact.maker().equals(player.getUUID()) || ASKED.containsKey(pact.id())) continue;
            LivingEntity maker = sl.getEntity(pact.maker()) instanceof LivingEntity m ? m : null;
            out.add(new Question(Kind.WORD, "Your contract with " + pact.makerName(), "It was never signed.", chance(player, maker), maker, () -> {
                SoulPact.end(sl, pact);
                return true;
            }, () -> ASKED.put(pact.id(), sl.getGameTime())));
        }
        for (LivingEntity one : own(player, sl)) {
            if (!Root.isRooted(one) && !Silence.isSilenced(one) && !AbilityLock.isLocked(one)) continue;
            out.add(new Question(Kind.WORD, (one == player ? "You are" : ChaosMistPathwayTable.name(one) + " is") + " held", "The word that holds " + (one == player ? "you" : "them") + " was never said.", () -> {
                ChaosMistPathwayAmbition.release(one, 20);
                return true;
            }));
        }
    }

    private static List<LivingEntity> own(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> own = new ArrayList<>(Spells.alliesAround(player, sl, player.position(), REACH));
        own.remove(player);
        own.addFirst(player);
        return own;
    }

    private static UUID uuid(String text) {
        try {
            return UUID.fromString(text);
        } catch (IllegalArgumentException e) {
            return new UUID(0, 0);
        }
    }

    /** The coin falls. True: it did not happen. A question that comes too late costs nothing. */
    static boolean ask(ServerPlayer player, Question question, double roll) {
        boolean not = roll < question.chance;
        if (not && !question.undo.getAsBoolean()) {
            Spells.giveSpirituality(player, Spells.costFor(player, COST));
            ChaosMistPathway.refuse(player, "It is too late to ask that.");
            return false;
        }
        question.asked.run();
        ChaosMistPathwayFxHighest.asked((ServerLevel) player.level(), player, not);
        Spells.tell(player, Component.literal(question.title + (not ? "? No. It never happened." : "? It did.")));
        if (question.kind == Kind.END && question.against instanceof ServerPlayer namer) {
            namer.sendSystemMessage(Component.literal("It is inevitable, against Nothing Is Certain: " + (not ? "it is uncertain." : "it is inevitable.")));
            ChaosMistPathwayFxHighest.asked((ServerLevel) namer.level(), namer, not);
        }
        return not;
    }

    static boolean undoBlow(Event event, LivingEntity victim) {
        if (event.asked || !victim.isAlive() || victim.isRemoved()) return false;
        event.asked = true;
        victim.setHealth(Math.min(victim.getMaxHealth(), victim.getHealth() + event.amount));
        unharm(victim);
        ChaosMistPathwayFxHighest.neverWas((ServerLevel) victim.level(), victim);
        return true;
    }

    /** What a wound left behind is gone. */
    private static void unharm(LivingEntity one) {
        one.clearFire();
        for (MobEffectInstance effect : List.copyOf(one.getActiveEffects()))
            if (!effect.getEffect().value().isBeneficial()) one.removeEffect(effect.getEffect());
    }

    static boolean undoDeath(Event event) {
        if (event.asked) return false;
        ServerLevel sl = event.level;
        ServerPlayer player = sl.getServer().getPlayerList().getPlayer(event.whom);
        LivingEntity back;
        if (event.body == null) {
            if (player == null) return false;
            if (player.isDeadOrDying()) {
                net.minecraft.server.network.ServerGamePacketListenerImpl connection = player.connection;
                player = sl.getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
                connection.player = player;
                connection.resetPosition();
            }
            if (!Teleport.of(player).ignoringTeleportRoots().fallGuard(100).goTo(sl, event.where)) return false;
            back = player;
        } else {
            Entity body = sl.getEntity(event.whom);
            if (body instanceof LivingEntity living && living.isAlive()) return false;
            if (body != null) body.discard();
            CompoundTag tag = event.body.copy();
            tag.putFloat("Health", 1f);
            tag.putShort("DeathTime", (short) 0);
            tag.remove("leash");                                                      // the lead fell off, and lies there
            if (!(event.type.create(sl, EntitySpawnReason.TRIGGERED) instanceof LivingEntity made)) return false;
            made.load(TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), tag));
            made.setUUID(event.whom);
            made.setDeltaMovement(Vec3.ZERO);
            made.setPos(event.where);
            made.resetFallDistance();
            made.setAirSupply(made.getMaxAirSupply());
            boolean whole = event.fell.stream().allMatch(Dropped::stillThere);
            if (!whole) event.fell.forEach(dropped -> without(made, dropped.what));
            if (event.power != null) {
                BeyonderMobs.make(made, event.power.pathway(), event.power.sequence());
                if (!whole) BeyonderMobs.clear(made);
            }
            if (!sl.addFreshEntity(made)) {
                made.setUUID(UUID.randomUUID());                                      // its old body is still being taken away
                if (!sl.addFreshEntity(made)) return false;
            }
            if (whole) event.fell.forEach(Dropped::takeBack);
            made.skipDropExperience();                                                // it has given that already
            back = made;
        }
        event.asked = true;
        unharm(back);
        back.setHealth(back.getMaxHealth() / 2);
        DeathSaves.grace(back, DeathSaves.GRACE);
        ChaosMistPathwayFxHighest.stoodUp(sl, back);
        return true;
    }

    /** The slot numbers of the item command: hands and armour from 98, a villager's or piglin's bag from 300, a donkey's chest at 499 and 500. */
    private static final int FIRST_SLOT = 98, LAST_SLOT = 520;

    /** What it dropped is not still on it: worn, held, or in its bags. */
    private static void without(LivingEntity made, ItemStack dropped) {
        int left = dropped.getCount();
        for (int slot = FIRST_SLOT; slot <= LAST_SLOT && left > 0; slot++) {
            SlotAccess access = made.getSlot(slot);
            if (access == null || access.get().isEmpty() || !ItemStack.isSameItemSameComponents(access.get(), dropped)) continue;
            int taken = Math.min(left, access.get().getCount());
            access.set(access.get().copyWithCount(access.get().getCount() - taken));
            left -= taken;
        }
    }

    // =========================
    // Chaos Mist
    // =========================

    private record Fog(ServerPlayer owner, ServerLevel level, Vec3 center, long until) {
        boolean covers(Entity one) {
            return one.level() == level && one.position().distanceToSqr(center) <= FOG_RADIUS * FOG_RADIUS;
        }
    }

    private static final Map<UUID, Fog> FOGS = new HashMap<>();
    /** The blow being dealt now has had its fate. */
    private static boolean fated;

    static boolean hasFog(Player player) {
        Fog fog = FOGS.get(player.getUUID());
        return fog != null && fog.until > player.level().getGameTime();
    }

    static AbilityWheel.Result chaosMist(ServerPlayer player, ServerLevel sl) {
        if (hasFog(player)) return appear(player, sl) ? AbilityWheel.Result.FREE : AbilityWheel.Result.REFUSED;
        FOGS.put(player.getUUID(), new Fog(player, sl, player.position(), sl.getGameTime() + FOG_TICKS));
        HudTimer.show(player, FOG_TIMER, "Chaos Mist", FOG_TICKS, ChaosMistPathwayFx.PALE);
        ChaosMistPathwayFxHighest.fogBegins(sl, player, FOG_RADIUS, FOG_TICKS);
        Spells.tell(player, Component.literal("Nothing here is sure any more. Press the key again to be wherever you look."));
        return AbilityWheel.Result.DONE;
    }

    /** You have no one place in the fog: you are where you look. */
    static boolean appear(ServerPlayer player, ServerLevel sl) {
        Fog fog = FOGS.get(player.getUUID());
        if (fog == null) return false;
        Vec3 feet = Spells.blinkSpot(player, sl, FOG_RADIUS);
        if (feet == null || !fog.covers(player) || feet.distanceToSqr(fog.center) > FOG_RADIUS * FOG_RADIUS) {
            ChaosMistPathway.refuse(player, "The mist does not reach there.");
            return false;
        }
        Vec3 from = player.position();
        if (!Teleport.of(player).fallGuard(40).go(sl, feet)) return false;
        ChaosMistPathwayFxHigher.stepped(sl, from, feet);
        return true;
    }

    static void serverTick(long time) {
        if (!HAPPENED.isEmpty() && time % 100 == 0) forgetOld();
        if (FOGS.isEmpty()) return;
        for (Fog fog : List.copyOf(FOGS.values())) {
            if (fog.until <= fog.level.getGameTime() || fog.owner.isRemoved() || fog.owner.level() != fog.level) {
                endFog(fog.owner);
                continue;
            }
            if (time % 20 == 0) ChaosMistPathwayFxHighest.fogBeat(fog.level, fog.owner, fog.center, FOG_RADIUS);
            if (time % 20 != 0) continue;
            for (LivingEntity one : inside(fog)) {
                if (!Spells.isEnemy(fog.owner, one)) continue;
                if (one instanceof ServerPlayer enemy) enemy.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 50, 0, true, false));
                if (one.getRandom().nextFloat() >= FOG_SCRAMBLES) continue;             // what it wanted to cast does not happen
                if (one instanceof Player) Silence.apply(one, 20);
                else if (Beyonders.isBeyonder(one)) AbilityLock.apply(one, 20);
            }
        }
    }

    private static List<LivingEntity> inside(Fog fog) {
        return fog.level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(fog.center, FOG_RADIUS * 2, FOG_RADIUS * 2, FOG_RADIUS * 2),
                e -> e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand) && fog.covers(e));
    }

    enum Fate { HAPPENS, ELSEWHERE, NEVER }

    static Fate fate(float roll) {
        return roll < FOG_HAPPENS ? Fate.HAPPENS : roll < FOG_HAPPENS + FOG_ELSEWHERE ? Fate.ELSEWHERE : Fate.NEVER;
    }

    /** True: it did not happen (or not to them). */
    static boolean attacked(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (fated || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || victim.invulnerableTime > 10) return false;
        if (!FOGS.isEmpty() && event.getSource().getEntity() instanceof LivingEntity attacker && attacker != victim) {
            for (Fog fog : FOGS.values()) {
                if (!fog.covers(victim) || !Spells.isEnemy(fog.owner, attacker)) continue;
                if (victim == fog.owner) {
                    if (Leaning.comes(victim.getRandom(), FOG_FINDS_YOU, attacker, victim)) return false;
                    ChaosMistPathwayFxHigher.passedThrough(fog.level, victim);
                    victim.invulnerableTime = Math.max(victim.invulnerableTime, 10);
                    return true;
                }
                Fate fate = fate(victim.getRandom().nextFloat());
                if (fate == Fate.HAPPENS) return false;
                if (fate == Fate.ELSEWHERE) elsewhere(fog, attacker, victim, event);
                ChaosMistPathwayFxHigher.passedThrough(fog.level, victim);
                return true;
            }
        }
        if (ChaosMistPathway.isChaosMistPathway(victim, ChaosMistPathway.CHAOS_MIST) && Leaning.comes(victim.getRandom(), NEVER_HIT, victim, event.getSource().getEntity())) {
            ChaosMistPathwayFxHighest.neverWas((ServerLevel) victim.level(), victim);
            return true;
        }
        return false;
    }

    /** It happens to someone else in the fog: one of the attacker's own if there is one. */
    private static void elsewhere(Fog fog, LivingEntity attacker, LivingEntity victim, LivingAttackEvent event) {
        List<LivingEntity> others = inside(fog);
        others.removeIf(o -> o == victim || o == fog.owner || o == attacker || Spells.isFriend(fog.owner, o));
        LivingEntity other = others.isEmpty() ? attacker : others.get(attacker.getRandom().nextInt(others.size()));
        fated = true;
        try {
            other.hurtServer(fog.level, event.getSource(), event.getAmount());
        } finally {
            fated = false;
        }
        ChaosMistPathwayFxHighest.elsewhere(fog.level, victim, other);
    }

    /** What an enemy says in the fog comes out wrong. */
    static void said(ServerChatEvent event) {
        for (Fog fog : FOGS.values()) {
            if (!fog.covers(event.getPlayer()) || !Spells.isEnemy(fog.owner, event.getPlayer())) continue;
            event.setMessage(Component.literal(blurred(event.getRawText(), event.getPlayer().getRandom())));
            return;
        }
    }

    static String blurred(String text, net.minecraft.util.RandomSource random) {
        StringBuilder out = new StringBuilder();
        for (char c : text.toCharArray()) out.append(Character.isLetterOrDigit(c) && random.nextFloat() < 0.5f ? '.' : c);
        return out.toString();
    }

    static void endFog(Player player) {
        Fog fog = FOGS.remove(player.getUUID());
        if (fog == null) return;
        HudTimer.hide(player, FOG_TIMER);
        ChaosMistPathwayFxHighest.fogEnds(fog.level, fog.center, FOG_RADIUS);
    }

    // =========================
    // Settle the Mist
    // =========================

    @FunctionalInterface
    public interface Certainty {
        void comesTrue(ServerPlayer owner, ServerLevel sl, List<LivingEntity> inside);
    }

    /** One way the fog can settle. */
    public record Outcome(String icon, String title, String brief, String description, Certainty certainty) {}

    static final float SETTLE_DAMAGE = 60, SETTLE_KILLS_BELOW = 0.25f;
    static final int SETTLE_HOLD = 100;

    public static final List<Outcome> OUTCOMES = new ArrayList<>(List.of(
            new Outcome("event_blow", "Every blow landed", Math.round(SETTLE_DAMAGE) + " damage", "Every enemy in the fog takes " + Math.round(SETTLE_DAMAGE) + ".", (owner, sl, inside) -> {
                for (LivingEntity one : inside) if (Spells.isEnemy(owner, one)) Spells.strikeThrough(owner, one, SETTLE_DAMAGE);
            }),
            new Outcome("event_word", "I was never hurt", "full health", "You and your allies in the fog are at full health, and nothing holds or curses you.", (owner, sl, inside) -> {
                List<LivingEntity> own = new ArrayList<>(inside);
                own.removeIf(one -> one != owner && !Spells.isFriend(owner, one));
                if (!own.contains(owner)) own.add(owner);
                for (LivingEntity one : own) {
                    ChaosMistPathwayAmbition.release(one, 40);
                    for (MobEffectInstance effect : List.copyOf(one.getActiveEffects())) if (!effect.getEffect().value().isBeneficial()) one.removeEffect(effect.getEffect());
                    one.setHealth(one.getMaxHealth());
                    ChaosMistPathwayFxHighest.neverWas(sl, one);
                }
            }),
            new Outcome("event_move", "Nobody left", SETTLE_HOLD / 20 + " s hold", "Every enemy in the fog is held where it stands for " + SETTLE_HOLD / 20 + " seconds.", (owner, sl, inside) -> {
                for (LivingEntity one : inside) if (Spells.isEnemy(owner, one))
                    Root.apply(one, Spells.holdLength(one, SETTLE_HOLD), RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.TELEPORT);
            }),
            new Outcome("event_death", "The weak were already dead", "below 25%", "Every enemy in the fog below a quarter of its health dies. Bosses and higher Sequences take " + Math.round(SETTLE_DAMAGE) + " instead.", (owner, sl, inside) -> {
                for (LivingEntity one : inside) {
                    if (!Spells.isEnemy(owner, one) || one.getHealth() >= one.getMaxHealth() * SETTLE_KILLS_BELOW) continue;
                    if (Spells.isBoss(one) || SequenceGap.stronger(one, owner)) Spells.strikeThrough(owner, one, SETTLE_DAMAGE);
                    else Spells.execute(owner, one);
                }
            })));

    static AbilityWheel.Result settleTheMist(ServerPlayer player, ServerLevel sl) {
        if (!hasFog(player)) return ChaosMistPathway.refuse(player, "There is no Chaos Mist to settle.");
        AbilityList list = AbilityList.create("truth_settle_the_mist").title("Settle the Mist").hint("One thing in it was certain all along");
        for (Outcome outcome : OUTCOMES) list.row(ChaosMistPathwayFx.SMALL + outcome.icon, outcome.title, outcome.brief).description(outcome.description);
        list.onPick((p, picks) -> {
            if (!picks.isEmpty()) settle(p, (ServerLevel) p.level(), OUTCOMES.get(picks.getFirst()));
        }).open(player);
        return AbilityWheel.Result.FREE;
    }

    static boolean settle(ServerPlayer player, ServerLevel sl, Outcome outcome) {
        Fog fog = FOGS.get(player.getUUID());
        if (fog == null || !hasFog(player)) {
            ChaosMistPathway.refuse(player, "There is no Chaos Mist to settle.");
            return false;
        }
        List<LivingEntity> inside = inside(fog);
        endFog(player);
        ChaosMistPathwayFxHighest.settled(sl, player);
        outcome.certainty.comesTrue(player, sl, inside);
        Spells.tell(player, Component.literal(outcome.title + "."));
        return true;
    }

    // =========================
    // Passive: Uncertain Existence
    // =========================

    /** An even chance that you did not die, once every ten minutes. */
    static boolean diedNot(LivingDeathEvent event) {
        return event.getEntity() instanceof ServerPlayer player && ChaosMistPathway.isChaosMistPathway(player, ChaosMistPathway.CHAOS_MIST) && diedNot(player, event.getSource(), player.getRandom().nextFloat());
    }

    static boolean diedNot(ServerPlayer player, net.minecraft.world.damagesource.DamageSource source, float roll) {
        if (Timers.kept(player).active(NOT_DEAD_WAIT)) return false;
        DeathSaves.Check save = DeathSaves.check(player, source).rules(Decree.Rule.RESURRECTION);
        if (!save.ok()) return false;
        Timers.kept(player).start(NOT_DEAD_WAIT, NOT_DEAD_AGAIN);
        if (roll >= NOT_DEAD || !save.claim()) return false;
        DeathSaves.undoBlow(player);
        DeathSaves.grace(player, DeathSaves.GRACE * 2);
        ChaosMistPathwayFxHighest.stoodUp((ServerLevel) player.level(), player);
        Spells.tell(player, Component.literal("Did you die? You did not."));
        return true;
    }

    static void clear() {
        HAPPENED.clear();
        ASKED.clear();
        STOOD.clear();
        FOGS.clear();
    }

    static void clearState(Player player) {
        for (Event event : HAPPENED) if (event.kind == Kind.DEATH && event.whom.equals(player.getUUID())) event.woke = event.level.getGameTime();
        STOOD.remove(player.getUUID());
        endFog(player);
    }
}
