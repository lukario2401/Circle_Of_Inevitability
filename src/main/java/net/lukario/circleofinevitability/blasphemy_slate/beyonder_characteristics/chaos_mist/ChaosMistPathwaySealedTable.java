package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistTuning;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ItemWorth;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntConsumer;

/**
 * The Sealed Table (key 5 of the Chaos Mist Pathway): in a closed room something is laid on a table, a request is made, and
 * after 10 seconds an unknown hand pushes the answer across. From Overseer no room is needed: what lies in a bundle in
 * the other hand, or in the closed chest you look at, is taken at once.
 *
 * One deal in seven has a hidden cost that arrives within a day (kept with the player through relogs). To let it bring
 * a new kind of thing: one line in KINDS.
 */
public final class ChaosMistPathwaySealedTable {

    static final int COST = 4000;
    static final int WAIT = 200;
    static final int ROOM_MOST = 600;                           // blocks of air: more than this is no room
    static final double HIDDEN_COST = 1.0 / 7;
    static final int DAY = 24000;
    static final int HUNT_TICKS = 6000;
    static final int SAFE_TICKS = 12000;
    static final double PRIZED_FROM = 40, PRIZED_PRICE = 3;     // ItemWorth.PRIZED: from this worth on, a thing costs this many times it
    static final double REMOVE_RADIUS = 64, FIND_RADIUS = 128;

    private static final String TIMER = "truth_sealed_table", HIDDEN = "truth_hidden_cost";

    enum Request {
        ITEM("request_item", "Bring me something", 0, "An item of about the same worth, of the kind you name."),
        FIND("request_find", "Find someone", 3, "The place of a player, or of the nearest creature of a kind."),
        REMOVE("request_remove", "Remove someone", 12, "Something hunts the one you name for 5 minutes."),
        SAFE("request_safe", "Keep me safe", 20, "For the next 10 minutes, one killing blow lands on someone else instead."),
        TAKE("request_take", "Take this from me", 8, "One curse, corruption or mark is gone.");

        final String icon, title, words;
        final double worth;

        Request(String icon, String title, double worth, String words) {
            this.icon = icon;
            this.title = title;
            this.worth = worth;
            this.words = words;
        }
    }

    /** What "something" can be, by the kind that is named. */
    static final Map<String, List<Item>> KINDS = new LinkedHashMap<>();

    static {
        KINDS.put("Food", List.of(Items.BREAD, Items.COOKED_BEEF, Items.GOLDEN_CARROT, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE));
        KINDS.put("Metal", List.of(Items.COPPER_INGOT, Items.IRON_INGOT, Items.GOLD_INGOT, Items.NETHERITE_SCRAP, Items.NETHERITE_INGOT));
        KINDS.put("Gems", List.of(Items.LAPIS_LAZULI, Items.AMETHYST_SHARD, Items.EMERALD, Items.DIAMOND, Items.HEART_OF_THE_SEA));
        KINDS.put("Strange things", List.of(Items.ENDER_PEARL, Items.BLAZE_ROD, Items.GHAST_TEAR, Items.ECHO_SHARD, Items.NETHER_STAR));
        KINDS.put("Knowledge", List.of(Items.PAPER, Items.BOOK, Items.EXPERIENCE_BOTTLE, Items.NAME_TAG));
        KINDS.put("Something to live by", List.of(Items.ARROW, Items.SHIELD, Items.TRIDENT, Items.TOTEM_OF_UNDYING, Items.ELYTRA));
    }

    /** What is offered, and how so many of it are taken. 'whole': it only goes all together (a bundle). */
    record Offered(ItemStack stack, String name, double worth, boolean instant, boolean whole, IntConsumer take) {

        /** What this request takes of it: all of it for something in return, else only what the answer costs. */
        ItemStack part(Request request) {
            if (whole || request == Request.ITEM || worth <= 0) return stack.copy();
            return stack.copyWithCount(ItemWorth.countFor(worth / stack.getCount(), stack.getCount(), request.worth));
        }

        String price(Request request) {
            return whole || request == Request.ITEM ? "takes all of it" : "takes " + ChaosMistPathwayTable.words(part(request));
        }
    }

    private record Waiting(ItemStack paid, Vec3 seat, long until, Answer answer) {}

    @FunctionalInterface
    interface Answer {
        void give(ServerPlayer player, ServerLevel sl, double worth);
    }

