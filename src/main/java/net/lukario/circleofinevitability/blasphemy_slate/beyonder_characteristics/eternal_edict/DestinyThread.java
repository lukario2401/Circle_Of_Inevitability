package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import com.mojang.serialization.Codec;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Connection;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Destiny Thread: one creature's destiny, held in the hand (Eternal Edict, Sequence 3). Whoever holds it, in either
 * hand, reads once a second where that creature is, how it fares and what it does. Use it: it shows through walls for
 * 10 seconds, and an Eternal Edict Beyonder is led to it. While the one who spun it, or a friend of theirs, holds it, a
 * thread of that creature's fate comes to the spinner every 10 seconds. It snaps when the creature dies, also while it
 * lies in a chest or its holder is away: the world remembers which bound creatures ended (Ends).
 */
public class DestinyThread extends Item {

    static final int COST = 10000;
    static final double SPIN_RANGE = 32, SPIN_CONE = 12;
    static final int SHOWN_TICKS = 200;
    static final int TRICKLE_EVERY = 200;
    static final int CAST_REMEMBERED = 200;                     // "last used" is said this long
    /** The stack itself is written again only when the creature is this far from the place kept in it. */
    static final double WRITTEN_EVERY = 16;

    private static final String TAG = "DestinyThread";
    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    /** What a thread is bound to. 'spun': the game time it was made. */
    record Bound(UUID id, String name, EternalEdictSensation.Place last, UUID spinner, long spun) {}

    private record Pair(UUID spinner, UUID target) {}

    /** Where bound creatures were a moment ago, sharper than what the stacks keep. */
    private static final Map<UUID, EternalEdictSensation.Place> SEEN = new HashMap<>();
    private static final Map<Pair, Long> TRICKLED = new HashMap<>();

    public DestinyThread(Properties properties) {
        super(properties);
    }

    // =========================
    // Spinning it
    // =========================

    static AbilityWheel.Result spin(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = AimCreature.pick(player, sl, SPIN_RANGE, SPIN_CONE);
        if (target == null) return EternalEdict.refuse(player, "Look at the creature whose destiny you want to draw out.");
        if (Information.blocked(player, target)) return EternalEdict.refuse(player, "Its destiny cannot be found.");
        EternalEdictFxHigher.destinySpun(sl, player, target);
        player.getInventory().placeItemBackInInventory(of(player, target, sl));
        Spells.tell(player, Component.literal("You hold the destiny of " + target.getDisplayName().getString() + "."));
        return AbilityWheel.Result.DONE;
    }

    /** A thread of this creature's destiny. */
    static ItemStack of(LivingEntity spinner, LivingEntity target, ServerLevel sl) {
        ItemStack stack = new ItemStack(ModItems.DESTINY_THREAD.get());
        long now = now(sl.getServer());
        write(stack, new Bound(target.getUUID(), target.getDisplayName().getString(), placeOf(target), spinner.getUUID(), now));
        Ends.of(sl.getServer()).bind(target.getUUID());
        return stack;
    }

    private static EternalEdictSensation.Place placeOf(LivingEntity one) {
        return new EternalEdictSensation.Place(one.level().dimension(), one.position());
    }

