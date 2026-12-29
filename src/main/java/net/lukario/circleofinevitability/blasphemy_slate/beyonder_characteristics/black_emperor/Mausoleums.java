package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The nine mausoleums (Sequence 0). Real buildings, saved with the world: a black step pyramid 15 blocks wide, or a chamber under the ground.
 * They grow stone by stone, each holds one old law for whoever is hostile, they are ways into one another, and from their sarcophagi their
 * owner rises (Resurrection). What stood there before is kept: whoever takes their own down again gets the ground back as it was.
 *
 *   Mausoleums.of(server, playerId)      every one of theirs      tomb.stands()   tomb.isReady(server)
 *
 * The building itself is two lists of blocks, PYRAMID and CHAMBER, from the bottom up: another shape is another list.
 */
public final class Mausoleums {

    public static final int MOST = 9, APART = 128, SPENT = 12000, GROWS = 6000;
    static final double LAW = 48, VILLAGE = 64;
    /** So much faster when a village helps. */
    static final int HELPED = 3;
    /** Ticks it takes to break a sarcophagus. */
    static final int BREAKS = 200;
    private static final int DEEP = 12, A_TICK = 60;

    /** One block of a building, from the middle of its floor. 'fills': only where nothing solid is. */
    record Stone(BlockPos at, BlockState state, boolean fills) {}

    private static final List<Stone> PYRAMID = pyramid(), CHAMBER = chamber();
    private static final BlockPos CORE = new BlockPos(0, 1, 0);

    /** One of them. */
    public static final class Tomb {
        public final UUID id, owner;
        public final String world;
        public final BlockPos base;
        final boolean hidden;
        final String law;
        /** What stood where the first of its blocks stand now, in the order of the plan. */
        final List<BlockState> before = new ArrayList<>();
        int grown;
        long spentUntil;
        boolean stands;

        Tomb(UUID id, UUID owner, String world, BlockPos base, boolean hidden, String law) {
            this.id = id;
            this.owner = owner;
            this.world = world;
            this.base = base;
            this.hidden = hidden;
            this.law = law;
        }

        public boolean stands() { return stands; }
        /** It stands, and he has not risen from it lately. */
        public boolean isReady(MinecraftServer server) { return stands && spentUntil <= server.overworld().getGameTime(); }
        public Vec3 center() { return Vec3.atBottomCenterOf(base); }
        /** Where somebody steps out of it. */
        public Vec3 door() { return Vec3.atBottomCenterOf(base.offset(0, 1, 2)); }
        public @Nullable ServerLevel level(MinecraftServer server) { return Teleport.levelNamed(server, world); }
        List<Stone> plan() { return hidden ? CHAMBER : PYRAMID; }
        AABB inside() { return new AABB(base).inflate(3, 0, 3).move(0, 1, 0).expandTowards(0, 2, 0); }
        boolean isSarcophagus(BlockPos pos) { return pos.getX() == base.getX() && pos.getY() == base.getY() + 1 && Math.abs(pos.getZ() - base.getZ()) <= 1; }
        String where(MinecraftServer server) {
            String name = world.contains("the_nether") ? "the Nether" : world.contains("the_end") ? "the End" : world.contains("overworld") ? "the Overworld" : world;
            return base.getX() + ", " + base.getY() + ", " + base.getZ() + " in " + name;
        }
    }

    private static final Map<UUID, Set<UUID>> INSIDE = new HashMap<>();
    private static final Set<UUID> SHOWN = new HashSet<>();

    private Mausoleums() {}

    // ---------- the plans ----------

