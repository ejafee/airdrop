package my.edu.um.fsktm.airdrop.data.local;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import my.edu.um.fsktm.airdrop.model.CheckInEntity;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;
import my.edu.um.fsktm.airdrop.model.DispenserRequestEntity;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;
import my.edu.um.fsktm.airdrop.model.UserProfileEntity;

@Database(
        entities = {
                DispenserEntity.class,
                ReportTicketEntity.class,
                DispenserRequestEntity.class,
                CheckInEntity.class,
                UserProfileEntity.class
        },
        version = 1,
        exportSchema = false
)
public abstract class AirdropDatabase extends RoomDatabase {

    public static final String DATABASE_NAME = "airdrop_db";
    private static final int NUMBER_OF_THREADS = 4;

    public static final ExecutorService DATABASE_WRITE_EXECUTOR =
            Executors.newFixedThreadPool(NUMBER_OF_THREADS);

    private static volatile AirdropDatabase INSTANCE;

    public abstract DispenserDao dispenserDao();

    public abstract TicketDao ticketDao();

    public abstract DispenserRequestDao dispenserRequestDao();

    public abstract CheckInDao checkInDao();

    public abstract UserProfileDao userProfileDao();

    public static AirdropDatabase getInstance(@NonNull Context context) {
        if (INSTANCE == null) {
            synchronized (AirdropDatabase.class) {
                if (INSTANCE == null) {
                    Context appContext = context.getApplicationContext();
                    AirdropDatabase db = Room.databaseBuilder(
                                    appContext,
                                    AirdropDatabase.class,
                                    DATABASE_NAME
                            )
                            .addCallback(new SeedDatabaseCallback(appContext))
                            .fallbackToDestructiveMigration()
                            .build();
                    INSTANCE = db;
                    DATABASE_WRITE_EXECUTOR.execute(() -> SeedDatabaseCallback.seedIfNeeded(appContext, db));
                }
            }
        }
        return INSTANCE;
    }

    @VisibleForTesting
    public static void setInstanceForTesting(AirdropDatabase testInstance) {
        synchronized (AirdropDatabase.class) {
            INSTANCE = testInstance;
        }
    }
}
