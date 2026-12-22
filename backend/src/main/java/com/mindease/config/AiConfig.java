package com.mindease.config;

import com.mindease.ai.ClaudeAnalyzer;
import com.mindease.ai.RuleBasedAnalyzer;
import com.mindease.ai.TextAnalyzer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * Picks the analyzer: Claude when mindease.ai.provider=claude and an API key is present,
 * otherwise the offline rule-based analyzer. To use another LLM, implement TextAnalyzer.
 */
@Configuration
public class AiConfig {
    private static final Logger log = LoggerFactory.getLogger(AiConfig.class);

    @Bean
    @Primary
    TextAnalyzer primaryAnalyzer(AppProperties props, RuleBasedAnalyzer rules) {
        // Anything that isn't a real key (blank, "none", "-") means: run offline.
        String key = System.getenv("ANTHROPIC_API_KEY");
        boolean hasKey = (key != null && key.trim().startsWith("sk-ant-")) || notBlank(System.getenv("ANTHROPIC_AUTH_TOKEN"));
        if ("claude".equalsIgnoreCase(props.ai().provider()) && hasKey) {
            log.info("Check-in analysis: Claude ({})", props.ai().model());
            return new ClaudeAnalyzer(props);
        }
        log.info("Check-in analysis: offline rule-based analyzer (set ANTHROPIC_API_KEY to use Claude)");
        return rules;
    }

    private static boolean notBlank(String s) { return s != null && !s.isBlank(); }
}
