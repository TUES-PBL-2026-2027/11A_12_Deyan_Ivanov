package bg.guitarschool.service;

import bg.guitarschool.domain.Booking;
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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingServiceTest {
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

    /** Час след толкова дни от понеделника, в 14:00. */
    private int slot(int daysAhead) {
        return slots.save(new TimeSlot(0, teacherId, LessonType.ACOUSTIC,
                NOW.plusDays(daysAhead).withHour(14), 60)).id();
    }

    @Test
    void freeSlotIsBooked() {
        Booking booking = service.book(alex, slot(1));

        assertEquals(BookingService.STANDARD_PRICE, booking.price());
        assertEquals(alex, booking.studentId());
    }

    @Test
    void takenSlotIsRejected() {
        int slotId = slot(1);
        service.book(alex, slotId);

        assertThrows(BusinessRuleException.class, () -> service.book(elena, slotId));
    }

    @Test
    void studentCannotHaveOverlappingLessons() {
        service.book(alex, slot(1));
        int sameTime = slot(1);

        assertThrows(BusinessRuleException.class, () -> service.book(alex, sameTime));
    }

    @Test
    void fourthLessonInAWeekIsRejected() {
        service.book(alex, slot(1));
        service.book(alex, slot(2));
        service.book(alex, slot(3));
        int fourth = slot(6); // неделя от същата седмица

        assertThrows(BusinessRuleException.class, () -> service.book(alex, fourth));
    }

    @Test
    void limitStartsOverOnMonday() {
        service.book(alex, slot(1));
        service.book(alex, slot(2));
        service.book(alex, slot(3));
        int nextMonday = slot(7);

        assertDoesNotThrow(() -> service.book(alex, nextMonday));
    }

    @Test
    void pastSlotIsRejected() {
        int yesterday = slot(-1);

        assertThrows(BusinessRuleException.class, () -> service.book(alex, yesterday));
    }

    @Test
    void missingStudentOrSlotIsRejected() {
        int slotId = slot(1);

        assertThrows(IllegalArgumentException.class, () -> service.book(99, slotId));
        assertThrows(IllegalArgumentException.class, () -> service.book(alex, 99));
    }
}
