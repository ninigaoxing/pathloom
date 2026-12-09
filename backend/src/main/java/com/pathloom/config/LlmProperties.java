package com.pathloom.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "pathloom.llm")
public class LlmProperties {

    /** 是否启用大模型；关闭或缺少 api-key 时全部走规则兜底 */
    private boolean enabled = true;

    /** OpenAI 兼容服务地址，例如 https://api.deepseek.com 或 https://api.openai.com */
    private String baseUrl = "https://api.deepseek.com";

    /** 密钥，只允许来自环境变量，不写进前端 */
    private String apiKey = "";

    /** 模型名称 */
    private String model = "deepseek-chat";

    /** 单次调用超时（秒） */
    private int timeoutSeconds = 25;

    /** 瞬时失败（超时/5xx）的最大重试次数；0 表示不重试，保持默认行为 */
    private int maxRetries = 0;

    public boolean usable() {
        return enabled && apiKey != null && !apiKey.isBlank();
    }
}
