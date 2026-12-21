# MindEase

[![CI](https://github.com/KOTAkh04/stunning-octo-parakeet/actions/workflows/ci.yml/badge.svg)](https://github.com/KOTAkh04/stunning-octo-parakeet/actions/workflows/ci.yml)

**An AI-assisted therapy recommendation platform that organizations offer their people as a wellness benefit.**

Members do a two-minute wellbeing check-in (mood, the PHQ-2 and GAD-2 screening questions, and a few words about how they feel). A recommendation agent analyses it with the person's recent history and decides the next step: a self-care plan, a suggestion or recommendation to see a therapist (with matched, verified therapists), or urgent help with crisis helplines. Members book online sessions paid from their employer's allowance, and every session is tracked with notes and a member-controlled health history. HR sees only anonymous, k-anonymised trends.

> MindEase is a support tool, not a medical service or an emergency service. See [docs/SAFETY.md](docs/SAFETY.md).

## Features

| For | What they get |
|---|---|
| Members (employees, students) | Check-ins, AI analysis and recommendation, therapist matching, booking with employer allowance, session tracking and notes, health records, privacy center (export, delete, consent, access log) |
| Therapists | Apply with registration number, verified by admin, manage open times, confirm / complete sessions, write notes, view a member's history only if they shared it (every view audit-logged) |
| Organizations (HR) | Join code and email-domain restriction, allowance settings, anonymous dashboard: participation, weekly wellbeing trend, positive-screen rate, top themes, sessions, budget utilisation. Any figure from fewer than 5 people is hidden; crisis data is never shown |
| MindEase team | Platform stats (DAU/WAU/MAU, recommendation to booking conversion, sessions, crisis escalations, wellbeing change), therapist verification |

## Tech stack

- **Backend:** Java 21, Spring Boot 3.5 (Web, Data JPA, Security with JWT resource server, Validation, Actuator), MySQL 8 (H2 for local dev)
- **AI:** Claude API through the official Anthropic Java SDK with structured outputs, behind a `TextAnalyzer` interface; an offline lexicon analyzer is the fallback
- **Frontend:** React 19, React Router, Vite; no UI framework, hand-written SVG charts
- **Security:** BCrypt, HS256 JWT, AES-256-GCM field encryption, role-based method security, CSP headers, audit log
- **Tests:** JUnit 5 + MockMvc end-to-end API flows; Playwright browser run

## Run it locally

Prerequisites: Java 21, Maven, Node 20+.

```bash
# 1. Build the React app into the Spring Boot static folder
cd frontend && npm install && npm run build && cd ..

# 2. Run the API + web app on http://localhost:8080
cd backend
export MINDEASE_ADMIN_EMAILS=you@example.com      # this email becomes platform admin when it signs up
export MINDEASE_ENCRYPTION_KEY=$(openssl rand -base64 32)
export ANTHROPIC_API_KEY=sk-ant-...               # optional; without it the offline analyzer is used
mvn spring-boot:run
```

Then open http://localhost:8080, choose **I have an organization code**, and use `DEMO2026` (a demo organization with fictional therapists, created on first start).

For frontend development with hot reload, run `npm run dev` in `frontend/` (it proxies `/api` to port 8080).

### With Docker and MySQL

```bash
cp .env.example .env   # fill in the secrets
docker compose up --build
```

### Deploy online for free

Render + TiDB Cloud free tiers, with `render.yaml` included: see [docs/DEPLOY.md](docs/DEPLOY.md).

### Tests

```bash
cd backend && mvn test
```

## Project layout

```
backend/src/main/java/com/mindease/
  ai/        SafetyScreen, TextAnalyzer, ClaudeAnalyzer, RuleBasedAnalyzer
  service/   RecommendationAgent, BookingService, PrivacyService, StatsService, AuthService
  domain/    JPA entities (Organization, User, Therapist, Slot, CheckIn, Consultation, ...)
  web/       REST controllers
  security/  JWT, encryption converter
frontend/src/
  pages/     Landing, Auth, Dashboard, CheckIn, Therapists, Sessions, Records, PrivacyCenter,
             TherapistHome, OrgHome, AdminHome, Legal
docs/
  ARCHITECTURE.md, SAFETY.md, LAUNCH_PLAN.md, legal/TERMS_OF_SERVICE.md, legal/PRIVACY_POLICY.md
```

## Before a real launch

See the checklist in [docs/SAFETY.md](docs/SAFETY.md) and [docs/LAUNCH_PLAN.md](docs/LAUNCH_PLAN.md): clinician review of the safety rules, lawyer review of the Terms and Privacy Policy, real verified therapists, `MINDEASE_SEED_DEMO=false`, secrets set, HTTPS.
