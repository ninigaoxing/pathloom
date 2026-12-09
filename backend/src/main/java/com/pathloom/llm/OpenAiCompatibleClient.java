package com.pathloom.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.pathloom.config.LlmProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * OpenAI 兼容协议客户端（DeepSeek / 通义 / Moonshot / OpenAI 均可）。
 * 所有参数外置到配置，密钥不出后端。
 */
@Slf4j
@Component
public class OpenAiCompatibleClient implements LlmClient {

    private final LlmProperties props;
    private final RestClient restClient;
    private final String endpoint;

    public OpenAiCompatibleClient(LlmProperties props) {
        this.props = props;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(8000);
        factory.setReadTimeout(Math.max(5, props.getTimeoutSeconds()) * 1000);
        this.restClient = RestClient.builder().requestFactory(factory).build();
        this.endpoint = normalize(props.getBaseUrl()) + "/v1/chat/completions";
    }

    @Override
    public boolean available() {
        return props.usable();
    }

    @Override
    public String chatJson(String systemPrompt, String userPrompt) {
        if (!available()) {
            throw new LlmException("未配置大模型密钥");
        }
        Map<String, Object> payload = basePayload(systemPrompt, userPrompt);
        payload.put("response_format", Map.of("type", "json_object"));

        int maxRetries = Math.max(0, Math.min(5, props.getMaxRetries()));
        int retriesUsed = 0;
        boolean jsonModeFallbackUsed = false;
        while (true) {
            try {
                return call(payload);
            } catch (RestClientResponseException e) {
                int status = e.getStatusCode().value();
                if (status >= 400 && status < 500) {
                    if (!jsonModeFallbackUsed) {
                        // 兼容服务不认 response_format：去掉后重试一次，这次不占重试次数
                        jsonModeFallbackUsed = true;
                        log.warn("模型拒绝 json_object 模式(status={})，去掉该参数重试一次", status);
                        payload.remove("response_format");
                        continue;
                    }
                    throw new LlmException("模型服务返回 " + status, e);
                }
                if (!canRetry(retriesUsed, maxRetries, "status=" + status)) {
                    throw new LlmException("模型服务返回 " + status, e);
                }
                retriesUsed++;
                backoff(retriesUsed);
            } catch (ResourceAccessException e) {
                if (!canRetry(retriesUsed, maxRetries, e.getMessage())) {
                    throw new LlmException("模型服务超时或不可达", e);
                }
                retriesUsed++;
                backoff(retriesUsed);
            }
        }
    }

    /**
     * 重试只针对瞬时失败（超时/5xx）；4xx 立即失败，交给上层降级。
     */
    private boolean canRetry(int retriesUsed, int maxRetries, String reason) {
        if (retriesUsed >= maxRetries) {
            return false;
        }
        log.warn("模型调用失败({})，准备第 {}/{} 次重试", reason, retriesUsed + 1, maxRetries);
        return true;
    }

    private void backoff(int retry) {
        try {
            Thread.sleep(200L * Math.min(3, retry));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LlmException("模型调用被中断", e);
        }
    }

    private Map<String, Object> basePayload(String systemPrompt, String userPrompt) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", props.getModel());
        payload.put("temperature", 0.3);
        payload.put("messages", List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", userPrompt)));
        return payload;
    }

    private String call(Map<String, Object> payload) {
        JsonNode body = restClient.post()
                .uri(URI.create(endpoint))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + props.getApiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(JsonNode.class);
        if (body == null) {
            throw new LlmException("模型返回空响应");
        }
        JsonNode content = body.path("choices").path(0).path("message").path("content");
        if (content.isMissingNode() || content.asText().isBlank()) {
            throw new LlmException("模型返回内容为空");
        }
        return content.asText();
    }

    private String normalize(String baseUrl) {
        String url = baseUrl == null ? "" : baseUrl.trim();
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        if (url.endsWith("/v1")) {
            url = url.substring(0, url.length() - 3);
        }
        return url;
    }
}
