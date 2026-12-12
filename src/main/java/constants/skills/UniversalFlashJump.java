package constants.skills;

/**
 * ForgeMS policy for the native v83 Flash Jump movement.
 *
 * <p>The server grants both Hermit and Night Walker Flash Jump skills to every job. A matching client
 * patch is needed for repeated airborne casts. Granting this entitlement does
 * not, by itself, turn the ordinary Jump key into a Flash Jump input. Players
 * can explicitly bind the skill with the flashjump command without falsifying
 * their job in network packets.</p>
 */
public final class UniversalFlashJump {
    public static final int SKILL_ID = Hermit.FLASH_JUMP;
    public static final int NIGHT_WALKER_SKILL_ID = 14101004;

    /** Both native movement skills are universal, independent of character job. */
    public static boolean isFlashJump(int skillId) {
        return skillId == SKILL_ID || skillId == NIGHT_WALKER_SKILL_ID;
    }

    private UniversalFlashJump() {
    }
}
