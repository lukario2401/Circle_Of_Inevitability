package net.lukario.circleofinevitability.combat;

import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import java.util.*;

/**
 * Owner-only vanilla outline metadata, restored on expiry; server entity flags remain untouched. For anything: a creature, a shot.
 * Shown again by another power it lasts until the later of the two. tick(viewer) runs every tick for every player (EternalEdictSymphony).
 *
 *   EntitySight.show(player, one, 30);      // it glows for this player alone for 30 ticks from now
 *   EntitySight.extend(player, one, 30);    // the same, but nothing is sent when it glows that long already
 *   EntitySight.left(player, one)           // ticks it still glows for them (0: not at all)
 */
public final class EntitySight {
    private record Seen(Entity target,long until){}
    private static final Map<ServerPlayer,Map<UUID,Seen>> SEEN=new HashMap<>();
    private static final List<java.util.function.BiPredicate<ServerPlayer,Entity>> HIDDEN=new ArrayList<>();
    private EntitySight(){}
    /** Once, in a static block: this viewer never sees the outline of that one, whatever shows it: (viewer, target) -> true. */
    public static void addHidden(java.util.function.BiPredicate<ServerPlayer,Entity> rule){HIDDEN.add(rule);}
    private static void send(ServerPlayer viewer,Entity target,boolean on){
        byte flags=0;var values=target.getEntityData().getNonDefaultValues();
        if(values!=null)for(var value:values)if(value.id()==0&&value.value() instanceof Byte b)flags=b;
        if(on)flags|=64;
        viewer.connection.send(new ClientboundSetEntityDataPacket(target.getId(),List.of(new SynchedEntityData.DataValue<>(0,EntityDataSerializers.BYTE,flags))));
    }
    public static void show(ServerPlayer viewer,Entity target,int ticks){
        for(var rule:HIDDEN)if(rule.test(viewer,target))return;
        SEEN.computeIfAbsent(viewer,p->new HashMap<>()).merge(target.getUUID(),new Seen(target,viewer.level().getGameTime()+ticks),
                (old,now)->old.target==now.target&&old.until>now.until?old:now);
        send(viewer,target,true);
    }
    /** For a sense that renews what it shows: sends nothing while it glows that long already. */
    public static void extend(ServerPlayer viewer,Entity target,int ticks){
        if(left(viewer,target)<ticks)show(viewer,target,ticks);
    }
    public static int left(ServerPlayer viewer,Entity target){
        var seen=SEEN.get(viewer);Seen one=seen==null?null:seen.get(target.getUUID());
        return one==null?0:(int)Math.max(0,one.until-viewer.level().getGameTime());
    }
    public static void tick(ServerPlayer viewer){
        var seen=SEEN.get(viewer);if(seen==null)return;
        for(var entry:new ArrayList<>(seen.entrySet()))if(!entry.getValue().target.isAlive()||entry.getValue().target.level()!=viewer.level()||entry.getValue().until<=viewer.level().getGameTime()){
            send(viewer,entry.getValue().target,false);seen.remove(entry.getKey());
        }
        if(seen.isEmpty())SEEN.remove(viewer);
    }
    public static void clear(net.minecraft.world.entity.player.Player player){
        if(!(player instanceof ServerPlayer viewer))return;var seen=SEEN.remove(viewer);if(seen!=null)for(var value:seen.values())send(viewer,value.target,false);
    }
}
