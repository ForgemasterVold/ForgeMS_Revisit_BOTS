package constants.game;
import client.Job;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class ForgeExplorerRolesTest {
    @Test void allFortyTwoExplorerJobsHaveDistinctNorthernRolesWithOriginalIdsAndTiers() {
        Set<String> names=new HashSet<>();int count=0;
        for(Job job:Job.values()) {
            if(job.getId()<=522) {
                String role=ForgeExplorerRoles.nameOf(job.getId());assertNotNull(role,job.toString());assertTrue(names.add(role),role);
                assertEquals(role,GameConstants.getJobName(job.getId()));assertSame(job,Job.getById(job.getId()));count++;
            } else assertNull(ForgeExplorerRoles.nameOf(job.getId()),job.toString());
        }
        assertEquals(42,count);assertEquals("Einherjar",GameConstants.getJobName(112));
        assertEquals("Aran",GameConstants.getJobName(2112));assertNotEquals("Wanderer",GameConstants.getJobName(1000));
    }
}
