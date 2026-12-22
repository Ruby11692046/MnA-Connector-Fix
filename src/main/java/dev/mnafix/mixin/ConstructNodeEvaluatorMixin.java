package dev.mnafix.mixin;

import com.mna.entities.constructs.movement.ConstructNodeEvaluator;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2BooleanMap;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.Target;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Iteration 4 (0.4.0): re-implements the soft-linked / null-poisoned
 * pieces of {@code ConstructNodeEvaluator} against the 1.21.1 pathfinder
 * API. In 1.20.1 the evaluator kept the region in a protected
 * {@code level: PathNavigationRegion} field, set by {@code prepare()};
 * 1.21.1 replaced that field with {@code currentContext:
 * PathfindingContext}, set by the same {@code prepare()} (the translated
 * class still calls {@code super.prepare(region, mob)}). The live region
 * is therefore captured from {@code prepare()} into mixin-owned fields
 * below -- the same values {@code currentContext.level()} and
 * {@code currentContext}'s mob would carry -- and every fix feeds that
 * region where the translated code had a null.
 *
 * <p>Note on shape: this is a plain mixin (no {@code extends}); the
 * "mixin extends target" pattern is rejected by the annotation
 * processor in this lane ("Superclass ... was not found in the hierarchy
 * of target class"). {@code @Accessor}/{@code @Invoker}/{@code @Shadow}
 * likewise do NOT resolve superclass members here (verified by
 * compile errors and by a runtime transformer rejection), so
 * parent-class state is reached via the {@code prepare()} capture,
 * public members via casts to the declaring type, and the goal target
 * is built directly from public constructors (see {@code getGoal}).
 *
 * <p>Reproduced first (0.3.0-diag, 2026-12-12): a construct with a Move
 * task crashed the server one tick after spawning --
 * {@code NullPointerException: Cannot invoke
 * "PathNavigationRegion.getBlockState(BlockPos)" because "null" is null}
 * at {@code ConstructNodeEvaluator.getStart_ground:426}, reached via
 * {@code getStart -> PathFinder.findPath -> createPath -> moveTo ->
 * ConstructAITask.setPathToXYZ -> doMove -> ConstructMove.tick}.
 * With {@code getStart} fixed, the next failure surfaced (retest2,
 * 2026-12-12 20:11:51 JST): {@code AbstractMethodError} for the
 * 1.21.1 abstract {@code NodeEvaluator.getTarget} at
 * {@code PathFinder.java:47} -- 1.21.1 renamed the 1.20.1 abstract
 * {@code getGoal} to {@code getTarget} and added two abstract
 * path-type methods, none of which the translated class implements.
 * All three are supplied below as plain mixin methods.
 */
@Mixin(value = ConstructNodeEvaluator.class, remap = false)
public abstract class ConstructNodeEvaluatorMixin {

    @Shadow(remap = false)
    private Long2ObjectMap<PathType> pathTypeByPosCache;
    @Shadow(remap = false)
    private Object2BooleanMap<AABB> collisionCache;

    @Invoker(value = "isAmphibious", remap = false)
    protected abstract boolean mnafix$isAmphibious();

    @Unique
    private PathNavigationRegion mnafix$region;
    @Unique
    private Mob mnafix$mobRef;

    @Inject(method = "prepare", at = @At("TAIL"), remap = false)
    private void mnafix$onPrepare(PathNavigationRegion region, Mob mob, CallbackInfo ci) {
        mnafix$region = region;
        mnafix$mobRef = mob;
    }

    private BlockGetter mnafix$level() {
        return mnafix$region;
    }

    /**
     * @author mnafix
     * @reason 1.20.1 {@code NodeEvaluator.getTargetFromNode(Node)} was
     * exactly {@code new Target(node)}; the ground branch of
     * {@code getGoal} called it and LC replaced the call with a
     * soft-link throw. 1.21.1
     * {@code NodeEvaluator.getTargetNodeAt(x, y, z)} is
     * {@code new Target(getNode(floor(x), floor(y), floor(z)))}, and
     * {@code getNode} only interns a plain {@code new Node(x, y, z)}
     * in the evaluator's node map -- while {@code Node.equals} /
     * {@code hashCode} are coordinate-based and {@code PathFinder}
     * compares targets by distance, never by node identity (all
     * verified in the 1.21.1 merged jar). So building the node
     * directly is exactly equivalent, and it needs no superclass
     * member: {@code @Shadow} of the parent-class
     * {@code getTargetNodeAt} is accepted by the annotation processor
     * but rejected by the Mixin transformer at runtime
     * ("was not located in the target class"), which broke the whole
     * mixin and crashed the server on the first construct spawn.
     * The flying branch already built {@code new Target(getNode(...))}
     * directly, so both branches collapse to this one call.
     */
    @Overwrite(remap = false)
    public Target getGoal(double x, double y, double z) {
        return new Target(new Node(Mth.floor(x), Mth.floor(y), Mth.floor(z)));
    }

    /**
     * 1.21.1 renamed the 1.20.1 abstract {@code getGoal} to
     * {@code getTarget} and added two abstract path-type methods; the
     * translated class implements none of the three, so the first
     * {@code PathFinder.findPath} call throws
     * {@code AbstractMethodError} at {@code PathFinder.java:47}
     * (retest2 crash, 2026-12-12 20:11:51 JST) -- after
     * {@code getStart} had already succeeded, which is why the
     * 0.3.0 repro never saw it (it died in {@code getStart} first).
     * These three are plain mixin methods, merged into the target
     * class as new methods (not overwrites -- the target has no such
     * methods). {@code getTarget} is the same body as {@code getGoal}
     * above. The two path-type methods delegate to M&amp;A's own
     * {@code getBlockPathType}, which is this evaluator's path-type
     * evaluation (it dispatches to the {@code _ground}/{@code _flying}
     * variants); vanilla's {@code getPathTypeOfMob} body
     * ({@code getPathTypeWithinMobBB} fence/rail logic) belongs to
     * {@code WalkNodeEvaluator}, not to M&amp;A, and M&amp;A's 1.20.1
     * code never called these methods at all -- they exist only to
     * satisfy the 1.21.1 abstract contract.
     */
    public Target getTarget(double x, double y, double z) {
        return new Target(new Node(Mth.floor(x), Mth.floor(y), Mth.floor(z)));
    }

    public PathType getPathTypeOfMob(PathfindingContext context, int x, int y, int z, Mob mob) {
        return ((ConstructNodeEvaluator) (Object) this).getBlockPathType(context.level(), x, y, z, mob);
    }

    public PathType getPathType(PathfindingContext context, int x, int y, int z) {
        return ((ConstructNodeEvaluator) (Object) this).getBlockPathType(context.level(), x, y, z, mnafix$mobRef);
    }

    /**
     * @author mnafix
     * @reason the translated body read the null {@code level} twice
     * ({@code getFluidState} and the static {@code getFloorLevel}
     * argument). Same logic, fed from the live pathfinding context;
     * this matches vanilla 1.21.1
     * {@code WalkNodeEvaluator.getFloorLevel(BlockPos)}.
     */
    @Overwrite(remap = false)
    protected double getFloorLevel(BlockPos pos) {
        if (((NodeEvaluator) (Object) this).canFloat() || mnafix$isAmphibious()) {
            if (mnafix$region.getFluidState(pos).is(FluidTags.WATER)) {
                return (double) pos.getY() + 0.5;
            }
        }
        return ConstructNodeEvaluator.getFloorLevel(mnafix$level(), pos);
    }

    /**
     * @author mnafix
     * @reason the cached-path-type lambdas passed the null {@code level}
     * as the {@code BlockGetter} argument of the 5-arg
     * {@code getBlockPathType}. Same cached lookup, fed from the live
     * context (the first variant uses this evaluator's own mob, as the
     * original lambda did).
     */
    @Overwrite(remap = false)
    private PathType getCachedBlockPathType(int x, int y, int z) {
        return pathTypeByPosCache.computeIfAbsent(BlockPos.asLong(x, y, z),
            (long pos) -> ((ConstructNodeEvaluator) (Object) this)
                .getBlockPathType(mnafix$level(), x, y, z, mnafix$mobRef));
    }

    /**
     * @author mnafix
     * @reason same null-{@code BlockGetter} in the second cached
     * lookup's lambda; the passed mob is used, as the original did.
     */
    @Overwrite(remap = false)
    protected PathType getCachedBlockType(Mob mob, int x, int y, int z) {
        return pathTypeByPosCache.computeIfAbsent(BlockPos.asLong(x, y, z),
            (long pos) -> ((ConstructNodeEvaluator) (Object) this)
                .getBlockPathType(mnafix$level(), x, y, z, mob));
    }

    /**
     * @author mnafix
     * @reason {@code hasCollisions}' lambda called
     * {@code null.noCollision(mob, box)}.
     */
    @Overwrite(remap = false)
    private boolean hasCollisions(AABB box) {
        return collisionCache.computeIfAbsent(box,
            (AABB b) -> !mnafix$region.noCollision(mnafix$mobRef, b));
    }

    /**
     * {@code getStart_ground} (5 sites) and {@code getStart_flying} (2
     * sites) read block states off the null {@code level} -- the first
     * failure in the repro crash. Redirect every such read to the live
     * region captured by {@code prepare()} (the null receiver is
     * ignored; it is only ever the poisoned field).
     */
    @Redirect(method = {"getStart_ground", "getStart_flying"}, remap = false,
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/PathNavigationRegion;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState mnafix$redirectGetBlockState(PathNavigationRegion region, BlockPos pos) {
        return mnafix$region.getBlockState(pos);
    }
}
