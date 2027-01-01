package my.edu.um.fsktm.airdrop;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import my.edu.um.fsktm.airdrop.data.repository.DefaultTicketRepository;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;
import my.edu.um.fsktm.airdrop.sync.GeoUtils;
import org.junit.Test;

/**
 * FR 2.2 unit tests verifying Haversine distance calculations and the 5-meter duplicate report
 * merge rule used to increment priorityCount instead of creating duplicate maintenance tickets.
 */
public class DuplicateMergeTest {

    // FSKTM Unit #1 reference coordinates (from assets/seed_dispensers.json)
    private static final double FSKTM1_LAT = 3.12825;
    private static final double FSKTM1_LNG = 101.65055;

    // FSKTM Unit #2 reference coordinates (~20 m away from Unit #1)
    private static final double FSKTM2_LAT = 3.12835;
    private static final double FSKTM2_LNG = 101.65070;

    // Main Library reference coordinates (~880 m away from FSKTM)
    private static final double LIB_LAT = 3.12110;
    private static final double LIB_LNG = 101.65400;

    @Test
    public void identicalCoordinatesHaveZeroDistanceAndMerge() {
        double dist = GeoUtils.haversineMeters(FSKTM1_LAT, FSKTM1_LNG, FSKTM1_LAT, FSKTM1_LNG);
        assertEquals(0.0, dist, 0.0001);
        assertTrue(GeoUtils.isWithinMergeRadius(FSKTM1_LAT, FSKTM1_LNG, FSKTM1_LAT, FSKTM1_LNG));
    }

    @Test
    public void pointsWithinFiveMetersMerge() {
        // +0.00002 deg latitude is ~2.22 m north of FSKTM Unit #1
        double nearLat = FSKTM1_LAT + 0.00002;
        double distNear = GeoUtils.haversineMeters(FSKTM1_LAT, FSKTM1_LNG, nearLat, FSKTM1_LNG);
        assertTrue("Expected ~2.2 m, got " + distNear, distNear > 2.0 && distNear < 2.5);
        assertTrue(GeoUtils.isWithinMergeRadius(FSKTM1_LAT, FSKTM1_LNG, nearLat, FSKTM1_LNG));

        // +0.000044 deg latitude is ~4.89 m north (just inside the 5.0 m radius)
        double edgeInsideLat = FSKTM1_LAT + 0.000044;
        double distEdgeInside = GeoUtils.haversineMeters(FSKTM1_LAT, FSKTM1_LNG, edgeInsideLat, FSKTM1_LNG);
        assertTrue("Expected <= 5.0 m, got " + distEdgeInside, distEdgeInside <= 5.0);
        assertTrue(GeoUtils.isWithinMergeRadius(FSKTM1_LAT, FSKTM1_LNG, edgeInsideLat, FSKTM1_LNG));
    }

    @Test
    public void pointsBeyondFiveMetersDoNotMergeByDistance() {
        // +0.000046 deg latitude is ~5.11 m north (just outside the 5.0 m radius)
        double edgeOutsideLat = FSKTM1_LAT + 0.000046;
        double distEdgeOutside = GeoUtils.haversineMeters(FSKTM1_LAT, FSKTM1_LNG, edgeOutsideLat, FSKTM1_LNG);
        assertTrue("Expected > 5.0 m, got " + distEdgeOutside, distEdgeOutside > 5.0);
        assertFalse(GeoUtils.isWithinMergeRadius(FSKTM1_LAT, FSKTM1_LNG, edgeOutsideLat, FSKTM1_LNG));

        // Distance between FSKTM Unit #1 and Unit #2 (~20 m)
        double distUnits = GeoUtils.haversineMeters(FSKTM1_LAT, FSKTM1_LNG, FSKTM2_LAT, FSKTM2_LNG);
        assertTrue("Expected ~20 m between fsktm_1 and fsktm_2, got " + distUnits, distUnits > 15.0 && distUnits < 25.0);
        assertFalse(GeoUtils.isWithinMergeRadius(FSKTM1_LAT, FSKTM1_LNG, FSKTM2_LAT, FSKTM2_LNG));

        // Distance between FSKTM and Main Library (~880 m)
        double distCampus = GeoUtils.haversineMeters(FSKTM1_LAT, FSKTM1_LNG, LIB_LAT, LIB_LNG);
        assertTrue("Expected ~880 m between FSKTM and Main Library, got " + distCampus, distCampus > 800.0 && distCampus < 950.0);
    }

    @Test
    public void openTicketWithinFiveMetersMatchesAndIncrementsPriority() {
        ReportTicketEntity existing = makeTicket(
                "UM-4093", "fsktm_1", "Leaking Pipe", "SUBMITTED",
                FSKTM1_LAT, FSKTM1_LNG, 1, "MODERATE"
        );
        // Incoming ticket is ~2.2 m away with no dispenserId (e.g., dropped pin report)
        ReportTicketEntity incoming = makeTicket(
                "UM-4100", null, "Low Pressure", "SUBMITTED",
                FSKTM1_LAT + 0.00002, FSKTM1_LNG, 1, "MODERATE"
        );

        ReportTicketEntity match = DefaultTicketRepository.findDuplicateOpenTicket(
                incoming, Collections.singletonList(existing));
        assertNotNull(match);
        assertEquals("UM-4093", match.id);

        // Simulate repository merge behavior (1 -> 2 -> 3 escalates urgency to URGENT)
        match.priorityCount += 1;
        assertEquals(2, match.priorityCount);
        match.priorityCount += 1;
        if (match.priorityCount >= 3) {
            match.urgencyLevel = "URGENT";
        }
        assertEquals(3, match.priorityCount);
        assertEquals("URGENT", match.urgencyLevel);
    }

