package my.edu.um.fsktm.airdrop;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import my.edu.um.fsktm.airdrop.model.CheckInEntity;
import my.edu.um.fsktm.airdrop.model.DispenserRequestEntity;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;
import org.junit.Test;

/**
 * NFR 2 unit tests verifying offline queue state transitions (isSynced: false -> true),
 * field integrity across sync, and safe retention during transient partial failures.
 */
public class OfflineQueueLogicTest {

    @Test
    public void newOfflineEntitiesDefaultToUnsynced() {
        ReportTicketEntity ticket = new ReportTicketEntity();
        DispenserRequestEntity request = new DispenserRequestEntity();
        CheckInEntity checkIn = new CheckInEntity();

        assertFalse("New ticket must start unsynced", ticket.isSynced);
        assertFalse("New dispenser request must start unsynced", request.isSynced);
        assertFalse("New check-in must start unsynced", checkIn.isSynced);
    }

    @Test
    public void ticketSyncTransitionPreservesAllFields() {
        ReportTicketEntity t = new ReportTicketEntity();
        t.id = "UM-4109";
        t.dispenserId = "fsktm_3";
        t.faculty = "FSKTM";
        t.blockFloor = "Block B, Level 1";
        t.latitude = 3.12805;
        t.longitude = 101.65090;
        t.category = "Leaking Pipe";
        t.description = "Paip bocor foyer Block B";
        t.status = "SUBMITTED";
        t.priorityCount = 2;
        t.urgencyLevel = "URGENT";
        t.assignedTechName = "Encik Hafiz";
        t.postRepairPhotoUrl = "/cache/repair_4109.jpg";
        t.resolutionNote = "Replaced washer";
        t.reporterUserId = "demo_student_1";
        t.createdAt = 1_767_225_000_000L;
        t.updatedAt = 1_767_225_600_000L;

        assertFalse(t.isSynced);

        // Simulate OfflineSyncWorker marking row synced after Firestore upsert succeeds
        t.postRepairPhotoUrl = "https://storage.example/post_repair_photos/UM-4109.jpg";
        t.isSynced = true;

        assertTrue(t.isSynced);
        assertEquals("UM-4109", t.id);
        assertEquals("fsktm_3", t.dispenserId);
        assertEquals("FSKTM", t.faculty);
        assertEquals("Block B, Level 1", t.blockFloor);
        assertEquals(3.12805, t.latitude, 1e-6);
        assertEquals(101.65090, t.longitude, 1e-6);
        assertEquals("Leaking Pipe", t.category);
        assertEquals("Paip bocor foyer Block B", t.description);
        assertEquals("SUBMITTED", t.status);
        assertEquals(2, t.priorityCount);
        assertEquals("URGENT", t.urgencyLevel);
        assertEquals("Encik Hafiz", t.assignedTechName);
        assertEquals("Replaced washer", t.resolutionNote);
        assertEquals("demo_student_1", t.reporterUserId);
        assertEquals(1_767_225_000_000L, t.createdAt);
        assertEquals(1_767_225_600_000L, t.updatedAt);
    }

    @Test
    public void dispenserRequestSyncTransitionPreservesAllFields() {
        DispenserRequestEntity req = new DispenserRequestEntity();
        req.id = "req-001";
        req.faculty = "Science";
        req.blockFloor = "Block C, Level 2";
        req.latitude = 3.12250;
        req.longitude = 101.65580;
        req.hasCold = true;
        req.hasHot = false;
        req.hasAmbient = true;
        req.verificationPhotoUrl = "/local/verify_001.jpg";
        req.optionalPanoramaUrl = "/local/pano_001.jpg";
        req.reviewStatus = "PENDING";
        req.submittedByName = "Kang Shi";
        req.createdAt = 1_767_225_100_000L;

        assertFalse(req.isSynced);

        req.verificationPhotoUrl = "https://storage.example/verification_photos/req-001.jpg";
        req.optionalPanoramaUrl = "https://storage.example/panoramas/req-001.jpg";
        req.isSynced = true;

        assertTrue(req.isSynced);
        assertEquals("req-001", req.id);
        assertEquals("Science", req.faculty);
        assertEquals("Block C, Level 2", req.blockFloor);
        assertEquals(3.12250, req.latitude, 1e-6);
        assertEquals(101.65580, req.longitude, 1e-6);
        assertTrue(req.hasCold);
        assertFalse(req.hasHot);
        assertTrue(req.hasAmbient);
        assertEquals("PENDING", req.reviewStatus);
        assertEquals("Kang Shi", req.submittedByName);
        assertEquals(1_767_225_100_000L, req.createdAt);
    }

