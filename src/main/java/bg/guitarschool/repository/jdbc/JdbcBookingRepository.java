package bg.guitarschool.repository.jdbc;

import bg.guitarschool.domain.Booking;
import bg.guitarschool.domain.BookingStatus;
import bg.guitarschool.repository.BookingRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class JdbcBookingRepository implements BookingRepository {
    private static final String SELECT =
            "SELECT id, student_id, slot_id, status, price, created_at FROM booking";

    private final Database database;

    public JdbcBookingRepository(Database database) {
        this.database = database;
    }

    @Override
    public Booking save(Booking booking) {
        if (booking.id() == 0) {
            return booking.withId(database.insert(
                    "INSERT INTO booking (student_id, slot_id, status, price, created_at) "
                            + "VALUES (?, ?, ?, ?, ?) RETURNING id",
                    booking.studentId(), booking.slotId(), booking.status().name(), booking.price(),
                    booking.createdAt()));
        }
        database.update("UPDATE booking SET status = ?, price = ? WHERE id = ?",
                booking.status().name(), booking.price(), booking.id());
        return booking;
    }

    @Override
    public void saveAll(List<Booking> bookings) {
        database.updateBatch("UPDATE booking SET status = ?, price = ? WHERE id = ?",
                bookings.stream()
                        .map(booking -> new Object[] {
                                booking.status().name(), booking.price(), booking.id()
                        })
                        .collect(Collectors.toList()));
    }

    @Override
    public Optional<Booking> findById(int id) {
        return database.queryOne(SELECT + " WHERE id = ?", JdbcBookingRepository::map, id);
    }

    @Override
    public List<Booking> findAll() {
        return database.query(SELECT + " ORDER BY id", JdbcBookingRepository::map);
    }

    @Override
    public List<Booking> findByStudentId(int studentId) {
        return database.query(SELECT + " WHERE student_id = ? ORDER BY id",
                JdbcBookingRepository::map, studentId);
    }

    @Override
    public Optional<Booking> findActiveBySlotId(int slotId) {
        return database.queryOne(SELECT + " WHERE slot_id = ? AND status = 'CONFIRMED'",
                JdbcBookingRepository::map, slotId);
    }

    private static Booking map(ResultSet row) throws SQLException {
        return new Booking(row.getInt("id"), row.getInt("student_id"), row.getInt("slot_id"),
                BookingStatus.valueOf(row.getString("status")), row.getBigDecimal("price"),
                row.getObject("created_at", LocalDateTime.class));
    }
}
