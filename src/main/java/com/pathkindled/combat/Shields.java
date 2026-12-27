package com.pathkindled.combat;

import com.pathkindled.kit.Flavor;
import com.pathkindled.kit.Fx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;

public final class Shields {
    public static final float SPELL_SHARE = 0.35F;

    private Shields() {}

    private static Vec3 straightFrom(DamageSource source) {
        if (!source.is(Powers.MAGICAL) || source.is(Powers.TRUE_DAMAGE)) {
            return null;
        }
        return source.getDirectEntity() == null
                ? source.getSourcePosition()
                : source.getDirectEntity() instanceof LivingEntity being ? being.position() : null;
    }

    static boolean covers(LivingEntity bearer, Vec3 from) {
        Vec3 way = new Vec3(from.x - bearer.getX(), 0.0, from.z - bearer.getZ());
        return way.dot(bearer.calculateViewVector(0.0F, bearer.getYHeadRot())) > 0.0;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBlock(LivingShieldBlockEvent event) {
        LivingEntity bearer = event.getEntity();
        Vec3 from = event.getOriginalBlock() || !bearer.isBlocking() ? null : straightFrom(event.getDamageSource());
        if (from != null && covers(bearer, from)) {
            event.setBlocked(true);
            event.setBlockedDamage(event.getOriginalBlockedDamage() * SPELL_SHARE);
            event.setShieldDamage(event.getBlockedDamage());
            Fx.SPELL_BLUNTED.from(
                    (ServerLevel) bearer.level(),
                    bearer,
                    from,
                    bearer.getYHeadRot(),
                    1.0,
                    10,
                    Flavor.of(event.getDamageSource()).ordinal());
        }
    }

    public static boolean stopped(LivingShieldBlockEvent event) {
        return event.getBlocked() && event.getOriginalBlock();
    }
}
