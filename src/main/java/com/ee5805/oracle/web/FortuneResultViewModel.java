package com.ee5805.oracle.web;

import com.ee5805.oracle.application.GenerateFortuneResult;
import com.ee5805.oracle.model.Fortune;
import com.ee5805.oracle.model.Interest;
import com.ee5805.oracle.model.ResponseLanguage;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class FortuneResultViewModel {
    private final GenerateFortuneResult result;
    private final Messages messages;
    private final String beijingTime;
    private final String zoneDisplay;
    private final String fortuneHeading;
    private final String category;
    private final String mockStatus;
    private final List<InterestView> interests;

    public FortuneResultViewModel(GenerateFortuneResult result) {
        this.result = Objects.requireNonNull(result, "result");
        ResponseLanguage language = result.getResponseLanguage();
        this.messages = Messages.forLanguage(language);
        ZonedDateTime time = result.getBaziResult().getBeijingBirthTime().getDateTime();
        this.beijingTime = formatter(language).format(time);
        this.zoneDisplay = time.getZone().getId() + " (UTC" + time.getOffset().getId() + ")";
        this.fortuneHeading = messages.fortuneNumber(result.getFortune().getNumber());
        this.category = messages.category(result.getFortune().getLevel());
        this.mockStatus = providerLabel(language, result.isMock());
        List<InterestView> rows = new ArrayList<>();
        for (Interest interest : result.getInterests()) {
            rows.add(new InterestView(messages.interest(interest),
                    result.getInterpretation().getInterestInterpretations().get(interest)));
        }
        this.interests = Collections.unmodifiableList(rows);
    }

    private static DateTimeFormatter formatter(ResponseLanguage language) {
        if (language == ResponseLanguage.EN) {
            return DateTimeFormatter.ofPattern("d MMMM uuuu, HH:mm", Locale.ENGLISH);
        }
        Locale locale = language == ResponseLanguage.JA ? Locale.JAPANESE : Locale.SIMPLIFIED_CHINESE;
        return DateTimeFormatter.ofPattern("uuuu年M月d日 HH:mm", locale);
    }

    private static String providerLabel(ResponseLanguage language, boolean mock) {
        if (language == ResponseLanguage.ZH_CN) return mock ? "模拟解读" : "Azure GPT-4o 真实解读";
        if (language == ResponseLanguage.JA) return mock ? "模擬解釈" : "Azure GPT-4o 解釈";
        return mock ? "Mock interpretation" : "Azure GPT-4o interpretation";
    }

    public GenerateFortuneResult getResult() { return result; }
    public Messages getMessages() { return messages; }
    public String getBeijingTime() { return beijingTime; }
    public String getZoneDisplay() { return zoneDisplay; }
    public String getFortuneHeading() { return fortuneHeading; }
    public String getCategory() { return category; }
    public String getMockStatus() { return mockStatus; }
    public List<InterestView> getInterests() { return interests; }

    public static final class InterestView {
        private final String label;
        private final String interpretation;
        InterestView(String label, String interpretation) { this.label = label; this.interpretation = interpretation; }
        public String getLabel() { return label; }
        public String getInterpretation() { return interpretation; }
    }

    public static final class Messages {
        private final String htmlLang, pageTitle, heading, notice, baziTitle, beijingTimeLabel, zoneLabel;
        private final String yearPillar, monthPillar, dayPillar, hourPillar, combinedBazi, resultType;
        private final String categoryLabel, poemLabel, interpretationTitle, languageLabel, selectedInterests;
        private final String summary, practicalAdvice, disclaimer, generateAgain, backDashboard, mockResult, liveResult;

        private Messages(String... values) {
            htmlLang=values[0]; pageTitle=values[1]; heading=values[2]; notice=values[3]; baziTitle=values[4];
            beijingTimeLabel=values[5]; zoneLabel=values[6]; yearPillar=values[7]; monthPillar=values[8];
            dayPillar=values[9]; hourPillar=values[10]; combinedBazi=values[11]; resultType=values[12];
            categoryLabel=values[13]; poemLabel=values[14]; interpretationTitle=values[15]; languageLabel=values[16];
            selectedInterests=values[17]; summary=values[18]; practicalAdvice=values[19]; disclaimer=values[20];
            generateAgain=values[21]; backDashboard=values[22]; mockResult=values[23]; liveResult=values[24];
        }

        static Messages forLanguage(ResponseLanguage language) {
            if (language == ResponseLanguage.ZH_CN) return new Messages("zh-CN", "签诗结果 - Operation Oracle", "您的签诗结果",
                    "模拟结果——仅供教育与娱乐。", "八字信息", "北京时间", "标准时区", "年柱", "月柱", "日柱", "时柱", "完整八字",
                    "结果类型", "吉凶等级", "签诗原文", "解签", "语言", "所选主题", "综合解读", "建议", "免责声明", "再求一签", "返回主页", "模拟结果", "实时结果");
            if (language == ResponseLanguage.JA) return new Messages("ja", "おみくじ結果 - Operation Oracle", "おみくじ結果",
                    "模擬結果——教育・娯楽目的のみ。", "八字情報", "北京時間", "タイムゾーン", "年柱", "月柱", "日柱", "時柱", "八字",
                    "結果タイプ", "運勢区分", "おみくじ原文", "解釈", "言語", "選択したテーマ", "総合解釈", "アドバイス", "免責事項", "もう一度引く", "ダッシュボードへ戻る", "模擬結果", "ライブ結果");
            return new Messages("en", "Fortune Result - Operation Oracle", "Your Fortune", "Mock result — for education and entertainment only.",
                    "BaZi Snapshot", "Beijing Time", "Zone", "Year Pillar", "Month Pillar", "Day Pillar", "Hour Pillar", "Combined BaZi",
                    "Result Type", "Category", "Fortune Poem", "Interpretation", "Language", "Selected Interests", "Summary", "Practical Advice",
                    "Disclaimer", "Generate Again", "Back to Dashboard", "Mock Result", "Live Result");
        }

        String fortuneNumber(int number) {
            if ("zh-CN".equals(htmlLang)) return "第 " + number + " 签";
            if ("ja".equals(htmlLang)) return "おみくじ番号 " + number;
            return "Fortune No. " + number;
        }
        String category(Fortune.Level level) {
            if ("zh-CN".equals(htmlLang)) return level == Fortune.Level.GOOD ? "上签（吉）" : level == Fortune.Level.BAD ? "下签（凶）" : "中签（中）";
            if ("ja".equals(htmlLang)) return level == Fortune.Level.GOOD ? "吉" : level == Fortune.Level.BAD ? "凶" : "中";
            return level == Fortune.Level.GOOD ? "Good" : level == Fortune.Level.BAD ? "Bad" : "Medium";
        }
        String interest(Interest interest) {
            if ("zh-CN".equals(htmlLang)) return interest == Interest.ROMANCE ? "感情" : interest == Interest.CAREER ? "事业" : interest == Interest.WEALTH ? "财富" : interest == Interest.HEALTH ? "健康" : "家庭";
            if ("ja".equals(htmlLang)) return interest == Interest.ROMANCE ? "恋愛" : interest == Interest.CAREER ? "仕事" : interest == Interest.WEALTH ? "金運" : interest == Interest.HEALTH ? "健康" : "家族";
            String code = interest.getCode(); return Character.toUpperCase(code.charAt(0)) + code.substring(1);
        }

        public String getHtmlLang(){return htmlLang;} public String getPageTitle(){return pageTitle;} public String getHeading(){return heading;}
        public String getNotice(){return notice;} public String getBaziTitle(){return baziTitle;} public String getBeijingTimeLabel(){return beijingTimeLabel;}
        public String getZoneLabel(){return zoneLabel;} public String getYearPillar(){return yearPillar;} public String getMonthPillar(){return monthPillar;}
        public String getDayPillar(){return dayPillar;} public String getHourPillar(){return hourPillar;} public String getCombinedBazi(){return combinedBazi;}
        public String getResultType(){return resultType;} public String getCategoryLabel(){return categoryLabel;} public String getPoemLabel(){return poemLabel;}
        public String getInterpretationTitle(){return interpretationTitle;} public String getLanguageLabel(){return languageLabel;}
        public String getSelectedInterests(){return selectedInterests;} public String getSummary(){return summary;} public String getPracticalAdvice(){return practicalAdvice;}
        public String getDisclaimer(){return disclaimer;} public String getGenerateAgain(){return generateAgain;} public String getBackDashboard(){return backDashboard;}
    }
}
