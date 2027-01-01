package com.exess.mod.entity;

import com.exess.mod.Balance;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Perseguidor. Anda em L (2 blocos + 1 de lado), pula por cima de obstaculos,
 * nao precisa ver o jogador e o deixa cego enquanto persegue.
 */
public class KnightEntity extends ChessEntity {
    private static final int[][] L_DIRS = {
            {1, 2}, {2, 1}, {-1, 2}, {-2, 1}, {1, -2}, {2, -1}, {-1, -2}, {-2, -1}};
    private int hitCooldown = 0;

    public KnightEntity(EntityType<? extends KnightEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected int maxLifeTicks() {
        return Balance.KNIGHT_LIFETIME;
    }

    /** Cavalo: silencio absoluto; so o som de peca de madeira quando ele se move em L. */
    @Override
    protected String spawnSound() {
        return null;
    }

    @Override
    protected String moveEndSound() {
        return "minecraft:block.wood.place";
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        Player t = nearestPlayer(128.0D);
        if (t == null) {
            return;
        }
        if (hitCooldown > 0) {
            hitCooldown--;
        }
        double dist = Math.sqrt(this.distanceToSqr(t));

        if (this.tickCount % 20 == 0 && dist < 48.0D && !t.isCreative()) {
            t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, false));
        }
        if (!t.isCreative() && dist < 2.4D && hitCooldown == 0) {
            t.hurt(this.damageSources().mobAttack(this), Balance.KNIGHT_DAMAGE);
            hitCooldown = 40;
        }
        if (!isMoving() && this.tickCount % 8 == 0 && dist > 1.8D) {
            Vec3 m = bestMove(L_DIRS, 1, t.position(), 0.0D, true);
            if (m != null) {
                startMove(m, 3, 0.8F, false, null);
            }
        }
    }
}
