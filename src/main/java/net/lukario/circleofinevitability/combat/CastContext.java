package net.lukario.circleofinevitability.combat;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.world.entity.player.Player;
/** The stable identity of the power currently checking/paying its price. Nested borrowed casts restore the caller. WhatHit follows it to what it does later. */
public final class CastContext {
    private static final Map<UUID,String> ACTIVE=new HashMap<>();
    public static String id(Player p){return ACTIVE.getOrDefault(p.getUUID(),"");}
    public static void begin(Player p,String id){ACTIVE.put(p.getUUID(),id);WhatHit.begin(p,id);}
    public static void end(Player p){ACTIVE.remove(p.getUUID());WhatHit.end(p);}
    public static <T> T run(Player p,String id,Supplier<T> action){
        String before=ACTIVE.put(p.getUUID(),id);
        try{return WhatHit.during(WhatHit.cast(p,id,null),action);}
        finally{if(before==null)ACTIVE.remove(p.getUUID());else ACTIVE.put(p.getUUID(),before);}
    }
}