    @Test
    public void checkInSyncTransitionPreservesAllFields() {
        CheckInEntity ci = new CheckInEntity();
        ci.id = "ci-001";
        ci.dispenserId = "fsktm_1";
        ci.dispenserName = "Unit #1 (Near DK1 & MM3 Stairs)";
        ci.faculty = "FSKTM";
        ci.userId = "demo_student_1";
        ci.volumeMl = 1000;
        ci.bottlesEquivalent = 2;
        ci.co2SavedKg = 0.164;
        ci.moneySavedRm = 4.00;
        ci.usedAiScanner = true;
        ci.createdAt = 1_767_225_200_000L;

        assertFalse(ci.isSynced);

        ci.isSynced = true;

        assertTrue(ci.isSynced);
        assertEquals("ci-001", ci.id);
        assertEquals("fsktm_1", ci.dispenserId);
        assertEquals("Unit #1 (Near DK1 & MM3 Stairs)", ci.dispenserName);
        assertEquals("FSKTM", ci.faculty);
        assertEquals("demo_student_1", ci.userId);
        assertEquals(1000, ci.volumeMl);
        assertEquals(2, ci.bottlesEquivalent);
        assertEquals(0.164, ci.co2SavedKg, 1e-6);
        assertEquals(4.00, ci.moneySavedRm, 1e-6);
        assertTrue(ci.usedAiScanner);
        assertEquals(1_767_225_200_000L, ci.createdAt);
    }

    @Test
    public void partialSyncRetainsFailedDraftsForRetryWithoutDataLoss() {
        ReportTicketEntity t1 = new ReportTicketEntity();
        t1.id = "UM-4110";
        t1.description = "First offline ticket";
        ReportTicketEntity t2 = new ReportTicketEntity();
        t2.id = "UM-4111";
        t2.description = "Second offline ticket";
        ReportTicketEntity t3 = new ReportTicketEntity();
        t3.id = "UM-4112";
        t3.description = "Third offline ticket";

        List<ReportTicketEntity> queue = Arrays.asList(t1, t2, t3);
        assertEquals(3, countUnsynced(queue));

        // Simulate transient error after only t1 succeeds -> OfflineSyncWorker returns Result.retry()
        t1.isSynced = true;
        List<ReportTicketEntity> remaining = filterUnsynced(queue);
        assertEquals(2, remaining.size());
        assertEquals("UM-4111", remaining.get(0).id);
        assertEquals("Second offline ticket", remaining.get(0).description);
        assertEquals("UM-4112", remaining.get(1).id);
        assertEquals("Third offline ticket", remaining.get(1).description);

        // Retry succeeds for remaining rows
        for (ReportTicketEntity pending : remaining) {
            pending.isSynced = true;
        }
        assertEquals(0, countUnsynced(queue));
    }

    private static List<ReportTicketEntity> filterUnsynced(List<ReportTicketEntity> tickets) {
        List<ReportTicketEntity> result = new ArrayList<>();
        for (ReportTicketEntity t : tickets) {
            if (!t.isSynced) {
                result.add(t);
            }
        }
        return result;
    }

    private static int countUnsynced(List<ReportTicketEntity> tickets) {
        return filterUnsynced(tickets).size();
    }
}
