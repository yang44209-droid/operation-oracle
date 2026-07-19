package com.ee5805.oracle.web;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HealthServletTest {

    @Test
    void usesStableHealthResponse() {
        assertEquals("OK", HealthServlet.RESPONSE_TEXT);
    }
}
