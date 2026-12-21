package com.mindease.ai;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.beta.AnthropicBeta;
import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.anthropic.models.beta.messages.BetaStopReason;
import com.anthropic.models.beta.messages.MessageCreateParams;
import com.anthropic.models.beta.messages.StructuredMessageCreateParams;
import com.mindease.config.AppProperties;

import java.util.List;
import java.util.Optional;

/**
 * Analyzes a check-in with Claude and returns structured output (see {@link TextAnalysis}).
 * Created only when an API key is configured; see AiConfig.
 */
public class ClaudeAnalyzer implements TextAnalyzer {

    static final String SYSTEM_PROMPT = """
            You analyze wellbeing check-ins on MindEase, a workplace mental-health benefit.
            Each check-in has a mood score (1-10), PHQ-2 and GAD-2 screener answers (0-3 each),
            and optional free text. You also get short summaries of the person's recent check-ins.

            Produce the structured analysis requested. Guidelines:
            - Be warm, plain and non-judgmental. Speak to the person as "you".
            - Never diagnose, never mention medication, never use clinical labels about the person.
            - Self-care steps must be small, concrete and doable today.
            - Set crisisSignal=true for ANY hint of suicidal thoughts, self-harm, harm to others,
              abuse or immediate danger, even if indirect. When in doubt, set it to true.
            - Do not describe methods of self-harm under any circumstances.
            """;

    private final AnthropicClient client;
    private final String model;

    public ClaudeAnalyzer(AppProperties props) {
        this.client = AnthropicOkHttpClient.fromEnv();
        this.model = props.ai().model();
    }

    @Override
    public String name() { return "claude"; }

    @Override
    public TextAnalysis analyze(CheckInInput in, List<String> history) {
        String prompt = """
                Recent check-ins (most recent first):
                %s

                New check-in:
                mood: %d/10
                PHQ-2: little interest or pleasure = %d, feeling down or hopeless = %d
                GAD-2: nervous or on edge = %d, can't stop worrying = %d
                In their words: %s
                """.formatted(
                history.isEmpty() ? "(none)" : String.join("\n", history),
                in.mood(), in.phq1(), in.phq2(), in.gad1(), in.gad2(),
                in.feelingsText() == null || in.feelingsText().isBlank() ? "(nothing written)" : in.feelingsText());

        StructuredMessageCreateParams<TextAnalysis> params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(4000L)
                .system(SYSTEM_PROMPT)
                .outputConfig(TextAnalysis.class, BetaOutputConfig.Effort.LOW)
                // If a safety classifier declines, the API retries the request on a fallback model.
                .addBeta(AnthropicBeta.of("server-side-fallback-2026-07-01"))
                .fallbacksDefault()
                .addUserMessage(prompt)
                .build();

        var response = client.beta().messages().create(params);
        if (response.stopReason().equals(Optional.of(BetaStopReason.REFUSAL))) {
            throw new IllegalStateException("Model declined to analyze this check-in");
        }
        return response.content().stream()
                .flatMap(block -> block.text().stream())
                .map(typed -> typed.text())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No structured output in response"));
    }
}
