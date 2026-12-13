package com.example.lostfound.domain;

import com.example.lostfound.domain.LostItem.LostItemId;
import com.example.lostfound.domain.LostItem.LostItemPolicy;
import com.example.lostfound.domain.LostItem.LostItemStatus;
import com.example.lostfound.domain.LostItem.ReturnedItemIsFinalRule;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class LostItemTest {
    private final ReturnedItemIsFinalRule finalRule = new ReturnedItemIsFinalRule();

    @Test
    void createsIdWithValidValue() {
        UUID value = UUID.randomUUID();
        LostItemId id = new LostItemId(value);
        assertEquals(value, id.value());
    }

    @Test
    void rejectsNullValue() {
        assertThrows(IllegalArgumentException.class, () -> new LostItemId((UUID) null));
    }

    @Test
    void rejectsBlankValue() {
        assertThrows(IllegalArgumentException.class, () -> new LostItemId("   "));
    }

    @Test
    void createsDifferentNewIds() {
        LostItemId first = LostItemId.newId();
        LostItemId second = LostItemId.newId();
        assertNotNull(first.value());
        assertNotEquals(first, second);
    }

    @ParameterizedTest
    @CsvSource({
            "REPORTED, FOUND",
            "FOUND, RETURNED"
    })
    void allowsValidTransitions(String from, String to) {
        var target = LostItemStatus.valueOf(to);
        assertEquals(target, LostItemPolicy.move(LostItemStatus.valueOf(from), target));
    }

    @ParameterizedTest
    @CsvSource({
            "REPORTED, RETURNED",
            "RETURNED, FOUND"
    })
    void rejectsForbiddenTransitions(String from, String to) {
        var source = LostItemStatus.valueOf(from);
        var target = LostItemStatus.valueOf(to);
        assertThrows(IllegalStateException.class, () -> LostItemPolicy.move(source, target));
    }

    @Test
    void allowsCheckingAnActiveItem() {
        assertDoesNotThrow(() -> finalRule.check(LostItemStatus.REPORTED, LostItemStatus.FOUND));
    }

    @Test
    void stopsMovementAfterReturn() {
        assertThrows(
                IllegalStateException.class,
                () -> finalRule.check(LostItemStatus.RETURNED, LostItemStatus.FOUND)
        );
    }
}
