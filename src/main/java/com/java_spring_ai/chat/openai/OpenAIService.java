package com.java_spring_ai.chat.openai;


import org.apache.hc.client5.http.classic.methods.HttpPost;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.HttpHeaders;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Service
public class OpenAIService {

    private static final String OPENAI_API_KEY = "OPENAI_API_KEY";
    private static final String OPENAI_API_URL = "https://api.openai.com/v1/chat/completions";
    private static final String OPENAI_MODEL = "gpt-4o";
    private static final String SYSTEM_PROMPT = "You are a helpful assistant that summarizes any given content. " +
            "Ensure the summary is concise, informative, and captures the key points. " +
            "Use a friendly and approachable tone while maintaining professionalism. " +
            "Do not answer anything other than the summarization. If the question is not about summarization, respond with 'I can only help with summarization tasks.'";

    private final ObjectMapper objectMapper;

    public OpenAIService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String chat(String prompt) throws OpenAIChatException {
        if (prompt == null || prompt.isBlank()) {
            throw new OpenAIChatException("Prompt must not be empty!");
        }

        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            var request = getRequest(prompt);
            var response = httpClient.execute(request, resp -> {
                String responseBody = resp.getEntity() == null
                        ? ""
                        : EntityUtils.toString(resp.getEntity());

                if (resp.getCode() < 200 || resp.getCode() >= 300) {
                    throw new OpenAIChatException(
                            "OpenAI API returned HTTP " + resp.getCode()
                                    + ": " + responseBody
                    );
                }

                return responseBody;
            });
            return parseResponse(response);
        } catch (IOException e) {
            throw new OpenAIChatException("Could not call OpenAI API using Java client!", e);
        }

    }

    private HttpPost getRequest(String prompt) {
        var request = new HttpPost(OPENAI_API_URL);
        var openAIApiKey = System.getenv(OPENAI_API_KEY);

        if (openAIApiKey == null || openAIApiKey.isBlank()) {
            throw new OpenAIChatException(
                    "Environment variable " + OPENAI_API_KEY + " is not set!"
            );
        }

        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + openAIApiKey);

        Map<String, Object> userMessage = Map.of(
                "role", "user",
                "content", prompt
        );
        Map<String, Object> systemMessage = Map.of(
                "role", "system",
                "content", SYSTEM_PROMPT
        );
        Map<String, Object> body = Map.of(
                "model", OPENAI_MODEL,
                "messages", List.of(systemMessage, userMessage)
        );
        String requestBody = objectMapper.writeValueAsString(body);
        request.setEntity(new StringEntity(requestBody, ContentType.APPLICATION_JSON));
        return request;
    }

    private String parseResponse(String response) {
        JsonNode content = objectMapper.readTree(response)
                .path("choices")
                .path(0)
                .path("message")
                .path("content");

        if (content.isMissingNode() || content.isNull()) {
            throw new OpenAIChatException(
                    "OpenAI response does not contain choices[0].message.content!"
            );
        }

        return content.asString();
    }
}
