package my.edu.um.fsktm.airdrop.ui.report;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Collections;
import my.edu.um.fsktm.airdrop.data.repository.DefaultTicketRepository;
import my.edu.um.fsktm.airdrop.model.MergeResult;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;
import my.edu.um.fsktm.airdrop.sync.GeoUtils;
import org.junit.Test;

/**
 * Unit tests for ReportRules required-field validation (FR 1.4, FR 2.1), confirmation messages
 * (FR 2.2, NFR 2), and the 5-meter duplicate distance merge rule.
 */
public class ReportRulesTest {

    @Test
    public void faultValidationRequiresPinBlockFloorAndCategory() {
        assertNotNull(ReportRules.faultProblem(false, "Block A, L1", "Leaking Pipe"));
        assertNotNull(ReportRules.faultProblem(true, "   ", "Leaking Pipe"));
        assertNotNull(ReportRules.faultProblem(true, "Block A, L1", null));
        assertNull(ReportRules.faultProblem(true, "Block A, L1", "Leaking Pipe"));
    }

    @Test
    public void dispenserValidationRequiresPinBlockFloorWaterTypeAndPhoto() {
        assertNotNull(ReportRules.dispenserProblem(false, "Block B, L1", true, true));
        assertNotNull(ReportRules.dispenserProblem(true, "", true, true));
        assertNotNull(ReportRules.dispenserProblem(true, "Block B, L1", false, true));
        assertNotNull(ReportRules.dispenserProblem(true, "Block B, L1", true, false));
        assertNull(ReportRules.dispenserProblem(true, "Block B, L1", true, true));
    }

    @Test
    public void sentMessagesReflectMergeAndOfflineStatus() {
        MergeResult merged = new MergeResult(true, "UM-4092", 3);
        String onlineMerged = ReportRules.faultSentMessage(merged, true);
        assertTrue(onlineMerged.contains("Merged with existing ticket #UM-4092"));
        assertFalse(onlineMerged.contains(NetworkStatus.SAVED_OFFLINE));

        MergeResult created = new MergeResult(false, "UM-4105", 1);
        String offlineCreated = ReportRules.faultSentMessage(created, false);
        assertTrue(offlineCreated.contains("Ticket #UM-4105 created."));
        assertTrue(offlineCreated.contains(NetworkStatus.SAVED_OFFLINE));

        assertEquals("New dispenser sent for review.", ReportRules.dispenserSentMessage(true));
        assertEquals(NetworkStatus.SAVED_OFFLINE, ReportRules.dispenserSentMessage(false));
    }

    @Test
    public void fiveMeterDuplicateDistanceMergeRuleMatchesOnlyWithinRadius() {
        double lat = 3.12825;
        double lng = 101.65055;

        ReportTicketEntity existing = new ReportTicketEntity();
        existing.id = "UM-4093";
        existing.dispenserId = "fsktm_1";
        existing.category = "Leaking Pipe";
        existing.status = "SUBMITTED";
        existing.latitude = lat;
        existing.longitude = lng;

        ReportTicketEntity within5m = new ReportTicketEntity();
        within5m.id = "UM-4100";
        within5m.category = "Low Pressure";
        within5m.status = "SUBMITTED";
        within5m.latitude = lat + 0.00003; // ~3.34 m north
        within5m.longitude = lng;

        ReportTicketEntity outside5m = new ReportTicketEntity();
        outside5m.id = "UM-4101";
        outside5m.category = "No Water";
        outside5m.status = "SUBMITTED";
        outside5m.latitude = lat + 0.00006; // ~6.67 m north
        outside5m.longitude = lng;

        assertTrue(GeoUtils.isWithinMergeRadius(lat, lng, within5m.latitude, within5m.longitude));
        assertFalse(GeoUtils.isWithinMergeRadius(lat, lng, outside5m.latitude, outside5m.longitude));
        assertNotNull(DefaultTicketRepository.findDuplicateOpenTicket(within5m, Collections.singletonList(existing)));
        assertNull(DefaultTicketRepository.findDuplicateOpenTicket(outside5m, Collections.singletonList(existing)));
    }
}