    private static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    private static void write(ItemStack stack, Bound bound) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, all -> {
            CompoundTag tag = new CompoundTag();
            tag.putString("Id", bound.id.toString());
            tag.putString("Name", bound.name);
            tag.putString("Level", bound.last.level().identifier().toString());
            tag.putDouble("X", bound.last.at().x);
            tag.putDouble("Y", bound.last.at().y);
            tag.putDouble("Z", bound.last.at().z);
            tag.putString("Spinner", bound.spinner.toString());
            tag.putLong("Spun", bound.spun);
            all.put(TAG, tag);
        });
    }

    /** What this thread is bound to, or null for a loose one. */
    static @Nullable Bound boundTo(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompoundOrEmpty(TAG);
        Identifier level = Identifier.tryParse(tag.getStringOr("Level", ""));
        if (tag.isEmpty() || level == null) return null;
        try {
            return new Bound(UUID.fromString(tag.getStringOr("Id", "")), tag.getStringOr("Name", "someone"),
                    new EternalEdictSensation.Place(ResourceKey.create(Registries.DIMENSION, level),
                            new Vec3(tag.getDoubleOr("X", 0), tag.getDoubleOr("Y", 0), tag.getDoubleOr("Z", 0))),
                    UUID.fromString(tag.getStringOr("Spinner", "")), tag.getLongOr("Spun", 0));
        } catch (IllegalArgumentException broken) {             // someone wrote this stack by hand
            return null;
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        Bound bound = boundTo(stack);
        return bound == null ? super.getName(stack) : Component.translatable("item.circle_of_inevitability.destiny_thread.of", bound.name);
    }

    /** The place in it changes while it is held: the hand does not dip for that. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack old, ItemStack now, boolean slotChanged) {
        return slotChanged || !old.is(now.getItem());
    }

    // =========================
    // Holding it
    // =========================

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity holder, @Nullable EquipmentSlot slot) {
        if (holder.tickCount % 20 != 0 || !(holder instanceof ServerPlayer player)) return;
        beat(player, stack, player.getMainHandItem() == stack || player.getOffhandItem() == stack);
    }

    /** One second of carrying it. */
    static void beat(ServerPlayer holder, ItemStack stack, boolean inHand) {
        Bound bound = boundTo(stack);
        if (bound == null) return;
        MinecraftServer server = holder.level().getServer();
        if (Ends.of(server).ended(bound)) {
            snap(holder, stack, bound);
            return;
        }
        if (!inHand) return;
        LivingEntity target = Connection.find(server, bound.id);
        if (target != null) remember(stack, bound, target);
        holder.sendOverlayMessage(Component.literal(reading(holder, bound, target)).withStyle(ChatFormatting.GRAY));
        if (target != null && !Information.blocked(holder, target)) trickle(holder, bound, target, server);
    }

    private static void snap(ServerPlayer holder, ItemStack stack, Bound bound) {
        stack.shrink(1);
        EternalEdictFxHigher.destinySnapped(holder);
        Spells.tell(holder, Component.literal("The thread snaps. " + bound.name + " is no more."));
    }

    private static void remember(ItemStack stack, Bound bound, LivingEntity target) {
        EternalEdictSensation.Place now = placeOf(target);
        SEEN.put(bound.id, now);
        if (bound.last.level() == now.level() && bound.last.at().distanceTo(now.at()) < WRITTEN_EVERY) return;
        write(stack, new Bound(bound.id, bound.name, now, bound.spinner, bound.spun));
    }

    /** Where it is now, or was when it was last seen. */
    private static EternalEdictSensation.Place whereIs(MinecraftServer server, Bound bound) {
        LivingEntity one = Connection.find(server, bound.id);
        return one != null ? placeOf(one) : SEEN.getOrDefault(bound.id, bound.last);
    }

    /** While the spinner or a friend of theirs holds it, its fate runs slowly into the spinner's hands. */
    private static void trickle(ServerPlayer holder, Bound bound, LivingEntity target, MinecraftServer server) {
        ServerPlayer spinner = server.getPlayerList().getPlayer(bound.spinner);
        if (spinner == null && holder.getUUID().equals(bound.spinner)) spinner = holder;
        if (spinner == null || spinner == target || !(spinner == holder || Spells.isFriend(spinner, holder))) return;
        Pair pair = new Pair(bound.spinner, bound.id);          // two threads of one creature give no more than one
        long now = now(server);
        Long last = TRICKLED.putIfAbsent(pair, now);
        if (last == null || now - last < TRICKLE_EVERY) return;
        TRICKLED.put(pair, now);
        if (spinner.level() == target.level() && spinner.distanceTo(target) <= 32) EternalEdict.gather(spinner, target, 1);
        else FateThreads.gather(spinner, target, 1);
    }

    // =========================
    // Reading it
    // =========================

    /** "Husk ↗ 143 blocks, 12 of 20 health, hunts you" */
    static String reading(ServerPlayer holder, Bound bound, @Nullable LivingEntity target) {
        if (target != null && Information.blocked(holder, target)) return bound.name + ": something hides its destiny";
        EternalEdictSensation.Place place = target != null ? placeOf(target) : whereIs(holder.level().getServer(), bound);
        String where = place.level() != holder.level().dimension() ? " is in " + EternalEdictSensation.world(place.level())
                : " " + way(holder, place.at()) + (target == null ? ", last seen there" : "");
        if (target == null) return bound.name + where;
        return bound.name + where + ", " + Mth.ceil(target.getHealth()) + " of " + Mth.ceil(target.getMaxHealth()) + " health, " + doing(target, holder);
    }

    /** An arrow as seen by the holder, the distance, and how far up or down when that matters. */
    private static String way(ServerPlayer holder, Vec3 at) {
        Vec3 to = at.subtract(holder.position());
        long up = Math.round(to.y);
        String height = Math.abs(up) < 5 ? "" : up > 0 ? " (" + up + " up)" : " (" + -up + " down)";
        String arrow = to.horizontalDistance() < 1 ? "•" : arrow(Spells.yawOf(to) - holder.getYRot());
        return arrow + " " + Math.round(to.length()) + " blocks" + height;
    }

    /** The arrow for something this many degrees to the right of straight ahead. */
    static String arrow(float degrees) {
        return ARROWS[Math.floorMod(Math.round(degrees / 45f), 8)];
    }

    /** What it does, in a few words. */
    static String doing(LivingEntity target, ServerPlayer holder) {
        if (Slumber.isAsleep(target) || target.isSleeping()) return "asleep";
        LivingEntity hunted = target instanceof Mob ? Taunt.targetOf(target) : null;
        if (hunted != null && hunted.isAlive()) return "hunts " + (hunted == holder ? "you" : hunted.getDisplayName().getString());
        Casts.Cast cast = Casts.last(target);
        if (cast != null && target.level().getGameTime() - cast.time() <= CAST_REMEMBERED) return "used " + cast.name();
        if (target.tickCount - target.getLastHurtMobTimestamp() < 100 && target.getLastHurtMob() != null && target.getLastHurtMob().isAlive())
            return "fights " + (target.getLastHurtMob() == holder ? "you" : target.getLastHurtMob().getDisplayName().getString());
        if (target.tickCount - target.getLastHurtByMobTimestamp() < 100 && target.getLastHurtByMob() != null) return "under attack";
        return target.getDeltaMovement().horizontalDistance() > 0.02 ? "on the move" : "still";
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer holder)) return InteractionResult.SUCCESS;
        ItemStack stack = player.getItemInHand(hand);
        Bound bound = boundTo(stack);
        MinecraftServer server = holder.level().getServer();
        if (bound == null) {
            Spells.tell(holder, Component.literal("It is tied to no one."));
            return InteractionResult.SUCCESS;
        }
        if (Ends.of(server).ended(bound)) {
            snap(holder, stack, bound);
            return InteractionResult.SUCCESS;
        }
        LivingEntity target = Connection.find(server, bound.id);
        if (target != null && Information.blocked(holder, target)) {
            Spells.tell(holder, Component.literal("Something hides the destiny of " + bound.name + "."));
            return InteractionResult.SUCCESS;
        }
        if (target != null && target != holder && target.level() == holder.level()) EntitySight.show(holder, target, SHOWN_TICKS);
        EternalEdictSensation.Place place = whereIs(server, bound);
        if (EternalEdict.isEternalEdict(holder, EternalEdict.DREAMLESS)) {
            EternalEdictSensation.followLead(holder, new EternalEdictSensation.Lead(bound.name, "its destiny",
                    p -> Ends.of(p.level().getServer()).ended(bound) ? null : whereIs(p.level().getServer(), bound)));
        } else if (place.level() == holder.level().dimension()) EternalEdictFx.leads(holder, place.at());
        return InteractionResult.SUCCESS;
    }

    // =========================
    // Its end
    // =========================

    /** Kept with the world: every creature a thread was spun of, and when it last ended (0: it has not). */
    static final class Ends extends SavedData {
        private static final SavedDataType<Ends> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "destiny_threads"),
                Ends::new, Codec.unboundedMap(Codec.STRING, Codec.LONG).xmap(Ends::new, ends -> ends.when), DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

        private final Map<String, Long> when;

        private Ends() {
            this(Map.of());
        }

        private Ends(Map<String, Long> when) {
            this.when = new HashMap<>(when);
        }

        static Ends of(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(TYPE);
        }

        void bind(UUID id) {
            if (when.putIfAbsent(id.toString(), 0L) == null) setDirty();
        }

        /** It ended after this thread was spun. (A player who died and came back can have a new thread.) */
        boolean ended(Bound bound) {
            return when.getOrDefault(bound.id.toString(), 0L) > bound.spun;
        }

        void end(LivingEntity one, MinecraftServer server) {
            if (when.computeIfPresent(one.getStringUUID(), (id, old) -> now(server) + 1) == null) return;
            setDirty();
            SEEN.remove(one.getUUID());
            TRICKLED.keySet().removeIf(pair -> pair.target.equals(one.getUUID()));
        }
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class DestinyThreadEvents {

        // LOWEST: a death that a ward cancels ends nothing
        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onDestinyDeath(LivingDeathEvent event) {
            if (event.getEntity().level() instanceof ServerLevel sl) Ends.of(sl.getServer()).end(event.getEntity(), sl.getServer());
        }

        /** Gone without dying: a creeper that blew up, a mob that despawned. Not one that was only unloaded or changed worlds. */
        @SubscribeEvent
        public static void onDestinyGone(EntityLeaveLevelEvent event) {
            if (!(event.getLevel() instanceof ServerLevel sl) || !(event.getEntity() instanceof LivingEntity one) || one instanceof Player) return;
            if (one.getRemovalReason() != null && one.getRemovalReason().shouldDestroy()) Ends.of(sl.getServer()).end(one, sl.getServer());
        }

        @SubscribeEvent
        public static void onDestinyServerStops(ServerStoppingEvent event) {
            SEEN.clear();
            TRICKLED.clear();
        }
    }
}
