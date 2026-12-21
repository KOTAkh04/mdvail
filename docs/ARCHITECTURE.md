# Architecture

```
 Browser (React SPA)
   |  HTTPS, Bearer JWT
   v
 Spring Boot API ───────────────► Claude API (structured output)
   |  controllers -> services            ^ fallback: RuleBasedAnalyzer (local)
   |  JPA (AES-GCM on sensitive columns)
   v
 MySQL
```

## The recommendation agent

`RecommendationAgent.process()` runs once per check-in:

1. **Safety screen** (`SafetyScreen`): deterministic regex patterns for suicidal ideation, self-harm and danger. Runs before and independently of the AI.
2. **Context**: loads the person's last 5 check-ins (date, scores, short summary).
3. **Analysis** (`TextAnalyzer`): `ClaudeAnalyzer` sends the check-in and history to Claude and gets back a typed `TextAnalysis` record (sentiment, emotions, themes, specialties needed, crisis signal, summary, self-care steps) using structured outputs. On any error it falls back to `RuleBasedAnalyzer` (sentiment lexicon with negation, keyword themes).
4. **Scoring**: wellbeing index (40% mood, 30% PHQ-2+GAD-2, 30% sentiment) and a risk tier from published screener cut-offs, raised by persistent distress or a sharp drop, and set to CRISIS by the screen or the AI. The AI can raise risk, never lower it.
5. **Decision**: tier to action (self-care, suggest therapy, recommend therapy, urgent help). Crisis wording is fixed, not generated.
6. **Matching**: verified therapists with free slots, scored by specialty overlap, language and availability (weighted higher when risk is high).

Each step adds a plain-language line to `reasoning`, shown to the member under "Why this recommendation?".

## Data model

| Entity | Notes |
|---|---|
| Organization | join code, optional email domain, sessions per member per year, covered amount |
| User | role EMPLOYEE / THERAPIST / ORG_ADMIN / PLATFORM_ADMIN, terms version + timestamps, health-data consent timestamp |
| Therapist, Slot | verification flag, specialties, languages; bookable times |
| CheckIn | inputs + analysis; free text, summary and plan encrypted |
| Consultation, SessionNote | status machine REQUESTED -> CONFIRMED -> COMPLETED / NO_SHOW, or CANCELLED; per-booking share-history consent; notes encrypted |
| HealthRecord | member-owned, encrypted |
| AllowanceEntry | ledger: -1 credit on covered booking, +1 on refund, with INR amount |
| Event | analytics: name + short label, never content |
| AuditLog | every therapist read of a member's history |

## Access rules

- Members see only their own data. Org admins get aggregates only (k >= 5, no crisis). Therapists see bookings with them, and a member's history only when that member ticked "share" on a non-cancelled booking with them; each view is logged and visible to the member.
- Role checks use `@PreAuthorize` and ownership checks in services, returning 404 rather than 403 where existence itself would leak.
- Abuse limits: 10 check-ins per day, 2 upcoming bookings per member, late-cancellation rule protects the employer budget, unverified therapists are hidden.

## Metrics (StatsService)

- Platform: members, orgs, DAU/WAU/MAU (people who checked in or booked), check-ins per person, recommendations by type, recommendation to booking conversion, sessions by status, crisis escalations, average wellbeing change first to latest check-in and share improved, daily series.
- Organization: enrolled, active and participation rate, weekly average wellbeing, positive-screen rate, top themes, sessions, allowance spent vs budget. Each suppressed below the group threshold.
