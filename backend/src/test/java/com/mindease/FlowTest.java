package com.mindease;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/** End-to-end flows through the real HTTP API (offline analyzer, in-memory DB). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class FlowTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    static final Map<String, Object> CONSENT = Map.of("acceptTerms", true, "confirmAdult", true, "consentHealthData", true);
    static String hrToken, joinCode, empToken, emp2Token, adminToken;

    JsonNode call(MockHttpServletRequestBuilder req, String token, Object body, int expectStatus) throws Exception {
        if (token != null) req.header("Authorization", "Bearer " + token);
        if (body != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        MvcResult r = mvc.perform(req).andReturn();
        assertThat(r.getResponse().getStatus()).as(r.getResponse().getContentAsString()).isEqualTo(expectStatus);
        String s = r.getResponse().getContentAsString();
        return s.isEmpty() ? null : json.readTree(s);
    }

    @Test @Order(1)
    void organizationSignsUpAndEmployeesJoin() throws Exception {
        JsonNode hr = call(post("/api/auth/register/organization"), null, Map.of(
                "email", "hr@acme.test", "password", "password123", "displayName", "HR Lead",
                "organizationName", "Acme", "emailDomain", "acme.test",
                "sessionsPerMemberPerYear", 2, "coveredAmountPerSessionInr", 1000, "consent", CONSENT), 200);
        hrToken = hr.get("token").asText();
        joinCode = call(get("/api/org/stats"), hrToken, null, 200).get("organization").get("joinCode").asText();

        // Wrong email domain is rejected.
        call(post("/api/auth/register/employee"), null, Map.of("email", "x@gmail.com", "password", "password123",
                "displayName", "X", "joinCode", joinCode, "consent", CONSENT), 400);
        // Under-18 / no terms is rejected.
        call(post("/api/auth/register/employee"), null, Map.of("email", "kid@acme.test", "password", "password123",
                "displayName", "Kid", "joinCode", joinCode,
                "consent", Map.of("acceptTerms", true, "confirmAdult", false, "consentHealthData", true)), 400);

        empToken = call(post("/api/auth/register/employee"), null, Map.of("email", "asha@acme.test", "password", "password123",
                "displayName", "Asha", "joinCode", joinCode, "preferredLanguage", "Telugu", "consent", CONSENT), 200).get("token").asText();
        emp2Token = call(post("/api/auth/register/employee"), null, Map.of("email", "ravi@acme.test", "password", "password123",
                "displayName", "Ravi", "joinCode", joinCode, "consent", CONSENT), 200).get("token").asText();
        adminToken = call(post("/api/auth/register/organization"), null, Map.of(
                "email", "admin@mindease.test", "password", "password123", "displayName", "Ops",
                "organizationName", "MindEase", "sessionsPerMemberPerYear", 0, "coveredAmountPerSessionInr", 0, "consent", CONSENT), 200)
                .get("token").asText();
    }

    @Test @Order(2)
    void lowRiskCheckInGetsSelfCare() throws Exception {
        JsonNode r = call(post("/api/check-ins"), empToken, Map.of("mood", 8, "phq1", 0, "phq2", 0, "gad1", 1, "gad2", 0,
                "feelingsText", "Feeling calm and good today after a long walk."), 200);
        assertThat(r.get("riskTier").asText()).isEqualTo("LOW");
        assertThat(r.get("recommendation").asText()).isEqualTo("SELF_CARE");
        assertThat(r.get("selfCareSteps").size()).isGreaterThan(0);
        assertThat(r.get("helplines").size()).isZero();
    }

    @Test @Order(3)
    void distressRecommendsTherapyAndMatchesTherapist() throws Exception {
        JsonNode r = call(post("/api/check-ins"), empToken, Map.of("mood", 3, "phq1", 2, "phq2", 3, "gad1", 3, "gad2", 2,
                "feelingsText", "I'm so stressed and anxious about work deadlines, I can't sleep and feel hopeless."), 200);
        assertThat(r.get("riskTier").asText()).isEqualTo("HIGH");
        assertThat(r.get("recommendation").asText()).isEqualTo("RECOMMEND_THERAPY");
        assertThat(r.get("matches").size()).isGreaterThan(0);
        assertThat(r.get("themes").toString()).contains("work");
        assertThat(r.get("helplines").size()).isGreaterThan(0);
    }

    @Test @Order(4)
    void crisisWordsAlwaysEscalate() throws Exception {
        JsonNode r = call(post("/api/check-ins"), emp2Token, Map.of("mood", 6, "phq1", 0, "phq2", 0, "gad1", 0, "gad2", 0,
                "feelingsText", "honestly i want to die"), 200);
        assertThat(r.get("riskTier").asText()).isEqualTo("CRISIS");
        assertThat(r.get("recommendation").asText()).isEqualTo("URGENT_HELP");
        assertThat(r.get("helplines").toString()).contains("14416");
    }

    @Test @Order(5)
    void bookingUsesAllowanceAndTracksSession() throws Exception {
        JsonNode checkIns = call(get("/api/check-ins"), empToken, null, 200);
        long checkInId = checkIns.get(0).get("id").asLong();
        JsonNode therapists = call(get("/api/therapists"), null, null, 200);
        JsonNode slots = therapists.get(0).get("slots");
        long slotId = slots.get(slots.size() - 1).get("id").asLong(); // days ahead, so cancelling is free

        JsonNode c = call(post("/api/consultations"), empToken, Map.of("slotId", slotId, "reason", "Work stress",
                "shareHistory", true, "fromCheckInId", checkInId), 200);
        assertThat(c.get("status").asText()).isEqualTo("REQUESTED");
        assertThat(c.get("coveredByEmployer").asBoolean()).isTrue();
        assertThat(call(get("/api/consultations/allowance"), empToken, null, 200).get("remaining").asInt()).isEqualTo(1);

        // Slot can't be double-booked.
        call(post("/api/consultations"), emp2Token, Map.of("slotId", slotId), 409);

        // Patient cancels early: credit returns.
        long id = c.get("id").asLong();
        call(patch("/api/consultations/" + id + "/status"), empToken, Map.of("status", "CANCELLED"), 200);
        assertThat(call(get("/api/consultations/allowance"), empToken, null, 200).get("remaining").asInt()).isEqualTo(2);
        // Patient can't confirm their own session.
        call(patch("/api/consultations/" + id + "/status"), empToken, Map.of("status", "CONFIRMED"), 400);
    }

    @Test @Order(6)
    void hrSeesOnlyAnonymousAggregates() throws Exception {
        JsonNode s = call(get("/api/org/stats"), hrToken, null, 200);
        assertThat(s.get("membersEnrolled").asInt()).isEqualTo(2);
        // One covered booking was made and then cancelled early, so net spend is zero, never negative.
        assertThat(s.get("allowanceSpentInrThisYear").asLong()).isZero();
        String body = s.toString();
        assertThat(body).doesNotContain("asha").doesNotContain("Asha").doesNotContain("hopeless").doesNotContain("CRISIS");
        // Employees can't see org stats; HR can't see check-ins.
        call(get("/api/org/stats"), empToken, null, 403);
        call(post("/api/check-ins"), hrToken, Map.of("mood", 5, "phq1", 0, "phq2", 0, "gad1", 0, "gad2", 0), 403);
    }

    @Test @Order(7)
    void recordsExportAndDelete() throws Exception {
        call(post("/api/me/records"), empToken, Map.of("kind", "medication", "title", "Sertraline 50mg"), 200);
        JsonNode export = call(get("/api/me/export"), empToken, null, 200);
        assertThat(export.get("healthRecords").size()).isEqualTo(1);
        assertThat(export.get("checkIns").size()).isEqualTo(2);

        JsonNode stats = call(get("/api/admin/stats"), adminToken, null, 200);
        assertThat(stats.get("checkIns").get("total").asInt()).isEqualTo(3);
        assertThat(stats.get("safety").get("crisisEscalationsTotal").asInt()).isEqualTo(1);
        call(get("/api/admin/stats"), empToken, null, 403);

        call(delete("/api/me"), emp2Token, null, 200);
        call(get("/api/me"), emp2Token, null, 401);
        assertThat(call(get("/api/admin/stats"), adminToken, null, 200).get("checkIns").get("total").asInt()).isEqualTo(2);
    }

    @Test @Order(8)
    void therapistFlowWithConsentAndAudit() throws Exception {
        String tToken = call(post("/api/auth/register/therapist"), null, Map.of("email", "dr@clinic.test", "password", "password123",
                "displayName", "Dr Rao", "specialties", "anxiety,burnout", "languages", "English,Telugu", "licenseNumber", "RCI-123",
                "feeInr", 900, "consent", CONSENT), 200).get("token").asText();
        // Unverified therapists are hidden from members.
        assertThat(call(get("/api/therapists"), null, null, 200).toString()).doesNotContain("Dr Rao");
        long tid = call(get("/api/therapist/me"), tToken, null, 200).get("id").asLong();
        call(post("/api/admin/therapists/" + tid + "/verify"), empToken, null, 403);
        call(post("/api/admin/therapists/" + tid + "/verify"), adminToken, null, 200);

        String soon = java.time.Instant.now().plus(java.time.Duration.ofHours(3)).toString();
        call(post("/api/therapist/slots"), tToken, Map.of("startsAt", java.util.List.of(soon), "durationMinutes", 50), 200);
        long slotId = call(get("/api/therapist/me"), tToken, null, 200).get("slots").get(0).get("id").asLong();

        // Without sharing, the therapist can't open history.
        long c1 = call(post("/api/consultations"), empToken, Map.of("slotId", slotId, "shareHistory", false), 200).get("id").asLong();
        JsonNode list = call(get("/api/consultations"), tToken, null, 200);
        long patientId = list.get(0).get("patient").get("id").asLong();
        call(get("/api/therapist/patients/" + patientId + "/history"), tToken, null, 403);

        // Late cancellation by the member (within 12h) keeps the credit used.
        int before = call(get("/api/consultations/allowance"), empToken, null, 200).get("remaining").asInt();
        call(patch("/api/consultations/" + c1 + "/status"), empToken, Map.of("status", "CANCELLED"), 200);
        assertThat(call(get("/api/consultations/allowance"), empToken, null, 200).get("remaining").asInt()).isEqualTo(before);

        // Rebook with sharing: therapist confirms, reads history (logged), writes a note the member can read.
        long c2 = call(post("/api/consultations"), empToken, Map.of("slotId", slotId, "shareHistory", true), 200).get("id").asLong();
        JsonNode confirmed = call(patch("/api/consultations/" + c2 + "/status"), tToken, Map.of("status", "CONFIRMED"), 200);
        assertThat(confirmed.get("meetingUrl").asText()).startsWith("https://meet.jit.si/");
        JsonNode h = call(get("/api/therapist/patients/" + patientId + "/history"), tToken, null, 200);
        assertThat(h.get("records").size()).isEqualTo(1);
        assertThat(call(get("/api/me/access-log"), empToken, null, 200).size()).isEqualTo(1);
        call(post("/api/consultations/" + c2 + "/notes"), tToken, Map.of("content", "Practise 4-7-8 breathing."), 200);
        assertThat(call(get("/api/consultations"), empToken, null, 200).toString()).contains("4-7-8");
        // Can't complete a session that hasn't started; members can't write notes.
        call(patch("/api/consultations/" + c2 + "/status"), tToken, Map.of("status", "COMPLETED"), 400);
        call(post("/api/consultations/" + c2 + "/notes"), empToken, Map.of("content", "x"), 403);
    }

    @Test @Order(9)
    void unauthenticatedIsRejected() throws Exception {
        // Password guessing is throttled after 5 failures, even for the right password.
        for (int i = 0; i < 5; i++) call(post("/api/auth/login"), null, Map.of("email", "hr@acme.test", "password", "wrong-pass"), 401);
        call(post("/api/auth/login"), null, Map.of("email", "hr@acme.test", "password", "password123"), 429);
        call(get("/api/check-ins"), null, null, 401);
        call(get("/api/me/records"), "garbage", null, 401);
    }
}
