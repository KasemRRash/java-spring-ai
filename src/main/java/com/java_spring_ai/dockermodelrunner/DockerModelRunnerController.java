package com.java_spring_ai.dockermodelrunner;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Preserved for the existing project structure. Disabled by default in application.yaml.
 */
@RestController
@RequestMapping("/api/docker-model-runner/chat")
@ConditionalOnProperty(
        prefix = "app.docker-model-runner",
        name = "enabled",
        havingValue = "true"
)
public class DockerModelRunnerController {

    private static final String SYSTEM_PROMPT = "You are a helpful assistant that generates professional " +
            "LinkedIn posts about technical subjects. Ensure the posts are engaging. Use a friendly and " +
            "approachable tone while maintaining professionalism.";

    private final ChatClient chatClient;

    public DockerModelRunnerController(@Qualifier("openAIChatClient") ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    @PostMapping("/linkedin-post-generator")
    public String generateLinkedinPost(@RequestBody String message) {
        return chatClient.prompt()
                .system(SYSTEM_PROMPT)
                .user(message)
                .call()
                .content();
    }
}