    /**
     * What a stack is worth on this table. Food only counts for what it is besides food, and everyday things (stone,
     * bread, seeds) for a tenth: the other side is not hungry, and it has stones of its own.
     */
    static double laid(ItemStack stack) {
        double each = ItemWorth.perItem(stack);
        var food = stack.get(DataComponents.FOOD);
        double plain = each - (food == null ? 0 : food.nutrition() * ChaosMistTuning.WORTH_PER_NUTRITION);
        return (plain <= ChaosMistTuning.WORTH_COMMON ? each / 10 : plain) * stack.getCount();
    }

    private static final PlayerMap<Waiting> WAITING = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    private ChaosMistPathwaySealedTable() {}

    // =========================
    // Laying something on the table
    // =========================

    static AbilityWheel.Result sealedTable(ServerPlayer player, ServerLevel sl) {
        if (WAITING.has(player)) return ChaosMistPathway.refuse(player, "The other side has not answered yet.");
        Offered offered = offered(player, sl);
        if (offered == null) return ChaosMistPathway.refuse(player, "Lay something of worth on the table: hold it in your other hand"
                + (Beyonder.hasSequence(player, ChaosMistPathway.OVERSEER) ? ", in a bundle there, or look at a closed chest that holds it." : "."));
        if (!offered.instant && !isClosedRoom(sl, player.blockPosition().above())) return ChaosMistPathway.refuse(player, notHere(player));
        AbilityList list = AbilityList.create("truth_sealed_table").title("The Sealed Table")
                .hint("On the table: " + offered.name + (offered.instant ? "" : ". Stay in the room for 10 seconds."));
        for (Request request : Request.values()) {
            String locked = request == Request.REMOVE && sl.getDifficulty() == Difficulty.PEACEFUL ? "not in peaceful" : offered.worth < request.worth ? "it wants more" : "";
            list.row(ChaosMistPathwayFx.SMALL + request.icon, request.title, locked.isEmpty() ? offered.price(request) : locked).description(request.words).locked(!locked.isEmpty());
        }
        list.onPick((p, picks) -> {
            if (!picks.isEmpty()) choose(p, Request.values()[picks.getFirst()]);
        }).open(player);
        return AbilityWheel.Result.FREE;
    }

    private static String notHere(ServerPlayer player) {
        return Beyonder.hasSequence(player, ChaosMistPathway.OVERSEER) ? "Without a closed room, use a bundle in your other hand, or look at a closed chest."
                : "Not here. The table stands only in a closed room.";
    }

    /** The bundle or the thing itself in the other hand, or the first thing in the closed chest looked at (which goes first where there is no room). */
    static @Nullable Offered offered(ServerPlayer player, ServerLevel sl) {
        boolean overseer = Beyonder.hasSequence(player, ChaosMistPathway.OVERSEER);
        ItemStack held = player.getOffhandItem();
        BundleContents bundle = held.get(DataComponents.BUNDLE_CONTENTS);
        if (overseer && bundle != null && !bundle.isEmpty()) {
            List<ItemStack> inside = bundle.itemCopyStream().toList();
            double worth = inside.stream().mapToDouble(ChaosMistPathwaySealedTable::laid).sum();
            int more = inside.size() - 1;
            if (worth > 0) return new Offered(inside.getFirst().copy(), ChaosMistPathwayTable.words(inside.getFirst()) + (more == 0 ? "" : " and " + more + " more"), worth, true, true, count -> held.set(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY));
        }
        Offered own = ItemWorth.perItem(held) <= 0 ? null : new Offered(held.copy(), ChaosMistPathwayTable.words(held), laid(held), false, false, held::shrink);
        if (own != null && (!overseer || isClosedRoom(sl, player.blockPosition().above()))) return own;
        if (!overseer || !(player.pick(5, 1, false) instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
                || !(sl.getBlockEntity(hit.getBlockPos()) instanceof Container chest) || !chest.stillValid(player)) return own;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack stack = chest.getItem(i);
            if (ItemWorth.perItem(stack) <= 0) continue;
            int slot = i;
            return new Offered(stack.copy(), ChaosMistPathwayTable.words(stack), laid(stack), true, false, count -> {
                chest.removeItem(slot, count);
                chest.setChanged();
            });
        }
        return own;
    }

    /** No way out for a breath of air: doors and windows count as walls while they are shut. */
    static boolean isClosedRoom(ServerLevel sl, BlockPos start) {
        return isClosedRoom(sl, start, ROOM_MOST);
    }

