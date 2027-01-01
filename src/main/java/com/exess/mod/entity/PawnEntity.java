package com.exess.mod.entity;

import com.exess.mod.Balance;
import com.exess.mod.world.ExessData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Mensageiro (raro, dia ou noite). Fica parado. Quando o jogador olha, da UM passo:
 * para frente = a Rainha vem em 2 a 3 minutos; para tras = o Rei aparece nesta noite.
 */
public class PawnEntity extends ChessEntity {
    private boolean triggered = false;
    private int vanishAt = -1;

    public PawnEntity(EntityType<? extends PawnEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected int maxLifeTicks() {
        return Balance.PAWN_LIFETIME;
    }

    @Override
    protected String spawnSound() {
        return "minecraft:ambient.cave";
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
        if (vanishAt > 0) {
            if (this.tickCount >= vanishAt) {
                this.discard();
            }
            return;
        }
        if (triggered || this.tickCount < 20 || this.tickCount % 5 != 0) {
            return;
        }
        ServerLevel sl = (ServerLevel) this.level();
        double r2 = Balance.PAWN_LOOK_RANGE * Balance.PAWN_LOOK_RANGE;
        for (ServerPlayer p : sl.players()) {
            if (!p.isSpectator() && this.distanceToSqr(p) < r2 && isLookedAtBy(p)) {
                decide(sl, p);
                break;
            }
        }
    }

    private void decide(ServerLevel sl, ServerPlayer p) {
        triggered = true;
        vanishAt = this.tickCount + Balance.PAWN_VANISH_AFTER;
        boolean queen = this.random.nextFloat() < Balance.PAWN_QUEEN_CHANCE;
        ExessData d = ExessData.get(sl);
        long now = sl.getGameTime();
        if (queen) {
            d.queenAt = now + Balance.QUEEN_WAIT_MIN + this.random.nextInt(Balance.QUEEN_WAIT_RANDOM);
            d.queenTarget = p.getUUID();
            d.setDirty();
        } else {
            d.setTimer("king_pending", 1L);
        }
        // um bloco para frente (Rainha) ou para tras (Rei), como um teleporte rapido
        double dx = p.getX() - this.getX();
        double dz = p.getZ() - this.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len > 0.01D) {
            double s = queen ? 1.0D : -1.0D;
            Vec3 dest = new Vec3(this.getX() + dx / len * s, this.getY(), this.getZ() + dz / len * s);
            if (this.level().noCollision(this, this.getBoundingBox().move(dest.x - this.getX(), 0.0D, dest.z - this.getZ()))) {
                startMove(dest, Balance.TP_TICKS, 0.1F, false, null);
            }
        }
    }
}
