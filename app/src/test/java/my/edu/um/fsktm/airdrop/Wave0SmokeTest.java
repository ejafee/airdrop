package my.edu.um.fsktm.airdrop;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;
import my.edu.um.fsktm.airdrop.model.MergeResult;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;

public class Wave0SmokeTest {
    @Test
    public void dispenserDefaultsAndFieldsWork() {
        DispenserEntity d = new DispenserEntity(
                "fsktm_1", "Unit #1", "FSKTM", "Block A", "Level 1",
                "Near DK1 & MM3 Stairs", 3.12825, 101.65055, "WORKING",
                true, true, true, 382, 1766219400000L, "fsktm_1.jpg", true
        );
        assertEquals("FSKTM", d.faculty);
        assertTrue(d.isPilotVerified);
        assertEquals(382, d.bottlesSavedCount);
    }

    @Test
    public void ticketAndMergeResultDefaultsWork() {
        ReportTicketEntity t = new ReportTicketEntity();
        t.id = "UM-4092";
        assertEquals("SUBMITTED", t.status);
        assertEquals(1, t.priorityCount);
        assertFalse(t.isSynced);

        MergeResult mr = new MergeResult(true, "UM-4092", 2);
        assertTrue(mr.merged);
        assertEquals(2, mr.priorityCount);
    }
}
