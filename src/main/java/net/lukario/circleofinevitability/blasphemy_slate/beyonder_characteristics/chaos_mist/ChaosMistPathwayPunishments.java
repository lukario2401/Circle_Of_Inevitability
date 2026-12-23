package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.CastContext;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.MobLoot;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.Contract;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.Contracts;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ItemWorth;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Betrayal;
import net.lukario.circleofinevitability.status.Burial;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.Crimes;
import net.lukario.circleofinevitability.status.Crimes.Crime;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.KeySeal;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.SoulPact;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * What the world does to the guilty (key 3 of the Chaos Mist Pathway, Accuse). Each crime has a pool of three punishments and
 * the accuser does not choose. From Overseer (Sequence 4) a verdict is a sentence: the punishment comes back at half
 * strength every SENTENCE_EVERY until the guilty one is dead or an hour has passed (cleansing by a higher Sequence than
 * the accuser's lifts it). A player's sentence waits while they are offline; a mob's sentence ends with the mob.
 *
 * To add a punishment: one line in the pool of its crime. Its action gets the accuser (or null once they are gone), the
 * guilty one and its strength: 1 at the Sequence it unlocks at, more the higher the accuser, half that for a repeat.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ChaosMistPathwayPunishments {

    static final int SENTENCE_EVERY = 400, SENTENCE_TICKS = 72000;
    static final float SENTENCE_STRENGTH = 0.5f;
    /** Below this share of its health a murderer or blasphemer dies on the spot; a boss or a higher Sequence takes INSTEAD. */
    static final float EXECUTE_BELOW = 0.3f, INSTEAD = 100f;
    /** The best item falls at most once in this time, however often the verdict comes back. */
    static final int BEST_ITEM_EVERY = 6000;
    private static final String DOUBLE = "truth_double_cost", BACKFIRE = "truth_backfire", BEST_LOST = "truth_best_lost";

    @FunctionalInterface
    public interface Action {
        void punish(LivingEntity accuser, LivingEntity guilty, ServerLevel sl, float strength);
    }

    public record Punishment(String id, String name, String description, Action action) {}

    public static final Map<Crime, List<Punishment>> POOLS = new EnumMap<>(Crime.class);

    private static final String DEATH_WORDS = "Below 30% health it dies on the spot (a boss or a higher Sequence takes 100). Otherwise it takes 40.";

    static {
        pool(Crime.ASSAULT,
                new Punishment("own_blow", "Its own blow", "Its last hit lands on it, twice.", ChaosMistPathwayPunishments::ownBlow),
                new Punishment("weapon_falls", "The weapon falls", "Its weapon falls from its hand, and it cannot pick anything up for 8 seconds.", (a, g, sl, s) -> {
                    Disarm.apply(g, ticks(g, 160, s));
                    damage(a, g, 10 * s);
                    ChaosMistPathwayFx.shackled(sl, g);
                }),
                new Punishment("lightning", "Lightning", "Lightning strikes it for 25.", (a, g, sl, s) -> {
                    ChaosMistPathwayFx.bolt(sl, g);
                    damage(a, g, 25 * s);
                }));
        pool(Crime.THEFT,
                new Punishment("closed_hands", "Closed hands", "Its hands close: no items, no blows with what it holds, for 8 seconds.", (a, g, sl, s) -> {
                    Root.apply(g, ticks(g, 160, s), RootRestriction.USE_ITEMS, RootRestriction.ATTACK);
                    ChaosMistPathwayFx.shackled(sl, g);
                }),
                new Punishment("given_back", "It gives it back", "What it carries off falls, and a fifth of its spirituality goes to you.", ChaosMistPathwayPunishments::giveBack),
                new Punishment("best_item", "Its best is lost", "It drops the best thing it has (once in 5 minutes); a mob drops something it would leave behind.", ChaosMistPathwayPunishments::dropBest));
        pool(Crime.FRAUD,
                new Punishment("silenced", "No more words", "It cannot use abilities for 8 seconds.", (a, g, sl, s) -> {
                    Silence.apply(g, ticks(g, 160, s));
                    AbilityLock.apply(g, ticks(g, 160, s));
                    ChaosMistPathwayFx.sealed(sl, g);
                }),
                new Punishment("double_price", "Everything costs double", "Its abilities cost twice as much for a minute.", (a, g, sl, s) -> {
                    Timers.start(g, DOUBLE, Math.round(1200 * Math.min(1, s)));
                    if (!(g instanceof Player)) Spells.paySpirituality(g, Spells.spiritualityOf(g) / 2);
                    damage(a, g, 10 * s);
                    ChaosMistPathwayFx.spill(sl, g);
                }),
                new Punishment("deals_break", "Every deal breaks", "All its deals and contracts break at once.", ChaosMistPathwayPunishments::breakDeals));
        pool(Crime.ARSON,
                new Punishment("unquenchable", "Unquenchable fire", "It burns for 8 seconds, and no water puts it out.", (a, g, sl, s) -> {
                    for (int t = 0; t < 160; t += 20) Later.run(sl, t, () -> {
                        if (!g.isAlive()) return;
                        ChaosMistPathwayFx.burning(sl, g);
                        damage(a, g, 5 * s);
                    });
                }),
                new Punishment("backfire", "Its fire turns", "For a minute its own fire burns itself instead.", (a, g, sl, s) -> {
                    Timers.start(g, BACKFIRE, Math.round(1200 * Math.min(1, s)));
                    ChaosMistPathwayFx.burning(sl, g);
                    damage(a, g, 10 * s);
                }),
                new Punishment("scorched", "Scorched", "It takes 40.", (a, g, sl, s) -> {
                    ChaosMistPathwayFx.burning(sl, g);
                    damage(a, g, 40 * s);
                }));
        pool(Crime.DESECRATION,
                new Punishment("grave", "The grave takes it", "It is buried to the waist for 5 seconds.", (a, g, sl, s) -> {
                    int ticks = ticks(g, 100, s);
                    if (!Burial.buryTo(g, 8, ticks, g.getBbHeight() * 0.5, RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.TELEPORT))
                        Root.apply(g, ticks, RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.TELEPORT);
                    ChaosMistPathwayFx.grave(sl, g, ticks + 10);
                    damage(a, g, 10 * s);
                }),
                new Punishment("dawn", "Dawn", "A beam of dawn for 50.", (a, g, sl, s) -> {
                    ChaosMistPathwayFx.dawn(sl, g);
                    damage(a, g, 50 * s);
                }),
                new Punishment("summons_turn", "The dead turn", "What it raised turns on it. If it raised nothing, the dead hurt it for 30.", (a, g, sl, s) -> {
                    int turned = 0;
                    for (Mob servant : Marionette.of(g)) if (Betrayal.turnOnOwner(servant, ticks(g, 300, s))) turned++;
                    ChaosMistPathwayFx.pain(sl, g);
                    if (turned == 0) damage(a, g, 30 * s);
                }));
        pool(Crime.MURDER,
                new Punishment("chased", "Chased by lightning", "Lightning follows it until it has struck three times, 40 each.", (a, g, sl, s) -> {
                    for (int i = 0; i < 3; i++) Later.run(sl, 10 + i * 24, () -> {
                        if (!g.isAlive()) return;
                        ChaosMistPathwayFx.bolt(sl, g);
                        damage(a, g, 40 * s);
                    });
                }),
                new Punishment("their_pain", "Their pain", "It suffers what it did to its last victim: all the life they had.", (a, g, sl, s) -> {
                    ChaosMistPathwayFx.pain(sl, g);
                    damage(a, g, Math.clamp(Crimes.lastVictimHealth(g), 20f, 200f) * s);
                }),
                new Punishment("death", "Death", DEATH_WORDS, ChaosMistPathwayPunishments::death));
        pool(Crime.BLASPHEMY,
                new Punishment("possessed", "Something answers", "Corruption floods in, and it loses control for 10 seconds.", ChaosMistPathwayPunishments::loseControl),
                new Punishment("strongest_sealed", "Its gift is sealed", "The last ability it used is sealed for 30 seconds.", (a, g, sl, s) -> {
                    int ticks = ticks(g, 600, s);
                    if (g instanceof Player player && KeySeal.lastUsed(player) > 0) KeySeal.seal(player, KeySeal.lastUsed(player), ticks);
                    else AbilityLock.apply(g, ticks / 2);
                    damage(a, g, 15 * s);
                    ChaosMistPathwayFx.sealed(sl, g);
                }),
                new Punishment("death", "Death", DEATH_WORDS, ChaosMistPathwayPunishments::death));

        Spells.addCostScale(player -> Timers.active(player, DOUBLE) ? 2f : 1f);
        Cleansing.addListener(one -> pardon(one, cleanser(one)));
    }

    private ChaosMistPathwayPunishments() {}

    private static void pool(Crime crime, Punishment... punishments) {
        POOLS.put(crime, new ArrayList<>(List.of(punishments)));
    }

    static Punishment draw(Crime crime, RandomSource random) {
        List<Punishment> pool = POOLS.get(crime);
        return pool.get(random.nextInt(pool.size()));
    }

    static @Nullable Punishment byId(Crime crime, String id) {
        return POOLS.get(crime).stream().filter(p -> p.id.equals(id)).findFirst().orElse(null);
    }

    // =========================
    // Helpers and the longer punishments
    // =========================

    /** The world strikes, in the accuser's name. */
    private static void damage(LivingEntity accuser, LivingEntity guilty, float amount) {
        Spells.strikeThrough(accuser, guilty, amount);
    }

    private static int ticks(LivingEntity guilty, int ticks, float strength) {
        return Spells.holdLength(guilty, Math.round(ticks * Math.min(1f, strength)));
    }

    private static void ownBlow(LivingEntity accuser, LivingEntity guilty, ServerLevel sl, float strength) {
        float blow = Math.clamp(Crimes.lastHit(guilty), 5f, 100f);
        for (int i = 0; i < 2; i++) Later.run(sl, 2 + i * 8, () -> {
            if (!guilty.isAlive()) return;
            ChaosMistPathwayFx.pain(sl, guilty);
            damage(accuser, guilty, blow * strength);
        });
    }

    private static void giveBack(LivingEntity accuser, LivingEntity guilty, ServerLevel sl, float strength) {
        if (guilty instanceof net.minecraft.world.entity.monster.EnderMan ender && ender.getCarriedBlock() != null) {
            drop(sl, guilty, new ItemStack(ender.getCarriedBlock().getBlock()));
            ender.setCarriedBlock(null);
        } else if (guilty instanceof Mob mob && !Marionette.isSummoned(mob) && !mob.getMainHandItem().isEmpty()) {
            drop(sl, guilty, mob.getMainHandItem().copy());
            mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
        float taken = Spells.spiritualityOf(guilty) * 0.2f * Math.min(1f, strength);
        if (taken > 0 && Spells.paySpirituality(guilty, taken)) Spells.giveSpirituality(accuser, taken);
        damage(accuser, guilty, 10 * strength);
        ChaosMistPathwayFx.spill(sl, guilty);
    }

    private static void dropBest(LivingEntity accuser, LivingEntity guilty, ServerLevel sl, float strength) {
        if (Timers.active(guilty, BEST_LOST)) {
            damage(accuser, guilty, 8 * strength);
            return;
        }
        Timers.start(guilty, BEST_LOST, BEST_ITEM_EVERY);
        if (guilty instanceof ServerPlayer player) {
            Inventory inventory = player.getInventory();
            int best = -1;
            double worth = 0;
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                double one = ItemWorth.worth(inventory.getItem(i));       // sealed artifacts are worth nothing: never dropped
                if (one > worth) {
                    worth = one;
                    best = i;
                }
            }
            if (best >= 0) drop(sl, guilty, inventory.removeItemNoUpdate(best));
        } else if (guilty instanceof Mob mob && !Marionette.isSummoned(mob)) {
            drop(sl, guilty, MobLoot.one(mob, sl, accuser));
        }
        damage(accuser, guilty, 8 * strength);
        ChaosMistPathwayFx.spill(sl, guilty);
    }

    private static void drop(ServerLevel sl, LivingEntity from, ItemStack stack) {
        if (stack.isEmpty()) return;
        ItemEntity item = new ItemEntity(sl, from.getX(), from.getY() + 0.8, from.getZ(), stack);
        item.setPickUpDelay(40);
        sl.addFreshEntity(item);
    }

    private static void breakDeals(LivingEntity accuser, LivingEntity guilty, ServerLevel sl, float strength) {
        int broken = 0;
        for (SoulPact.Pact pact : SoulPact.of(guilty)) {
            SoulPact.breach(sl, pact, guilty);
            broken++;
        }
        if (guilty instanceof ServerPlayer player) for (Contract contract : List.copyOf(Contracts.open(player))) {
            Contracts.cancel(player, contract.id());
            broken++;
        }
        damage(accuser, guilty, (broken > 0 ? 10 : 25) * strength);
        ChaosMistPathwayFx.torn(sl, guilty);
    }

    private static void loseControl(LivingEntity accuser, LivingEntity guilty, ServerLevel sl, float strength) {
        int ticks = ticks(guilty, 200, strength);
        ChaosMistPathwayFx.corrupted(sl, guilty);
        if (guilty instanceof ServerPlayer player)                       // never past what still can be borne
            SoulCore.setCorruption(player, Math.max(SoulCore.getCorruption(player), Math.min(90, SoulCore.getCorruption(player) + Math.round(20 * strength))));
        Madness.add(accuser, guilty, 9);
        Root.apply(guilty, ticks, RootRestriction.ABILITIES);
        if (!(guilty instanceof Mob)) return;
        LivingEntity near = Spells.nearest(sl.getEntitiesOfClass(LivingEntity.class, guilty.getBoundingBox().inflate(12),
                e -> e != guilty && e.isAlive() && e != accuser && !(e instanceof Player)), guilty);
        if (near != null) Taunt.apply(guilty, near, ticks);
    }

    private static void death(LivingEntity accuser, LivingEntity guilty, ServerLevel sl, float strength) {
        boolean low = guilty.getHealth() < guilty.getMaxHealth() * EXECUTE_BELOW;
        ChaosMistPathwayFx.executed(sl, guilty);
        if (!low) damage(accuser, guilty, 40 * strength);
        else if (Contracts.isBoss(guilty) || SequenceGap.stronger(guilty, accuser)) damage(accuser, guilty, INSTEAD);
        else Spells.execute(accuser, guilty);
    }

    /** The fire of one whose fire has turned burns itself. */
    @SubscribeEvent
    public static void onChaosMistPathwayBurnHurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity burner) || burner == event.getEntity()
                || !event.getSource().is(DamageTypeTags.IS_FIRE) || !Timers.active(burner, BACKFIRE)
                || !(burner.level() instanceof ServerLevel sl)) return;
        float amount = event.getAmount();
        event.setAmount(0);
        ChaosMistPathwayFx.burning(sl, burner);
        burner.hurtServer(sl, sl.damageSources().magic(), amount);
    }

    // =========================
    // Sentences
    // =========================

    private record Sentence(LivingEntity accuser, LivingEntity guilty, Crime crime, Punishment punishment, float strength, long until) {}

    private static final List<Sentence> SENTENCES = new ArrayList<>();

    /** The verdict falls, and from Overseer on it goes on falling. */
    static void punish(LivingEntity accuser, LivingEntity guilty, ServerLevel sl, Crime crime, Punishment punishment) {
        float strength = ChaosMistPathway.growth(accuser, ChaosMistPathway.PROSECUTOR);
        punishment.action.punish(accuser, guilty, sl, strength);
        if (!ChaosMistPathway.isChaosMistPathway(accuser, ChaosMistPathway.OVERSEER) || !guilty.isAlive()) return;
        SENTENCES.removeIf(s -> s.guilty == guilty && s.crime == crime);
        SENTENCES.add(new Sentence(accuser, guilty, crime, punishment, strength * SENTENCE_STRENGTH, sl.getGameTime() + SENTENCE_TICKS));
        Spells.tell(guilty, Component.literal("It is a sentence: it comes back every " + SENTENCE_EVERY / 20 + " seconds, for an hour"
                + (accuser instanceof Mob ? " or until your accuser is dead." : " or until you are dead.")).withStyle(ChatFormatting.GRAY));
    }

    static boolean isSentenced(LivingEntity one) {
        return SENTENCES.stream().anyMatch(s -> s.guilty == one);
    }

    /** Every sentence on it is lifted, if 'by' is a higher Sequence than whoever accused it (null: whoever did). */
    public static void pardon(LivingEntity one, @Nullable LivingEntity by) {
        SENTENCES.removeIf(s -> s.guilty == one && (by == null || SequenceGap.stronger(by, s.accuser)));
    }

    /** Whose cleansing this is: the player casting right now, else the one who is cleansed. */
    private static LivingEntity cleanser(LivingEntity cleansed) {
        if (cleansed.level().getServer() == null) return cleansed;
        for (ServerPlayer player : cleansed.level().getServer().getPlayerList().getPlayers())
            if (!CastContext.id(player).isEmpty()) return player;
        return cleansed;
    }

    /** The body a player is in now (they may have come back since), or null while they are away. Anyone else: themselves. */
    private static @Nullable LivingEntity now(LivingEntity one, MinecraftServer server) {
        return one instanceof ServerPlayer && one.isRemoved() ? server.getPlayerList().getPlayer(one.getUUID()) : one;
    }

    @SubscribeEvent
    public static void onSentenceTick(TickEvent.ServerTickEvent.Post event) {
        if (SENTENCES.isEmpty()) return;
        for (Sentence old : List.copyOf(SENTENCES)) {
            if (!SENTENCES.contains(old)) continue;                      // lifted by another one's fall
            LivingEntity guilty = now(old.guilty, event.server()), accuser = now(old.accuser, event.server());
            long left = old.until - event.server().overworld().getGameTime();
            if (left > 0 && guilty == null) continue;                    // offline: it waits for them
            if (left <= 0 || !guilty.isAlive() || !(guilty.level() instanceof ServerLevel sl) || old.accuser instanceof Mob && !old.accuser.isAlive()) {
                SENTENCES.remove(old);
                continue;
            }
            Sentence sentence = new Sentence(accuser == null ? old.accuser : accuser, guilty, old.crime, old.punishment, old.strength, old.until);
            SENTENCES.set(SENTENCES.indexOf(old), sentence);
            if (left % SENTENCE_EVERY == 0 && left < SENTENCE_TICKS) sentence.punishment.action.punish(sentence.accuser, guilty, sl, sentence.strength);
        }
    }

    @SubscribeEvent
    public static void onSentenceServerStopping(ServerStoppingEvent event) {
        SENTENCES.clear();
    }
}
