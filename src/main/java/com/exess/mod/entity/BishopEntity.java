package com.exess.mod.entity;

import com.exess.mod.Balance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Observador. Anda so na diagonal (ate 12 blocos) e fica olhando de longe.
 * Quando o jogador olha para ele, ele ataca; se alcanca, morte instantanea.
 */
public class BishopEntity extends ChessEntity {
    private boolean attacking = false;
    private int attackSince = -1;

    public BishopEntity(EntityType<? extends BishopEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected int maxLifeTicks() {
        return Balance.BISHOP_LIFETIME;
    }

    /** Bispo: sem som nenhum. */
    @Override
    protected String spawnSound() {
        return null;
    }

    @Override
    protected boolean silentMoves() {
        return true;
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
        double dist = Math.sqrt(this.distanceToSqr(t));

        if (!attacking) {
            if (this.tickCount > 20 && this.tickCount % 5 == 0 && dist < 80.0D && isLookedAtBy(t)) {
                attacking = true;
                attackSince = this.tickCount;
            } else if (!isMoving() && this.tickCount % 160 == 0 && this.random.nextFloat() < 0.6F) {
                Vec3 m = randomMove(BISHOP_DIRS, 3, Balance.BISHOP_MOVE_MAX, t.position(), 16.0D);
                if (m != null) {
                    startMove(m, Balance.TP_TICKS, 0.2F, false, null);
                }
            }
            return;
        }

        if (!t.isCreative() && dist < 3.0D) {
            killPlayer(t);
            this.discard();
            return;
        }
        if (!isMoving() && this.tickCount % 10 == 0) {
            Vec3 m = bestMove(BISHOP_DIRS, Balance.BISHOP_MOVE_MAX, t.position(), 0.0D, true);
            if (m != null) {
                startMove(m, Balance.TP_TICKS, 0.2F, false, null);
            }
        }
        if (this.tickCount - attackSince > 800) {
            this.discard();
        }
    }
}
