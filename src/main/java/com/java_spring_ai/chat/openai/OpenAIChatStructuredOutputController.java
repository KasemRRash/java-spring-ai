package com.java_spring_ai.chat.openai;

import com.java_spring_ai.chat.openai.dto.response.SummarizationResponse;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/openai/chat")
public class OpenAIChatStructuredOutputController {

    private static final String SYSTEM_PROMPT = """
            You summarize meeting notes and return structured information.
            Extract action items and decisions. Never invent information.
            """;

    private final ChatClient chatClient;

    public OpenAIChatStructuredOutputController(
            @Qualifier("openAIChatClient") ChatClient chatClient
    ) {
        this.chatClient = chatClient;
    }

    @PostMapping({
            "/summarize-meeting-structured-list",
            "/summarize-meeting-notes-structured-list"
    })
    public List<SummarizationResponse> summarizeMeetingStructuredList(
            @RequestBody String meetingNotes
    ) {
        return chatClient.prompt()
                .system(SYSTEM_PROMPT)
                .user(user -> user.text("""
                        Create exactly three different summaries of these meeting notes:

                        {meetingNotes}

                        For each summary, return actionItems, decisions and errorMessage.
                        Use an empty list when there are no action items or decisions.
                        Use null for errorMessage when the input can be summarized.
                        """).param("meetingNotes", meetingNotes))
                .call()
                .entity(
                        new ParameterizedTypeReference<List<SummarizationResponse>>() {
                        },
                        options -> options
                                .useProviderStructuredOutput()
                                .validateSchema()
                );
    }
}
