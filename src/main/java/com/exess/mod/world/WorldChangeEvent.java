package com.exess.mod.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;
import org.jetbrains.annotations.Nullable;

/**
 * Veto hook for protection mods. Cancel to deny an E.xess world change.
 * Area checks precede bulk operations; individual changes are also checked.
 * Bounds are inclusive. Replacement is null for an area check.
 */
@Cancelable
public class WorldChangeEvent extends Event {
    public enum Cause { PIECE, QUEEN, HOLE, STRUCTURE, MARKER, MARKER_REMOVE, BED, FIRE }

    private final ServerLevel level;
    private final BlockPos min;
    private final BlockPos max;
    private final Cause cause;
    @Nullable private final Entity actor;
    @Nullable private final BlockState replacement;
    private final boolean area;

    public WorldChangeEvent(ServerLevel level, BlockPos min, BlockPos max, Cause cause,
                            @Nullable Entity actor, @Nullable BlockState replacement, boolean area) {
        this.level = level;
        this.min = min.immutable();
        this.max = max.immutable();
        this.cause = cause;
        this.actor = actor;
        this.replacement = replacement;
        this.area = area;
    }

    public ServerLevel getLevel() { return level; }
    public BlockPos getMin() { return min; }
    public BlockPos getMax() { return max; }
    public Cause getCause() { return cause; }
    @Nullable public Entity getActor() { return actor; }
    @Nullable public BlockState getReplacement() { return replacement; }
    public boolean isArea() { return area; }
}
