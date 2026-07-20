package com.ee5805.oracle.service;

import com.ee5805.oracle.model.*;
import com.ee5805.oracle.time.BeijingTimeConverter;
import java.time.ZonedDateTime;
import java.text.Normalizer;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Set;
import org.json.JSONException;
import org.json.JSONObject;

public final class AzureOpenAiService implements AiService {
    private static final String STEMS = "甲乙丙丁戊己庚辛壬癸";
    private static final String BRANCHES = "子丑寅卯辰巳午未申酉戌亥";
    private final AzureChatClient client;
    private final BeijingTimeConverter converter;

    public AzureOpenAiService(AzureChatClient client) { this(client, new BeijingTimeConverter()); }
    AzureOpenAiService(AzureChatClient client, BeijingTimeConverter converter) { this.client = client; this.converter = converter; }

    @Override public BaziResult calculateBazi(BirthProfile profile) {
        BeijingBirthTime beijing = converter.convert(profile);
        ZonedDateTime time = beijing.getDateTime();
        String prompt = "Calculate the Four Pillars for this Beijing Time: " + time.toLocalDateTime()
                + " (Asia/Shanghai). Return one JSON object with exactly the string fields yearPillar, monthPillar, dayPillar, hourPillar."
                + " Every value must contain exactly two Chinese characters: one Heavenly Stem followed by one Earthly Branch."
                + " Values must not contain 年, 月, 日, 时, 時, 柱, parentheses, explanations, pinyin, five-element labels, zodiac labels, or Markdown."
                + " Valid format example only (not the answer): {\"yearPillar\":\"甲子\",\"monthPillar\":\"乙丑\",\"dayPillar\":\"丙寅\",\"hourPillar\":\"丁卯\"}.";
        JSONObject json = strictObject(client.complete("You calculate traditional BaZi for education and entertainment. Return only the requested strict JSON object. Each pillar value is exactly two Chinese characters with no suffix or explanation; no Markdown.", prompt, 0.0, 180));
        requireExactKeys(json, set("yearPillar", "monthPillar", "dayPillar", "hourPillar"));
        return new BaziResult(pillar(json, "yearPillar"), pillar(json, "monthPillar"),
                pillar(json, "dayPillar"), pillar(json, "hourPillar"), beijing, false);
    }

    @Override public FortuneInterpretation interpretFortune(BaziResult bazi, Fortune fortune,
                                                              Set<Interest> interests, ResponseLanguage language) {
        if (bazi == null || fortune == null || language == null || interests == null || interests.isEmpty())
            throw new IllegalArgumentException("BaZi, fortune, interests and language are required");
        StringBuilder codes = new StringBuilder();
        for (Interest interest : interests) { if (codes.length() > 0) codes.append(','); codes.append(interest.getCode()); }
        String prompt = "Language: " + language.getCode() + "\nBaZi: " + bazi.getCombinedBazi()
                + "\nFortune ID: " + fortune.getNumber() + "\nCategory: " + fortune.getLevel()
                + "\nChinese poem: " + fortune.getText() + "\nSelected interests: " + codes
                + "\nReturn exactly JSON fields summary, interestInterpretations, practicalAdvice, disclaimer."
                + " interestInterpretations must contain exactly the selected stable codes. Use cautious language; no medical diagnosis, legal, financial or investment guarantees."
                + " The disclaimer must explicitly say it is for education and entertainment only.";
        JSONObject json = strictObject(client.complete("You provide culturally respectful fortune-poem interpretation. Output strict JSON only in the requested language; no Markdown.", prompt, 0.2, 900));
        requireExactKeys(json, set("summary", "interestInterpretations", "practicalAdvice", "disclaimer"));
        JSONObject raw = json.optJSONObject("interestInterpretations");
        if (raw == null) throw new AzureAiException("interestInterpretations must be an object");
        Set<String> expected = new HashSet<>(); for (Interest i : interests) expected.add(i.getCode());
        requireExactKeys(raw, expected);
        EnumMap<Interest,String> details = new EnumMap<>(Interest.class);
        for (Interest i : interests) details.put(i, required(raw, i.getCode()));
        String disclaimer = required(json, "disclaimer");
        validateDisclaimer(disclaimer, language);
        return new FortuneInterpretation(required(json, "summary"), details, required(json, "practicalAdvice"), disclaimer, language);
    }

