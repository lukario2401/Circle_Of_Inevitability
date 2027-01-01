package net.lukario.circleofinevitability.item.spirit_forge.station;

import net.lukario.circleofinevitability.item.spirit_forge.SmithHelp;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * What the four stations have in common: the piece that lies in them, their smith, and giving and taking. The rules:
 *  - Whoever puts something in is its smith. Nobody else changes anything until the smith is gone for SMITH_LEAVES ticks.
 *  - Things are taken out of the hand first and given only into an empty hand, and their slot here is emptied in the same call.
 *  - A game that was running when the smith left, the chunk was unloaded or the block broke ends as given up (giveUp).
 *  - Only ruin() destroys something, and only goesWrong() asks for it: for a smith whose pathway lets nothing be lost (Craftsman.protects, at
 *    that moment) the work fails instead, and its faults stay on the piece or the ingot (fails).
 *  - The smith's own hands on the block while work runs in it (atWork) go wrong too; whatever else removes the block destroys nothing, and what
 *    went wrong so far stays on the piece or the ingot.
 *  - What the smith's pathway is worth (help) is asked anew each tick and before each click, so it is always that of whoever works here now.
 */
public abstract class StationBlockEntity extends BlockEntity {

    private static final String KEY = "message.circle_of_inevitability.spirit_forge.";

    /** The billet in here, or the empty stack. */
    protected ItemStack piece = ItemStack.EMPTY;
    private @Nullable UUID smith;
    private String smithName = "";
    /** What the smith's pathway is worth on what lies in here (SmithHelp), 0 for none. The client only hears of it. */
    private float help;
    /** Ticks since the smith was last seen. */
    private int away;
    private long handsAt = -1000;
    /** The last thing went from here into a hand. */
    private boolean gave;
    /** Just read from the disk: what was running then was given up. */
    private boolean fresh;
    /** Who is breaking the block by hand, and the game time of that: it counts only within that tick. */
    private @Nullable UUID breaker;
    private long brokenAt = -1000;
    /** For tests only, neither saved nor sent: how far this station's clock is ahead of the world's, so that a test need not wait. */
    public long ahead;

