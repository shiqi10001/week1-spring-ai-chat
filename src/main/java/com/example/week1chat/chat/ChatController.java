package com.example.week1chat.chat;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatClient chatClient;

    private final String systemPrompt;

    public ChatController(ChatClient.Builder chatClientBuilder,
            @Value("${app.chat.system-prompt}") String systemPrompt) {
        this.chatClient = chatClientBuilder.build();
        this.systemPrompt = systemPrompt;
    }

    @PostMapping
    public ChatAnswer chat(@RequestBody ChatRequest request) {
        if (request == null || request.question() == null || request.question().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "question 不能为空");
        }

        ChatResponse modelResponse = this.chatClient.prompt()
                .system(this.systemPrompt)
                .user(request.question())
                .call()
                .chatResponse();

        if (modelResponse == null || modelResponse.getResult() == null || modelResponse.getResult().getOutput() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "模型没有返回内容");
        }

        // 用量在 ChatResponse 的 metadata 里，不在正文里。promptTokens + completionTokens = totalTokens。
        String text = modelResponse.getResult().getOutput().getText();
        Usage usage = modelResponse.getMetadata() == null ? null : modelResponse.getMetadata().getUsage();
        return new ChatAnswer(text == null ? "" : text, TokenUsage.from(usage));
    }

}
