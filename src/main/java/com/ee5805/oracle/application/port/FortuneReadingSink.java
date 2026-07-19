package com.ee5805.oracle.application.port;

import com.ee5805.oracle.application.FortuneReadingDraft;

public interface FortuneReadingSink {
    void save(FortuneReadingDraft draft);
}
