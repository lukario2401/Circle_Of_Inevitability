package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.LateImage;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.FalseBody;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Organisations;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.ritual.Worship;
import net.lukario.circleofinevitability.status.ArtifactLock;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Key 7, Distort the World (Sequence 0): for 45 seconds, within 96 blocks of you, one thing about the world is not what it was. One more,
 * once, in a static block (its icon and its model are "world_<id>"):
 *
 *   WorldTwists.add("time", "Clocks", "Everybody's clocks run the way yours does.")
 *           .begins(t -> ...).second(t -> ...).ends(t -> ...);
 *
 * What answers an event instead (a teleport, a healing) asks WorldTwists.over(someone, KIND) from BlackEmperorEvents.
 */
public final class WorldTwists {

    static final int LASTS = 900, SWAPS = 60, CHESTS = 12;
    static final double WITHIN = 96;
    private static final String CHOSEN = "black_emperor_world", TAG = "black_emperor_risen_chest";

    public static final class Kind {
        final String id, name, text;
        private Consumer<Twist> begins = t -> {}, second = t -> {}, ends = t -> {};

        private Kind(String id, String name, String text) {
            this.id = id;
            this.name = name;
            this.text = text;
        }

        public Kind begins(Consumer<Twist> what) { begins = what; return this; }
        public Kind second(Consumer<Twist> what) { second = what; return this; }
        public Kind ends(Consumer<Twist> what) { ends = what; return this; }
    }

    public static final class Twist {
        public final Kind kind;
        public final ServerPlayer you;
        public final ServerLevel sl;
        final long until;
        /** Who was in there a moment ago (every way). */
        final Set<UUID> inside = new HashSet<>();

        private Twist(Kind kind, ServerPlayer you, ServerLevel sl) {
            this.kind = kind;
            this.you = you;
            this.sl = sl;
            this.until = sl.getGameTime() + LASTS;
        }

        public List<LivingEntity> enemies() { return Spells.enemiesAround(you, sl, you.position(), WITHIN); }
        long age() { return LASTS - (until - sl.getGameTime()); }
    }

    private static final List<Kind> ALL = new ArrayList<>();

    static List<Kind> all() { return List.copyOf(ALL); }
    private static final Map<UUID, Twist> NOW = new HashMap<>();
    private static final Set<UUID> BROUGHT = new HashSet<>();
    private static boolean giving;

    public static Kind add(String id, String name, String text) {
        Kind kind = new Kind(id, name, text);
        ALL.add(kind);
        return kind;
    }

    static final Kind WAYS = add("ways", "Every way", "All ways lead to you. Whatever enemy teleports comes out in front of you, and whoever leaves has just arrived.").begins(WorldTwists::leaving);
    static final Kind ARTIFACTS = add("artifacts", "Sealed artifacts", "They answer nobody but you.")
            .begins(t -> t.enemies().forEach(one -> ArtifactLock.apply(one, 30))).second(t -> t.enemies().forEach(one -> ArtifactLock.apply(one, 30)));
    static final Kind SIGHT = add("sight", "Sight", "Everyone sees and hears you where you were two seconds ago. Blows and shots go there.")
            .begins(t -> LateImage.show(t.you, 40, LASTS)).ends(t -> LateImage.end(t.you));
    static final Kind STANDINS = add("standins", "Stand-ins", "Paper figures, worms, marionettes, clones and decoys of your enemies keep changing places with whoever they stand for.").second(WorldTwists::swaps);
    static final Kind HIDDEN = add("hidden", "Whatever is hidden", "Hidden doors open, buried chests rise, and whoever hides steps out.")
            .begins(t -> { doorsOpen(t); chestsRise(t); stepOut(t); }).second(WorldTwists::stepOut).ends(t -> sinks(t.sl, t.you));
    static final Kind FAITH = add("faith", "Faith", "Prayers, blessings and healing of your enemies arrive at you.");

    private WorldTwists() {}

    static void init() {
        Teleport.addListener((one, from, to) -> comesOut(one));
        Worship.onPrayer((worshipper, deity) -> {
            Twist t = over(worshipper, FAITH);
            if (t == null) return;
            t.you.heal(t.you.getMaxHealth() * .25f);
            DisorderMeter.take(t.you, 5);
            t.you.sendOverlayMessage(Component.literal(worshipper.getName().getString() + " prays, and you have heard it."));
        });
    }

    // ---------- the ability ----------

    private static @Nullable Kind chosen(Player you) {
        String id = you.getPersistentData().getStringOr(CHOSEN, "");
        return ALL.stream().filter(kind -> kind.id.equals(id)).findFirst().orElse(null);
    }

    static String chosenName(Player you) {
        Kind kind = chosen(you);
        return kind == null ? "nothing yet" : kind.name;
    }

