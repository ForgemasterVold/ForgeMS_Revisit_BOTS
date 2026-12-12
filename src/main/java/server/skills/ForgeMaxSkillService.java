package server.skills;

import client.Character;
import client.Skill;
import client.SkillFactory;
import constants.game.GameConstants;

/**
 * Authoritative ForgeMS current-job skill maximizer.
 *
 * <p>This deliberately grants only skills in the character's real job tree.
 * Hidden, PQ, and unrelated staff skills are excluded. Staff in jobs 900/910
 * receive the matching staff books; regular players never receive them.</p>
 */
public final class ForgeMaxSkillService {
    private ForgeMaxSkillService() {
    }

    public static int maxCurrentJobSkills(Character player) {
        return maxCurrentJobSkills(player, true);
    }

    public static int maxCurrentJobSkills(Character player, boolean synchronizeClient) {
        int changed = 0;
        int jobId = player.getJob().getId();

        for (Skill skill : SkillFactory.getAllSkills()) {
            if (!isEligible(skill, jobId)) {
                continue;
            }
            int skillJob = skill.getId() / 10000;
            if ((skillJob == 900 || skillJob == 910 || GameConstants.isGMSkills(skill.getId())) && !player.isGM()) {
                continue;
            }

            int maxLevel = skill.getMaxLevel();
            if (maxLevel <= 0) {
                continue;
            }

            if (synchronizeClient) player.changeSkillLevel(skill, (byte) maxLevel, maxLevel, -1);
            else player.changeSkillLevelSilently(skill, (byte) maxLevel, maxLevel, -1);
            changed++;
        }

        return changed;
    }

    static boolean isEligible(Skill skill, int jobId) {
        int skillId = skill.getId();
        int skillJob = skillId / 10000;
        if (skillJob == 900 || skillJob == 910) {
            return jobId == 910 || (jobId == 900 && skillJob == 900);
        }
        return GameConstants.isInJobTree(skillId, jobId)
                && !GameConstants.isHiddenSkills(skillId)
                && !GameConstants.isPqSkill(skillId)
                && !GameConstants.isGMSkills(skillId);
    }
}
