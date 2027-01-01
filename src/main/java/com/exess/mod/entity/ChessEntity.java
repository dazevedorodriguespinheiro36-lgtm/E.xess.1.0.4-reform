package com.exess.mod.entity;

import com.exess.mod.util.Spots;
import com.exess.mod.world.WorldChangeEvent.Cause;
import com.exess.mod.world.WorldSafety;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Base das pecas: invulneraveis, nao caem, e se movem como pecas de xadrez
 * (um "lance" de cada vez, terminando com o som de bloco colocado).
 */
public abstract class ChessEntity extends PathfinderMob {

    public static final int[][] ROOK_DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    public static final int[][] BISHOP_DIRS = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    public static final int[][] QUEEN_DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    private Vec3 moveFrom = Vec3.ZERO;
    private Vec3 moveTo = Vec3.ZERO;
    private int moveTick = -1;
    private int moveDuration = 1;
    private float moveArc = 0.0F;
    private boolean moveBreaks = false;

    protected ChessEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setInvulnerable(true);
        this.setPersistenceRequired();
        this.setNoGravity(true);
    }

    /** Quanto tempo (em ticks) ate sumir sozinho. */
    protected abstract int maxLifeTicks();

    /** Som que toca UMA vez quando a peca aparece. */
    protected abstract String spawnSound();

    protected float spawnPitch() {
        return 1.0F;
    }

    protected void onSpawnSound() {
        String id = spawnSound();
        if (id != null) {
            playNamed(id, 1.6F, spawnPitch());
        }
    }

    /** Pecas silenciosas nao tocam nenhum som ao se mover. */
    protected boolean silentMoves() {
        return false;
    }

    /** Som que toca quando a peca termina o lance (null = nenhum). */
    protected String moveEndSound() {
        return "minecraft:block.stone.place";
    }

    protected void onMoveEnd() {
    }

    public static AttributeSupplier.Builder baseAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 100.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 64.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 64.0F));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        if (this.tickCount == 1) {
            onSpawnSound();
        }
        advanceMove();
        if (this.tickCount > maxLifeTicks()) {
            this.discard();
        }
    }

    // ---------- movimento de "lance" ----------

    public boolean isMoving() {
        return moveTick >= 0;
    }

    protected void startMove(Vec3 dest, int ticks, float arc, boolean breaks, String startSound) {
        this.moveFrom = this.position();
        this.moveTo = dest;
        this.moveDuration = Math.max(1, ticks);
        this.moveTick = 0;
        this.moveArc = arc;
        this.moveBreaks = breaks;
        if (startSound != null && !silentMoves()) {
            playNamed(startSound, 1.0F, 0.7F);
        }
        if (breaks) {
            breakAlong(this.moveFrom, dest);
        }
    }

    /** Como o lance e quase um teleporte, destroi todo o caminho de uma vez. */
    private void breakAlong(Vec3 from, Vec3 to) {
        double len = from.distanceTo(to);
        int steps = Math.max(1, (int) Math.ceil(len * 2.0D));
        EntityDimensions dim = this.getDimensions(this.getPose());
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            breakBox(dim.makeBoundingBox(Mth.lerp(t, from.x, to.x), Mth.lerp(t, from.y, to.y), Mth.lerp(t, from.z, to.z)));
        }
    }

    private void advanceMove() {
        if (moveTick < 0) {
            return;
        }
        moveTick++;
        float t = Math.min(1.0F, moveTick / (float) moveDuration);
        double x = Mth.lerp(t, moveFrom.x, moveTo.x);
        double y = Mth.lerp(t, moveFrom.y, moveTo.y) + Math.sin(Math.PI * t) * moveArc;
        double z = Mth.lerp(t, moveFrom.z, moveTo.z);
        this.setPos(x, y, z);
        this.setDeltaMovement(Vec3.ZERO);
        if (moveBreaks) {
            breakInBox();
        }
        if (t >= 1.0F) {
            moveTick = -1;
            String end = moveEndSound();
            if (end != null && !silentMoves()) {
                playNamed(end, 1.3F, 0.7F);
            }
            onMoveEnd();
        }
    }

    /** Destroi (sem dropar) todos os blocos dentro do corpo da peca. */
    protected void breakInBox() {
        breakBox(this.getBoundingBox());
    }

    private void breakBox(AABB box) {
        BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
        BlockPos max = BlockPos.containing(box.maxX - 0.001D, box.maxY - 0.001D, box.maxZ - 0.001D);
        for (BlockPos bp : BlockPos.betweenClosed(min, max)) {
            BlockState s = this.level().getBlockState(bp);
            if (this.level() instanceof ServerLevel sl && !s.isAir()
                    && WorldSafety.allowChange(sl, bp, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Cause.PIECE, this)) {
                this.level().destroyBlock(bp.immutable(), false);
            }
        }
    }

    /** Escolhe o lance (direcao + comprimento) que chega mais perto (approach) ou mais longe do alvo. */
    protected Vec3 bestMove(int[][] dirs, int maxLen, Vec3 target, double minDist, boolean approach) {
        Vec3 best = null;
        double bestScore = Double.MAX_VALUE;
        int h = (int) Math.ceil(this.getBbHeight());
        for (int[] d : dirs) {
            for (int len = 1; len <= maxLen; len++) {
                double nx = this.getX() + d[0] * len;
                double nz = this.getZ() + d[1] * len;
                double dist = Math.sqrt((nx - target.x) * (nx - target.x) + (nz - target.z) * (nz - target.z));
                if (dist < minDist) {
                    continue;
                }
                Integer y = Spots.findStandY(this.level(), Mth.floor(nx), Mth.floor(nz), this.blockPosition().getY(), h);
                if (y == null) {
                    continue;
                }
                double score = approach ? dist : -dist;
                if (score < bestScore) {
                    bestScore = score;
                    best = new Vec3(nx, y, nz);
                }
            }
        }
        return best;
    }

    /** Lance aleatorio que nao chega perto demais de "avoid". */
    protected Vec3 randomMove(int[][] dirs, int minLen, int maxLen, Vec3 avoid, double minAvoid) {
        int h = (int) Math.ceil(this.getBbHeight());
        for (int i = 0; i < 12; i++) {
            int[] d = dirs[this.random.nextInt(dirs.length)];
            int len = minLen + this.random.nextInt(maxLen - minLen + 1);
            double nx = this.getX() + d[0] * len;
            double nz = this.getZ() + d[1] * len;
            if (avoid != null) {
                double dist = Math.sqrt((nx - avoid.x) * (nx - avoid.x) + (nz - avoid.z) * (nz - avoid.z));
                if (dist < minAvoid) {
                    continue;
                }
            }
            Integer y = Spots.findStandY(this.level(), Mth.floor(nx), Mth.floor(nz), this.blockPosition().getY(), h);
            if (y != null) {
                return new Vec3(nx, y, nz);
            }
        }
        return null;
    }

    // ---------- utilidades ----------

    protected void playNamed(String id, float volume, float pitch) {
        SoundEvent s = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
        if (s != null) {
            this.level().playSound(null, this.blockPosition(), s, SoundSource.HOSTILE, volume, pitch);
        }
    }

    protected Player nearestPlayer(double range) {
        return this.level().getNearestPlayer(this.getX(), this.getY(), this.getZ(), range, e -> !e.isSpectator());
    }

    protected void killPlayer(Player p) {
        if (p.isCreative() || p.isSpectator()) {
            return;
        }
        p.hurt(this.damageSources().genericKill(), Float.MAX_VALUE);
    }

    /** True se o jogador esta olhando para esta peca (com linha de visao). */
    public boolean isLookedAtBy(Player p) {
        Vec3 look = p.getViewVector(1.0F).normalize();
        Vec3 to = new Vec3(this.getX() - p.getX(), this.getEyeY() - p.getEyeY(), this.getZ() - p.getZ());
        double dist = to.length();
        if (dist < 0.001D) {
            return true;
        }
        to = to.scale(1.0D / dist);
        return look.dot(to) > 0.92D && p.hasLineOfSight(this);
    }

    protected static double dist2D(double x1, double z1, Entity e) {
        double dx = x1 - e.getX();
        double dz = z1 - e.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }
}