    static void choose(Player you, Kind kind) { you.getPersistentData().putString(CHOSEN, kind.id); }

    static void open(ServerPlayer you) {
        AbilityList list = AbilityList.create("black_emperor_world").title("Distort the World").hint("From now on the key distorts this");
        for (Kind kind : ALL) list.row(BlackEmperorPathway.icon("world_" + kind.id), kind.name, "").description(kind.text).marked(kind == chosen(you));
        list.onPick((player, picks) -> {
            choose(player, ALL.get(picks.getFirst()));
            player.sendOverlayMessage(Component.literal("Distort: " + chosenName(player)));
        }).open(you);
    }

    static AbilityWheel.Result distort(ServerPlayer you, ServerLevel sl) {
        Kind kind = chosen(you);
        if (kind == null) {
            open(you);
            return AbilityWheel.Result.FREE;
        }
        end(you);
        Twist t = new Twist(kind, you, sl);
        NOW.put(you.getUUID(), t);
        kind.begins.accept(t);
        BlackEmperorFx.at(sl, BlackEmperorFx.run("world_" + kind.id, 60), you.position().add(Spells.flatLook(you).scale(6)), you.getYRot() + 180);
        BlackEmperorSounds.play(sl, you.position(), BlackEmperorSounds.OUT_OF_TUNE, 2f, .6f);
        HudTimer.show(you, "black_emperor_world", kind.name, LASTS, BlackEmperorPathway.GOLD & 0xFFFFFF);
        return AbilityWheel.Result.DONE;
    }

    private static void end(LivingEntity you) {
        Twist t = NOW.remove(you.getUUID());
        if (t == null) return;
        t.kind.ends.accept(t);
        HudTimer.hide(t.you, "black_emperor_world");
    }

    /** The one whose world this is, if this kind of it is distorted and 'one' is their enemy. */
    static @Nullable Twist over(LivingEntity one, Kind kind) {
        if (!NOW.isEmpty()) for (Twist t : NOW.values())
            if (t.kind == kind && t.you != one && t.sl == one.level() && t.you.distanceToSqr(one) <= WITHIN * WITHIN && Spells.isEnemy(t.you, one)) return t;
        return null;
    }

    static void tick() {
        if (NOW.isEmpty()) return;
        for (Twist t : List.copyOf(NOW.values())) {
            if (!t.you.isAlive() || t.you.isRemoved() || t.you.level() != t.sl || t.sl.getGameTime() >= t.until) {
                end(t.you);
                continue;
            }
            if (t.kind == WAYS) leaving(t);
            if (t.age() % 20 == 0) t.kind.second.accept(t);
        }
    }

    // ---------- every way ----------

    private static Vec3 before(ServerPlayer you, LivingEntity one) {
        Vec3 at = you.position().add(Spells.flatLook(you).scale(2.5 + one.getBbWidth() / 2)), fits = Teleport.standNear(one, (ServerLevel) you.level(), at, 3);
        return fits == null ? you.position() : fits;
    }

