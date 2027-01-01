package my.edu.um.fsktm.airdrop;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.util.Log;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import my.edu.um.fsktm.airdrop.data.local.AirdropDatabase;
import my.edu.um.fsktm.airdrop.data.local.DispenserDao;
import my.edu.um.fsktm.airdrop.data.local.TicketDao;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Instrumentation & NFR benchmark tests against an in-memory AirdropDatabase (Room):
 * - Verifies all 4 FSKTM seeded pilot dispensers and 3 UM campus pins load from assets/seed_dispensers.json.
 * - Verifies FR 1.3 atomic bottlesSavedCount increment and lastVerifiedAt timestamp update.
 * - Measures Room query latency against the NFR 1 target (<= 2,500 ms).
 * - Verifies NFR 2 local offline ticket persistence and isSynced transition without data loss.
 */
@RunWith(AndroidJUnit4.class)
public class RoomDispenserDaoTest {

    private static final String TAG = "AirdropBenchmark";
    private static final long NFR1_LIMIT_MS = 2500L;

    private AirdropDatabase db;
    private DispenserDao dispenserDao;
    private TicketDao ticketDao;

    @Before
    public void setUp() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AirdropDatabase.class)
                .allowMainThreadQueries()
                .build();
        dispenserDao = db.dispenserDao();
        ticketDao = db.ticketDao();
        seedFromAsset(context);
    }

    @After
    public void tearDown() {
        if (db != null) {
            db.close();
        }
    }

    @Test
    public void seededFsktmPilotDispensersLoadCleanly() throws InterruptedException {
        List<DispenserEntity> all = dispenserDao.getAllDispensersSync();
        assertEquals("Expected 4 FSKTM + 3 UM campus seeded dispensers", 7, all.size());

        List<DispenserEntity> fsktm = awaitValue(dispenserDao.getFsktmDispensers());
        assertNotNull(fsktm);
        assertEquals("Expected exactly 4 FSKTM pilot dispensers", 4, fsktm.size());

        int workingCount = 0;
        for (DispenserEntity d : fsktm) {
            assertEquals("FSKTM", d.faculty);
            assertTrue("Pilot flag must be true for " + d.id, d.isPilotVerified);
            if ("WORKING".equals(d.status)) {
                workingCount++;
            }
        }
        assertEquals("Expected 3 WORKING and 1 MAINTENANCE FSKTM units", 3, workingCount);
        assertEquals("MAINTENANCE", dispenserDao.getDispenserByIdSync("fsktm_4").status);
    }

    @Test
    public void incrementBottlesAndVerifyUpdatesAtomicallyForFr13() {
        DispenserEntity before = dispenserDao.getDispenserByIdSync("fsktm_1");
        DispenserEntity otherBefore = dispenserDao.getDispenserByIdSync("fsktm_2");
        assertNotNull(before);
        assertNotNull(otherBefore);

        long newTimestamp = before.lastVerifiedAt + 60_000L;
        int rowsUpdated = dispenserDao.incrementBottlesAndVerify("fsktm_1", 2, newTimestamp);
        assertEquals(1, rowsUpdated);

        DispenserEntity after = dispenserDao.getDispenserByIdSync("fsktm_1");
        DispenserEntity otherAfter = dispenserDao.getDispenserByIdSync("fsktm_2");
        assertEquals(before.bottlesSavedCount + 2, after.bottlesSavedCount);
        assertEquals(newTimestamp, after.lastVerifiedAt);
        assertEquals(otherBefore.bottlesSavedCount, otherAfter.bottlesSavedCount);
    }

    @Test
    public void roomQueryLatencyMeetsNfr1Threshold() {
        // Measure single cold-ish read + 100 repeated reads against NFR 1 (<= 2,500 ms)
        long singleStartNs = System.nanoTime();
        List<DispenserEntity> all = dispenserDao.getAllDispensersSync();
        long singleMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - singleStartNs);

        long batchStartNs = System.nanoTime();
        for (int i = 0; i < 100; i++) {
            assertEquals(7, dispenserDao.getAllDispensersSync().size());
            assertNotNull(dispenserDao.getDispenserByIdSync("fsktm_1"));
            assertNotNull(ticketDao.getOpenTickets());
        }
        long batchMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - batchStartNs);

        Log.i(TAG, "NFR1 single getAllDispensersSync=" + singleMs + " ms (rows=" + all.size()
                + "), 300 mixed queries=" + batchMs + " ms");

        assertTrue("Single Room query took " + singleMs + " ms (limit " + NFR1_LIMIT_MS + " ms)",
                singleMs < NFR1_LIMIT_MS);
        assertTrue("300 mixed Room queries took " + batchMs + " ms (limit " + NFR1_LIMIT_MS + " ms)",
                batchMs < NFR1_LIMIT_MS);
    }

    @Test
    public void offlineTicketQueuePersistsAndTransitionsToSynced() {
        ReportTicketEntity offline = new ReportTicketEntity();
        offline.id = "UM-9901";
        offline.dispenserId = "fsktm_2";
        offline.faculty = "FSKTM";
        offline.blockFloor = "Block A, Level 2";
        offline.latitude = 3.12835;
        offline.longitude = 101.65070;
        offline.category = "No Water";
        offline.description = "Tiada air MM2 (offline draft test)";
        offline.status = "SUBMITTED";
        offline.priorityCount = 1;
        offline.urgencyLevel = "URGENT";
        offline.reporterUserId = "demo_student_1";
        offline.createdAt = 1_767_225_600_000L;
        offline.updatedAt = 1_767_225_600_000L;
        offline.isSynced = false;

        long writeStartNs = System.nanoTime();
        ticketDao.upsert(offline);
        List<ReportTicketEntity> unsynced = ticketDao.getUnsyncedTickets();
        long localMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - writeStartNs);

        assertEquals(1, unsynced.size());
        assertEquals("UM-9901", unsynced.get(0).id);
        assertFalse(unsynced.get(0).isSynced);
        Log.i(TAG, "NFR2 local offline queue write+read=" + localMs + " ms");

        ticketDao.markSynced("UM-9901");
        assertTrue(ticketDao.getUnsyncedTickets().isEmpty());

        ReportTicketEntity persisted = ticketDao.getTicketByIdSync("UM-9901");
        assertNotNull(persisted);
        assertTrue(persisted.isSynced);
        assertEquals("Tiada air MM2 (offline draft test)", persisted.description);
        assertEquals(3.12835, persisted.latitude, 1e-6);
    }

    private void seedFromAsset(Context context) throws Exception {
        try (InputStream is = context.getAssets().open("seed_dispensers.json");
             InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
            Gson gson = new Gson();
            Type rootType = new TypeToken<Map<String, Object>>() {}.getType();
            Map<String, Object> root = gson.fromJson(reader, rootType);
            if (root == null) return;

            if (root.containsKey("dispensers")) {
                Type listType = new TypeToken<List<DispenserEntity>>() {}.getType();
                List<DispenserEntity> dispensers = gson.fromJson(gson.toJson(root.get("dispensers")), listType);
                if (dispensers != null) {
                    dispenserDao.upsertAll(dispensers);
                }
            }
            if (root.containsKey("tickets")) {
                Type listType = new TypeToken<List<ReportTicketEntity>>() {}.getType();
                List<ReportTicketEntity> tickets = gson.fromJson(gson.toJson(root.get("tickets")), listType);
                if (tickets != null) {
                    ticketDao.upsertAll(tickets);
                }
            }
        }
    }

    private static <T> T awaitValue(LiveData<T> liveData) throws InterruptedException {
        AtomicReference<T> result = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Observer<T> observer = value -> {
            result.set(value);
            latch.countDown();
        };
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> liveData.observeForever(observer));
        try {
            assertTrue("Timed out waiting for LiveData value", latch.await(3, TimeUnit.SECONDS));
            return result.get();
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> liveData.removeObserver(observer));
        }
    }
}
