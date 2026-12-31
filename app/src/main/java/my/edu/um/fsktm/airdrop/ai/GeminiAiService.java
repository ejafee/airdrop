package my.edu.um.fsktm.airdrop.ai;

import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import my.edu.um.fsktm.airdrop.BuildConfig;
import my.edu.um.fsktm.airdrop.model.AiSummaryResult;
import my.edu.um.fsktm.airdrop.model.BottleScanResult;
import my.edu.um.fsktm.airdrop.model.Callback;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Gemini REST API client (Module 3: FR 3.1, FR 3.2, FR 3.3).
 * Uses a single OkHttpClient with 15s timeouts and falls back cleanly to
 * {@link LocalFallbackSummarizer} whenever the API key is missing, offline, or parsing fails.
 */
public class GeminiAiService implements AiService {
    private static final String ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent";
    private static final MediaType JSON_MEDIA_TYPE =
            MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient httpClient;
    private final Gson gson;
    private final ExecutorService executor;
    private final Handler mainHandler;

    public GeminiAiService() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .build();
        this.gson = new Gson();
        this.executor = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    @Override
    public void summarizeTickets(List<ReportTicketEntity> openTickets, Callback<AiSummaryResult> cb) {
        if (cb == null) return;
        List<ReportTicketEntity> filteredOpen = LocalFallbackSummarizer.filterOpenTickets(openTickets);
        AiSummaryResult fallback = LocalFallbackSummarizer.summarize(filteredOpen);

        if (filteredOpen.isEmpty() || !hasValidApiKey()) {
            postSuccess(cb, fallback);
            return;
        }

        executor.execute(() -> {
            try {
                JsonObject requestBody = buildSummaryRequestBody(filteredOpen);
                String rawText = executeGeminiRequest(requestBody);
                AiSummaryResult parsed = parseSummaryResponse(rawText);
                if (parsed != null) {
                    postSuccess(cb, parsed);
                } else {
                    postSuccess(cb, fallback);
                }
            } catch (Exception ignored) {
                postSuccess(cb, fallback);
            }
        });
    }

    @Override
    public void estimateBottleFromImage(byte[] jpegBytes, Callback<BottleScanResult> cb) {
        if (cb == null) return;
        if (jpegBytes == null || jpegBytes.length == 0) {
            postSuccess(cb, LocalFallbackSummarizer.buildOfflineBottleFallback(
                    "No image provided, select volume manually"));
            return;
        }
        if (!hasValidApiKey()) {
            postSuccess(cb, LocalFallbackSummarizer.buildOfflineBottleFallback(
                    "Scan unavailable offline, select volume manually"));
            return;
        }

        executor.execute(() -> {
            try {
                JsonObject requestBody = buildBottleRequestBody(jpegBytes);
                String rawText = executeGeminiRequest(requestBody);
                BottleScanResult parsed = parseBottleResponse(rawText);
                if (parsed != null) {
                    postSuccess(cb, parsed);
                } else {
                    postSuccess(cb, LocalFallbackSummarizer.buildOfflineBottleFallback(
                            "Scan unavailable offline, select volume manually"));
                }
            } catch (Exception ignored) {
                postSuccess(cb, LocalFallbackSummarizer.buildOfflineBottleFallback(
                        "Scan unavailable offline, select volume manually"));
            }
        });
    }

    private boolean hasValidApiKey() {
        String key = BuildConfig.GEMINI_API_KEY;
        if (key == null) return false;
        String trimmed = key.trim();
        if (trimmed.isEmpty()) return false;
        String upper = trimmed.toUpperCase(java.util.Locale.ROOT);
        return !upper.contains("YOUR_") && !upper.contains("PLACEHOLDER");
    }

