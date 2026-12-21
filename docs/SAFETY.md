# Clinical safety and limitations

MindEase handles people who may be in distress. These are the design rules, and what still needs a clinician's review before launch.

## Design rules

1. **Safety runs first and alone.** `SafetyScreen` checks every check-in for crisis language with fixed patterns *before* any AI call, so escalation never depends on the model or the network.
2. **AI can raise risk, never lower it.** The final tier is the maximum of the screen, the AI's `crisisSignal`, the PHQ-2/GAD-2 scores and the trend.
3. **Fixed wording in a crisis.** For `CRISIS`, the person sees a reviewed, fixed message and helplines (Tele-MANAS 14416, 112), not model-generated text.
4. **Bias toward false alarms.** Patterns are broad. A false alarm shows helplines unnecessarily; a missed crisis could cost a life.
5. **No diagnosis, no medication.** The AI is instructed never to diagnose or mention medication, and the UI labels all output as self-help.
6. **Employers never see risk.** Crisis events are never in organization reports, and every org number needs at least 5 people.
7. **Rate limits.** At most 10 check-ins per person per day; logins locked for 15 minutes after 5 failures per account or 20 per IP.

## Scoring

| Signal | Source | Rule |
|---|---|---|
| PHQ-2 (0-6) | Kroenke et al. 2003 | >= 3 positive screen -> MODERATE; >= 5 -> HIGH |
| GAD-2 (0-6) | Kroenke et al. 2007 | >= 3 positive screen -> MODERATE; >= 5 -> HIGH |
| Wellbeing index (0-100) | 40% mood, 30% screeners, 30% sentiment | < 50 -> MODERATE; < 30 -> HIGH |
| Trend | last 2 check-ins MODERATE+ | current MODERATE -> HIGH |
| Sharp drop | >= 20 points below recent average | LOW -> MODERATE |
| Crisis | safety screen or AI | -> CRISIS (always wins) |

Tier -> action: LOW = self-care; MODERATE = suggest therapy; HIGH = recommend therapy + show helplines; CRISIS = urgent help first.

## Before real users

- [ ] A licensed clinical psychologist or psychiatrist reviews the crisis patterns, thresholds, fixed crisis message and self-care texts.
- [x] First Hindi, Telugu, Hinglish and romanized Telugu crisis phrases added and tested (`ScoringTest`).
- [ ] Native speakers review and extend those phrases; add other languages your members use.
- [ ] Decide the protocol when a Therapist learns of imminent risk (documented in Therapist onboarding).
- [ ] Replace the fictional demo therapists with verified real ones (`MINDEASE_SEED_DEMO=false`).
- [ ] Lawyer reviews Terms and Privacy Policy; fill in company, grievance officer, hosting region.
