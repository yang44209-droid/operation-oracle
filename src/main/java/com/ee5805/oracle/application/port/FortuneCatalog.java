package com.ee5805.oracle.application.port;

import com.ee5805.oracle.model.Fortune;

import java.util.Optional;

public interface FortuneCatalog {
    Optional<Fortune> findById(int fortuneId);
}
