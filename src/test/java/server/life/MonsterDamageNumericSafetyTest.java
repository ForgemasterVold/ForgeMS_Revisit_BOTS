package server.life;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MonsterDamageNumericSafetyTest {
    @Test
    void longPlayerAttackCannotWrapIntoNegativeDamageOrHealTheMonster() {
        Monster monster = monsterWithHp(1_500_000_000);
        int maxHp = monster.getMaxHp();

        assertEquals(maxHp, monster.applyAndGetHpDamage(3_000_000_000L, false));
        assertEquals(0, monster.getHp());
    }

    @Test
    void oversizedHealIsSafelyBoundedByMonsterMaxHp() {
        Monster monster = monsterWithHp(1_500_000_000);
        int maxHp = monster.getMaxHp();
        int damage = Math.max(1, maxHp / 2);

        assertEquals(damage, monster.applyAndGetHpDamage(damage, false));
        assertEquals(damage, monster.applyAndGetHpDamage(Long.MIN_VALUE, false));
        assertEquals(maxHp, monster.getHp());
    }

    private static Monster monsterWithHp(int hp) {
        MonsterStats stats = new MonsterStats();
        stats.setHp(hp);
        stats.setMp(1);
        return new Monster(9999999, stats);
    }
}
