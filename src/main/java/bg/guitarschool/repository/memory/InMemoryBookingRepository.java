package bg.guitarschool.repository.memory;

import bg.guitarschool.domain.Booking;
import bg.guitarschool.repository.BookingRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryBookingRepository implements BookingRepository {
    private final Map<Integer, Booking> bookings = new LinkedHashMap<>();
    private int nextId = 1;

    @Override
    public Booking save(Booking booking) {
        rejectSecondActiveBooking(booking);
        Booking saved = booking.id() == 0 ? booking.withId(nextId++) : booking;
        bookings.put(saved.id(), saved);
        return saved;
    }

    @Override
    public void saveAll(List<Booking> updates) {
        updates.forEach(this::save);
    }

    /** Повтаря частичния уникален индекс от базата. */
    private void rejectSecondActiveBooking(Booking booking) {
        boolean taken = booking.isActive() && findActiveBySlotId(booking.slotId())
                .filter(existing -> existing.id() != booking.id())
                .isPresent();
        if (taken) {
            throw new IllegalStateException("slot " + booking.slotId() + " is already booked");
        }
    }

    @Override
    public Optional<Booking> findById(int id) {
        return Optional.ofNullable(bookings.get(id));
    }

    @Override
    public List<Booking> findAll() {
        return new ArrayList<>(bookings.values());
    }

    @Override
    public List<Booking> findByStudentId(int studentId) {
        return bookings.values().stream().filter(b -> b.studentId() == studentId).toList();
    }

    @Override
    public Optional<Booking> findActiveBySlotId(int slotId) {
        return bookings.values().stream()
                .filter(b -> b.slotId() == slotId && b.isActive())
                .findFirst();
    }
}
