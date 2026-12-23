package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.MobLoot;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ContractBreach;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * SoulPact: a contract tied to two souls, a maker and a signer, that enforces itself. Whoever breaks it loses 30% of
 * their max health through armour and withers for 8 seconds, and it goes down as Fraud (status/Crimes).
 *
 *   SoulPact.Pact pact = SoulPact.make(player, creature, Term.NO_HARM, Twist.LONGER, null);
 *   SoulPact.of(entity)   between(a, b)   end(sl, pact)   breach(sl, pact, breaker)
 *   SoulPact.onMade(...)   onBroken(...)
 *   SoulPact.addEscape(who -> ...)      // while it says true, no contract is enforced on this one (it stays signed)
 *
 * The terms: NO_HARM neither hurts the other; SHARE_DAMAGE half of what one suffers lands on the other; PAYMENT the
 * signer pays every 2 minutes and the maker leaves it alone for it; SECRET the signer may not use one chosen ability and
 * the maker leaves it alone for it. The twists: ONE_SIDED binds only the signer; LONGER lasts three times as long;
 * TITHE a tenth of all the signer's healing goes to the maker.
 *
 * Mobs keep a pact by themselves (they will not aim at the maker, nor cast the sealed ability). Players can break one.
 * Saved with both souls (a player's outlives death), so it holds across a relog. Guide: docs/SPELL_KIT.md.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SoulPact {

    public enum Term {
        NO_HARM("No harm", "Neither of you hurts the other."),
        SHARE_DAMAGE("Shared damage", "Half of what one of you suffers lands on the other."),
        PAYMENT("Regular payment", "The signer pays every 2 minutes, and is left alone for it."),
        SECRET("A kept secret", "The signer never uses one chosen ability, and is left alone for it.");

        public final String label, words;

        Term(String label, String words) {
            this.label = label;
            this.words = words;
        }
    }

    public enum Twist {
        NONE("Honest", "Exactly what it says."),
        ONE_SIDED("It binds only them", "The one who wrote it is not bound by it."),
        LONGER("Three times as long", "It lasts three times as long as it says."),
        TITHE("A tenth of their healing", "A tenth of all the signer's healing goes to the one who wrote it.");

        public final String label, words;

        Twist(String label, String words) {
            this.label = label;
            this.words = words;
        }
    }

    /** 'secret': the name of the sealed ability ("" for the other terms). 'until': game time. */
    public record Pact(UUID id, UUID maker, String makerName, UUID signer, String signerName, Term term, Twist twist,
                       String secret, long until) {

        public boolean isParty(LivingEntity who) {
            return maker.equals(who.getUUID()) || signer.equals(who.getUUID());
        }

        public UUID other(LivingEntity who) {
            return maker.equals(who.getUUID()) ? signer : maker;
        }

        public String otherName(LivingEntity who) {
            return maker.equals(who.getUUID()) ? signerName : makerName;
        }

        /** Whether 'who' breaks it by hurting the other. */
        public boolean forbidsHarmBy(LivingEntity who) {
            if (maker.equals(who.getUUID())) return twist != Twist.ONE_SIDED && term != Term.SHARE_DAMAGE;
            return term == Term.NO_HARM;
        }

        /** What a careless reader sees. */
        public String honest() {
            return term.words + (secret.isEmpty() ? "" : " The ability is " + secret + ".") + " For one day.";
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.store("Id", UUIDUtil.CODEC, id);
            tag.store("Maker", UUIDUtil.CODEC, maker);
            tag.putString("MakerName", makerName);
            tag.store("Signer", UUIDUtil.CODEC, signer);
            tag.putString("SignerName", signerName);
            tag.putString("Term", term.name());
            tag.putString("Twist", twist.name());
            tag.putString("Secret", secret);
            tag.putLong("Until", until);
            return tag;
        }

        public static @Nullable Pact load(CompoundTag tag) {
            UUID id = tag.read("Id", UUIDUtil.CODEC).orElse(null), maker = tag.read("Maker", UUIDUtil.CODEC).orElse(null),
                    signer = tag.read("Signer", UUIDUtil.CODEC).orElse(null);
            if (id == null || maker == null || signer == null) return null;
            try {
                return new Pact(id, maker, tag.getStringOr("MakerName", "?"), signer, tag.getStringOr("SignerName", "?"),
                        Term.valueOf(tag.getStringOr("Term", "NO_HARM")), Twist.valueOf(tag.getStringOr("Twist", "NONE")),
                        tag.getStringOr("Secret", ""), tag.getLongOr("Until", 0L));
            } catch (IllegalArgumentException unknown) {
                return null;
            }
        }
    }

    /** One in-game day. */
    public static int DAY = 24000;
    public static int LONGER_TIMES = 3;
    public static int PAY_EVERY = 2400;
    /** Experience a player pays each time. */
    public static int PLAYER_PAYMENT = 10;
    public static float TITHE_SHARE = 0.1f;
    public static float BREACH_SHARE = 0.3f;
    /** The most a breach takes from one body (a boss's 30% would be a kill). */
    public static float BREACH_MOST = 100f;
    public static int BREACH_WITHER = 160;

    private static final String KEY = "circle_of_inevitability_pacts";

    @FunctionalInterface
    public interface Made {
        void made(ServerLevel sl, Pact pact, LivingEntity maker, LivingEntity signer);
    }

    @FunctionalInterface
    public interface Broken {
        void broken(ServerLevel sl, Pact pact, LivingEntity breaker);
    }

    private static final List<Made> MADE = new ArrayList<>();
    private static final List<Broken> BROKEN = new ArrayList<>();
    /** True while a shared wound or a tithe is being passed on, so it is not passed back. */
    private static boolean passing;

    static {
        Casts.addAnyCasterListener((caster, sl, cast) -> {
            for (Pact pact : of(caster)) {
                if (pact.term == Term.SECRET && pact.signer.equals(caster.getUUID()) && pact.secret.equals(cast.name()) && !escapes(caster))
                    breach(sl, pact, caster);
            }
        });
        MobCasting.addBlocker((mob, ability) -> of(mob).stream()
                .anyMatch(pact -> pact.term == Term.SECRET && pact.signer.equals(mob.getUUID()) && pact.secret.equals(ability.name())));
    }

    private SoulPact() {}

    public static void onMade(Made listener) { MADE.add(listener); }

    public static void onBroken(Broken listener) { BROKEN.add(listener); }

    private static final List<java.util.function.Predicate<LivingEntity>> ESCAPES = new ArrayList<>();

    /**
     * Once, in a static block: while it says true, no contract is enforced on this one (it may do harm, keeps its healing,
     * shares no wound, pays nothing). Asked only at the moment a contract would act, so a rule may use itself up.
     */
    public static void addEscape(java.util.function.Predicate<LivingEntity> escape) { ESCAPES.add(escape); }

    private static boolean escapes(LivingEntity who) {
        for (var escape : ESCAPES) if (escape.test(who)) return true;
        return false;
    }

    // =========================
    // Reading and writing
    // =========================

    /** Every pact this soul is a party to. */
    public static List<Pact> of(LivingEntity entity) {
        ListTag list = Shade.kept(entity).getListOrEmpty(KEY);
        if (list.isEmpty()) return List.of();
        long now = entity.level().getGameTime();
        List<Pact> out = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            Pact pact = Pact.load(list.getCompoundOrEmpty(i));
            if (pact != null && pact.until > now) out.add(pact);
        }
        return out;
    }

    /** The pact these two share, or null. */
    public static @Nullable Pact between(LivingEntity a, LivingEntity b) {
        for (Pact pact : of(a)) if (pact.other(a).equals(b.getUUID())) return pact;
        return null;
    }

    private static void write(LivingEntity entity, List<Pact> pacts) {
        Shade.edit(entity, tag -> {
            if (pacts.isEmpty()) {
                tag.remove(KEY);
                return;
            }
            ListTag list = new ListTag();
            for (Pact pact : pacts) list.add(pact.save());
            tag.put(KEY, list);
        });
    }

    private static void remove(LivingEntity entity, UUID id) {
        List<Pact> left = new ArrayList<>(of(entity));
        left.removeIf(pact -> pact.id.equals(id));
        write(entity, left);
    }

    /** Both sign. An older pact between the two is replaced. 'secret': the sealed ability's name, for SECRET. */
    public static Pact make(LivingEntity maker, LivingEntity signer, Term term, Twist twist, @Nullable String secret) {
        ServerLevel sl = (ServerLevel) maker.level();
        Pact old = between(maker, signer);
        if (old != null) end(sl, old);
        Pact pact = new Pact(UUID.randomUUID(), maker.getUUID(), maker.getDisplayName().getString(), signer.getUUID(),
                signer.getDisplayName().getString(), term, twist, secret == null ? "" : secret,
                sl.getGameTime() + (long) DAY * (twist == Twist.LONGER ? LONGER_TIMES : 1));
        for (LivingEntity party : List.of(maker, signer)) {
            List<Pact> pacts = new ArrayList<>(of(party));
            pacts.add(pact);
            write(party, pacts);
        }
        if (signer instanceof Mob mob) {
            mob.setPersistenceRequired();                       // a signature does not despawn
            if (term == Term.NO_HARM && mob.getTarget() == maker) mob.setTarget(null);
        }
        for (Made listener : MADE) listener.made(sl, pact, maker, signer);
        return pact;
    }

    /** It ends in peace (time, death, an agreement). */
    public static void end(ServerLevel sl, Pact pact) {
        for (UUID id : List.of(pact.maker, pact.signer)) {
            LivingEntity party = find(sl, id);
            if (party != null) remove(party, pact.id);
        }
    }

    /** 'breaker' broke it: it ends, and it takes its due from them. */
    public static void breach(ServerLevel sl, Pact pact, LivingEntity breaker) {
        end(sl, pact);
        LivingEntity wronged = find(sl, pact.other(breaker));
        if (wronged != null) Crimes.betrayed(wronged, breaker);
        Crimes.commit(breaker, Crimes.Crime.FRAUD);
        if (!(breaker instanceof ServerPlayer player && (player.isCreative() || player.isSpectator()))) {
            breaker.invulnerableTime = 0;
            breaker.hurtServer(sl, ContractBreach.source(sl), Math.min(BREACH_MOST, breaker.getMaxHealth() * BREACH_SHARE));
            breaker.addEffect(new MobEffectInstance(MobEffects.WITHER, BREACH_WITHER, 1));
        }
        tell(breaker, "You broke your contract with " + pact.otherName(breaker) + ". It takes its due from your spirit.");
        if (wronged != null) tell(wronged, breaker.getDisplayName().getString() + " broke their contract with you.");
        for (Broken listener : BROKEN) listener.broken(sl, pact, breaker);
    }

    private static @Nullable LivingEntity find(ServerLevel sl, UUID id) {
        ServerPlayer player = sl.getServer().getPlayerList().getPlayer(id);
        if (player != null) return player;
        for (ServerLevel level : sl.getServer().getAllLevels())
            if (level.getEntity(id) instanceof LivingEntity living) return living;
        return null;
    }

    private static void tell(LivingEntity who, String text) {
        if (who instanceof ServerPlayer player) player.sendSystemMessage(Component.literal(text).withStyle(ChatFormatting.GRAY));
    }

    // =========================
    // Keeping it
    // =========================

    @SubscribeEvent
    public static boolean onPactTarget(LivingChangeTargetEvent event) {
        LivingEntity mob = event.getEntity(), target = event.getNewTarget();
        if (target == null || mob.level().isClientSide()) return false;
        Pact pact = between(mob, target);
        return pact != null && pact.forbidsHarmBy(mob);
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onPactHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (passing || !(victim.level() instanceof ServerLevel sl) || event.getAmount() <= 0
                || !(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == victim) return;
        Pact pact = between(attacker, victim);
        if (pact != null && pact.forbidsHarmBy(attacker) && !escapes(attacker)) breach(sl, pact, attacker);
    }

    @SubscribeEvent(priority = Priority.LOW)
    public static void onPactDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (passing || !(victim.level() instanceof ServerLevel sl) || event.getAmount() <= 0) return;
        for (Pact pact : of(victim)) {
            if (pact.term != Term.SHARE_DAMAGE || pact.twist == Twist.ONE_SIDED && pact.signer.equals(victim.getUUID())) continue;
            if (!(sl.getEntity(pact.other(victim)) instanceof LivingEntity other) || !other.isAlive() || escapes(other)) continue;
            float half = event.getAmount() / 2f;
            event.setAmount(half);
            passing = true;
            try {
                other.invulnerableTime = 0;
                other.hurtServer(sl, ContractBreach.source(sl), half);
            } finally {
                passing = false;
            }
            return;
        }
    }

    @SubscribeEvent(priority = Priority.LOW)
    public static void onPactHeal(LivingHealEvent event) {
        LivingEntity healed = event.getEntity();
        if (passing || !(healed.level() instanceof ServerLevel sl) || event.getAmount() <= 0) return;
        for (Pact pact : of(healed)) {
            if (pact.twist != Twist.TITHE || !pact.signer.equals(healed.getUUID()) || escapes(healed)) continue;
            float tenth = event.getAmount() * TITHE_SHARE;
            event.setAmount(event.getAmount() - tenth);
            LivingEntity maker = find(sl, pact.maker);
            if (maker == null || !maker.isAlive()) return;
            passing = true;
            try {
                maker.heal(tenth);
            } finally {
                passing = false;
            }
            return;
        }
    }

    /** Once a second, for whoever signed something: the payments, and what has run its course. */
    @SubscribeEvent
    public static void onPactTick(LivingEvent.LivingTickEvent event) {
        LivingEntity signer = event.getEntity();
        if (signer.tickCount % 20 != 0 || !(signer.level() instanceof ServerLevel sl)) return;
        ListTag saved = Shade.kept(signer).getListOrEmpty(KEY);
        if (saved.isEmpty()) return;
        List<Pact> open = of(signer);
        if (open.size() != saved.size()) write(signer, open);           // the rest ran out
        for (Pact pact : open) {
            LivingEntity other = find(sl, pact.other(signer));
            if (other != null && of(other).stream().noneMatch(p -> p.id.equals(pact.id))) {
                remove(signer, pact.id);                                 // it ended while this one was away
                continue;
            }
            if (pact.term == Term.PAYMENT && pact.signer.equals(signer.getUUID()) && other != null
                    && (pact.until - sl.getGameTime()) % PAY_EVERY < 20 && !escapes(signer)) pay(sl, pact, signer, other);
        }
    }

    /** One payment now. A player who cannot pay breaks the pact. */
    public static void pay(ServerLevel sl, Pact pact, LivingEntity signer, LivingEntity maker) {
        if (signer instanceof ServerPlayer player) {
            if (player.totalExperience < PLAYER_PAYMENT && player.experienceLevel <= 0) {
                breach(sl, pact, signer);
                return;
            }
            player.giveExperiencePoints(-PLAYER_PAYMENT);
            if (maker instanceof ServerPlayer paid) paid.giveExperiencePoints(PLAYER_PAYMENT);
            tell(player, "Your contract takes its payment for " + pact.makerName + ".");
        } else if (signer instanceof Mob mob) {
            ItemStack stack = MobLoot.one(mob, sl, maker);
            if (stack.isEmpty() || !(maker instanceof ServerPlayer paid)) return;
            if (stack.getRarity() != Rarity.COMMON) stack = new ItemStack(Items.EMERALD, 3);     // a totem or a star every 2 minutes is no rent
            String what = stack.getHoverName().getString();
            if (!paid.getInventory().add(stack)) paid.drop(stack, false);
            tell(paid, pact.signerName + " pays what the contract says: " + what + ".");
        }
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onPactDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel sl)) return;
        List<Pact> pacts = of(dead);
        if (!pacts.isEmpty()) Later.run(sl, 1, () -> pacts.forEach(pact -> {
            LivingEntity other = find(sl, pact.other(dead));
            if (dead instanceof ServerPlayer player && player.connection != null) end(sl, pact);
            else if (other != null) remove(other, pact.id);
        }));
    }

    /** The last ability this creature used (what a SECRET would seal), or null when it used none. */
    public static @Nullable String secretOf(LivingEntity creature) {
        Casts.Cast last = Casts.last(creature);
        return last == null ? null : last.name();
    }
}
