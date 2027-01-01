package my.edu.um.fsktm.airdrop.data.local;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;
import my.edu.um.fsktm.airdrop.model.UserProfileEntity;

/**
 * Loads initial Wave 0 FSKTM pilot units, UM campus pins, sample tickets, and demo leaderboard
 * profiles from assets/seed_dispensers.json into Room on first launch.
 */
public class SeedDatabaseCallback extends RoomDatabase.Callback {

    private static final String TAG = "SeedDatabaseCallback";
    private static final String PREFS_NAME = "airdrop_seed_prefs";
    private static final String KEY_SEEDED = "initial_seed_completed_v1";
    private static final String SEED_ASSET_FILE = "seed_dispensers.json";

    private final Context appContext;

    public SeedDatabaseCallback(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
    }

    @Override
    public void onCreate(@NonNull SupportSQLiteDatabase db) {
        super.onCreate(db);
        AirdropDatabase.DATABASE_WRITE_EXECUTOR.execute(() ->
                seedIfNeeded(appContext, AirdropDatabase.getInstance(appContext))
        );
    }

    public static synchronized void seedIfNeeded(@NonNull Context context, @NonNull AirdropDatabase database) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        boolean alreadySeeded = prefs.getBoolean(KEY_SEEDED, false) && database.dispenserDao().countSync() > 0;
        try (InputStream is = context.getApplicationContext().getAssets().open(SEED_ASSET_FILE);
             InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
            Gson gson = new Gson();
            Type rootType = new TypeToken<Map<String, Object>>() {}.getType();
            Map<String, Object> root = gson.fromJson(reader, rootType);
            if (root == null) {
                return;
            }
            database.runInTransaction(() -> {
                if (!alreadySeeded) {
                    if (root.containsKey("dispensers") && database.dispenserDao().countSync() == 0) {
                        Type listType = new TypeToken<List<DispenserEntity>>() {}.getType();
                        List<DispenserEntity> dispensers = gson.fromJson(gson.toJson(root.get("dispensers")), listType);
                        if (dispensers != null && !dispensers.isEmpty()) {
                            database.dispenserDao().upsertAll(dispensers);
                        }
                    }
                    if (root.containsKey("tickets") && database.ticketDao().countSync() == 0) {
                        Type listType = new TypeToken<List<ReportTicketEntity>>() {}.getType();
                        List<ReportTicketEntity> tickets = gson.fromJson(gson.toJson(root.get("tickets")), listType);
                        if (tickets != null && !tickets.isEmpty()) {
                            database.ticketDao().upsertAll(tickets);
                        }
                    }
                }
                if (root.containsKey("users")) {
                    Type listType = new TypeToken<List<UserProfileEntity>>() {}.getType();
                    List<UserProfileEntity> users = gson.fromJson(gson.toJson(root.get("users")), listType);
                    if (users != null) {
                        for (UserProfileEntity seedUser : users) {
                            if (seedUser != null && database.userProfileDao().getUserSync(seedUser.uid) == null) {
                                database.userProfileDao().upsert(seedUser);
                            }
                        }
                    }
                }
            });
            prefs.edit().putBoolean(KEY_SEEDED, true).apply();
        } catch (Exception e) {
            Log.w(TAG, "Unable to load seed_dispensers.json into Room", e);
        }
    }
}
