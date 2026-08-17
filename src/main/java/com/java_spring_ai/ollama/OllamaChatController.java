package com.java_spring_ai.ollama;

import com.java_spring_ai.ollama.dto.response.SummarizationResponse;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping({"/api/ollama/chat", "/api/openai/chat"})
public class OllamaChatController {

    private static final String SUMMARIZATION_SYSTEM_PROMPT = """
            You are a helpful assistant that summarizes any given content.
            Ensure the summary is concise, informative, and captures the key points.
            Use a friendly and approachable tone while maintaining professionalism.
            Do not answer anything other than summarization requests.
            If the request is not about summarization, respond with:
            'I can only help with summarization tasks.'
            """;

    private static final String EMAIL_SYSTEM_PROMPT = """
            You are a helpful assistant that drafts professional and concise emails.
            Ensure emails are clear, polite, and tailored to the given context.
            Use a formal and respectful tone while maintaining brevity.
            """;

    private final ChatClient chatClient;

    public OllamaChatController(@Qualifier("ollamaChatClient") ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    @PostMapping("/draft-email")
    public String draftEmail(@RequestBody String message) {
        return chatClient.prompt()
                .system(EMAIL_SYSTEM_PROMPT)
                .user(message)
                .call()
                .content();
    }

    @PostMapping("/summarize")
    public ChatClientResponse summarize(@RequestBody String message) {
        return chatClient.prompt()
                .system(SUMMARIZATION_SYSTEM_PROMPT)
                .user(message)
                .call()
                .chatClientResponse();
    }

    @PostMapping(value = "/summarize-with-streaming", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> summarizeWithStreaming(@RequestBody String message) {
        return chatClient.prompt()
                .system(SUMMARIZATION_SYSTEM_PROMPT)
                .user(message)
                .stream()
                .content()
                .bufferTimeout(40, Duration.ofMillis(200))
                .map(tokens -> String.join("", tokens));
    }

    @PostMapping("/summarize-meeting-notes")
    public String summarizeMeetingNotes(@RequestBody String meetingNotes) {
        return chatClient.prompt()
                .system(SUMMARIZATION_SYSTEM_PROMPT)
                .user(user -> user.text("""
                        Summarize the following meeting notes.

                        Meeting notes:
                        {meetingNotes}

                        Return two sections: Action Items and Decisions.
                        """).param("meetingNotes", meetingNotes))
                .call()
                .content();
    }

    @PostMapping({
            "/summarize-meeting-structured-list",
            "/summarize-meeting-notes-structured-list"
    })
    public List<SummarizationResponse> summarizeMeetingStructuredList(
            @RequestBody String meetingNotes
    ) {
        return chatClient.prompt()
                .system(SUMMARIZATION_SYSTEM_PROMPT)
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