    protected StationBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type, pos, state); }

    // ---- what everybody may ask, server and client

    public @Nullable Billet work() { return Billet.of(piece); }
    public @Nullable UUID smith() { return smith; }
    /** For SmithHelp: 0 without a smith of the right pathway, and while nothing of any Sequence lies here. */
    public float help() { return help; }
    public Direction facing() { return getBlockState().hasProperty(StationBlock.FACING) ? getBlockState().getValue(StationBlock.FACING) : Direction.NORTH; }
    /** Of the piece or ingot in it, -1 when there is none. */
    public int sequence() { return work() instanceof Billet billet ? billet.sequence() : -1; }
    /** How hot the piece is right now, 0 to 1. */
    public float heat() { return work() instanceof Billet billet ? billet.heatNow(time()) : 0; }

    /** The game time everything here goes by. */
    public long time() { return level == null ? 0 : level.getGameTime() + ahead; }

    /** That spot inside the block (0 to 1), turned so that the front is north. */
    public Vec3 toLocal(Vec3 world) {
        Vec3 at = turn(world.subtract(worldPosition.getX() + .5, worldPosition.getY(), worldPosition.getZ() + .5));
        return at.add(.5, 0, .5);
    }
    /** A direction, turned the same way. */
    protected Vec3 turn(Vec3 way) {
        return switch (facing()) {
            case SOUTH -> new Vec3(-way.x, way.y, -way.z);
            case EAST -> new Vec3(way.z, way.y, -way.x);
            case WEST -> new Vec3(-way.z, way.y, way.x);
            default -> way;
        };
    }
    /** Where a spot of the block that faces north is in the world. */
    public Vec3 toWorld(Vec3 local) {
        double x = local.x - .5, z = local.z - .5;
        Vec3 way = switch (facing()) {
            case SOUTH -> new Vec3(-x, local.y, -z);
            case EAST -> new Vec3(-z, local.y, x);
            case WEST -> new Vec3(z, local.y, -x);
            default -> new Vec3(x, local.y, z);
        };
        return way.add(worldPosition.getX() + .5, worldPosition.getY(), worldPosition.getZ() + .5);
    }

    // ---- for each station

    /** Would a right click with this mean anything here? Both sides ask, so it only goes by what the client knows too. */
    public abstract boolean takes(ItemStack stack);
    /** A right click of the smith, with what is in the main hand. */
    protected abstract void clicked(ServerPlayer player, ItemStack held);
    /** @param near the smith, when there, alive and near enough to work */
    protected abstract void tick(ServerLevel sl, @Nullable ServerPlayer near);
    /** A running game ends without an end. */
    protected abstract void giveUp(ServerLevel sl);
    /** The work failed, but nothing is destroyed. What went wrong stays on the piece or the ingot, and no game runs any more. */
    protected abstract void fails(ServerLevel sl);
    protected abstract boolean isPlaying();
    /** Is work running that can go wrong, smith or no smith? Both sides ask. Until it ends, nobody gets out of it by breaking the block. */
    protected abstract boolean atWork();
    /** Everything that lies in here besides the piece; the slots are empty afterwards. */
    protected abstract List<ItemStack> takeOthers();
    protected abstract boolean isEmpty();

    // ---- the smith

    /** May they work here? If not, they are told who does. */
    protected boolean mayWork(ServerPlayer player) {
        if (smith == null || smith.equals(player.getUUID())) return true;
        hint(player, "busy", smithName);
        return false;
    }

    /** A right click. */
    public final void use(ServerPlayer player) {
        if (!(level instanceof ServerLevel) || isRemoved() || !isNear(player) || !mayWork(player)) return;
        if (gave && handsRest()) {                                                     // the button that took it is still down: it must not put it back in
            handsAt = time();
            return;
        }
        helpedBy(player);
        clicked(player, player.getMainHandItem());
        claim(player);
        helpedBy(player);                                                               // what lies here may be another thing now, or nothing
    }

    /** They work here from now on, as long as anything is in it. */
    protected void claim(ServerPlayer player) {
        UUID now = isEmpty() ? null : player.getUUID();
        if (java.util.Objects.equals(now, smith)) return;
        smith = now;
        smithName = now == null ? "" : player.getName().getString();
        away = 0;
        changed();
    }

    /** Asks what this player's pathway is worth here now: before anything goes by it, and again when another ingot or piece was put in. */
    protected void helpedBy(@Nullable ServerPlayer player) {
        float now = ForgeHooks.help(player, sequence());
        if (now == help) return;
        help = now;
        changed();
    }

    protected boolean isNear(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && player.level() == level && player.position().distanceToSqr(Vec3.atCenterOf(worldPosition)) <= ForgeTuning.NEAR * ForgeTuning.NEAR;
    }

    public final void serverTick() {
        if (!(level instanceof ServerLevel sl)) return;
        if (fresh) {
            fresh = false;
            if (isPlaying()) giveUp(sl);
        }
        ServerPlayer player = smith != null && sl.getPlayerByUUID(smith) instanceof ServerPlayer one && isNear(one) ? one : null;
        if (player != null) {
            away = 0;
            helpedBy(player);
        } else if (smith != null) {
            if (isPlaying()) giveUp(sl);
            if (++away >= ForgeTuning.SMITH_LEAVES) {
                smith = null;
                smithName = "";
                changed();
            }
        }
        if (smith == null) helpedBy(null);
        tick(sl, player);
    }

    // ---- breaking it by hand

    /** Somebody else's work runs in it: this player may not break it. Both sides ask. */
    public boolean refusesBreak(Player player) { return atWork() && smith != null && !smith.equals(player.getUUID()); }

    /** A left click begins: the smith hears what breaking it would do. */
    public void warnsOfBreaking(ServerPlayer player) { if (atWork() && player.getUUID().equals(smith)) hint(player, ForgeHooks.protects(player, sequence()) ? "break_warning.kept" : "break_warning"); }

    /** This player's hands remove the block in this very moment. */
    public void brokenBy(Player player) {
        if (level == null || level.isClientSide()) return;
        breaker = player.getUUID();
        brokenAt = level.getGameTime();
    }

    // ---- hands

    /** Just now something went from hand to station or back: a held button is not a second wish. */
    protected boolean handsRest() { return time() - handsAt < ForgeTuning.HANDS_REST; }

    /** Takes that many off the stack, for keeps. The caller stores what comes back. */
    protected ItemStack take(ItemStack held, int count) {
        if (held.getCount() < count) return ItemStack.EMPTY;
        handsAt = time();
        gave = false;
        return held.split(count);
    }

    /** Is their hand empty for what they ask for? They are told when it is not. */
    private boolean canGive(ServerPlayer player) {
        if (handsRest()) return false;
        if (player.getMainHandItem().isEmpty()) return true;
        hint(player, "hands_full");
        return false;
    }

    /** Puts it in their empty hand. True: the caller empties the slot it came from, at once. */
    protected boolean give(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty() || !canGive(player)) return false;
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        handsAt = time();
        gave = true;
        sound(SoundEvents.ITEM_PICKUP, .6f, .9f);
        return true;
    }

    /** The piece, cooling from now on at the pace of things that are carried. */
    protected void givePiece(ServerPlayer player) {
        if (piece.isEmpty() || !canGive(player)) return;
        ItemStack out = piece;
        piece = ItemStack.EMPTY;
        if (Billet.of(out) instanceof Billet billet) billet.coolingBy(ForgeHooks.halfLife(player, billet.sequence(), ForgeTuning.HALF_LIFE_CARRIED), time()).on(out);
        give(player, out);
        changed();
    }

    protected void setBillet(Billet billet) {
        billet.on(piece);
        changed();
    }

    // ---- the end of it

    /** The work went wrong. Whoever's pathway keeps it from that loses nothing but their trouble; for everybody else all is ruined. */
    protected void goesWrong(ServerLevel sl, @Nullable ServerPlayer player, String why) {
        if (player == null || !ForgeHooks.protects(player, sequence())) {
            ruin(sl, player, why);
            return;
        }
        fails(sl);
        sound(SoundEvents.ANVIL_LAND, .7f, .6f);
        particles(sl, ParticleTypes.SMOKE, 20, .25);
        tell(player, Component.translatable(KEY + "kept." + why.substring(why.indexOf('.') + 1)).withStyle(ChatFormatting.GOLD));
        changed();
    }

    /** Over the hotbar, and in the chat to read again. */
    private static void tell(ServerPlayer player, Component text) {
        player.sendOverlayMessage(text);
        player.sendSystemMessage(text);
    }

    /** All that lies in here is destroyed, and they are told why. */
    private void ruin(ServerLevel sl, @Nullable ServerPlayer player, String why) {
        piece = ItemStack.EMPTY;
        takeOthers();
        smith = null;
        smithName = "";
        help = 0;
        sound(SoundEvents.ANVIL_LAND, 1, .5f);
        sound(SoundEvents.GENERIC_EXPLODE.value(), .8f, 1.4f);
        particles(sl, ParticleTypes.LAVA, 12, .2);
        particles(sl, ParticleTypes.LARGE_SMOKE, 25, .3);
        if (player != null) tell(player, Component.translatable(KEY + why).withStyle(ChatFormatting.RED));
        changed();
    }

    /** The block is gone. By the hands of its smith while work ran in it: that went wrong. In any other way: what is in it falls out. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (!(level instanceof ServerLevel sl)) return;
        boolean byHand = smith != null && smith.equals(breaker) && brokenAt == sl.getGameTime();
        breaker = null;
        if (byHand && atWork()) goesWrong(sl, sl.getPlayerByUUID(smith) instanceof ServerPlayer player ? player : null, "ruined.broken");
        if (isPlaying()) giveUp(sl);
        List<ItemStack> others = takeOthers();
        ItemStack last = piece;
        piece = ItemStack.EMPTY;
        if (!last.isEmpty()) Containers.dropItemStack(sl, pos.getX(), pos.getY(), pos.getZ(), last);
        for (ItemStack other : others) if (!other.isEmpty()) Containers.dropItemStack(sl, pos.getX(), pos.getY(), pos.getZ(), other);
    }

    // ---- telling

    protected static void hint(ServerPlayer player, String key, Object... with) { player.sendOverlayMessage(Component.translatable(KEY + key, with)); }

    /** A hint as some work begins: with it a Paragon hears, and sees, how much their pathway helps. */
    protected void hintHelped(ServerPlayer player, String key, Object... with) {
        Component text = Component.translatable(KEY + key, with);
        String much = SmithHelp.level(help);
        if (!much.isEmpty()) {
            text = Component.translatable(KEY + (ForgeHooks.protects(player, sequence()) ? "helped.safe" : "helped"), text, Component.translatable(KEY + "help." + much));
            if (level instanceof ServerLevel sl) particles(sl, ParticleTypes.ENCHANT, 4 + Math.round(16 * help), .3);
        }
        player.sendOverlayMessage(text);
    }

    protected void sound(SoundEvent sound, float volume, float pitch) {
        if (level != null) level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, volume, pitch);
    }

    protected void particles(ServerLevel sl, ParticleOptions particle, int count, double spread) {
        sl.sendParticles(particle, worldPosition.getX() + .5, worldPosition.getY() + 1, worldPosition.getZ() + .5, count, spread, spread * .5, spread, .02);
    }

    /** Saved with the chunk, and sent to everybody who sees it. */
    protected void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (!piece.isEmpty()) out.store("Piece", ItemStack.CODEC, piece);
        if (smith != null) out.store("Smith", UUIDUtil.CODEC, smith);
        out.putString("SmithName", smithName);
        out.putFloat("Help", help);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        piece = in.read("Piece", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        smith = in.read("Smith", UUIDUtil.CODEC).orElse(null);
        smithName = in.getStringOr("SmithName", "");
        help = in.getFloatOr("Help", 0);
        away = 0;
        fresh = true;
    }

    /** What is drawn over and beside the block (runes, gauge, weapon) is not gone as soon as the block itself is out of view. */
    @Override
    public AABB getRenderBoundingBox() { return new AABB(worldPosition).inflate(1); }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveCustomOnly(registries); }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
