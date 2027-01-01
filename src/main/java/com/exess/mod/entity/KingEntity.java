package com.exess.mod.entity;

import com.exess.mod.Balance;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Silhueta do Rei: parada, do lado de fora de uma janela (ou longe, se o jogador nao esta em casa).
 * Se o jogador sair para investigar, ela desaparece. Toca um som de caverna agudo ao aparecer.
 */
public class KingEntity extends ChessEntity {
    /** true = aparece longe (20 a 35 blocos), fora de janela; some se o jogador chegar perto. */
    private boolean far = false;
    /** true = silhueta na nevoa da dimensao Levy Evil (aparece em silencio). */
    private boolean fog = false;

    public KingEntity(EntityType<? extends KingEntity> type, Level level) {
        super(type, level);
    }

    public void setFar(boolean far) {
        this.far = far;
    }

    public void setFog(boolean fog) {
        this.fog = fog;
        this.far = true;
    }

    @Override
    protected void onSpawnSound() {
        if (!fog) {
            super.onSpawnSound();
        }
    }

    @Override
    protected int maxLifeTicks() {
        return far ? 1200 : Balance.KING_LIFETIME;
    }

    @Override
    protected String spawnSound() {
        return "minecraft:ambient.cave";
    }

    @Override
    protected float spawnPitch() {
        return 1.7F;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide || this.tickCount < 40 || this.tickCount % 10 != 0) {
            return;
        }
        ServerLevel sl = (ServerLevel) this.level();
        Player t = nearestPlayer(64.0D);
        if (t == null) {
            if (this.tickCount > 200) {
                this.discard();
            }
            return;
        }
        if (far) {
            if (this.distanceToSqr(t) < 14.0D * 14.0D) {
                this.discard();
            }
        } else if (sl.canSeeSky(t.blockPosition()) || this.distanceToSqr(t) < 2.5D * 2.5D) {
            this.discard();
        }
    }
}
