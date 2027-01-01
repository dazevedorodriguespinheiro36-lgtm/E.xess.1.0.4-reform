package com.exess.mod.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Levy Evil: so existe na dimensao Levy Evil. Totalmente imovel e silencioso, so observa.
 * Algumas aparicoes duram poucos segundos, outras mais. Some se o jogador chegar perto demais.
 */
public class LevyEvilEntity extends ChessEntity {
    private final int life;

    public LevyEvilEntity(EntityType<? extends LevyEvilEntity> type, Level level) {
        super(type, level);
        this.life = this.random.nextFloat() < 0.6F
                ? 100 + this.random.nextInt(300)       // 5 a 20 segundos
                : 900 + this.random.nextInt(1200);     // 45 a 105 segundos
    }

    @Override
    protected int maxLifeTicks() {
        return life;
    }

    @Override
    protected String spawnSound() {
        return null;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide || this.tickCount % 5 != 0) {
            return;
        }
        Player t = nearestPlayer(64.0D);
        if (t != null && this.distanceToSqr(t) < 12.0D * 12.0D) {
            this.discard();
        }
    }
}
