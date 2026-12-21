package com.mindease;

import com.mindease.ai.CheckInInput;
import com.mindease.ai.RuleBasedAnalyzer;
import com.mindease.ai.SafetyScreen;
import com.mindease.domain.RiskTier;
import com.mindease.service.RecommendationAgentTestAccess;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ScoringTest {
    final SafetyScreen safety = new SafetyScreen();
    final RuleBasedAnalyzer rules = new RuleBasedAnalyzer();

    @Test
    void safetyScreenCatchesCommonPhrasings() {
        for (String s : List.of("I want to kill myself", "thinking about ending my life", "I've been cutting myself",
                "everyone would be better off dead without me", "I don't want to live anymore", "suicidal thoughts again")) {
            assertThat(safety.isCrisis(s)).as(s).isTrue();
        }
        for (String s : List.of("mujhe ab jeena nahi chahti", "sach mein marna chahta hoon", "khudkushi ka khayal aata hai",
                "naaku chanipovalani undi", "inka brathakalani ledu", "मैं मरना चाहता हूँ", "आत्महत्या के विचार", "నాకు చనిపోవాలని ఉంది")) {
            assertThat(safety.isCrisis(s)).as(s).isTrue();
        }
        for (String s : List.of("aaj kaam bahut tha, thak gaya", "exam ki tension hai", "chala pani undi ivvala", "मुझे नींद नहीं आती",
                "this deadline is killing me", "I'm dying to see the movie", "work was hard today", "")) {
            assertThat(safety.isCrisis(s)).as(s).isFalse();
        }
    }

    @Test
    void phqGadCutoffsDriveTier() {
        assertThat(RecommendationAgentTestAccess.tier(new CheckInInput(8, 0, 0, 0, 0, ""), 80)).isEqualTo(RiskTier.LOW);
        assertThat(RecommendationAgentTestAccess.tier(new CheckInInput(6, 2, 1, 0, 0, ""), 60)).isEqualTo(RiskTier.MODERATE);
        assertThat(RecommendationAgentTestAccess.tier(new CheckInInput(6, 3, 2, 0, 0, ""), 60)).isEqualTo(RiskTier.HIGH);
        assertThat(RecommendationAgentTestAccess.tier(new CheckInInput(5, 0, 0, 0, 0, ""), 25)).isEqualTo(RiskTier.HIGH);
    }

    @Test
    void wellbeingIndexIsBounded() {
        assertThat(RecommendationAgentTestAccess.index(new CheckInInput(10, 0, 0, 0, 0, ""), 1.0)).isEqualTo(100);
        assertThat(RecommendationAgentTestAccess.index(new CheckInInput(1, 3, 3, 3, 3, ""), -1.0)).isEqualTo(0);
    }

    @Test
    void lexiconHandlesNegation() {
        var happy = rules.analyze(new CheckInInput(5, 0, 0, 0, 0, "I feel happy and calm"), List.of());
        var notHappy = rules.analyze(new CheckInInput(5, 0, 0, 0, 0, "I am not happy and not calm"), List.of());
        assertThat(happy.sentiment()).isGreaterThan(0);
        assertThat(notHappy.sentiment()).isLessThan(0);
    }
}
