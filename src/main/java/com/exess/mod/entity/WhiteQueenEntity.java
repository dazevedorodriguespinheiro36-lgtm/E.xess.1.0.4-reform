package com.exess.mod.entity;

import com.exess.mod.Balance;
import com.exess.mod.world.Levy;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Rainha Branca: parada e em silencio. Quem olhar para ela fica cego por 5 segundos e
 * e levado para a dimensao Levy Evil (ou de volta ao Overworld, se ja estiver la).
 */
public class WhiteQueenEntity extends ChessEntity {
    private boolean triggered = false;
    private int teleportAt = -1;
    private UUID victim = null;

    public WhiteQueenEntity(EntityType<? extends WhiteQueenEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected int maxLifeTicks() {
        return Balance.WQ_LIFETIME;
    }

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
        ServerLevel sl = (ServerLevel) this.level();
        if (triggered) {
            if (this.tickCount >= teleportAt) {
                ServerPlayer p = victim == null ? null : sl.getServer().getPlayerList().getPlayer(victim);
                if (p != null && !p.isSpectator()) {
                    Levy.travel(p);
                }
                this.discard();
            }
            return;
        }
        if (this.tickCount < 20 || this.tickCount % 5 != 0) {
            return;
        }
        for (ServerPlayer p : sl.players()) {
            if (!p.isSpectator() && this.distanceToSqr(p) < 48.0D * 48.0D && isLookedAtBy(p)) {
                triggered = true;
                victim = p.getUUID();
                teleportAt = this.tickCount + Balance.WQ_TELEPORT_AFTER;
                p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, Balance.WQ_BLIND_TICKS, 0, false, false));
                return;
            }
        }
    }
}
