package com.mindease.ai;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Deterministic crisis screen. Runs on every check-in BEFORE the AI and independently of it,
 * so escalation never depends on a model or the network. The AI can raise the risk, never lower it.
 *
 * Deliberately broad: a false alarm costs little, a missed crisis costs a lot.
 * Not a clinical instrument; have a mental-health professional review it before launch.
 */
@Component
public class SafetyScreen {

    private static final List<Pattern> CRISIS = List.of(
            "\\bkill(ing)? my ?self\\b", "\\bend(ing)? (my life|it all)\\b", "\\bsuicid(e|al)\\b",
            "\\bwant(ed)? to die\\b", "\\bwish i (was|were) dead\\b", "\\bbetter off dead\\b",
            "\\bno reason to live\\b", "\\bdon'?t want to (live|be alive|exist)\\b",
            "\\b(cut|cutting|hurt|hurting|harm|harming) my ?self\\b", "\\bself[- ]?harm\\b",
            "\\boverdose\\b", "\\btake all (my|the) pills\\b", "\\bhang my ?self\\b",
            "\\bgoodbye (forever|everyone)\\b", "\\bi'?m not safe\\b", "\\bsomeone is (hurting|abusing) me\\b"
            ,
            // Romanized Hindi / Hinglish
            "\\bkhud ?ku?shi\\b", "\\baa?tma ?hatya\\b", "\\bmarna chaht[aie]\\b", "\\bmar jaa?na chaht[aie]\\b",
            "\\bjeena nahi chaht[aie]\\b", "\\bjeene ka (mann|man|mood) nahi\\b", "\\b(apni|meri) jaan (le|lena|de|dena)\\b",
            "\\bkhud ko (khatam|maar)\\b", "\\bzindagi (khatam|se tang)\\b", "\\bsuicide kar\\b",
            // Romanized Telugu
            "\\bchanipo(valani|tanu|ali)\\b", "\\bchaavaa?lani\\b", "\\bbr?a?th?akaa?lani ledu\\b", "\\bchampukov?aa?lani\\b"
    ).stream().map(p -> Pattern.compile(p, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)).toList();

    /**
     * Native-script phrases (Devanagari, Telugu). Word boundaries don't work reliably with
     * combining marks, so these are plain substring checks. Have native speakers extend this list.
     */
    private static final List<String> CRISIS_PHRASES = List.of(
            // Hindi
            "आत्महत्या", "खुदकुशी", "ख़ुदकुशी", "मरना चाहता", "मरना चाहती", "मर जाना चाहता", "मर जाना चाहती",
            "जीना नहीं चाहता", "जीना नहीं चाहती", "अपनी जान ले", "खुद को खत्म", "ज़िंदगी खत्म", "जिंदगी खत्म",
            // Telugu
            "ఆత్మహత్య", "చనిపోవాలని", "చావాలని", "బ్రతకాలని లేదు", "బతకాలని లేదు", "చంపుకోవాలని"
    );

    public record Helpline(String name, String phone, String alt) {}

    private static final Map<String, List<Helpline>> HELPLINES = Map.of(
            "IN", List.of(new Helpline("Tele-MANAS, Govt. of India (24x7, multilingual)", "14416", "1-800-891-4416"),
                          new Helpline("Emergency services", "112", null)),
            "US", List.of(new Helpline("988 Suicide & Crisis Lifeline (call or text)", "988", null),
                          new Helpline("Emergency services", "911", null)),
            "GB", List.of(new Helpline("Samaritans (24x7)", "116 123", null),
                          new Helpline("Emergency services", "999", null))
    );

    /** True if the text contains any crisis signal. */
    public boolean isCrisis(String text) {
        if (text == null || text.isBlank()) return false;
        if (CRISIS.stream().anyMatch(p -> p.matcher(text).find())) return true;
        String normalized = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFC);
        return CRISIS_PHRASES.stream().anyMatch(normalized::contains);
    }

    public List<Helpline> helplines(String country) {
        return HELPLINES.getOrDefault(country == null ? "IN" : country.toUpperCase(), HELPLINES.get("IN"));
    }
}
