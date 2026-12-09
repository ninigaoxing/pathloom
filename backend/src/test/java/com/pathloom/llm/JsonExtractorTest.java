package com.pathloom.llm;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class JsonExtractorTest {

    @Test
    void extractsPlainJson() {
        JsonNode node = JsonExtractor.extract("{\"ok\":true}");

        assertEquals(true, node.path("ok").asBoolean());
    }

    @Test
    void extractsJsonFromMarkdownFence() {
        JsonNode node = JsonExtractor.extract("说明文字\n```json\n{\"kpId\":3}\n```\n结束");

        assertEquals(3L, node.path("kpId").asLong());
    }

    @Test
    void returnsNullForInvalidInput() {
        assertNull(JsonExtractor.extract(null));
        assertNull(JsonExtractor.extract("没有 JSON"));
    }

    @Test
    void trimsText() {
        assertEquals("", JsonExtractor.trim(null, 10));
        assertEquals("abc", JsonExtractor.trim("  abc  ", 10));
        assertEquals("abcde", JsonExtractor.trim("abcdefgh", 5));
    }
}
