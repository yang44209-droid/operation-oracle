package com.ee5805.oracle.service;

import com.ee5805.oracle.model.*;
import java.util.Set;

public interface AiService {
    BaziResult calculateBazi(BirthProfile birthProfile);
    FortuneInterpretation interpretFortune(BaziResult bazi, Fortune fortune,
                                            Set<Interest> interests, ResponseLanguage language);
}
