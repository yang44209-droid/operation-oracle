package com.ee5805.oracle.web;

import com.ee5805.oracle.model.ResponseLanguage;
import java.util.AbstractMap;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class UiMessages extends AbstractMap<String, String> {
    private static final Map<ResponseLanguage, UiMessages> ALL = createAll();
    private final ResponseLanguage language;
    private final Map<String, String> values;

    private UiMessages(ResponseLanguage language, Map<String, String> values) {
        this.language = language;
        Map<String, String> copy = new LinkedHashMap<>(values);
        copy.put("htmlLang", language.getCode());
        copy.put("languageCode", language.getCode());
        copy.put("language.zh-CN", "简体中文");
        copy.put("language.en", "English");
        copy.put("language.ja", "日本語");
        this.values = Collections.unmodifiableMap(copy);
    }

    public static UiMessages forLanguage(ResponseLanguage language) { return ALL.get(language); }
    @Override public String get(Object key) { return values.getOrDefault(key, String.valueOf(key)); }
    @Override public Set<Entry<String, String>> entrySet() { return values.entrySet(); }
    public String getInterestLabel(String code) { return get("interest." + code); }
    public String getHtmlLang() { return language.getCode(); }
    public String getLanguageCode() { return language.getCode(); }

    private static Map<ResponseLanguage, UiMessages> createAll() {
        Map<ResponseLanguage, UiMessages> all = new LinkedHashMap<>();
        all.put(ResponseLanguage.ZH_CN, new UiMessages(ResponseLanguage.ZH_CN, zh()));
        all.put(ResponseLanguage.EN, new UiMessages(ResponseLanguage.EN, en()));
        all.put(ResponseLanguage.JA, new UiMessages(ResponseLanguage.JA, ja()));
        return Collections.unmodifiableMap(all);
    }

    private static Map<String, String> zh() { return map(new String[][]{
        {"fortune.azureError","Azure GPT-4o 暂时不可用，请返回此表单重试。"},
        {"switch.label","界面语言"},{"home.title","Operation Oracle"},{"home.intro","安全注册、登录与模拟签诗体验。"},{"home.register","创建账户"},{"home.login","登录"},{"home.health","健康检查"},
        {"register.title","创建账户"},{"register.username","用户名"},{"register.password","密码"},{"register.confirm","确认密码"},{"register.place","出生地点"},{"register.date","出生日期"},{"register.time","出生时间"},{"register.zone","出生时区"},{"register.submit","注册"},{"register.loginPrompt","已有账户？"},{"register.login","登录"},
        {"login.title","登录"},{"login.username","用户名"},{"login.password","密码"},{"login.submit","登录"},{"login.registerPrompt","还没有账户？"},{"login.register","注册"},
        {"dashboard.title","主页"},{"dashboard.welcome","欢迎"},{"profile.place","出生地点"},{"profile.date","出生日期"},{"profile.time","出生时间"},{"profile.zone","出生时区"},{"dashboard.generate","求签"},{"dashboard.logout","退出登录"},
        {"fortune.title","求签"},{"fortune.notice","当前使用模拟八字与模拟 AI 解签，仅供教育与娱乐。"},{"fortune.profile","已保存的出生资料"},{"fortune.interests","关注主题（可多选）"},{"fortune.submit","生成签诗"},{"fortune.back","返回主页"},
        {"interest.romance","感情"},{"interest.career","事业"},{"interest.wealth","财富"},{"interest.health","健康"},{"interest.family","家庭"},
        {"error.title","请求失败"},{"error.heading","无法完成请求"},{"error.message","请返回后重试。页面不会显示敏感诊断信息。"},{"error.home","返回首页"}
    }); }

    private static Map<String, String> en() { return map(new String[][]{
        {"switch.label","Interface language"},{"home.title","Operation Oracle"},{"home.intro","Secure registration, sign-in and mock fortune readings."},{"home.register","Create Account"},{"home.login","Sign In"},{"home.health","Health Check"},
        {"register.title","Create Account"},{"register.username","Username"},{"register.password","Password"},{"register.confirm","Confirm Password"},{"register.place","Birth Place"},{"register.date","Birth Date"},{"register.time","Birth Time"},{"register.zone","Birth Time Zone"},{"register.submit","Register"},{"register.loginPrompt","Already registered?"},{"register.login","Sign In"},
        {"login.title","Sign In"},{"login.username","Username"},{"login.password","Password"},{"login.submit","Sign In"},{"login.registerPrompt","Need an account?"},{"login.register","Register"},
        {"dashboard.title","Dashboard"},{"dashboard.welcome","Welcome"},{"profile.place","Birth Place"},{"profile.date","Birth Date"},{"profile.time","Birth Time"},{"profile.zone","Birth Time Zone"},{"dashboard.generate","Generate Fortune"},{"dashboard.logout","Sign Out"},
        {"fortune.title","Generate Fortune"},{"fortune.notice","The configured AI provider is used for education and entertainment only."},{"fortune.azureError","Azure GPT-4o is temporarily unavailable. Please return to this form and try again."},{"fortune.profile","Saved Birth Profile"},{"fortune.interests","Interests (select one or more)"},{"fortune.submit","Generate Fortune"},{"fortune.back","Back to Dashboard"},
        {"interest.romance","Romance"},{"interest.career","Career"},{"interest.wealth","Wealth"},{"interest.health","Health"},{"interest.family","Family"},
        {"error.title","Request Error"},{"error.heading","We Could Not Complete That Request"},{"error.message","Please return and try again. No sensitive diagnostic details are displayed."},{"error.home","Return Home"}
    }); }

    private static Map<String, String> ja() { return map(new String[][]{
        {"fortune.azureError","Azure GPT-4o は現在利用できません。このフォームに戻って再試行してください。"},
        {"switch.label","表示言語"},{"home.title","Operation Oracle"},{"home.intro","安全な登録・ログインと模擬おみくじ体験。"},{"home.register","アカウント作成"},{"home.login","ログイン"},{"home.health","ヘルスチェック"},
        {"register.title","アカウント作成"},{"register.username","ユーザー名"},{"register.password","パスワード"},{"register.confirm","パスワード確認"},{"register.place","出生地"},{"register.date","生年月日"},{"register.time","出生時刻"},{"register.zone","出生タイムゾーン"},{"register.submit","登録"},{"register.loginPrompt","登録済みですか？"},{"register.login","ログイン"},
        {"login.title","ログイン"},{"login.username","ユーザー名"},{"login.password","パスワード"},{"login.submit","ログイン"},{"login.registerPrompt","アカウントが必要ですか？"},{"login.register","登録"},
        {"dashboard.title","ダッシュボード"},{"dashboard.welcome","ようこそ"},{"profile.place","出生地"},{"profile.date","生年月日"},{"profile.time","出生時刻"},{"profile.zone","出生タイムゾーン"},{"dashboard.generate","おみくじを引く"},{"dashboard.logout","ログアウト"},
        {"fortune.title","おみくじを引く"},{"fortune.notice","模擬八字と模擬 AI 解釈を使用しています。教育・娯楽目的のみです。"},{"fortune.profile","保存された出生情報"},{"fortune.interests","テーマ（複数選択可）"},{"fortune.submit","おみくじを生成"},{"fortune.back","ダッシュボードへ戻る"},
        {"interest.romance","恋愛"},{"interest.career","仕事"},{"interest.wealth","金運"},{"interest.health","健康"},{"interest.family","家族"},
        {"error.title","リクエストエラー"},{"error.heading","リクエストを完了できませんでした"},{"error.message","戻ってもう一度お試しください。機密情報は表示されません。"},{"error.home","ホームへ戻る"}
    }); }

    private static Map<String, String> map(String[][] entries) {
        Map<String, String> messages = new LinkedHashMap<>();
        for (String[] entry : entries) messages.put(entry[0], entry[1]);
        return messages;
    }
}
