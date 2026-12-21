package com.mindease.ai;

/** What the employee submitted. Screener items are 0..3 (not at all .. nearly every day). */
public record CheckInInput(int mood, int phq1, int phq2, int gad1, int gad2, String feelingsText) {
    public int phqTotal() { return phq1 + phq2; }
    public int gadTotal() { return gad1 + gad2; }
}