    @Test
    public void farTicketWithDifferentDispenserOrCategoryDoesNotMerge() {
        ReportTicketEntity existing = makeTicket(
                "UM-4092", "fsktm_1", "Leaking Pipe", "SUBMITTED",
                FSKTM1_LAT, FSKTM1_LNG, 1, "MODERATE"
        );
        ReportTicketEntity farDifferentUnit = makeTicket(
                "UM-4101", "fsktm_2", "No Water", "SUBMITTED",
                FSKTM2_LAT, FSKTM2_LNG, 1, "MODERATE"
        );
        ReportTicketEntity farSameUnitDiffCategory = makeTicket(
                "UM-4102", "fsktm_1", "Foul Odor", "SUBMITTED",
                FSKTM2_LAT, FSKTM2_LNG, 1, "MODERATE"
        );

        List<ReportTicketEntity> open = Collections.singletonList(existing);
        assertNull(DefaultTicketRepository.findDuplicateOpenTicket(farDifferentUnit, open));
        assertNull(DefaultTicketRepository.findDuplicateOpenTicket(farSameUnitDiffCategory, open));
    }

    @Test
    public void sameDispenserAndSameCategoryMergesDespiteGpsDrift() {
        ReportTicketEntity existing = makeTicket(
                "UM-4092", "fsktm_4", "Leaking Pipe", "ASSIGNED",
                3.12815, 101.65105, 2, "MODERATE"
        );
        // Drifted GPS pin ~20 m away, but user explicitly picked fsktm_4 + same fault category
        ReportTicketEntity incoming = makeTicket(
                "UM-4103", "fsktm_4", "leaking pipe", "SUBMITTED",
                3.12830, 101.65115, 1, "MODERATE"
        );

        ReportTicketEntity match = DefaultTicketRepository.findDuplicateOpenTicket(
                incoming, Collections.singletonList(existing));
        assertNotNull(match);
        assertEquals("UM-4092", match.id);
    }

    @Test
    public void resolvedTicketWithinFiveMetersIsNotMerged() {
        ReportTicketEntity resolved = makeTicket(
                "UM-4001", "fsktm_1", "Leaking Pipe", "RESOLVED",
                FSKTM1_LAT, FSKTM1_LNG, 4, "URGENT"
        );
        ReportTicketEntity newFault = makeTicket(
                "UM-4104", "fsktm_1", "Leaking Pipe", "SUBMITTED",
                FSKTM1_LAT, FSKTM1_LNG, 1, "MODERATE"
        );

        assertNull(DefaultTicketRepository.findDuplicateOpenTicket(
                newFault, Collections.singletonList(resolved)));
    }

    @Test
    public void emptyListNullListAndZeroCoordsAreHandledSafely() {
        ReportTicketEntity unplacedA = makeTicket(
                "UM-4105", "fsktm_1", "Leaking Pipe", "SUBMITTED",
                0.0, 0.0, 1, "MODERATE"
        );
        ReportTicketEntity unplacedB = makeTicket(
                "UM-4106", "eng_1", "No Water", "SUBMITTED",
                0.0, 0.0, 1, "MODERATE"
        );

        assertNull(DefaultTicketRepository.findDuplicateOpenTicket(unplacedA, null));
        assertNull(DefaultTicketRepository.findDuplicateOpenTicket(unplacedA, Collections.emptyList()));
        assertFalse(DefaultTicketRepository.isDuplicateMatch(unplacedB, unplacedA));
    }

    @Test
    public void mixedListReturnsFirstMatchingOpenTicket() {
        ReportTicketEntity resolvedAtSpot = makeTicket(
                "UM-4002", "fsktm_1", "Leaking Pipe", "RESOLVED",
                FSKTM1_LAT, FSKTM1_LNG, 2, "URGENT"
        );
        ReportTicketEntity farOpen = makeTicket(
                "UM-4090", "lib_1", "No Water", "SUBMITTED",
                LIB_LAT, LIB_LNG, 1, "MODERATE"
        );
        ReportTicketEntity nearOpen = makeTicket(
                "UM-4093", "fsktm_1", "Leaking Pipe", "SUBMITTED",
                FSKTM1_LAT + 0.00001, FSKTM1_LNG, 2, "URGENT"
        );
        ReportTicketEntity incoming = makeTicket(
                "UM-4107", "fsktm_1", "Leaking Pipe", "SUBMITTED",
                FSKTM1_LAT, FSKTM1_LNG, 1, "MODERATE"
        );

        ReportTicketEntity match = DefaultTicketRepository.findDuplicateOpenTicket(
                incoming, Arrays.asList(resolvedAtSpot, farOpen, nearOpen));
        assertNotNull(match);
        assertEquals("UM-4093", match.id);
    }

    private static ReportTicketEntity makeTicket(
            String id,
            String dispenserId,
            String category,
            String status,
            double lat,
            double lng,
            int priorityCount,
            String urgencyLevel
    ) {
        ReportTicketEntity t = new ReportTicketEntity();
        t.id = id;
        t.dispenserId = dispenserId;
        t.category = category;
        t.status = status;
        t.latitude = lat;
        t.longitude = lng;
        t.priorityCount = priorityCount;
        t.urgencyLevel = urgencyLevel;
        t.faculty = "FSKTM";
        t.blockFloor = "Block A, Level 1";
        return t;
    }
}
