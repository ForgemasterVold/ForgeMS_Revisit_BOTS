package net.server.channel.handlers;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerDamageTest {
    @Test
    void damageAboveTheLegacyClientCeilingIsPreservedForEveryNormalAttackPath() {
        List<Integer> meleeLines = List.of(250_000, 450_000);
        List<Integer> rangedLines = List.of(300_000, 900_000);
        List<Integer> magicLines = List.of(1_500_000);

        assertEquals(700_000L, PlayerDamage.sumHitDamage(meleeLines));
        assertEquals(1_200_000L, PlayerDamage.sumHitDamage(rangedLines));
        assertEquals(1_500_000L, PlayerDamage.sumHitDamage(magicLines));
    }

    @Test
    void criticalSignBitDecodesWithoutLosingOneDamage() {
        int criticalDamage = 1_750_000;
        int encoded = PlayerDamage.encodeCriticalHit(criticalDamage);
        assertEquals(criticalDamage, PlayerDamage.decodeHitDamage(encoded));
        assertTrue(PlayerDamage.isCriticalHit(encoded));
    }

    @Test
    void criticalEncodingUsesTheDocumentedSignedWireRange() {
        assertEquals(Integer.MIN_VALUE, PlayerDamage.encodeCriticalHit(0));
        assertEquals(-1, PlayerDamage.encodeCriticalHit(PlayerDamage.MAX_PROTOCOL_HIT_DAMAGE));
        assertEquals(0, PlayerDamage.decodeHitDamage(Integer.MIN_VALUE));
        assertEquals(PlayerDamage.MAX_PROTOCOL_HIT_DAMAGE, PlayerDamage.decodeHitDamage(-1));
        assertFalse(PlayerDamage.isCriticalHit(600_000));
    }

    @Test
    void multiLineTotalsUseLongAndOnlyClampAtSignedIntProtocolBoundary() {
        long total = PlayerDamage.sumHitDamage(List.of(
                Integer.MAX_VALUE,
                Integer.MAX_VALUE,
                750_000
        ));

        assertEquals(4_295_717_294L, total);
        assertEquals(PlayerDamage.MAX_PROTOCOL_HIT_DAMAGE, PlayerDamage.toProtocolDamage(total));
        assertEquals(0, PlayerDamage.toProtocolDamage(-1));
    }
}
