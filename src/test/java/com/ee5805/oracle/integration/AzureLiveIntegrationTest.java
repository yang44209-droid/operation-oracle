package com.ee5805.oracle.integration;

import static org.junit.jupiter.api.Assertions.*;
import com.ee5805.oracle.model.*;
import com.ee5805.oracle.service.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

@EnabledIfEnvironmentVariable(named="ORACLE_RUN_AZURE_LIVE_TEST", matches="(?i)true")
class AzureLiveIntegrationTest {
    @Test void realAzureBaziAndThreeLanguageInterpretationsValidate() {
        AiService service = AiServiceFactory.fromEnvironment();
        assertInstanceOf(AzureOpenAiService.class, service,
                "Set ORACLE_AI_PROVIDER=azure for the live test");
        BaziResult bazi = service.calculateBazi(new BirthProfile(LocalDate.of(2000, 1, 1), LocalTime.NOON, "Asia/Shanghai"));
        assertFalse(bazi.isMock());
        Fortune fortune = new Fortune(1, Fortune.Level.MEDIUM, "鐘聲清亮引人前行");
        for (ResponseLanguage language : ResponseLanguage.values()) {
            FortuneInterpretation value = service.interpretFortune(bazi, fortune,
                    EnumSet.of(Interest.CAREER, Interest.FAMILY), language);
            assertEquals(language, value.getLanguage());
            assertEquals(2, value.getInterestInterpretations().size());
        }
    }
}