    private static JSONObject strictObject(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.startsWith("```json\n") && value.endsWith("```")) value = value.substring(8, value.length()-3).trim();
        else if (value.startsWith("```") || value.endsWith("```")) throw new AzureAiException("Unsafe Markdown response");
        try { JSONObject object = new JSONObject(value); if (!object.toString().equals(new JSONObject(object.toString()).toString())) throw new AzureAiException("Invalid object"); return object; }
        catch (JSONException e) { throw new AzureAiException("Assistant content is not valid JSON", e); }
    }
    private static String pillar(JSONObject json, String key) {
        String value = normalizePillar(required(json, key), key);
        if (value.codePointCount(0, value.length()) != 2) throw new AzureAiException(key + " must contain exactly two characters");
        int first = value.codePointAt(0), second = value.codePointAt(value.offsetByCodePoints(0, 1));
        if (STEMS.indexOf(first) < 0) throw new AzureAiException(key + " has an invalid Heavenly Stem");
        if (BRANCHES.indexOf(second) < 0) throw new AzureAiException(key + " has an invalid Earthly Branch");
        return value;
    }
    private static String normalizePillar(String raw, String key) {
        String value = Normalizer.normalize(raw.trim()
                .replace("\uFEFF", "").replace("\u200B", "").replace("\u200C", "")
                .replace("\u200D", "").replace("\u2060", ""), Normalizer.Form.NFC).trim();
        String[] suffixes;
        if ("yearPillar".equals(key)) suffixes = new String[]{"年柱", "年"};
        else if ("monthPillar".equals(key)) suffixes = new String[]{"月柱", "月"};
        else if ("dayPillar".equals(key)) suffixes = new String[]{"日柱", "日"};
        else if ("hourPillar".equals(key)) suffixes = new String[]{"时柱", "時柱", "时", "時"};
        else throw new AzureAiException("Unknown BaZi pillar field");
        for (String suffix : suffixes) {
            if (value.endsWith(suffix)) {
                String candidate = value.substring(0, value.length() - suffix.length());
                if (isValidPair(candidate)) return candidate;
            }
        }
        return value;
    }
    private static boolean isValidPair(String value) {
        if (value.codePointCount(0, value.length()) != 2) return false;
        int first = value.codePointAt(0), second = value.codePointAt(value.offsetByCodePoints(0, 1));
        return STEMS.indexOf(first) >= 0 && BRANCHES.indexOf(second) >= 0;
    }
    private static String required(JSONObject json, String key) {
        Object raw = json.opt(key); if (!(raw instanceof String) || ((String)raw).trim().isEmpty()) throw new AzureAiException(key + " is required");
        return ((String)raw).trim();
    }
    private static void requireExactKeys(JSONObject json, Set<String> expected) {
        if (!json.keySet().equals(expected)) throw new AzureAiException("Assistant JSON fields do not match the required schema");
    }
    private static Set<String> set(String... values) { Set<String> result = new HashSet<>(); java.util.Collections.addAll(result, values); return result; }
    private static void validateDisclaimer(String value, ResponseLanguage language) {
        String lower = value.toLowerCase(java.util.Locale.ROOT);
        boolean valid = language == ResponseLanguage.EN ? lower.contains("education") && lower.contains("entertainment")
                : language == ResponseLanguage.ZH_CN ? value.contains("教育") && value.contains("娱乐")
                : value.contains("教育") && (value.contains("娯楽") || value.contains("エンターテインメント"));
        if (!valid) throw new AzureAiException("Disclaimer must state the education and entertainment boundary");
    }
}
