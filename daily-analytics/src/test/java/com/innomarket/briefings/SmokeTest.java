package com.innomarket.briefings;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SmokeTest {
    @Test void packageIsCorrect() {
        assertEquals("com.innomarket.briefings",Application.class.getPackageName());
    }
}