    /** They wanted to be somewhere else. */
    private static boolean comesOut(LivingEntity one) {
        Twist t = BROUGHT.contains(one.getUUID()) ? null : over(one, WAYS);
        if (t == null) for (Twist other : NOW.values()) if (other.kind == WAYS && other.sl == one.level() && other.inside.contains(one.getUUID())) t = other;
        if (t == null || Spells.isBoss(one)) return false;
        Twist way = t;
        BROUGHT.add(one.getUUID());
        net.lukario.circleofinevitability.combat.Later.run(t.sl, 1, () -> {
            BROUGHT.remove(one.getUUID());
            if (!one.isAlive() || one.level() != way.sl || !way.you.isAlive()) return;
            Vec3 at = before(way.you, one);
            one.teleportTo(at.x, at.y, at.z);
            one.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, way.you.getEyePosition());
            one.resetFallDistance();
            way.sl.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 1, at.z, 20, .3, .6, .3, .05);
            BlackEmperorSounds.play(way.sl, at, BlackEmperorSounds.DOOR, 1f, .8f);
        });
        return true;
    }

    /** The game's own teleports: pearls, endermen, fruit, commands stay as they are. */
    static void teleports(EntityTeleportEvent event) {
        if (!(event instanceof EntityTeleportEvent.TeleportCommand) && event.getEntity() instanceof LivingEntity one && !one.level().isClientSide()) comesOut(one);
    }

    /** To another world: no. */
    static boolean travels(Entity entity) { return entity instanceof LivingEntity one && !one.level().isClientSide() && over(one, WAYS) != null && comesOut(one); }

    private static void leaving(Twist t) {
        if (t.age() % 5 != 0) return;
        for (UUID id : List.copyOf(t.inside)) if (t.sl.getEntity(id) instanceof LivingEntity one && one.isAlive() && one.distanceToSqr(t.you) > WITHIN * WITHIN) comesOut(one);
        t.inside.clear();
        for (LivingEntity one : t.enemies()) t.inside.add(one.getUUID());
    }

    // ---------- stand-ins ----------

    /** What stands for somebody: paper figures and clones, marionettes, whatever they built, swarms that are them. */
    static List<LivingEntity> standIns(LivingEntity one, ServerLevel sl) {
        List<LivingEntity> found = new ArrayList<>(FalseBody.of(one));
        for (Mob mob : sl.getEntitiesOfClass(Mob.class, one.getBoundingBox().inflate(WITHIN), mob -> mob != one && mob.isAlive() && !Spells.isBoss(mob) && Organisations.masterOf(mob) == one)) if (!found.contains(mob)) found.add(mob);
        found.removeIf(other -> !other.isAlive() || other.level() != sl);
        return found;
    }

    private static void swaps(Twist t) {
        if (t.age() % SWAPS != 0) return;
        for (LivingEntity one : t.enemies()) {
            if (Spells.isBoss(one)) continue;
            List<LivingEntity> its = standIns(one, t.sl);
            if (its.isEmpty()) continue;
            LivingEntity other = its.get(t.sl.getRandom().nextInt(its.size()));
            Vec3 a = one.position(), b = other.position();
            BROUGHT.add(one.getUUID());
            one.teleportTo(b.x, b.y, b.z);
            other.teleportTo(a.x, a.y, a.z);
            BROUGHT.remove(one.getUUID());
            for (Vec3 at : List.of(a, b)) t.sl.sendParticles(ParticleTypes.POOF, at.x, at.y + 1, at.z, 8, .3, .5, .3, .02);
            Spells.sound(t.sl, b, SoundEvents.ENDERMAN_TELEPORT, .6f, .7f);
        }
    }

    // ---------- whatever is hidden ----------

    private static void stepOut(Twist t) {
        for (LivingEntity one : t.enemies()) reveal(t, one);
        for (Player one : t.sl.players()) if (one != t.you && one.distanceToSqr(t.you) < WITHIN * WITHIN && !one.isSpectator() && !Spells.isFriend(t.you, one)) reveal(t, one);
    }

    private static void reveal(Twist t, LivingEntity one) {
        if (Concealment.isHidden(one)) Concealment.reveal(one);
        if (HiddenBody.isHidden(one)) HiddenBody.show(one);
        one.removeEffect(MobEffects.INVISIBILITY);
        EntitySight.show(t.you, one, 25);
    }

    private static List<LevelChunk> chunks(Twist t) {
        List<LevelChunk> found = new ArrayList<>();
        int cx = t.you.chunkPosition().x(), cz = t.you.chunkPosition().z(), reach = (int) WITHIN / 16;
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) if (t.sl.getChunkSource().getChunkNow(cx + x, cz + z) instanceof LevelChunk chunk) found.add(chunk);
        return found;
    }

    /** Every door near them swings open, whoever has hidden it and however. */
    private static void doorsOpen(Twist t) {
        for (LevelChunk chunk : chunks(t)) for (int k = 0; k < chunk.getSectionsCount(); k++) {
            LevelChunkSection section = chunk.getSection(k);
            if (section.hasOnlyAir() || !section.maybeHas(state -> isShut(state))) continue;
            BlockPos corner = new BlockPos(chunk.getPos().getMinBlockX(), t.sl.getSectionYFromSectionIndex(k) * 16, chunk.getPos().getMinBlockZ());
            for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++)
                if (isShut(section.getBlockState(x, y, z)) && corner.offset(x, y, z).distToCenterSqr(t.you.position()) < WITHIN * WITHIN)
                    t.sl.setBlock(corner.offset(x, y, z), section.getBlockState(x, y, z).setValue(BlockStateProperties.OPEN, true), 3);
        }
    }

    private static boolean isShut(BlockState state) {
        return (state.getBlock() instanceof net.minecraft.world.level.block.DoorBlock || state.getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock) && !state.getValue(BlockStateProperties.OPEN);
    }

    private static void chestsRise(Twist t) {
        List<BaseContainerBlockEntity> buried = new ArrayList<>();
        for (LevelChunk chunk : chunks(t)) for (var one : chunk.getBlockEntities().values())
            if (one instanceof BaseContainerBlockEntity chest && chest.getContainerSize() >= 27 && one.getBlockPos().distToCenterSqr(t.you.position()) < WITHIN * WITHIN
                    && t.sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, one.getBlockPos().getX(), one.getBlockPos().getZ()) > one.getBlockPos().getY() + 1) buried.add(chest);
        buried.sort(Comparator.comparingDouble(one -> one.getBlockPos().distToCenterSqr(t.you.position())));
        int row = 0;
        for (BaseContainerBlockEntity chest : buried.subList(0, Math.min(CHESTS, buried.size()))) {
            // they rise around you, in a half circle: straight above would be on somebody's roof
            Vec3 spot = Spells.groundNear(t.you, t.sl, Spells.spotAround(t.you.position(), t.you.getYRot() - 90 + 180f * row++ / Math.max(1, Math.min(CHESTS, buried.size()) - 1), 5), 6);
            if (spot == null) continue;
            Display.BlockDisplay looks = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, t.sl);
            CompoundTag is = new CompoundTag();
            is.put("block_state", NbtUtils.writeBlockState(chest.getBlockState()));
            looks.load(TagValueInput.create(ProblemReporter.DISCARDING, t.sl.registryAccess(), is));
            looks.setPos(spot.x - .5, spot.y, spot.z - .5);
            Interaction hand = new Interaction(EntityTypes.INTERACTION, t.sl);                 // one block wide and high by itself
            hand.setPos(spot.x, spot.y, spot.z);
            hand.getPersistentData().putLong(TAG, chest.getBlockPos().asLong());
            for (Entity one : List.of(looks, hand)) {
                one.addTag(TAG);
                one.addTag(TAG + t.you.getUUID());
                t.sl.addFreshEntity(one);
            }
            BlackEmperorSounds.play(t.sl, spot, BlackEmperorSounds.STONE, .7f, 1.2f);
        }
    }

    /** Somebody opens a chest that has risen: it is the one down there. */
    static boolean opens(ServerPlayer player, Entity entity) {
        if (!entity.entityTags().contains(TAG) || !(player.level() instanceof ServerLevel sl)) return false;
        BlockPos pos = BlockPos.of(entity.getPersistentData().getLongOr(TAG, 0L));
        if (!(sl.getBlockEntity(pos) instanceof BaseContainerBlockEntity chest) || !chest.canOpen(player)) return true;
        if (chest instanceof RandomizableContainerBlockEntity random) random.unpackLootTable(player);
        Container from = new FarChest(chest, entity);
        player.openMenu(new SimpleMenuProvider((id, inventory, who) -> new ChestMenu(MenuType.GENERIC_9x3, id, inventory, from, 3), chest.getDisplayName()));
        return true;
    }

    /** The first 27 places of a chest that is somewhere else. */
    private record FarChest(BaseContainerBlockEntity chest, Entity risen) implements Container {
        @Override public int getContainerSize() { return 27; }
        @Override public boolean isEmpty() { return chest.isEmpty(); }
        @Override public ItemStack getItem(int slot) { return chest.getItem(slot); }
        @Override public ItemStack removeItem(int slot, int count) { return chest.removeItem(slot, count); }
        @Override public ItemStack removeItemNoUpdate(int slot) { return chest.removeItemNoUpdate(slot); }
        @Override public void setItem(int slot, ItemStack stack) { chest.setItem(slot, stack); }
        @Override public void setChanged() { chest.setChanged(); }
        @Override public boolean stillValid(Player player) { return !chest.isRemoved() && !risen.isRemoved() && player.distanceToSqr(risen) < 64; }
        @Override public void clearContent() {}
    }

    private static void sinks(ServerLevel sl, ServerPlayer you) {
        List<Entity> gone = new ArrayList<>();
        for (Entity one : sl.getAllEntities()) if (one != null && one.entityTags().contains(TAG + you.getUUID())) gone.add(one);
        gone.forEach(Entity::discard);
    }

    /** One that was left over from a server that stopped in the meantime. */
    static boolean isLeftOver(Entity entity) { return entity.entityTags().contains(TAG); }

    // ---------- faith ----------

    /** Healing for an enemy: it arrives at you. True: not at them. */
    static boolean heals(LivingEntity one, float amount) {
        Twist t = giving || Healing.isNatural(one) ? null : over(one, FAITH);
        if (t == null) return false;
        giving = true;
        try {
            t.you.heal(amount);
        } finally {
            giving = false;
        }
        return true;
    }

    /** A blessing for an enemy. */
    static boolean blesses(LivingEntity one, MobEffectInstance effect) {
        Twist t = giving || !effect.getEffect().value().isBeneficial() || effect.isInfiniteDuration() ? null : over(one, FAITH);
        if (t == null) return false;
        giving = true;
        try {
            t.you.addEffect(new MobEffectInstance(effect));
        } finally {
            giving = false;
        }
        return true;
    }

    static void forget(LivingEntity who) { end(who); }

    static void stops() {
        for (Twist t : List.copyOf(NOW.values())) end(t.you);
        NOW.clear();
        BROUGHT.clear();
    }
}