    private String executeGeminiRequest(JsonObject payload) throws IOException {
        RequestBody body = RequestBody.create(gson.toJson(payload), JSON_MEDIA_TYPE);
        Request request = new Request.Builder()
                .url(ENDPOINT)
                .addHeader("x-goog-api-key", BuildConfig.GEMINI_API_KEY.trim())
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new IOException("Gemini request unsuccessful: HTTP " + response.code());
            }
            String responseJson = response.body().string();
            JsonObject root = JsonParser.parseString(responseJson).getAsJsonObject();
            JsonArray candidates = root.getAsJsonArray("candidates");
            if (candidates == null || candidates.isEmpty()) {
                return "";
            }
            JsonObject first = candidates.get(0).getAsJsonObject();
            JsonObject content = first.getAsJsonObject("content");
            if (content == null) return "";
            JsonArray parts = content.getAsJsonArray("parts");
            if (parts == null || parts.isEmpty()) return "";
            JsonElement textEl = parts.get(0).getAsJsonObject().get("text");
            return textEl != null ? textEl.getAsString() : "";
        }
    }

    private JsonObject buildSummaryRequestBody(List<ReportTicketEntity> openTickets) {
        JsonArray compactTickets = new JsonArray();
        for (ReportTicketEntity t : openTickets) {
            JsonObject item = new JsonObject();
            item.addProperty("id", t.id);
            item.addProperty("dispenserId", t.dispenserId != null ? t.dispenserId : "");
            item.addProperty("faculty", t.faculty);
            item.addProperty("blockFloor", t.blockFloor);
            item.addProperty("category", t.category);
            item.addProperty("description", t.description);
            item.addProperty("priorityCount", Math.max(1, t.priorityCount));
            item.addProperty("status", t.status);
            compactTickets.add(item);
        }

        String prompt = "You are a campus maintenance triage assistant for Universiti Malaya (JPPHB & FSKTM). "
                + "Analyze these open water dispenser fault tickets (written in English and Bahasa Melayu). "
                + "Group duplicates/related issues by dispenser and issue type, assign urgency (URGENT, MODERATE, LOW), "
                + "and return strictly valid JSON matching this schema:\n"
                + "{\"summaryText\": \"2-3 concise sentences summarizing today's maintenance priority for staff\", "
                + "\"urgentCount\": <integer count of urgent open tickets>, "
                + "\"emptyCount\": <integer count of empty/no-water open tickets>, "
                + "\"groupedHighlights\": [\"[URGENT] Location - Issue (N reports)\"]}\n"
                + "Tickets:\n" + gson.toJson(compactTickets);

        JsonObject textPart = new JsonObject();
        textPart.addProperty("text", prompt);

        JsonArray parts = new JsonArray();
        parts.add(textPart);

        JsonObject content = new JsonObject();
        content.add("parts", parts);

        JsonArray contents = new JsonArray();
        contents.add(content);

        JsonObject generationConfig = new JsonObject();
        generationConfig.addProperty("responseMimeType", "application/json");
        generationConfig.addProperty("temperature", 0.2);

        JsonObject root = new JsonObject();
        root.add("contents", contents);
        root.add("generationConfig", generationConfig);
        return root;
    }

    private JsonObject buildBottleRequestBody(byte[] jpegBytes) {
        String base64Image = Base64.encodeToString(jpegBytes, Base64.NO_WRAP);

        JsonObject inlineData = new JsonObject();
        inlineData.addProperty("mimeType", "image/jpeg");
        inlineData.addProperty("data", base64Image);

        JsonObject imagePart = new JsonObject();
        imagePart.add("inlineData", inlineData);

        JsonObject textPart = new JsonObject();
        textPart.addProperty("text",
                "Estimate the water bottle volume in this photo. Choose strictly one of 250, 500, or 1000 ml. "
                        + "Return strictly valid JSON matching this schema: "
                        + "{\"volumeMl\": 250|500|1000, \"confidence\": 0.0-1.0, \"label\": \"short bottle description\"}");

        JsonArray parts = new JsonArray();
        parts.add(imagePart);
        parts.add(textPart);

        JsonObject content = new JsonObject();
        content.add("parts", parts);

        JsonArray contents = new JsonArray();
        contents.add(content);

        JsonObject generationConfig = new JsonObject();
        generationConfig.addProperty("responseMimeType", "application/json");
        generationConfig.addProperty("temperature", 0.1);

        JsonObject root = new JsonObject();
        root.add("contents", contents);
        root.add("generationConfig", generationConfig);
        return root;
    }

    private AiSummaryResult parseSummaryResponse(String rawText) {
        String cleaned = stripCodeFences(rawText);
        if (cleaned.isEmpty()) return null;

        JsonObject obj = JsonParser.parseString(cleaned).getAsJsonObject();
        String summaryText = obj.has("summaryText") && !obj.get("summaryText").isJsonNull()
                ? obj.get("summaryText").getAsString().trim()
                : "";
        if (summaryText.isEmpty()) return null;

        int urgentCount = obj.has("urgentCount") && !obj.get("urgentCount").isJsonNull()
                ? Math.max(0, obj.get("urgentCount").getAsInt())
                : 0;
        int emptyCount = obj.has("emptyCount") && !obj.get("emptyCount").isJsonNull()
                ? Math.max(0, obj.get("emptyCount").getAsInt())
                : 0;

        List<String> highlights = new ArrayList<>();
        if (obj.has("groupedHighlights") && obj.get("groupedHighlights").isJsonArray()) {
            for (JsonElement el : obj.getAsJsonArray("groupedHighlights")) {
                if (el != null && !el.isJsonNull()) {
                    String line = el.getAsString().trim();
                    if (!line.isEmpty()) highlights.add(line);
                }
            }
        }
        return new AiSummaryResult(summaryText, urgentCount, emptyCount, highlights, false);
    }

    private BottleScanResult parseBottleResponse(String rawText) {
        String cleaned = stripCodeFences(rawText);
        if (cleaned.isEmpty()) return null;

        JsonObject obj = JsonParser.parseString(cleaned).getAsJsonObject();
        if (!obj.has("volumeMl") || obj.get("volumeMl").isJsonNull()) return null;

        int volumeMl = obj.get("volumeMl").getAsInt();
        double confidence = obj.has("confidence") && !obj.get("confidence").isJsonNull()
                ? obj.get("confidence").getAsDouble()
                : 0.5;
        String label = obj.has("label") && !obj.get("label").isJsonNull()
                ? obj.get("label").getAsString()
                : volumeMl + "ml bottle";

        return LocalFallbackSummarizer.buildBottleResult(volumeMl, confidence, label, false);
    }

    private static String stripCodeFences(String text) {
        if (text == null) return "";
        String trimmed = text.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            if (firstNewline >= 0) {
                trimmed = trimmed.substring(firstNewline + 1);
            }
            if (trimmed.endsWith("```")) {
                trimmed = trimmed.substring(0, trimmed.length() - 3);
            }
        }
        return trimmed.trim();
    }

    private <T> void postSuccess(Callback<T> cb, T result) {
        mainHandler.post(() -> cb.onSuccess(result));
    }
}
