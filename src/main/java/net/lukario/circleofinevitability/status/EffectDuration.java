package net.lukario.circleofinevitability.status;
import java.util.*;
import java.util.function.ToDoubleBiFunction;
import net.lukario.circleofinevitability.combat.Later;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
/** Shared effect-duration reductions. Rules return a multiplier; the replacement effect is guarded from recursion. */
@Mod.EventBusSubscriber(modid="circle_of_inevitability")
public final class EffectDuration {
    private static final List<ToDoubleBiFunction<LivingEntity,MobEffectInstance>> RULES=new ArrayList<>();
    private static final Set<UUID> REPLACING=new HashSet<>();
    public static void addRule(ToDoubleBiFunction<LivingEntity,MobEffectInstance> rule){RULES.add(rule);}
    /** What the rules leave of this effect's time on this one: 1 all of it, 0 nothing. */
    public static double scale(LivingEntity entity,MobEffectInstance effect){
        if(effect.isInfiniteDuration()||effect.getDuration()<20)return 1;
        double scale=1;for(var rule:RULES)scale*=Math.clamp(rule.applyAsDouble(entity,effect),0,1);
        return scale;
    }
    /** addEffect that lands shortened at once, not a tick later, and so can say whether it took. */
    public static boolean add(LivingEntity entity,MobEffectInstance effect){
        double scale=scale(entity,effect);
        if(scale<=0)return false;
        if(scale>=1)return entity.addEffect(effect);
        int duration=Math.max(1,(int)Math.round(effect.getDuration()*scale));
        boolean first=REPLACING.add(entity.getUUID());
        try{return entity.addEffect(new MobEffectInstance(effect.getEffect(),duration,effect.getAmplifier(),effect.isAmbient(),effect.isVisible(),effect.showIcon()));}
        finally{if(first)REPLACING.remove(entity.getUUID());}
    }
    @SubscribeEvent public static void apply(MobEffectEvent.Applicable event){
        if(event.getResult()==Result.DENY)return;   // refused whole: nothing to shorten
        var entity=event.getEntity();var effect=event.getEffectInstance();
        if(!(entity.level() instanceof ServerLevel sl)||REPLACING.contains(entity.getUUID()))return;
        double scale=scale(entity,effect);
        if(scale>=1)return;
        event.setResult(Result.DENY);
        int duration=Math.max(1,(int)Math.round(effect.getDuration()*scale));
        Later.run(sl,1,()->{if(!entity.isAlive() || entity.level()!=sl)return;REPLACING.add(entity.getUUID());
            try{entity.addEffect(new MobEffectInstance(effect.getEffect(),duration,effect.getAmplifier(),effect.isAmbient(),effect.isVisible()));}
            finally{REPLACING.remove(entity.getUUID());}});
    }
}
