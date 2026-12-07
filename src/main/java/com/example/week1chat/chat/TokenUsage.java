package com.example.week1chat.chat;

import org.springframework.ai.chat.metadata.Usage;

public record TokenUsage(Integer promptTokens, Integer completionTokens, Integer totalTokens) {

    static TokenUsage from(Usage usage) {
        if (usage == null) {
            return new TokenUsage(null, null, null);
        }
        return new TokenUsage(usage.getPromptTokens(), usage.getCompletionTokens(), usage.getTotalTokens());
    }

}
