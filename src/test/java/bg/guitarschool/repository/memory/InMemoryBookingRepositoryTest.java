package bg.guitarschool.repository.memory;

import bg.guitarschool.domain.Booking;
import bg.guitarschool.domain.BookingStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InMemoryBookingRepositoryTest {
    private final InMemoryBookingRepository repository = new InMemoryBookingRepository();

    private Booking booking(int studentId) {
        return new Booking(0, studentId, 7, BookingStatus.CONFIRMED,
                new BigDecimal("30.00"), LocalDateTime.of(2027, 1, 4, 12, 0));
    }

    @Test
    void slotCannotBeBookedTwice() {
        repository.save(booking(1));

        assertThrows(IllegalStateException.class, () -> repository.save(booking(2)));
    }

    @Test
    void cancelledSlotCanBeBookedAgain() {
        Booking first = repository.save(booking(1));
        repository.save(first.cancelled());

        Booking second = repository.save(booking(2));

        assertEquals(second, repository.findActiveBySlotId(7).orElseThrow());
        assertEquals(2, repository.findAll().size());
    }
}
