package my.edu.um.fsktm.airdrop.data.repository;

import android.content.Context;
import androidx.annotation.NonNull;
import my.edu.um.fsktm.airdrop.AirdropApp;
import my.edu.um.fsktm.airdrop.data.local.AirdropDatabase;
import my.edu.um.fsktm.airdrop.sync.NetworkMonitor;
import my.edu.um.fsktm.airdrop.sync.OfflineSyncWorker;

/**
 * Convenience wiring helper for Merge 1 integration: installs all Room + Firebase Default*
 * repositories and starts the NFR 2 NetworkMonitor without requiring Aulia's branch to touch AirdropApp.
 */
public final class AirdropRepositoryProvider {

    private final DispenserRepository dispenserRepository;
    private final TicketRepository ticketRepository;
    private final CheckInRepository checkInRepository;
    private final AuthRepository authRepository;
    private final NetworkMonitor networkMonitor;

    public AirdropRepositoryProvider(@NonNull Context context) {
        Context appContext = context.getApplicationContext();
        AirdropDatabase db = AirdropDatabase.getInstance(appContext);
        this.dispenserRepository = new DefaultDispenserRepository(appContext, db);
        this.ticketRepository = new DefaultTicketRepository(appContext, db);
        this.checkInRepository = new DefaultCheckInRepository(appContext, db, DefaultCheckInRepository.DEFAULT_COOLDOWN_MS);
        this.authRepository = new DefaultAuthRepository(appContext, db);
        this.networkMonitor = new NetworkMonitor(appContext);
    }

    public static AirdropRepositoryProvider wireInto(@NonNull AirdropApp app) {
        AirdropRepositoryProvider provider = new AirdropRepositoryProvider(app);
        app.setDispenserRepository(provider.getDispenserRepository());
        app.setTicketRepository(provider.getTicketRepository());
        app.setCheckInRepository(provider.getCheckInRepository());
        app.setAuthRepository(provider.getAuthRepository());
        provider.getNetworkMonitor().register();
        OfflineSyncWorker.enqueueImmediateSync(app);
        return provider;
    }

    public DispenserRepository getDispenserRepository() {
        return dispenserRepository;
    }

    public TicketRepository getTicketRepository() {
        return ticketRepository;
    }

    public CheckInRepository getCheckInRepository() {
        return checkInRepository;
    }

    public AuthRepository getAuthRepository() {
        return authRepository;
    }

    public NetworkMonitor getNetworkMonitor() {
        return networkMonitor;
    }
}
