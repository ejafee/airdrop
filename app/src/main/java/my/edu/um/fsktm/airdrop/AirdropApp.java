package my.edu.um.fsktm.airdrop;

import android.app.Application;
import my.edu.um.fsktm.airdrop.ai.AiService;
import my.edu.um.fsktm.airdrop.ai.GeminiAiService;
import my.edu.um.fsktm.airdrop.data.repository.AirdropRepositoryProvider;
import my.edu.um.fsktm.airdrop.data.repository.AuthRepository;
import my.edu.um.fsktm.airdrop.data.repository.CheckInRepository;
import my.edu.um.fsktm.airdrop.data.repository.DispenserRepository;
import my.edu.um.fsktm.airdrop.data.repository.TicketRepository;

public class AirdropApp extends Application {
    private DispenserRepository dispenserRepository;
    private TicketRepository ticketRepository;
    private CheckInRepository checkInRepository;
    private AuthRepository authRepository;
    private AiService aiService;

    @Override
    public void onCreate() {
        super.onCreate();
        AirdropRepositoryProvider.wireInto(this);
        aiService = new GeminiAiService();
    }

    public DispenserRepository getDispenserRepository() { return dispenserRepository; }
    public TicketRepository getTicketRepository() { return ticketRepository; }
    public CheckInRepository getCheckInRepository() { return checkInRepository; }
    public AuthRepository getAuthRepository() { return authRepository; }
    public AiService getAiService() { return aiService; }

    public void setDispenserRepository(DispenserRepository repo) { this.dispenserRepository = repo; }
    public void setTicketRepository(TicketRepository repo) { this.ticketRepository = repo; }
    public void setCheckInRepository(CheckInRepository repo) { this.checkInRepository = repo; }
    public void setAuthRepository(AuthRepository repo) { this.authRepository = repo; }
    public void setAiService(AiService service) { this.aiService = service; }
}
