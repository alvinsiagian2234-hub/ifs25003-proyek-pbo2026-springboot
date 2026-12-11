package org.delcom.ifs25003springbootdefectwise.adapter.ai;

import org.delcom.ifs25003springbootdefectwise.domain.enums.DefectSeverity;
import org.delcom.ifs25003springbootdefectwise.domain.exception.AiServiceException;
import org.delcom.ifs25003springbootdefectwise.domain.port.AiService;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.AiAnalysisResult;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.AiInspectionInput;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.RecommendedAction;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.SuggestedFinding;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class OpenAiCompatibleAiService implements AiService {

    static final String SYSTEM_PROMPT = """
            Anda adalah asisten analisis pengendalian mutu produksi konveksi.
            Tugas Anda adalah membantu petugas QC memahami deskripsi kecacatan,
            menyarankan kategori dari daftar kategori yang diberikan, menyusun
            hipotesis penyebab, dan memberikan rekomendasi tindakan yang dapat
            diverifikasi.

            Aturan:
            1. Gunakan hanya categoryCode yang tersedia dalam input.
            2. Jangan mengarang data inspeksi, jumlah unit, atau riwayat produksi.
            3. Bedakan fakta yang tercatat dari kemungkinan penyebab.
            4. Jangan menetapkan keputusan lulus/tolak produk secara otomatis.
            5. Jangan memberikan klaim kepastian atas penyebab tanpa bukti.
            6. Jika informasi kurang, jelaskan keterbatasannya.
            7. Kembalikan JSON sesuai schema yang diminta dan tanpa markdown.
            """;

    private static final String DEFAULT_LIMITATION =
            "Saran dibuat dari deskripsi dan data yang diberikan, bukan pemeriksaan fisik produk.";

    private final boolean enabled;
    private final String endpoint;
    private final String apiKey;
    private final String model;
    private final int timeoutSeconds;
    private final int maxRetries;
    private final String promptVersion;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OpenAiCompatibleAiService(
            boolean enabled,
            String endpoint,
            String apiKey,
            String model,
            int timeoutSeconds,
            int maxRetries,
            String promptVersion
    ) {
        this(enabled, endpoint, apiKey, model, timeoutSeconds, maxRetries, promptVersion,
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(Math.max(1, timeoutSeconds))).build(),
                new ObjectMapper());
    }

    OpenAiCompatibleAiService(
            boolean enabled,
            String endpoint,
            String apiKey,
            String model,
            int timeoutSeconds,
            int maxRetries,
            String promptVersion,
            HttpClient httpClient,
            ObjectMapper objectMapper
    ) {
        this.enabled = enabled;
        this.endpoint = endpoint;
        this.apiKey = apiKey;
        this.model = model;
        this.timeoutSeconds = Math.max(1, timeoutSeconds);
        this.maxRetries = Math.max(0, maxRetries);
        this.promptVersion = promptVersion;
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public String getProviderName() {
        return "openai-compatible";
    }

    @Override
    public String getModelName() {
        return model;
    }

    @Override
    public String getPromptVersion() {
        return promptVersion;
    }

    @Override
    public AiAnalysisResult analyzeInspection(AiInspectionInput input) {
        if (!enabled) {
            throw new AiServiceException("AI_DISABLED", "Layanan analisis AI sedang dinonaktifkan.");
        }
        if (endpoint == null || endpoint.isBlank() || apiKey == null || apiKey.isBlank()) {
            throw new AiServiceException("AI_MISCONFIGURED", "Konfigurasi endpoint atau API key AI belum lengkap.");
        }

        String requestBody = buildRequestBody(input);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint.trim()))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        String rawContent = sendWithRetries(request);
        return parseAndValidateResponse(rawContent, input.allowedCategoryCodes());
    }

    private String buildRequestBody(AiInspectionInput input) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", model);
        payload.put("temperature", 0.2);
        payload.put("messages", List.of(
                Map.of("role", "system", "content", SYSTEM_PROMPT),
                Map.of("role", "user", "content", buildUserPrompt(input))
        ));
        return objectMapper.writeValueAsString(payload);
    }

    private String buildUserPrompt(AiInspectionInput input) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("productSku", input.productSku());
        data.put("productName", input.productName());
        data.put("productType", input.productType());
        data.put("batchCode", input.batchCode());
        data.put("inspectionType", input.inspectionType().name());
        data.put("inspectedQuantity", input.inspectedQuantity());
        data.put("acceptedQuantity", input.acceptedQuantity());
        data.put("reworkQuantity", input.reworkQuantity());
        data.put("rejectedQuantity", input.rejectedQuantity());
        data.put("notes", input.inspectionNotes() == null ? "" : input.inspectionNotes());
        data.put("allowedCategoryCodes", input.allowedCategoryCodes());
        data.put("findings", input.findingSummaries());
        data.put("deterministicPatternSummary", input.deterministicPatternSummary());
        return "Analisis data inspeksi konveksi berikut dan kembalikan JSON murni dengan field: "
                + "summary, suggestedFindings[{categoryCode,severity,confidence,reason,possibleCauses}], "
                + "recommendedActions[{title,description,priority,verificationSuggestion}], limitations[]:\n"
                + objectMapper.writeValueAsString(data);
    }

    private String sendWithRetries(HttpRequest request) {
        long attempts = (long) maxRetries + 1;
        AiServiceException lastError = new AiServiceException("AI_RETRY_EXHAUSTED",
                "Analisis AI gagal tanpa menerima respons yang dapat diproses.");
        for (long attempt = 1; attempt <= attempts; attempt++) {
            try {
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                int status = response.statusCode();
                if (status / 100 == 2) {
                    return extractMessageContent(response.body());
                }
                lastError = new AiServiceException("AI_HTTP_" + status,
                        "Layanan analisis mengembalikan status HTTP " + status + ". Data inspeksi tetap tersimpan.");
                if (status != 429 && status < 500) {
                    throw lastError;
                }
            } catch (HttpTimeoutException ex) {
                lastError = new AiServiceException("AI_TIMEOUT",
                        "Layanan analisis sedang tidak merespons. Data inspeksi tetap tersimpan.", ex);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new AiServiceException("AI_INTERRUPTED",
                        "Permintaan analisis AI dibatalkan. Data inspeksi tetap tersimpan.", ex);
            } catch (IOException ex) {
                lastError = new AiServiceException("AI_IO_ERROR",
                        "Gagal terhubung ke layanan analisis AI. Data inspeksi tetap tersimpan.", ex);
            }
        }
        throw lastError;
    }

    private String extractMessageContent(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            throw new AiServiceException("AI_EMPTY_RESPONSE",
                    "Hasil analisis tidak dapat diproses. Silakan coba kembali atau lanjutkan tanpa AI.");
        }
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode contentNode = root.path("choices").path(0).path("message").path("content");
            String content = contentNode.isString() ? contentNode.asString() : "";
            if (content.isBlank()) {
                throw new AiServiceException("AI_EMPTY_CONTENT",
                        "Hasil analisis tidak dapat diproses. Silakan coba kembali atau lanjutkan tanpa AI.");
            }
            return stripMarkdownFence(content);
        } catch (JacksonException ex) {
            throw new AiServiceException("AI_INVALID_ENVELOPE",
                    "Hasil analisis tidak dapat diproses. Silakan coba kembali atau lanjutkan tanpa AI.", ex);
        }
    }

    static String stripMarkdownFence(String content) {
        String trimmed = content.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            if (firstNewline > 0 && trimmed.endsWith("```")) {
                return trimmed.substring(firstNewline + 1, trimmed.length() - 3).trim();
            }
        }
        return trimmed;
    }

    AiAnalysisResult parseAndValidateResponse(String jsonContent, List<String> allowedCategoryCodes) {
        Set<String> allowed = allowedCategoryCodes.stream()
                .map(c -> c.trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toSet());
        JsonNode root;
        try {
            root = objectMapper.readTree(jsonContent);
        } catch (JacksonException ex) {
            throw new AiServiceException("AI_INVALID_JSON",
                    "Hasil analisis tidak dapat diproses. Silakan coba kembali atau lanjutkan tanpa AI.", ex);
        }
        if (!root.isObject()) {
            throw new AiServiceException("AI_INVALID_JSON",
                    "Hasil analisis tidak dapat diproses. Silakan coba kembali atau lanjutkan tanpa AI.");
        }
        String summary = readRequiredText(root, "summary");
        if (summary == null) {
            throw new AiServiceException("AI_MISSING_SUMMARY",
                    "Hasil analisis tidak dapat diproses. Silakan coba kembali atau lanjutkan tanpa AI.");
        }

        List<SuggestedFinding> suggestedFindings = parseSuggestedFindings(root.path("suggestedFindings"), allowed);
        List<RecommendedAction> recommendedActions = parseRecommendedActions(root.path("recommendedActions"));
        List<String> limitations = parseStringList(root.path("limitations"));
        if (limitations.isEmpty()) {
            limitations = List.of(DEFAULT_LIMITATION);
        }

        Map<String, Object> cleanMap = new LinkedHashMap<>();
        cleanMap.put("summary", summary);
        cleanMap.put("suggestedFindings", suggestedFindings);
        cleanMap.put("recommendedActions", recommendedActions);
        cleanMap.put("limitations", limitations);
        String validatedJson = objectMapper.writeValueAsString(cleanMap);

        return new AiAnalysisResult(
                summary,
                suggestedFindings,
                recommendedActions,
                limitations,
                validatedJson,
                getProviderName(),
                model,
                promptVersion
        );
    }

    private List<SuggestedFinding> parseSuggestedFindings(JsonNode arrayNode, Set<String> allowedCodes) {
        List<SuggestedFinding> list = new ArrayList<>();
        if (!arrayNode.isArray()) {
            return list;
        }
        for (JsonNode item : arrayNode) {
            String code = readRequiredText(item, "categoryCode");
            DefectSeverity severity = parseSeverity(readRequiredText(item, "severity"));
            String reason = readRequiredText(item, "reason");
            if (code == null || !allowedCodes.contains(code.toUpperCase(Locale.ROOT)) || severity == null || reason == null) {
                continue;
            }
            double rawConf = item.path("confidence").asDouble(0.5);
            double confidence = Math.max(0.0, Math.min(1.0, rawConf));
            List<String> causes = parseStringList(item.path("possibleCauses"));
            list.add(new SuggestedFinding(code.toUpperCase(Locale.ROOT), severity, confidence, reason, causes));
        }
        return list;
    }

    private List<RecommendedAction> parseRecommendedActions(JsonNode arrayNode) {
        List<RecommendedAction> list = new ArrayList<>();
        if (!arrayNode.isArray()) {
            return list;
        }
        for (JsonNode item : arrayNode) {
            String title = readRequiredText(item, "title");
            String desc = readRequiredText(item, "description");
            DefectSeverity priority = parseSeverity(readRequiredText(item, "priority"));
            if (title == null || desc == null || priority == null) {
                continue;
            }
            String verification = readRequiredText(item, "verificationSuggestion");
            list.add(new RecommendedAction(title, desc, priority, verification == null ? "" : verification));
        }
        return list;
    }

    private List<String> parseStringList(JsonNode node) {
        List<String> list = new ArrayList<>();
        if (!node.isArray()) {
            return list;
        }
        for (JsonNode item : node) {
            if (item.isString() && !item.asString().isBlank()) {
                list.add(item.asString().trim());
            }
        }
        return list;
    }

    private String readRequiredText(JsonNode node, String field) {
        JsonNode child = node.path(field);
        if (!child.isString()) {
            return null;
        }
        String text = child.asString().trim();
        return text.isEmpty() ? null : text;
    }

    private DefectSeverity parseSeverity(String value) {
        if (value == null) {
            return null;
        }
        try {
            return DefectSeverity.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
