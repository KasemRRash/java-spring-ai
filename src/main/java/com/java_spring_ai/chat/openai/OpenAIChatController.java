package com.java_spring_ai.chat.openai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.time.Duration;

/**
 * Keeps the established /api/openai/chat API path for compatibility.
 * The injected chat client is backed by local Ollama, not by OpenAI or Docker.
 */
@RestController
@RequestMapping("/api/openai/chat")
public class OpenAIChatController {

    private static final String SYSTEM_PROMPT = "You are a helpful assistant that summarizes any given content. " +
            "Ensure the summary is concise, informative, and captures the key points. " +
            "Use a friendly and approachable tone while maintaining professionalism. " +
            "Do not answer anything other than summarization requests. If the question is not about " +
            "summarization, respond with 'I can only help with summarization tasks.'";

    private final ChatClient chatClient;
    private final OpenAIService openAIService;

    public OpenAIChatController(
            @Qualifier("openAIChatClient") ChatClient chatClient,
            OpenAIService openAIService
    ) {
        this.chatClient = chatClient;
        this.openAIService = openAIService;
    }

    @PostMapping("/summarize")
    public ChatClientResponse summarize(@RequestBody String message) {
        return chatClient.prompt()
                .system(SYSTEM_PROMPT)
                .user(message)
                .call()
                .chatClientResponse();
    }

    @PostMapping(value = "/summarize-with-streaming", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> summarizeWithStreaming(@RequestBody String message) {
        return chatClient.prompt()
                .system(SYSTEM_PROMPT)
                .user(message)
                .stream()
                .content()
                .bufferTimeout(40, Duration.ofMillis(200))
                .map(tokens -> String.join("", tokens));
    }

    @PostMapping("/summarize-meeting-notes")
    public String summarizeMeetingNotes(@RequestBody String meetingNotes) {
        return chatClient.prompt()
                .system(SYSTEM_PROMPT)
                .user(user -> user.text("""
                        Summarize the following meeting notes:

                        {meetingNotes}

                        Return two sections: Action Items and Decisions.
                        """).param("meetingNotes", meetingNotes))
                .call()
                .content();
    }

    @PostMapping("/summarize-with-openai-java-client")
    public String summarizeWithOpenAIJavaClient(@RequestBody String message) {
        return openAIService.chat(message);
    }
}
