package dev.mnafix;

/**
 * Run-once bookkeeping for Magichem's {@code PacketRegistry.register()}
 * (card 0my1us02l291z2a2t3i39145k3u0v). No Minecraft types, so the
 * decision is unit-testable in isolation, like the other guard helpers.
 *
 * <p>Magichem 0.5.2 {@code PacketRegistry} keeps a {@code private static
 * int packetID} (clinit 0) and {@code ID()} post-increments it; the 22
 * {@code messageBuilder} calls in {@code register()} therefore take ids
 * 0-21 on the first call and 22-43 on a second call, while a fresh
 * {@code SimpleChannel} replaces {@code INSTANCE} each time. If
 * {@code FMLCommonSetupEvent} were dispatched twice on one side only
 * (the double-dispatch shape the existing run-once guards defend
 * against), that side would send/receive on ids 22-43 while its peer
 * stays on 0-21, and every Magichem packet would decode as a different
 * message. Both sides dispatching twice would be harmless; the guard
 * makes the count irrelevant by keeping the first registration.
 *
 * <p>Two-phase on purpose: {@link #shouldSkipRegistration()} only reads,
 * and {@link #markRegistered()} runs at {@code register()}'s RETURN, so
 * a first call that throws midway does not latch the guard shut. (A
 * retry after such a throw still inherits the already-advanced
 * {@code packetID}; that is Magichem's pre-existing behavior and is not
 * changed here.)
 */
public final class MagichemPacketRegistryGuard {

    private static boolean registered;

    private MagichemPacketRegistryGuard() {
    }

    /** True once a {@code PacketRegistry.register()} call has completed. */
    public static synchronized boolean shouldSkipRegistration() {
        return registered;
    }

    /** Latch the guard after {@code register()} returns normally. */
    public static synchronized void markRegistered() {
        registered = true;
    }

    /** Test-only reset; production code never un-latches the guard. */
    static synchronized void resetForTest() {
        registered = false;
    }
}
