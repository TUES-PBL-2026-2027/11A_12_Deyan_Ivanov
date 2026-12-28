package bg.guitarschool.repository;

import bg.guitarschool.domain.Booking;

import java.util.List;
import java.util.Optional;

public interface BookingRepository {
    Booking save(Booking booking);

    void saveAll(List<Booking> bookings);

    Optional<Booking> findById(int id);

    List<Booking> findAll();

    List<Booking> findByStudentId(int studentId);

    Optional<Booking> findActiveBySlotId(int slotId);
}