    private static List<Stone> pyramid() {
        List<Stone> plan = new ArrayList<>();
        BlockState brick = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), edge = Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState(), gold = Blocks.GILDED_BLACKSTONE.defaultBlockState();
        for (int y = -3; y < 0; y++) square(7, y, (x, z) -> brick, plan, true);
        for (int y = 0; y <= 7; y++) {
            int half = 7 - y, high = y;
            square(half, y, (x, z) -> {
                boolean way = x == 0 && z > 3 && (high == 1 || high == 2);
                if (way || high >= 1 && high <= 3 && Math.abs(x) <= 3 && Math.abs(z) <= 3) return Blocks.AIR.defaultBlockState();
                if (high == 7) return gold;
                if (Math.abs(x) == half && Math.abs(z) == half) return edge;
                return high == 0 && Math.abs(x) <= 3 && Math.abs(z) <= 3 ? Blocks.POLISHED_BLACKSTONE.defaultBlockState() : (Math.abs(x) == half || Math.abs(z) == half) && (x + z + high) % 5 == 0 ? gold : brick;
            }, plan, false);
        }
        furnishes(plan);
        return plan;
    }

    private static List<Stone> chamber() {
        List<Stone> plan = new ArrayList<>();
        BlockState brick = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        for (int y = 0; y <= 4; y++) {
            int high = y;
            square(4, y, (x, z) -> high > 0 && high < 4 && Math.abs(x) < 4 && Math.abs(z) < 4 ? Blocks.AIR.defaultBlockState() : brick, plan, false);
        }
        // a way up that ends two blocks under the ground
        for (int y = 1; y < DEEP - 2; y++) {
            plan.add(new Stone(new BlockPos(0, y, 4), brick, true));
            plan.add(new Stone(new BlockPos(0, y, 3), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH), false));
        }
        furnishes(plan);
        return plan;
    }

    private static void furnishes(List<Stone> plan) {
        for (int z = -1; z <= 1; z++) plan.add(new Stone(new BlockPos(0, 1, z), Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState(), false));
        for (int x : new int[]{-3, 3}) for (int z : new int[]{-3, 3}) plan.add(new Stone(new BlockPos(x, 3, z), Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), false));
        plan.add(new Stone(new BlockPos(2, 2, -3), Blocks.DARK_OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.SOUTH), false));
    }

    private interface Which { BlockState at(int x, int z); }

    private static void square(int half, int y, Which which, List<Stone> plan, boolean fills) {
        for (int x = -half; x <= half; x++) for (int z = -half; z <= half; z++) plan.add(new Stone(new BlockPos(x, y, z), which.at(x, z), fills));
    }

    // ---------- asking ----------

    public static List<Tomb> of(MinecraftServer server, UUID owner) { return Kept.of(server).all.stream().filter(one -> one.owner.equals(owner)).toList(); }

    static @Nullable Tomb find(MinecraftServer server, UUID id) { return Kept.of(server).all.stream().filter(one -> one.id.equals(id)).findFirst().orElse(null); }

    private static @Nullable Tomb with(ServerLevel sl, BlockPos sarcophagus) {
        for (Tomb one : Kept.of(sl.getServer()).all) if (one.world.equals(sl.dimension().toString()) && one.isSarcophagus(sarcophagus)) return one;
        return null;
    }

    static void spend(MinecraftServer server, Tomb tomb) {
        tomb.spentUntil = server.overworld().getGameTime() + SPENT;
        Kept.of(server).setDirty();
    }

    // ---------- the ability ----------

    static AbilityWheel.Result raise(ServerPlayer you, ServerLevel sl) {
        MinecraftServer server = sl.getServer();
        List<Tomb> mine = of(server, you.getUUID());
        for (Tomb one : mine) if (one.world.equals(sl.dimension().toString()) && one.center().distanceTo(you.position()) < 16) {
            manages(you, one);
            return AbilityWheel.Result.FREE;
        }
        if (mine.size() >= MOST) return BlackEmperorPathway.refuse(you, "There are nine, and all of them stand. Stand beside one to take it down.");
        for (Tomb one : mine) if (one.world.equals(sl.dimension().toString()) && one.center().distanceTo(you.position()) < APART)
            return BlackEmperorPathway.refuse(you, "Another one of yours is " + Math.round(one.center().distanceTo(you.position())) + " blocks from here. They stand at least " + APART + " apart.");
        for (Tomb one : Kept.of(server).all) if (one.world.equals(sl.dimension().toString()) && one.center().distanceTo(you.position()) < 32) return BlackEmperorPathway.refuse(you, "Somebody else is buried here already.");
        boolean hidden = you.isShiftKeyDown();
        if (!hidden && !you.onGround()) return BlackEmperorPathway.refuse(you, "Stand on the ground.");
        BlockPos base = hidden ? you.blockPosition().below(DEEP) : you.blockPosition().below();
        if (base.getY() - (hidden ? 0 : 3) < sl.getMinY()) return BlackEmperorPathway.refuse(you, hidden ? "The ground is not deep enough for a chamber here." : "There is no room under it here.");
        if (base.getY() + 9 > sl.getMaxY()) return BlackEmperorPathway.refuse(you, "There is no room above it here.");
        AbilityList list = AbilityList.create("black_emperor_mausoleum").title(hidden ? "A hidden chamber: which law?" : "Raise a mausoleum: which law?").hint("It is carved into its walls and holds for " + (int) LAW + " blocks");
        List<OldLaws.Law> laws = OldLaws.laws();
        for (OldLaws.Law law : laws) list.row(BlackEmperorPathway.icon("law_" + law.id), law.text, mine.stream().anyMatch(one -> one.law.equals(law.id)) ? "holds elsewhere" : "").description(law.reading);
        list.onPick((player, picks) -> {
            if (of(server, player.getUUID()).size() >= MOST || !(player.level() instanceof ServerLevel now) || now != sl || player.position().distanceTo(Vec3.atCenterOf(base)) > 40 || !Lent.pays(player, COST)) return;
            begins(player.getUUID(), sl, base, hidden, laws.get(picks.getFirst()).id);
            DisorderMeter.add(null, player, 1);
            BlackEmperorSounds.play(sl, player.position(), BlackEmperorSounds.STONE, 2f, .6f);
            player.sendSystemMessage(Component.literal("It grows stone by stone. In " + (helps(sl, base) ? "less than two minutes, because the village carries stones," : "five minutes") + " it stands.").withStyle(ChatFormatting.GOLD));
        }).open(you);
        return AbilityWheel.Result.FREE;
    }

    static final int COST = 78400;

    /** Lays the first stone. */
    static Tomb begins(UUID owner, ServerLevel sl, BlockPos base, boolean hidden, String law) {
        Tomb tomb = new Tomb(UUID.randomUUID(), owner, sl.dimension().toString(), base.immutable(), hidden, law);
        Kept kept = Kept.of(sl.getServer());
        kept.all.add(tomb);
        kept.setDirty();
        return tomb;
    }

    private static void manages(ServerPlayer you, Tomb tomb) {
        AbilityList.create("black_emperor_mausoleum_own").title("Your mausoleum").hint(tomb.where(you.level().getServer()))
                .row(BlackEmperorPathway.icon("raise_a_mausoleum"), "Let it stand", tomb.stands ? "stands" : "grows")
                .row(BlackEmperorPathway.icon("mausoleum_down"), "Take it down", "").description("Every block of it goes, and the ground is as it was. It costs nothing.")
                .onPick((player, picks) -> { if (picks.getFirst() == 1) takesDown(player.level().getServer(), tomb); }).open(you);
    }

    /** The ground is as it was. Whatever somebody has built into it since stays. */
    static void takesDown(MinecraftServer server, Tomb tomb) {
        gone(server, tomb);
        ServerLevel sl = tomb.level(server);
        if (sl == null) return;
        SafeSpots.load(sl, tomb.center(), 1);
        List<Stone> plan = tomb.plan();
        for (int k = tomb.before.size() - 1; k >= 0; k--) {
            Stone stone = plan.get(k);
            BlockPos pos = tomb.base.offset(stone.at);
            BlockState now = sl.getBlockState(pos);
            if (now.is(stone.state.getBlock()) || now.isAir()) sl.setBlock(pos, tomb.before.get(k), 2 | 16);
        }
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, new AABB(tomb.base).inflate(9), one -> !sl.noCollision(one))) {
            Vec3 out = Teleport.standNear(one, sl, one.position(), 9);
            if (out == null) out = Vec3.atBottomCenterOf(sl.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, one.blockPosition()));
            one.teleportTo(out.x, out.y, out.z);
        }
        BlackEmperorSounds.play(sl, tomb.center(), BlackEmperorSounds.STONE, 2f, .5f);
    }

    private static void gone(MinecraftServer server, Tomb tomb) {
        Kept kept = Kept.of(server);
        kept.all.remove(tomb);
        kept.setDirty();
        OldLaws.wipe(tomb.id);
        INSIDE.remove(tomb.id);
    }

    // ---------- growing, and holding ----------

    static boolean helps(ServerLevel sl, BlockPos base) { return sl.sectionsToVillage(SectionPos.of(base)) <= VILLAGE / 16; }

    static void tick(MinecraftServer server) {
        Kept kept = Kept.of(server);
        if (kept.all.isEmpty()) return;
        long now = server.overworld().getGameTime();
        for (Tomb tomb : List.copyOf(kept.all)) {
            ServerLevel sl = tomb.level(server);
            if (sl == null) continue;
            boolean loaded = sl.isLoaded(tomb.base);
            if (!tomb.stands) {
                ServerPlayer raises = server.getPlayerList().getPlayer(tomb.owner);
                tomb.grown += (loaded && helps(sl, tomb.base) ? HELPED : 1) * (raises == null ? 1 : Lent.lasts(raises, 1));
                if (tomb.grown >= GROWS && !loaded) {
                    SafeSpots.load(sl, tomb.center(), 1);
                    loaded = sl.isLoaded(tomb.base);
                }
                if (loaded) grows(server, sl, tomb, now);
                if (tomb.grown % 100 == 0) kept.setDirty();
                continue;
            }
            if (!loaded || now % 20 != 0) continue;
            if (!sl.getBlockState(tomb.base.offset(CORE)).is(Blocks.CHISELED_POLISHED_BLACKSTONE)) {
                broken(sl, tomb, null);
                continue;
            }
            ServerPlayer owner = server.getPlayerList().getPlayer(tomb.owner);
            OldLaws.Law law = OldLaws.law(tomb.law);
            if (owner != null && owner.isAlive() && law != null && isEmperor(owner)) OldLaws.carve(tomb.id, owner, sl, tomb.center(), LAW, law);
            else OldLaws.wipe(tomb.id);
            strangers(sl, tomb);
            if (now % 100 == 0 && sl.players().stream().anyMatch(one -> one.position().distanceTo(tomb.center()) < 64)) {
                boolean spent = !tomb.isReady(server);
                BlackEmperorFx.at(sl, BlackEmperorModels.of("sarcophagus").glow().lifetime(103).fade(0, 0).key(0, net.lukario.circleofinevitability.particles.fx.ModelFx.pose().frame(spent ? 2 : 0)), tomb.center().add(0, 1, 0), 0);
                BlackEmperorFx.at(sl, BlackEmperorModels.of("law_" + tomb.law).glow().lifetime(103).fade(0, 0), tomb.center().add(-2, 1, -2.4), 0);
            }
        }
    }

    /** Entropy eats at what still grows (the crown's price). */
    static void wears(ServerPlayer owner, float ticks) {
        for (Tomb tomb : of(owner.level().getServer(), owner.getUUID())) if (!tomb.stands) tomb.grown = Math.max(0, tomb.grown - Math.round(ticks));
    }

    private static boolean isEmperor(LivingEntity one) { return Lent.rules(one, BlackEmperorPathway.EMPEROR); }

    /** As many stones as its age asks for. */
    private static void grows(MinecraftServer server, ServerLevel sl, Tomb tomb, long now) {
        List<Stone> plan = tomb.plan();
        int wanted = (int) Math.min(plan.size(), (long) plan.size() * tomb.grown / GROWS);
        for (int laid = 0; tomb.before.size() < wanted && laid < A_TICK; laid++) lays(sl, tomb, plan.get(tomb.before.size()), now % 8 == 0);
        if (!tomb.hidden && now % 60 == 0 && helps(sl, tomb.base)) carries(sl, tomb);
        if (tomb.before.size() < plan.size() || tomb.grown < GROWS) return;
        tomb.stands = true;
        Kept.of(server).setDirty();
        OldLaws.Law law = OldLaws.law(tomb.law);
        if (law != null && sl.getBlockEntity(tomb.base.offset(2, 2, -3)) instanceof SignBlockEntity sign) sign.updateText(text -> written(text, law.text), true);
        BlackEmperorSounds.play(sl, tomb.center(), BlackEmperorSounds.STONE, 3f, .4f);
        ServerPlayer owner = server.getPlayerList().getPlayer(tomb.owner);
        if (owner != null) Resurrection.stands(owner);
        if (owner != null) owner.sendSystemMessage(Component.literal("It stands: " + tomb.where(server) + ". " + of(server, tomb.owner).stream().filter(Tomb::stands).count() + " of nine.").withStyle(ChatFormatting.GOLD));
    }

    private static net.minecraft.world.level.block.entity.SignText written(net.minecraft.world.level.block.entity.SignText text, String law) {
        String[] lines = {"", "", "", ""};
        int k = 0;
        for (String word : law.split(" ")) {
            if (lines[k].length() + word.length() > 14 && k < 3) k++;
            lines[k] = (lines[k] + " " + word).trim();
        }
        for (int i = 0; i < 4; i++) text = text.setMessage(i, Component.literal(lines[i]));
        return text.setColor(net.minecraft.world.item.DyeColor.ORANGE).setHasGlowingText(true);
    }

    private static void lays(ServerLevel sl, Tomb tomb, Stone stone, boolean heard) {
        BlockPos pos = tomb.base.offset(stone.at);
        BlockState there = sl.getBlockState(pos);
        tomb.before.add(there);
        if (there == stone.state || stone.fills && !there.canBeReplaced() || there.hasBlockEntity() || there.getDestroySpeed(sl, pos) < 0) return;
        for (LivingEntity one : stone.state.isAir() ? List.<LivingEntity>of() : sl.getEntitiesOfClass(LivingEntity.class, new AABB(pos))) one.teleportTo(one.getX(), pos.getY() + 1.01, one.getZ());
        sl.setBlock(pos, stone.state, 2 | 16);
        if (heard) BlackEmperorSounds.play(sl, Vec3.atCenterOf(pos), BlackEmperorSounds.STONE, .6f, 1f + (pos.getX() & 3) * .1f);
    }

    /** The people of a village bring stones. */
    private static void carries(ServerLevel sl, Tomb tomb) {
        Vec3 site = tomb.center().add(0, 1, 9);
        int k = 0;
        for (Villager one : sl.getEntitiesOfClass(Villager.class, new AABB(tomb.base).inflate(VILLAGE), one -> one.isAlive() && !one.isBaby() && !one.isTrading())) {
            if (++k > 8) break;
            if (one.isSleeping()) one.stopSleeping();
            boolean there = one.position().distanceTo(tomb.center()) < 14;
            boolean laden = one.getPersistentData().getBooleanOr("be_stone", true);
            if (there) one.getPersistentData().putBoolean("be_stone", laden = false);
            else if (one.position().distanceTo(tomb.center()) > 26) one.getPersistentData().putBoolean("be_stone", laden = true);
            Vec3 to = laden ? site.add(k % 5 * 2 - 4, 0, 0) : one.position().add(one.position().subtract(tomb.center()).normalize().scale(16));
            one.getNavigation().moveTo(to.x, to.y, to.z, .7);
            if (laden) BlackEmperorFx.on(sl, BlackEmperorModels.of("carried_stone").lifetime(62).fade(0, 0), one, .05, one);
        }
    }

    private static void strangers(ServerLevel sl, Tomb tomb) {
        Set<UUID> were = INSIDE.computeIfAbsent(tomb.id, id -> new HashSet<>()), are = new HashSet<>();
        ServerPlayer owner = sl.getServer().getPlayerList().getPlayer(tomb.owner);
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, tomb.inside())) {
            if (one.getUUID().equals(tomb.owner) || owner != null && Spells.isFriend(owner, one)) continue;
            are.add(one.getUUID());
            if (!were.contains(one.getUUID())) DisorderMeter.add(owner, one, 2);
        }
        were.clear();
        were.addAll(are);
    }

    // ---------- the sarcophagus ----------

    /** Sneak and use it: you step out of another one. True: nothing else happens with the block. */
    static boolean uses(ServerPlayer you, BlockPos pos) {
        if (!(you.level() instanceof ServerLevel sl) || !you.isShiftKeyDown()) return false;
        Tomb here = with(sl, pos);
        if (here == null || !here.owner.equals(you.getUUID())) return false;
        MinecraftServer server = sl.getServer();
        List<Tomb> others = of(server, you.getUUID()).stream().filter(one -> one != here && one.stands).toList();
        if (others.isEmpty()) {
            you.sendOverlayMessage(Component.literal("There is no other one that stands."));
            return true;
        }
        AbilityList list = AbilityList.create("black_emperor_way").title("Step out of another one");
        for (Tomb one : others) list.row(BlackEmperorPathway.icon("law_" + one.law), one.where(server), one.isReady(server) ? "" : "spent");
        list.onPick((player, picks) -> steps(player, others.get(picks.getFirst()))).open(you);
        return true;
    }

    static boolean steps(ServerPlayer you, Tomb tomb) {
        ServerLevel to = tomb.level(you.level().getServer());
        if (to == null) return false;
        SafeSpots.load(to, tomb.center(), 1);
        BlackEmperorSounds.play((ServerLevel) you.level(), you.position(), BlackEmperorSounds.STONE, 1f, .7f);
        boolean went = Teleport.of(you).fallGuard(40).goTo(to, tomb.door());
        if (went) BlackEmperorSounds.play(to, tomb.door(), BlackEmperorSounds.STONE, 1f, .7f);
        return went;
    }

    /** What a tick of digging does to it: 10 seconds, whatever it is dug with. 0: it is none. */
    static float digs(Player player, BlockPos pos, BlockState state) {
        if (!(player.level() instanceof ServerLevel sl)) return isSarcophagusOnClient(player, pos, state) ? speed(player, state, pos) : 0;
        return with(sl, pos) == null ? 0 : speed(player, state, pos);
    }

    private static float speed(Player player, BlockState state, BlockPos pos) {
        return state.getDestroySpeed(player.level(), pos) * (player.hasCorrectToolForDrops(state) ? 30 : 100) / BREAKS;
    }

    /** The client knows nothing of tombs, but it can see one: three chiseled blocks in a row with room beside them, on polished ground. */
    private static boolean isSarcophagusOnClient(Player player, BlockPos pos, BlockState state) {
        if (!state.is(Blocks.CHISELED_POLISHED_BLACKSTONE)) return false;
        var level = player.level();
        int row = 1;
        for (int k = 1; k <= 2 && level.getBlockState(pos.north(k)).is(state.getBlock()); k++) row++;
        for (int k = 1; k <= 2 && level.getBlockState(pos.south(k)).is(state.getBlock()); k++) row++;
        return row == 3 && level.getBlockState(pos.east()).isAir() && level.getBlockState(pos.west()).isAir();
    }

    /** Somebody has dug through one of its blocks. */
    static void dug(ServerLevel sl, BlockPos pos, @Nullable Player by) {
        Tomb tomb = with(sl, pos);
        if (tomb != null && tomb.stands) broken(sl, tomb, by);
        else if (tomb != null) gone(sl.getServer(), tomb);
    }

    private static void broken(ServerLevel sl, Tomb tomb, @Nullable Player by) {
        MinecraftServer server = sl.getServer();
        gone(server, tomb);
        for (int z = -1; z <= 1; z++) sl.setBlock(tomb.base.offset(0, 1, z), Blocks.AIR.defaultBlockState(), 3);
        BlackEmperorFx.at(sl, BlackEmperorFx.still("sarcophagus_broken", 0, 600), tomb.center().add(0, 1, 0), 0);
        BlackEmperorSounds.play(sl, tomb.center(), BlackEmperorSounds.STONE, 3f, .4f);
        ServerPlayer owner = server.getPlayerList().getPlayer(tomb.owner);
        if (owner == null) return;
        BlackEmperorSounds.play((ServerLevel) owner.level(), owner.position(), BlackEmperorSounds.STONE, 1f, .4f);
        owner.sendSystemMessage(Component.literal("A sarcophagus of yours is broken: " + tomb.where(server) + (by == null || by == owner ? "." : ", by " + by.getName().getString() + ".")).withStyle(ChatFormatting.RED));
    }

    /** Somebody is at it: the owner hears it wherever they are. */
    static void hears(ServerLevel sl, BlockPos pos, Player by) {
        Tomb tomb = with(sl, pos);
        if (tomb == null || by.getUUID().equals(tomb.owner)) return;
        ServerPlayer owner = sl.getServer().getPlayerList().getPlayer(tomb.owner);
        if (owner == null || owner.tickCount - owner.getPersistentData().getIntOr("be_heard", -100) < 40 && owner.tickCount >= owner.getPersistentData().getIntOr("be_heard", -100)) return;
        owner.getPersistentData().putInt("be_heard", owner.tickCount);
        BlackEmperorSounds.play((ServerLevel) owner.level(), owner.position(), BlackEmperorSounds.STONE, .8f, 1.3f);
        owner.sendOverlayMessage(Component.literal("Somebody is at your sarcophagus: " + tomb.where(sl.getServer())).withStyle(ChatFormatting.RED));
    }

    // ---------- on your screen ----------

    /** Nine small pyramids: gold ones stand, grey ones are spent, hollow ones grow. */
    static void shows(ServerPlayer you) {
        if (you.tickCount % 20 != 7) return;
        if (!isEmperor(you)) {
            if (SHOWN.remove(you.getUUID())) HudCounter.hide(you, "black_emperor_tombs");
            return;
        }
        MinecraftServer server = you.level().getServer();
        StringBuilder row = new StringBuilder();
        List<Tomb> mine = of(server, you.getUUID());
        for (Tomb one : mine) if (one.isReady(server)) row.append("§6▲");
        for (Tomb one : mine) if (one.stands && !one.isReady(server)) row.append("§7▲");
        for (Tomb one : mine) if (!one.stands) row.append("§e△");
        row.append("§8").append("△".repeat(Math.max(0, MOST - mine.size())));
        SHOWN.add(you.getUUID());
        HudCounter.show(you, "black_emperor_tombs", "", row.toString(), 0, HudCounter.COLOUR_ONLY, BlackEmperorPathway.GOLD & 0xFFFFFF);
    }

    static void stops() {
        INSIDE.clear();
        SHOWN.clear();
    }

    // ---------- kept with the world ----------

    static final class Kept extends SavedData {
        static final SavedDataType<Kept> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "black_emperor_mausoleums"),
                Kept::new, CompoundTag.CODEC.xmap(Kept::read, Kept::write), DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

        final List<Tomb> all = new ArrayList<>();

        static Kept of(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(TYPE); }

        CompoundTag write() {
            ListTag list = new ListTag();
            for (Tomb one : all) {
                CompoundTag tag = new CompoundTag();
                tag.putString("id", one.id.toString());
                tag.putString("owner", one.owner.toString());
                tag.putString("world", one.world);
                tag.putLong("base", one.base.asLong());
                tag.putBoolean("hidden", one.hidden);
                tag.putString("law", one.law);
                tag.putInt("grown", one.grown);
                tag.putLong("spent", one.spentUntil);
                tag.putBoolean("stands", one.stands);
                Map<BlockState, Integer> kinds = new HashMap<>();
                ListTag palette = new ListTag();
                int[] what = new int[one.before.size()];
                for (int k = 0; k < what.length; k++) what[k] = kinds.computeIfAbsent(one.before.get(k), state -> {
                    palette.add(NbtUtils.writeBlockState(state));
                    return palette.size() - 1;
                });
                tag.put("kinds", palette);
                tag.putIntArray("before", what);
                list.add(tag);
            }
            CompoundTag tag = new CompoundTag();
            tag.put("tombs", list);
            return tag;
        }

        static Kept read(CompoundTag from) {
            Kept kept = new Kept();
            for (var entry : from.getListOrEmpty("tombs")) if (entry instanceof CompoundTag tag) {
                Tomb one = new Tomb(UUID.fromString(tag.getStringOr("id", UUID.randomUUID().toString())), UUID.fromString(tag.getStringOr("owner", new UUID(0, 0).toString())), tag.getStringOr("world", ""),
                        BlockPos.of(tag.getLongOr("base", 0)), tag.getBooleanOr("hidden", false), tag.getStringOr("law", ""));
                one.grown = tag.getIntOr("grown", 0);
                one.spentUntil = tag.getLongOr("spent", 0);
                one.stands = tag.getBooleanOr("stands", false);
                List<BlockState> palette = new ArrayList<>();
                for (var kind : tag.getListOrEmpty("kinds")) palette.add(NbtUtils.readBlockState(BuiltInRegistries.BLOCK, (CompoundTag) kind));
                for (int k : tag.getIntArray("before").orElse(new int[0])) one.before.add(k < 0 || k >= palette.size() ? Blocks.AIR.defaultBlockState() : palette.get(k));
                kept.all.add(one);
            }
            return kept;
        }
    }
}
