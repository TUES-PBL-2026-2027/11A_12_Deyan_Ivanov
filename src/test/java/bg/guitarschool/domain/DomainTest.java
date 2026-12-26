package bg.guitarschool.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DomainTest {
    private static final LocalDateTime TEN = LocalDateTime.of(2027, 1, 11, 10, 0);

    private TimeSlot slot(LocalDateTime start, int minutes) {
        return new TimeSlot(0, 1, LessonType.ACOUSTIC, start, minutes);
    }

    @Test
    void blankNameIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Teacher(0, "  ", LessonType.ELECTRIC));
    }

    @Test
    void nonPositiveDurationIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> slot(TEN, -30));
        assertThrows(IllegalArgumentException.class, () -> slot(TEN, 0));
    }

    @Test
    void intersectingSlotsOverlap() {
        assertTrue(slot(TEN, 60).overlaps(slot(TEN.plusMinutes(30), 60)));
    }

    @Test
    void backToBackSlotsDoNotOverlap() {
        assertFalse(slot(TEN, 60).overlaps(slot(TEN.plusHours(1), 60)));
    }
}
