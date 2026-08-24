package com.java_spring_ai.chat.openai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

/**
 * Keeps the existing service/API structure, but uses the local Ollama model.
 */
@Service
public class OpenAIService {

    private static final String SYSTEM_PROMPT = "You are a helpful assistant that summarizes any given content. " +
            "Ensure the summary is concise, informative, and captures the key points. " +
            "Use a friendly and approachable tone while maintaining professionalism. " +
            "Do not answer anything other than summarization requests. If the question is not about " +
            "summarization, respond with 'I can only help with summarization tasks.'";

    private final ChatClient chatClient;

    public OpenAIService(@Qualifier("openAIChatClient") ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    public String chat(String prompt) throws OpenAIChatException {
        if (prompt == null || prompt.isBlank()) {
            throw new OpenAIChatException("Prompt must not be empty!");
        }

        try {
            return chatClient.prompt()
                    .system(SYSTEM_PROMPT)
                    .user(prompt)
                    .call()
                    .content();
        }
        catch (RuntimeException exception) {
            throw new OpenAIChatException("Could not call the local Ollama model!", exception);
        }
    }
}
