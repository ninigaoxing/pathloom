package com.pathloom.llm;

public interface LlmClient {

    /**
     * 要求模型返回 JSON 文本；不可用时由调用方改走规则兜底。
     */
    String chatJson(String systemPrompt, String userPrompt);

    boolean available();
}
