package my.edu.um.fsktm.airdrop.ui.admin;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import my.edu.um.fsktm.airdrop.AirdropApp;
import my.edu.um.fsktm.airdrop.ai.AiService;
import my.edu.um.fsktm.airdrop.ai.GeminiAiService;
import my.edu.um.fsktm.airdrop.ai.LocalFallbackSummarizer;
import my.edu.um.fsktm.airdrop.ai.StubAiService;
import my.edu.um.fsktm.airdrop.data.repository.AuthRepository;
import my.edu.um.fsktm.airdrop.data.repository.DispenserRepository;
import my.edu.um.fsktm.airdrop.data.repository.TicketRepository;
import my.edu.um.fsktm.airdrop.model.AiSummaryResult;
import my.edu.um.fsktm.airdrop.model.Callback;
import my.edu.um.fsktm.airdrop.model.DispenserRequestEntity;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;
import my.edu.um.fsktm.airdrop.model.UserProfileEntity;

/**
 * ViewModel for Module 5 (Admin / JPPHB Dashboard) and Module 3 AI summary state.
 */
public class AdminViewModel extends AndroidViewModel {
    private final TicketRepository ticketRepository;
    private final DispenserRepository dispenserRepository;
    private final AuthRepository authRepository;
    private final AiService aiService;

    private final MutableLiveData<AiSummaryResult> aiSummaryLive = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isSummarizingLive = new MutableLiveData<>(false);
    private final MutableLiveData<String> statusMessageLive = new MutableLiveData<>();

    public AdminViewModel(@NonNull Application application) {
        super(application);
        AirdropApp app = (AirdropApp) application;
        this.ticketRepository = app.getTicketRepository();
        this.dispenserRepository = app.getDispenserRepository();
        this.authRepository = app.getAuthRepository();

        AiService configured = app.getAiService();
        if (configured == null || configured instanceof StubAiService) {
            this.aiService = new GeminiAiService();
        } else {
            this.aiService = configured;
        }
    }

    public LiveData<List<ReportTicketEntity>> getAllTickets() {
        return ticketRepository.getAllTickets();
    }

    public LiveData<List<DispenserRequestEntity>> getPendingDispenserRequests() {
        return dispenserRepository.getPendingDispenserRequests();
    }

    public LiveData<UserProfileEntity> getCurrentUser() {
        return authRepository.getCurrentUser();
    }

    public LiveData<AiSummaryResult> getAiSummary() {
        return aiSummaryLive;
    }

    public LiveData<Boolean> getIsSummarizing() {
        return isSummarizingLive;
    }

    public LiveData<String> getStatusMessage() {
        return statusMessageLive;
    }

    public void refreshAiSummary(List<ReportTicketEntity> allTickets) {
        isSummarizingLive.setValue(true);
        List<ReportTicketEntity> openTickets = LocalFallbackSummarizer.filterOpenTickets(allTickets);
        aiService.summarizeTickets(openTickets, new Callback<AiSummaryResult>() {
            @Override
            public void onSuccess(AiSummaryResult result) {
                isSummarizingLive.postValue(false);
                aiSummaryLive.postValue(result);
            }

            @Override
            public void onError(String message) {
                isSummarizingLive.postValue(false);
                aiSummaryLive.postValue(LocalFallbackSummarizer.summarize(openTickets));
                statusMessageLive.postValue(message);
            }
        });
    }

    public int computeOpenTicketsCount(List<ReportTicketEntity> tickets) {
        return LocalFallbackSummarizer.filterOpenTickets(tickets).size();
    }

    public List<ReportTicketEntity> sortTicketsForQueue(List<ReportTicketEntity> tickets) {
        List<ReportTicketEntity> sorted = new ArrayList<>();
        if (tickets == null) return sorted;
        for (ReportTicketEntity t : tickets) {
            if (t != null) sorted.add(t);
        }
        sorted.sort(Comparator
                .comparingInt((ReportTicketEntity t) -> "RESOLVED".equalsIgnoreCase(t.status) ? 1 : 0)
                .thenComparingInt(t -> {
                    if ("RESOLVED".equalsIgnoreCase(t.status)) return 0;
                    String urgency = (t.urgencyLevel != null && !t.urgencyLevel.trim().isEmpty())
                            ? t.urgencyLevel.trim().toUpperCase(Locale.ROOT)
                            : LocalFallbackSummarizer.classifyUrgency(t);
                    if ("URGENT".equals(urgency)) return 0;
                    if ("MODERATE".equals(urgency)) return 1;
                    return 2;
                })
                .thenComparingInt(t -> "RESOLVED".equalsIgnoreCase(t.status) ? 0 : -Math.max(1, t.priorityCount))
                .thenComparingLong(t -> "RESOLVED".equalsIgnoreCase(t.status) ? -t.updatedAt : -t.createdAt));
        return sorted;
    }

    public String computeAvgFixTimeLabel(List<ReportTicketEntity> tickets) {
        if (tickets == null || tickets.isEmpty()) return "--";
        long totalDurationMs = 0L;
        int resolvedCount = 0;
        for (ReportTicketEntity t : tickets) {
            if (t == null) continue;
            if ("RESOLVED".equalsIgnoreCase(t.status) && t.updatedAt > t.createdAt && t.createdAt > 0L) {
                totalDurationMs += (t.updatedAt - t.createdAt);
                resolvedCount++;
            }
        }
        if (resolvedCount == 0) return "--";
        long avgMinutes = Math.max(1L, (totalDurationMs / resolvedCount) / 60_000L);
        if (avgMinutes < 60L) {
            return avgMinutes + "m";
        }
        double avgHours = avgMinutes / 60.0;
        if (avgHours == Math.floor(avgHours)) {
            return ((long) avgHours) + "h";
        }
        return String.format(Locale.US, "%.1fh", avgHours);
    }

    public void assignTechnician(String ticketId, String techName, Callback<Void> cb) {
        ticketRepository.assignTechnician(ticketId, techName, cb);
    }

    public void resolveTicket(String ticketId, String localPhotoPath, String note, Callback<Void> cb) {
        ticketRepository.resolveTicket(ticketId, localPhotoPath, note, cb);
    }

    public void reviewDispenserRequest(String requestId, boolean approve, Callback<Void> cb) {
        dispenserRepository.reviewDispenserRequest(requestId, approve, cb);
    }

    public void toggleDemoAdminMode(boolean isAdmin) {
        authRepository.toggleDemoAdminMode(isAdmin);
    }

    public void signOut() {
        authRepository.signOut();
    }
}