    /** The same, with at most 'most' blocks of air in it. */
    static boolean isClosedRoom(ServerLevel sl, BlockPos start, int most) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        seen.add(start.immutable());
        next.add(start.immutable());
        while (!next.isEmpty()) {
            BlockPos at = next.poll();
            for (Direction side : Direction.values()) {
                BlockPos to = at.relative(side);
                if (seen.contains(to) || isShut(sl, to)) continue;
                if (seen.size() >= most) return false;
                seen.add(to);
                next.add(to);
            }
        }
        return true;
    }

    /** A wall, or a door, gate or hatch that is closed (an open one still has a shape, but the air gets past it). */
    private static boolean isShut(ServerLevel sl, BlockPos at) {
        BlockState state = sl.getBlockState(at);
        return !state.getCollisionShape(sl, at).isEmpty() && !state.getOptionalValue(BlockStateProperties.OPEN).orElse(false);
    }

    // =========================
    // The request
    // =========================

    private static void choose(ServerPlayer player, Request request) {
        ServerLevel sl = (ServerLevel) player.level();
        List<String> names = new ArrayList<>();
        List<Answer> answers = new ArrayList<>();
        List<Double> least = new ArrayList<>();                 // what each of them costs, when that is not the request's own price
        switch (request) {
            case ITEM -> KINDS.forEach((kind, items) -> {
                names.add(kind);
                answers.add((p, level, worth) -> bring(p, items, worth));
                least.add(items.stream().mapToDouble(item -> asked(new ItemStack(item))).min().orElse(0));
            });
            case FIND -> {
                for (ServerPlayer other : sl.getServer().getPlayerList().getPlayers()) {
                    if (other == player) continue;
                    names.add(other.getDisplayName().getString());
                    answers.add((p, level, worth) -> found(p, other));
                }
                for (LivingEntity one : kindsAround(player, sl)) {
                    names.add(one.getType().getDescription().getString());
                    EntityType<?> type = one.getType();
                    answers.add((p, level, worth) -> found(p, nearestOf(p, level, type)));
                }
            }
            case REMOVE -> {
                List<LivingEntity> near = new ArrayList<>(sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(REMOVE_RADIUS),
                        e -> e != player && e.isAlive() && !e.isSpectator() && !Spells.isFriend(player, e)));
                near.sort(java.util.Comparator.<LivingEntity>comparingInt(e -> e instanceof Player ? 0 : 1).thenComparingDouble(e -> e.distanceToSqr(player)));
                for (LivingEntity one : near.subList(0, Math.min(24, near.size()))) {
                    names.add(ChaosMistPathwayTable.name(one) + ", " + Math.round(one.distanceTo(player)) + " blocks away");
                    answers.add((p, level, worth) -> hunt(p, one));
                }
            }
            case SAFE -> {
                begin(player, request, request.worth, ChaosMistPathwaySealedTable::keepSafe);
                return;
            }
            case TAKE -> {
                if (SoulCore.getCorruption(player) > 0) {
                    names.add("Corruption, " + SoulCore.getCorruption(player));
                    answers.add((p, level, worth) -> SoulCore.setCorruption(p, Math.max(0, SoulCore.getCorruption(p) - 25)));
                }
                if (Misfortune.level(player) > 0) {
                    names.add("Misfortune");
                    answers.add((p, level, worth) -> Misfortune.clear(p));
                }
                if (Madness.get(player) > 0) {
                    names.add("Madness");
                    answers.add((p, level, worth) -> Madness.clear(p));
                }
                for (MobEffectInstance effect : Spells.harmfulEffects(player)) {
                    names.add(effect.getEffect().value().getDisplayName().getString());
                    var kind = effect.getEffect();
                    answers.add((p, level, worth) -> p.removeEffect(kind));
                }
            }
        }
        if (names.isEmpty()) {
            ChaosMistPathway.refuse(player, request == Request.TAKE ? "There is nothing on you to take." : "There is no one to name.");
            return;
        }
        AbilityList list = AbilityList.create("truth_sealed_table_what").title(request.title);
        Offered offered = offered(player, sl);
        for (int i = 0; i < names.size(); i++) {
            boolean dear = !least.isEmpty() && (offered == null || offered.worth < least.get(i));
            list.row(ChaosMistPathwayFx.SMALL + request.icon, names.get(i), dear ? "it wants more" : "").description(request.words).locked(dear);
        }
        list.onPick((p, picks) -> {
            if (picks.isEmpty()) return;
            int pick = picks.getFirst();
            begin(p, request, least.isEmpty() ? request.worth : least.get(pick), answers.get(pick));
        }).open(player);
    }

    /** Paid, taken off you, and now you wait. False when it could not begin ('least' = what must lie on the table by now). */
    static boolean begin(ServerPlayer player, Request request, double least, Answer answer) {
        if (!(player.level() instanceof ServerLevel sl) || WAITING.has(player)) return false;
        Offered offered = offered(player, sl);
        if (offered == null || offered.worth < least) {
            ChaosMistPathway.refuse(player, "What you laid on the table is gone.");
            return false;
        }
        if (!offered.instant && !isClosedRoom(sl, player.blockPosition().above())) {
            ChaosMistPathway.refuse(player, notHere(player));
            return false;
        }
        if (!Spells.paySpirituality(player, COST)) return false;
        ItemStack paid = offered.part(request);
        offered.take.accept(paid.getCount());
        ChaosMistPathwayFxHigher.sealedTable(sl, player, paid, offered.instant ? 30 : WAIT);
        if (offered.instant) {
            answer(player, sl, answer, offered.worth);
            return true;
        }
        WAITING.put(player, new Waiting(paid, player.position(), sl.getGameTime() + WAIT, answer));
        HudTimer.show(player, TIMER, "The other side", WAIT, ChaosMistPathwayFx.GRAY);
        return true;
    }

    static void tick(ServerPlayer player, ServerLevel sl) {
        Waiting waiting = WAITING.get(player);
        if (waiting == null) return;
        if (sl.getGameTime() >= waiting.until) {
            WAITING.remove(player);
            answer(player, sl, waiting.answer, laid(waiting.paid));
        } else if (player.tickCount % 20 == 0 && (player.position().distanceTo(waiting.seat) > 6 || !isClosedRoom(sl, player.blockPosition().above()))) {
            gone(player);
            ChaosMistPathwayFxHigher.tableBroken(sl, player, waiting.seat);
            Spells.tell(player, Component.literal("The room is open. The other chair is empty, and so was the deal."));
        }
    }

    /** Whoever leaves, dies or is thrown out before the answer comes has what they laid down back. */
    static void gone(ServerPlayer player) {
        Waiting waiting = WAITING.remove(player);
        if (waiting == null) return;
        HudTimer.hide(player, TIMER);
        hand(player, waiting.paid);
    }

    private static void answer(ServerPlayer player, ServerLevel sl, Answer answer, double worth) {
        ChaosMistPathwayFxHigher.unknownHand(sl, player);
        answer.give(player, sl, worth);
        ChaosMistPathwayOverseer.dealMade(player, player, "at a sealed table");
        if (player.getRandom().nextDouble() < HIDDEN_COST) hide(player, 1200 + player.getRandom().nextInt(DAY - 1200));
    }

    // =========================
    // The answers
    // =========================

    private static void bring(ServerPlayer player, List<Item> kind, double worth) {
        hand(player, somethingWorth(kind, worth));
    }

    /** What the other side wants for one of these: prized things (a netherite ingot, a nether star) cost three times their worth. */
    private static double asked(ItemStack one) {
        return ItemWorth.perItem(one) * (ItemWorth.PRIZED.getOrDefault(one.getItem(), 0.0) >= PRIZED_FROM ? PRIZED_PRICE : 1);
    }

    /** The best thing of the kind that this much pays for, as many of it as it pays for. */
    static ItemStack somethingWorth(List<Item> kind, double worth) {
        ItemStack best = new ItemStack(kind.getFirst());
        double most = 0;
        for (Item item : kind) {
            ItemStack one = new ItemStack(item);
            double each = asked(one);
            if (each > 0 && each <= worth && each >= most) {
                most = each;
                best = one;
            }
        }
        return best.copyWithCount(most <= 0 ? 1 : Math.clamp((int) (worth / most), 1, best.getMaxStackSize()));
    }

    /** One of each kind of creature around, nearest first. */
    private static List<LivingEntity> kindsAround(ServerPlayer player, ServerLevel sl) {
        Map<EntityType<?>, LivingEntity> kinds = new LinkedHashMap<>();
        sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(FIND_RADIUS), e -> !(e instanceof Player) && e.isAlive()).stream()
                .sorted(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(player))).forEach(e -> kinds.putIfAbsent(e.getType(), e));
        return kinds.values().stream().limit(24).toList();
    }

    private static @Nullable LivingEntity nearestOf(ServerPlayer player, ServerLevel sl, EntityType<?> type) {
        return Spells.nearest(sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(FIND_RADIUS * 2), e -> e.getType() == type && e.isAlive()), player);
    }

    private static void found(ServerPlayer player, @Nullable LivingEntity one) {
        if (one == null || !one.isAlive()) {
            say(player, "The note is blank. Whoever it was is no more.");
            return;
        }
        BlockPos at = one.blockPosition();
        boolean here = one.level() == player.level();
        say(player, "The note says: " + ChaosMistPathwayTable.name(one) + ", at " + at.getX() + " " + at.getY() + " " + at.getZ()
                + (here ? ", " + Math.round(one.distanceTo(player)) + " blocks from you." : ", in " + one.level().dimension().identifier().getPath().replace('_', ' ') + "."));
        if (here) net.lukario.circleofinevitability.combat.EntitySight.show(player, one, 600);
    }

    private static void hunt(ServerPlayer player, LivingEntity prey) {
        if (!(prey.level() instanceof ServerLevel sl) || !prey.isAlive()) {
            say(player, "The note says: already done.");
            return;
        }
        Mob hunter = hunter(sl, prey, player, HUNT_TICKS);
        say(player, hunter == null ? "The note says: not now." : "The note says: it is on its way to " + ChaosMistPathwayTable.name(prey) + ".");
    }

    /** Something out of the dark that wants only this one. 'by' may be null: then it is nobody's. */
    static @Nullable Mob hunter(ServerLevel sl, LivingEntity prey, @Nullable ServerPlayer by, int ticks) {
        Vec3 near = Spells.spotAround(prey.position(), prey.getRandom().nextFloat() * 360, 8);
        Vec3 feet = Spells.groundNear(prey, sl, near, 5);
        if (feet == null) feet = prey.position();
        if (!(EntityTypes.WITHER_SKELETON.create(sl, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED) instanceof Mob made)) return null;
        if (sl.getDifficulty() == Difficulty.PEACEFUL) return null;     // it would be gone at once
        made.snapTo(feet.x, feet.y, feet.z, 0, 0);
        made.setCustomName(Component.literal("Something").withStyle(ChatFormatting.DARK_GRAY));
        made.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
        if (!sl.addFreshEntity(made)) return null;
        if (by != null && !Marionette.summon(made, by, ticks)) {
            made.discard();
            return null;
        }
        made.addEffect(new MobEffectInstance(MobEffects.SPEED, ticks, 1, false, false));
        made.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, ticks, 1, false, false));
        Taunt.apply(made, prey, ticks);
        made.setTarget(prey);
        ChaosMistPathwayFx.shade(sl, feet.add(0, 1, 0), 30, 0.12);
        return made;
    }

    static void keepSafe(ServerPlayer player, ServerLevel sl, double worth) {
        DeathWard.arm(player, SAFE_TICKS, 0.5f, (saved, source, level) -> {
            LivingEntity other = Spells.nearest(level.getEntitiesOfClass(LivingEntity.class, saved.getBoundingBox().inflate(48),
                    e -> e != saved && e.isAlive() && !e.isSpectator() && !Spells.isFriend(saved, e)), saved);
            ChaosMistPathwayFxHigher.blowMoved(level, saved, other);
            if (other != null) Spells.strikeTrue(saved, other, saved.getMaxHealth());
        });
        say(player, "The note says: not you. Not tonight.");
    }

    // =========================
    // What it did not say
    // =========================

    private static CompoundTag kept(ServerPlayer player) {
        return player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
    }

    static void hide(ServerPlayer player, int ticks) {
        CompoundTag tag = kept(player);
        tag.putLong(HIDDEN, player.level().getGameTime() + ticks);
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, tag);
    }

    static boolean owesHidden(ServerPlayer player) {
        return kept(player).contains(HIDDEN);
    }

    static void secondTick(ServerPlayer player, ServerLevel sl) {
        if (!player.isAlive() || !owesHidden(player) || kept(player).getLongOr(HIDDEN, 0L) > sl.getGameTime()) return;
        CompoundTag tag = kept(player);
        tag.remove(HIDDEN);
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, tag);
        switch (player.getRandom().nextInt(3)) {
            case 0 -> {
                Misfortune.add(player, (LivingEntity) null, 4, 6, 1200);
                say(player, "There was small print. Your luck was in it.");
            }
            case 1 -> {
                if (hunter(sl, player, null, HUNT_TICKS) != null) say(player, "There was small print. Someone has come to read it to you.");
                else marked(player);
            }
            default -> marked(player);
        }
        ChaosMistPathwayFxHigher.unknownHand(sl, player);
    }

    private static void marked(ServerPlayer player) {
        SoulCore.setCorruption(player, SoulCore.getCorruption(player) + 10);
        player.addEffect(new MobEffectInstance(MobEffects.GLOWING, 2400, 0));
        say(player, "There was small print. You are marked.");
    }

    private static void say(ServerPlayer player, String words) {
        player.sendSystemMessage(Component.literal(words).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }

    private static void hand(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    static void clearState(Player player) {
        if (player instanceof ServerPlayer one) gone(one);
    }
}
