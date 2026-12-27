package bg.guitarschool.service;

import bg.guitarschool.domain.Booking;
import bg.guitarschool.domain.BookingStatus;
import bg.guitarschool.domain.LessonType;
import bg.guitarschool.domain.Level;
import bg.guitarschool.domain.Student;
import bg.guitarschool.domain.Teacher;
import bg.guitarschool.domain.TimeSlot;
import bg.guitarschool.pricing.StandardPricing;
import bg.guitarschool.repository.memory.InMemoryBookingRepository;
import bg.guitarschool.repository.memory.InMemorySlotRepository;
import bg.guitarschool.repository.memory.InMemoryStudentRepository;
import bg.guitarschool.repository.memory.InMemoryTeacherRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CancellationTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 4, 12, 0); // понеделник

    private final InMemoryBookingRepository bookings = new InMemoryBookingRepository();
    private final InMemorySlotRepository slots = new InMemorySlotRepository();
    private final InMemoryStudentRepository students = new InMemoryStudentRepository();
    private final InMemoryTeacherRepository teachers = new InMemoryTeacherRepository();
    private final BookingService service = new BookingService(bookings, slots, students, teachers,
            new StandardPricing(),
            Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    private int teacherId;
    private int alex;
    private int elena;

    @BeforeEach
    void setUp() {
        teacherId = teachers.save(new Teacher(0, "Иван", LessonType.ACOUSTIC)).id();
        alex = students.save(new Student(0, "Алекс", "alex@example.com", Level.BEGINNER, true)).id();
        elena = students.save(new Student(0, "Елена", "elena@example.com", Level.ADVANCED, false)).id();
    }

    private Booking bookLessonAt(LocalDateTime start) {
        int slotId = slots.save(new TimeSlot(0, teacherId, LessonType.ACOUSTIC, start, 60)).id();
        return service.book(alex, slotId);
    }

    @Test
    void cancellationExactly24HoursBeforeIsAllowed() {
        Booking booking = bookLessonAt(NOW.plusHours(24));

        service.cancel(alex, booking.id());

        assertEquals(BookingStatus.CANCELLED, bookings.findById(booking.id()).orElseThrow().status());
    }

    @Test
    void lateCancellationIsRejected() {
        Booking booking = bookLessonAt(NOW.plusHours(24).minusMinutes(1));

        assertThrows(BusinessRuleException.class, () -> service.cancel(alex, booking.id()));
    }

    @Test
    void cancelledSlotCanBeBookedByAnotherStudent() {
        Booking booking = bookLessonAt(NOW.plusDays(3));
        service.cancel(alex, booking.id());

        assertEquals(elena, service.book(elena, booking.slotId()).studentId());
    }

    @Test
    void cannotCancelTwiceOrSomeoneElsesBooking() {
        Booking booking = bookLessonAt(NOW.plusDays(3));

        assertThrows(IllegalArgumentException.class, () -> service.cancel(elena, booking.id()));
        service.cancel(alex, booking.id());
        assertThrows(BusinessRuleException.class, () -> service.cancel(alex, booking.id()));
    }
}
