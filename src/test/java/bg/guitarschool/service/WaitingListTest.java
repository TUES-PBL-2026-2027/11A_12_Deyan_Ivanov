package bg.guitarschool.service;

import bg.guitarschool.domain.Booking;
import bg.guitarschool.domain.LessonType;
import bg.guitarschool.domain.Level;
import bg.guitarschool.domain.Student;
import bg.guitarschool.domain.Teacher;
import bg.guitarschool.domain.TimeSlot;
import bg.guitarschool.notification.WaitingListNotifier;
import bg.guitarschool.pricing.StandardPricing;
import bg.guitarschool.repository.memory.InMemoryBookingRepository;
import bg.guitarschool.repository.memory.InMemorySlotRepository;
import bg.guitarschool.repository.memory.InMemoryStudentRepository;
import bg.guitarschool.repository.memory.InMemoryTeacherRepository;
import bg.guitarschool.repository.memory.InMemoryWaitingListRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaitingListTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 4, 12, 0);
    private final Clock clock = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private final InMemoryBookingRepository bookings = new InMemoryBookingRepository();
    private final InMemorySlotRepository slots = new InMemorySlotRepository();
    private final InMemoryStudentRepository students = new InMemoryStudentRepository();
    private final InMemoryTeacherRepository teachers = new InMemoryTeacherRepository();
    private final InMemoryWaitingListRepository waitingList = new InMemoryWaitingListRepository();
    private final List<String> sent = new ArrayList<>();
    private final BookingService booking = new BookingService(bookings, slots, students, teachers,
            new StandardPricing(), clock);
    private final WaitingListService waiting =
            new WaitingListService(waitingList, bookings, slots, students, clock);
    private int alex;
    private int elena;
    private int slotId;

    @BeforeEach
    void setUp() {
        int teacher = teachers.save(new Teacher(0, "Иван", LessonType.ACOUSTIC)).id();
        alex = students.save(new Student(0, "Алекс", "alex@example.com", Level.BEGINNER, true)).id();
        elena = students.save(new Student(0, "Елена", "elena@example.com", Level.ADVANCED, false)).id();
        slotId = slots.save(new TimeSlot(0, teacher, LessonType.ACOUSTIC, NOW.plusDays(3), 60)).id();
        booking.addListener(new WaitingListNotifier(waitingList, students, sent::add));
    }

    @Test
    void waitingStudentIsNotifiedOnCancellation() {
        Booking lesson = booking.book(alex, slotId);
        waiting.join(elena, slotId);

        booking.cancel(alex, lesson.id());

        assertEquals(1, sent.size());
        assertTrue(sent.get(0).contains("elena@example.com"));
    }

    @Test
    void studentIsNotifiedOnlyOnce() {
        Booking first = booking.book(alex, slotId);
        waiting.join(elena, slotId);
        booking.cancel(alex, first.id());

        Booking second = booking.book(elena, slotId);
        booking.cancel(elena, second.id());

        assertEquals(1, sent.size());
    }

    @Test
    void cannotWaitForFreeOrOwnSlot() {
        assertThrows(BusinessRuleException.class, () -> waiting.join(elena, slotId));

        booking.book(alex, slotId);

        assertThrows(BusinessRuleException.class, () -> waiting.join(alex, slotId));
    }

    @Test
    void cannotJoinTwice() {
        booking.book(alex, slotId);
        waiting.join(elena, slotId);

        assertThrows(BusinessRuleException.class, () -> waiting.join(elena, slotId));
    }
}
