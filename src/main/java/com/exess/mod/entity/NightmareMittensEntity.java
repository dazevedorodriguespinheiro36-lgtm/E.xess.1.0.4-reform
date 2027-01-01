package com.exess.mod.entity;

import com.exess.mod.Balance;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Mittens Nightmare: so observa, de noite. Se o jogador olhar, fica cego e ela some logo em seguida. */
public class NightmareMittensEntity extends ChessEntity {
    private boolean triggered = false;
    private int vanishAt = -1;

    public NightmareMittensEntity(EntityType<? extends NightmareMittensEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected int maxLifeTicks() {
        return Balance.NIGHTMARE_CAT_LIFETIME;
    }

    @Override
    protected String spawnSound() {
        return "minecraft:entity.cat.hiss";
    }

    /** Aparece em silencio. */
    @Override
    protected void onSpawnSound() {
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        if (vanishAt > 0 && this.tickCount >= vanishAt) {
            this.discard();
            return;
        }
        if (triggered || this.tickCount < 10 || this.tickCount % 3 != 0) {
            return;
        }
        ServerLevel sl = (ServerLevel) this.level();
        for (ServerPlayer p : sl.players()) {
            if (!p.isSpectator() && this.distanceToSqr(p) < 64.0D * 64.0D && isLookedAtBy(p)) {
                triggered = true;
                vanishAt = this.tickCount + 20;
                p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, Balance.NIGHTMARE_CAT_BLIND_TICKS, 0, false, false));
                return;
            }
        }
    }
}
