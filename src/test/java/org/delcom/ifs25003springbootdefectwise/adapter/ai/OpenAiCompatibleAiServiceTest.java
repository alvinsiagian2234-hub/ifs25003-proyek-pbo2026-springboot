package org.delcom.ifs25003springbootdefectwise.adapter.ai;

import com.sun.net.httpserver.HttpServer;
import org.delcom.ifs25003springbootdefectwise.domain.enums.DefectSeverity;
import org.delcom.ifs25003springbootdefectwise.domain.enums.InspectionType;
import org.delcom.ifs25003springbootdefectwise.domain.exception.AiServiceException;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.AiAnalysisResult;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.AiInspectionInput;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OpenAiCompatibleAiServiceTest {

    private HttpServer server;
    private String endpoint;
    private final AtomicReference<Integer> nextStatus = new AtomicReference<>(200);
    private final AtomicReference<String> nextBody = new AtomicReference<>("");
    private final AtomicInteger requestCount = new AtomicInteger(0);

    private static final AiInspectionInput SAMPLE_INPUT = new AiInspectionInput(
            "SKU-01", "Kaos Combed", "Kaos", "BATCH-01", InspectionType.FINAL,
            100, 82, 12, 6, "Jahitan terbuka di bahu",
            List.of("SEAM", "STAIN"), List.of("SEAM (HIGH): Jahitan terbuka 8 unit"), "Data historis terbatas"
    );

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            requestCount.incrementAndGet();
            byte[] bytes = nextBody.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(nextStatus.get(), bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();
        endpoint = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1/chat/completions";
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void parsesValidAndMarkdownFencedJsonAndFiltersInvalidItems() {
        String contentJson = """
                ```json
                {
                  "summary": "Ditemukan masalah jahitan berulang.",
                  "suggestedFindings": [
                    {
                      "categoryCode": "seam",
                      "severity": "HIGH",
                      "confidence": 1.5,
                      "reason": "Jahitan bahu terbuka.",
                      "possibleCauses": ["Tegangan benang tidak sesuai", "  ", 123]
                    },
                    {
                      "categoryCode": "UNKNOWN_CAT",
                      "severity": "HIGH",
                      "confidence": 0.9,
                      "reason": "Harus dibuang."
                    },
                    {
                      "categoryCode": "STAIN",
                      "severity": "NOT_A_SEVERITY",
                      "confidence": 0.5,
                      "reason": "Harus dibuang."
                    },
                    {
                      "categoryCode": "STAIN",
                      "severity": "LOW",
                      "confidence": -0.2,
                      "reason": ""
                    },
                    {
                      "severity": "LOW",
                      "reason": "Missing code"
                    }
                  ],
                  "recommendedActions": [
                    {
                      "title": "Kalibrasi mesin jahit",
                      "description": "Atur ulang tegangan benang.",
                      "priority": "MEDIUM",
                      "verificationSuggestion": "Uji 10 sampel."
                    },
                    {
                      "title": "Tanpa verifikasi",
                      "description": "Cek area meja.",
                      "priority": "LOW"
                    },
                    {
                      "title": "",
                      "description": "Invalid",
                      "priority": "HIGH"
                    },
                    {
                      "title": "No desc",
                      "priority": "HIGH"
                    },
                    {
                      "title": "No priority",
                      "description": "Desc"
                    },
                    {
                      "title": "Bad priority",
                      "description": "Desc",
                      "priority": "INVALID"
                    }
                  ],
                  "limitations": "not-an-array"
                }
                ```""";
        nextBody.set(wrapOpenAiResponse(contentJson));

        OpenAiCompatibleAiService service = new OpenAiCompatibleAiService(
                true, endpoint, "super-secret-api-key-123", "gpt-4o-mini", 5, 1, "defectwise-v1");
        assertThat(service.isEnabled()).isTrue();
        assertThat(service.getProviderName()).isEqualTo("openai-compatible");
        assertThat(service.getModelName()).isEqualTo("gpt-4o-mini");
        assertThat(service.getPromptVersion()).isEqualTo("defectwise-v1");

        AiAnalysisResult result = service.analyzeInspection(SAMPLE_INPUT);
        assertThat(result.summary()).isEqualTo("Ditemukan masalah jahitan berulang.");
        assertThat(result.suggestedFindings()).hasSize(1);
        assertThat(result.suggestedFindings().get(0).categoryCode()).isEqualTo("SEAM");
        assertThat(result.suggestedFindings().get(0).severity()).isEqualTo(DefectSeverity.HIGH);
        assertThat(result.suggestedFindings().get(0).confidence()).isEqualTo(1.0);
        assertThat(result.suggestedFindings().get(0).possibleCauses()).containsExactly("Tegangan benang tidak sesuai");
        assertThat(result.recommendedActions()).hasSize(2);
        assertThat(result.recommendedActions().get(1).verificationSuggestion()).isEmpty();
        assertThat(result.limitations()).hasSize(1);
        assertThat(result.rawValidatedJson()).contains("Ditemukan masalah jahitan berulang.");
    }

    @Test
    void handlesDisabledMisconfiguredAndNullNotesAndExplicitLimitations() {
        OpenAiCompatibleAiService disabled = new OpenAiCompatibleAiService(
                false, endpoint, "key", "m", 5, 0, "v1");
        assertThat(disabled.isEnabled()).isFalse();
        assertThatThrownBy(() -> disabled.analyzeInspection(SAMPLE_INPUT))
                .isInstanceOf(AiServiceException.class)
                .extracting("errorCode").isEqualTo("AI_DISABLED");

        for (String[] cfg : new String[][]{{null, "k"}, {" ", "k"}, {endpoint, null}, {endpoint, " "}}) {
            OpenAiCompatibleAiService mis = new OpenAiCompatibleAiService(true, cfg[0], cfg[1], "m", 5, 0, "v1");
            assertThatThrownBy(() -> mis.analyzeInspection(SAMPLE_INPUT))
                    .isInstanceOf(AiServiceException.class)
                    .extracting("errorCode").isEqualTo("AI_MISCONFIGURED");
        }

        // Plain JSON without fence, non-array optional fields, explicit limitations, null notes
        nextBody.set(wrapOpenAiResponse("""
                {"summary":"Ringkas","suggestedFindings":"not-arr","recommendedActions":null,"limitations":["Terbatas"]}
                """));
        AiInspectionInput nullNotesInput = new AiInspectionInput(
                "SKU-01", "Kaos", "Kaos", "B-01", InspectionType.INITIAL,
                10, 10, 0, 0, null, List.of("SEAM"), List.of(), "none");
        OpenAiCompatibleAiService svc = new OpenAiCompatibleAiService(true, endpoint, "k", "m", 5, 0, "v1");
        AiAnalysisResult res = svc.analyzeInspection(nullNotesInput);
        assertThat(res.suggestedFindings()).isEmpty();
        assertThat(res.recommendedActions()).isEmpty();
        assertThat(res.limitations()).containsExactly("Terbatas");

        // Fence without closing/newline
        assertThat(OpenAiCompatibleAiService.stripMarkdownFence("```no-newline```")).isEqualTo("```no-newline```");
        assertThat(OpenAiCompatibleAiService.stripMarkdownFence("```json\nno-closing")).isEqualTo("```json\nno-closing");
    }

    @Test
    void handlesHttpErrorsMalformedJsonTimeoutIoAndInterruptedWithoutLeakingSecret() throws Exception {
        String secretKey = "sk-NEVER-LEAK-THIS-KEY-999";
        OpenAiCompatibleAiService svc = new OpenAiCompatibleAiService(true, endpoint, secretKey, "m", 5, 1, "v1");

        // HTTP 500 retries (1 + 1 = 2 attempts)
        requestCount.set(0);
        nextStatus.set(500);
        nextBody.set("internal error");
        assertThatThrownBy(() -> svc.analyzeInspection(SAMPLE_INPUT))
                .isInstanceOf(AiServiceException.class)
                .hasMessageNotContaining(secretKey)
                .extracting("errorCode").isEqualTo("AI_HTTP_500");
        assertThat(requestCount.get()).isEqualTo(2);

        // HTTP 429 retries
        requestCount.set(0);
        nextStatus.set(429);
        assertThatThrownBy(() -> svc.analyzeInspection(SAMPLE_INPUT))
                .isInstanceOf(AiServiceException.class)
                .extracting("errorCode").isEqualTo("AI_HTTP_429");
        assertThat(requestCount.get()).isEqualTo(2);

        // HTTP 400 does NOT retry
        requestCount.set(0);
        nextStatus.set(400);
        assertThatThrownBy(() -> svc.analyzeInspection(SAMPLE_INPUT))
                .isInstanceOf(AiServiceException.class)
                .extracting("errorCode").isEqualTo("AI_HTTP_400");
        assertThat(requestCount.get()).isEqualTo(1);

        // Empty body, invalid envelope, empty content, invalid JSON, non-object JSON, missing summary
        nextStatus.set(200);
        nextBody.set("   ");
        assertThatThrownBy(() -> svc.analyzeInspection(SAMPLE_INPUT))
                .isInstanceOf(AiServiceException.class).extracting("errorCode").isEqualTo("AI_EMPTY_RESPONSE");

        nextBody.set("{broken-json");
        assertThatThrownBy(() -> svc.analyzeInspection(SAMPLE_INPUT))
                .isInstanceOf(AiServiceException.class).extracting("errorCode").isEqualTo("AI_INVALID_ENVELOPE");

        nextBody.set("{\"choices\":[{\"message\":{\"content\":\"\"}}]}");
        assertThatThrownBy(() -> svc.analyzeInspection(SAMPLE_INPUT))
                .isInstanceOf(AiServiceException.class).extracting("errorCode").isEqualTo("AI_EMPTY_CONTENT");

        nextBody.set("{\"choices\":[{\"message\":{\"content\":123}}]}");
        assertThatThrownBy(() -> svc.analyzeInspection(SAMPLE_INPUT))
                .isInstanceOf(AiServiceException.class).extracting("errorCode").isEqualTo("AI_EMPTY_CONTENT");

        nextBody.set(wrapOpenAiResponse("not json at all"));
        assertThatThrownBy(() -> svc.analyzeInspection(SAMPLE_INPUT))
                .isInstanceOf(AiServiceException.class).extracting("errorCode").isEqualTo("AI_INVALID_JSON");

        nextBody.set(wrapOpenAiResponse("[1,2,3]"));
        assertThatThrownBy(() -> svc.analyzeInspection(SAMPLE_INPUT))
                .isInstanceOf(AiServiceException.class).extracting("errorCode").isEqualTo("AI_INVALID_JSON");

        nextBody.set(wrapOpenAiResponse("{\"summary\":\"  \"}"));
        assertThatThrownBy(() -> svc.analyzeInspection(SAMPLE_INPUT))
                .isInstanceOf(AiServiceException.class).extracting("errorCode").isEqualTo("AI_MISSING_SUMMARY");

        nextBody.set(wrapOpenAiResponse("{\"summary\":123}"));
        assertThatThrownBy(() -> svc.analyzeInspection(SAMPLE_INPUT))
                .isInstanceOf(AiServiceException.class).extracting("errorCode").isEqualTo("AI_MISSING_SUMMARY");

        // Timeout, IOException, InterruptedException via mock HttpClient
        HttpClient mockClient = mock(HttpClient.class);
        OpenAiCompatibleAiService mockSvc = new OpenAiCompatibleAiService(
                true, endpoint, secretKey, "m", 2, 0, "v1", mockClient, new ObjectMapper());

        when(mockClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenThrow(new HttpTimeoutException("timed out"));
        assertThatThrownBy(() -> mockSvc.analyzeInspection(SAMPLE_INPUT))
                .isInstanceOf(AiServiceException.class)
                .hasMessageNotContaining(secretKey)
                .extracting("errorCode").isEqualTo("AI_TIMEOUT");

        when(mockClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenThrow(new IOException("network down"));
        assertThatThrownBy(() -> mockSvc.analyzeInspection(SAMPLE_INPUT))
                .isInstanceOf(AiServiceException.class)
                .extracting("errorCode").isEqualTo("AI_IO_ERROR");

        when(mockClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenThrow(new InterruptedException("interrupted"));
        assertThatThrownBy(() -> mockSvc.analyzeInspection(SAMPLE_INPUT))
                .isInstanceOf(AiServiceException.class)
                .extracting("errorCode").isEqualTo("AI_INTERRUPTED");
        assertThat(Thread.interrupted()).isTrue(); // clear interrupt flag

        // Null response body branch
        @SuppressWarnings("unchecked")
        HttpResponse<String> nullBodyResp = mock(HttpResponse.class);
        when(nullBodyResp.statusCode()).thenReturn(200);
        when(nullBodyResp.body()).thenReturn(null);
        when(mockClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(nullBodyResp);
        assertThatThrownBy(() -> mockSvc.analyzeInspection(SAMPLE_INPUT))
                .isInstanceOf(AiServiceException.class)
                .extracting("errorCode").isEqualTo("AI_EMPTY_RESPONSE");
    }

    private static String wrapOpenAiResponse(String content) {
        ObjectMapper mapper = new ObjectMapper();
        return mapper.writeValueAsString(java.util.Map.of(
                "choices", List.of(java.util.Map.of(
                        "message", java.util.Map.of("content", content)
                ))
        ));
    }
}
