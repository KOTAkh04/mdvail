package com.mindease.ai;

import java.util.List;

public interface TextAnalyzer {
    /** Short name stored with each check-in, e.g. "claude" or "rules". */
    String name();

    /**
     * @param input   the new check-in
     * @param history summaries of recent check-ins (most recent first), for context
     */
    TextAnalysis analyze(CheckInInput input, List<String> history);
}
