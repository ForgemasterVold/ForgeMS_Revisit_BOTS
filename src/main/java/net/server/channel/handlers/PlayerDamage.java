package net.server.channel.handlers;

import java.util.List;

/** Numeric boundary helpers for v83 player attack packets. */
public final class PlayerDamage {
    /** A v83 attack line is serialized as one signed 32-bit integer. */
    public static final int MAX_PROTOCOL_HIT_DAMAGE = Integer.MAX_VALUE;

    private PlayerDamage() {
    }

    /**
     * Critical hits carry their critical marker in the sign bit. Removing that
     * bit recovers the complete positive damage value without the old off-by-one
     * conversion.
     */
    public static int decodeHitDamage(int encodedDamage) {
        return encodedDamage & Integer.MAX_VALUE;
    }

    /** The v83 observer packet uses the sign bit as its critical-hit display marker. */
    public static boolean isCriticalHit(int encodedDamage) {
        return encodedDamage < 0;
    }

    /** Add the observer critical marker without altering the line's damage magnitude. */
    public static int encodeCriticalHit(int damage) {
        int boundedDamage = Math.max(0, Math.min(damage, MAX_PROTOCOL_HIT_DAMAGE));
        return Integer.MIN_VALUE | boundedDamage;
    }

    /** Sum every line as a long so legitimate multi-line attacks cannot wrap negative. */
    public static long sumHitDamage(List<Integer> encodedDamageLines) {
        long total = 0;
        for (int encodedDamage : encodedDamageLines) {
            total += decodeHitDamage(encodedDamage);
        }
        return total;
    }

    /** Clamp only at a protocol/API boundary that still requires a signed int. */
    public static int toProtocolDamage(long damage) {
        if (damage <= 0) {
            return 0;
        }
        return (int) Math.min(damage, MAX_PROTOCOL_HIT_DAMAGE);
    }
}
