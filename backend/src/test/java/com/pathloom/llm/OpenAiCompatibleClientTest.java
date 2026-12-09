package com.pathloom.llm;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pathloom.config.LlmProperties;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * OpenAI 兼容客户端的可靠性边界：
 * - 超时/5xx 按 LLM_MAX_RETRIES 重试，默认 0 次保持旧行为；
 * - 4xx 只做一次「去掉 response_format」兼容重试，之后必须包装成 LlmException 交给降级逻辑；
 * - 没有 Key 时不发请求。
 * 用 JDK 自带 HttpServer 模拟上游，不依赖外网。
 */
class OpenAiCompatibleClientTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String OK_CONTENT = "{\"ok\":true}";

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    @Test
    void retriesTransientServerErrorsUpToConfiguredLimit() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        server = startServer(exchange -> {
            if (calls.incrementAndGet() <= 2) {
                respond(exchange, 500, "{\"error\":\"busy\"}");
            } else {
                respond(exchange, 200, chatCompletion(OK_CONTENT));
            }
        });
        OpenAiCompatibleClient client = client(server, 2);

        assertEquals(OK_CONTENT, client.chatJson("system", "user"));
        assertEquals(3, calls.get());
    }

    @Test
    void doesNotRetryWhenMaxRetriesIsZero() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        server = startServer(exchange -> {
            calls.incrementAndGet();
            respond(exchange, 503, "{\"error\":\"busy\"}");
        });
        OpenAiCompatibleClient client = client(server, 0);

        LlmException ex = assertThrows(LlmException.class, () -> client.chatJson("system", "user"));

        assertTrue(ex.getMessage().contains("503"));
        assertEquals(1, calls.get());
    }

    @Test
    void retriesOnceWithoutJsonModeWhenServerRejectsIt() throws Exception {
        List<String> bodies = new CopyOnWriteArrayList<>();
        server = startServer(exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            bodies.add(body);
            if (body.contains("response_format")) {
                respond(exchange, 400, "{\"error\":\"response_format unsupported\"}");
            } else {
                respond(exchange, 200, chatCompletion(OK_CONTENT));
            }
        });
        OpenAiCompatibleClient client = client(server, 0);

        assertEquals(OK_CONTENT, client.chatJson("system", "user"));
        assertEquals(2, bodies.size());
        assertTrue(bodies.get(0).contains("response_format"));
        assertFalse(bodies.get(1).contains("response_format"));
    }

    @Test
    void wrapsPersistent4xxIntoFallbackFriendlyLlmException() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        server = startServer(exchange -> {
            calls.incrementAndGet();
            respond(exchange, 401, "{\"error\":\"invalid key\"}");
        });
        OpenAiCompatibleClient client = client(server, 0);

        LlmException ex = assertThrows(LlmException.class, () -> client.chatJson("system", "user"));

        assertTrue(ex.getMessage().contains("401"));
        // 第一次 401 + 去掉 response_format 后的第二次；第二次失败必须被包装，而不是泄漏原始 HTTP 异常
        assertEquals(2, calls.get());
    }

    @Test
    void failsFastWhenApiKeyMissing() {
        LlmProperties props = new LlmProperties();
        props.setApiKey("");
        OpenAiCompatibleClient client = new OpenAiCompatibleClient(props);

        assertThrows(LlmException.class, () -> client.chatJson("system", "user"));
    }

    private OpenAiCompatibleClient client(HttpServer httpServer, int maxRetries) {
        LlmProperties props = new LlmProperties();
        props.setBaseUrl("http://127.0.0.1:" + httpServer.getAddress().getPort());
        props.setApiKey("sk-test");
        props.setModel("test-model");
        props.setTimeoutSeconds(5);
        props.setMaxRetries(maxRetries);
        return new OpenAiCompatibleClient(props);
    }

    private HttpServer startServer(HttpHandler handler) throws IOException {
        HttpServer httpServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        httpServer.createContext("/v1/chat/completions", handler);
        httpServer.start();
        return httpServer;
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static String chatCompletion(String content) throws IOException {
        return JSON.writeValueAsString(Map.of(
                "choices", List.of(Map.of("message", Map.of("content", content)))));
    }
}
