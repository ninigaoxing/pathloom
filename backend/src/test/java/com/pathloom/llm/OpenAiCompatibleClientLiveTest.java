package com.pathloom.llm;

import com.pathloom.config.LlmProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 真实大模型连通性测试：只有设置 LLM_API_KEY 环境变量时才执行，默认跳过。
 * 需要真实调用（可能产生少量费用），所以不放进默认回归。
 */
@EnabledIfEnvironmentVariable(named = "LLM_API_KEY", matches = ".+")
class OpenAiCompatibleClientLiveTest {

    @Test
    void realEndpointReturnsParsableJson() {
        LlmProperties props = new LlmProperties();
        props.setApiKey(System.getenv("LLM_API_KEY"));
        props.setBaseUrl(envOr("LLM_BASE_URL", "https://api.deepseek.com"));
        props.setModel(envOr("LLM_MODEL", "deepseek-chat"));
        props.setTimeoutSeconds(60);
        props.setMaxRetries(0);

        String raw = new OpenAiCompatibleClient(props)
                .chatJson("你只输出 JSON，不要解释。", "请返回 {\"ok\":true} 这个 JSON。");

        assertNotNull(JsonExtractor.extract(raw), "模型返回必须包含可解析的 JSON：" + raw);
    }

    private static String envOr(String key, String fallback) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? fallback : value;
    }
}
