package com.exess.mod.entity;

import com.exess.mod.Balance;
import com.exess.mod.ModEffects;
import com.exess.mod.util.Spots;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Entidade principal. Imprevisivel: aparece atras de arvores, nas costas, longe, em cavernas,
 * ou persegue quem esta cavando. Quem olhar para ela fica cego no escuro e comeca a chuva vermelha.
 */
public class MittensEntity extends ChessEntity {
    private boolean chase = false;
    private boolean triggered = false;
    private int vanishAt = -1;

    public MittensEntity(EntityType<? extends MittensEntity> type, Level level) {
        super(type, level);
    }

    public void setChase(boolean chase) {
        this.chase = chase;
    }

    @Override
    protected int maxLifeTicks() {
        return Balance.MITTENS_LIFETIME;
    }

    @Override
    protected String spawnSound() {
        return "minecraft:entity.cat.hiss";
    }

    /** O rosnado e ouvido por todos, de qualquer distancia, sem mostrar de onde veio. */
    @Override
    protected void onSpawnSound() {
        SoundEvent s = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(spawnSound()));
        if (s == null || !(this.level() instanceof ServerLevel sl)) {
            return;
        }
        for (ServerPlayer p : sl.players()) {
            p.playNotifySound(s, SoundSource.HOSTILE, 1.5F, 0.5F);
        }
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
        if (triggered) {
            return;
        }
        ServerLevel sl = (ServerLevel) this.level();
        if (this.tickCount > 10 && this.tickCount % 3 == 0) {
            for (ServerPlayer p : sl.players()) {
                if (!p.isSpectator() && this.distanceToSqr(p) < 48.0D * 48.0D && isLookedAtBy(p)) {
                    trigger(sl, p);
                    return;
                }
            }
        }
        if (chase && !isMoving() && this.tickCount % 10 == 0) {
            Player t = nearestPlayer(64.0D);
            if (t != null) {
                double dx = t.getX() - this.getX();
                double dz = t.getZ() - this.getZ();
                double len = Math.sqrt(dx * dx + dz * dz);
                if (len > 5.0D) {
                    double nx = this.getX() + dx / len * 1.8D;
                    double nz = this.getZ() + dz / len * 1.8D;
                    Integer y = Spots.findStandY(this.level(), Mth.floor(nx), Mth.floor(nz),
                            this.blockPosition().getY(), 2);
                    double ny = y != null ? y : this.getY();
                    startMove(new Vec3(nx, ny, nz), 6, 0.0F, true, null);
                }
            }
        }
    }

    private void trigger(ServerLevel sl, Player p) {
        triggered = true;
        vanishAt = this.tickCount + 2;
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, Balance.MITTENS_LOOK_BLIND_TICKS, 0, false, false));
        p.addEffect(new MobEffectInstance(ModEffects.NIGHTMARE.get(), Balance.MITTENS_LOOK_NIGHTMARE_TICKS, 1,
                false, false, false));
        sl.setWeatherParameters(0, 1200, true, true);
    }
}
