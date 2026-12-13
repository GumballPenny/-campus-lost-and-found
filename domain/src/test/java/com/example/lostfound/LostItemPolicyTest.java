package com.example.lostfound;

import com.example.lostfound.domain.LostItem.LostItemPolicy;
import com.example.lostfound.domain.LostItem.LostItemStatus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LostItemPolicyTest {
    @ParameterizedTest
    @CsvSource({
            "REPORTED, FOUND",
            "FOUND, RETURNED"
    })
    void allowsValidTransitions(String from, String to) {
        assertEquals(status(to), LostItemPolicy.move(status(from), status(to)));
    }

    @ParameterizedTest
    @CsvSource({
            "REPORTED, RETURNED",
            "RETURNED, FOUND"
    })
    void rejectsForbiddenTransitions(String from, String to) {
        assertThrows(IllegalStateException.class, () -> LostItemPolicy.move(status(from), status(to)));
    }

    private LostItemStatus status(String value) {
        return LostItemStatus.valueOf(value);
    }
}
