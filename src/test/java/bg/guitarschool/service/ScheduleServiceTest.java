package bg.guitarschool.service;

import bg.guitarschool.domain.Booking;
import bg.guitarschool.domain.BookingStatus;
import bg.guitarschool.domain.LessonType;
import bg.guitarschool.domain.Teacher;
import bg.guitarschool.domain.TimeSlot;
import bg.guitarschool.repository.memory.InMemoryBookingRepository;
import bg.guitarschool.repository.memory.InMemorySlotRepository;
import bg.guitarschool.repository.memory.InMemoryTeacherRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ScheduleServiceTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 4, 12, 0);
    private static final LocalDateTime TOMORROW = NOW.plusDays(1);

    private final InMemoryTeacherRepository teachers = new InMemoryTeacherRepository();
    private final InMemorySlotRepository slots = new InMemorySlotRepository();
    private final InMemoryBookingRepository bookings = new InMemoryBookingRepository();
    private final ScheduleService service = new ScheduleService(teachers, slots, bookings,
            Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    private int teacherId;

    @BeforeEach
    void addTeacher() {
        teacherId = teachers.save(new Teacher(0, "Иван", LessonType.ACOUSTIC)).id();
    }

    private TimeSlot add(LocalDateTime start) {
        return service.addSlot(teacherId, LessonType.ACOUSTIC, start, 60);
    }

    @Test
    void addedSlotIsFree() {
        TimeSlot slot = add(TOMORROW);

        assertEquals(List.of(slot), service.freeSlotsByTeacher(teacherId));
        assertEquals(List.of(slot), service.freeSlotsByType(LessonType.ACOUSTIC));
    }

    @Test
    void teacherTeachesOnlyOwnSpecialty() {
        assertThrows(BusinessRuleException.class,
                () -> service.addSlot(teacherId, LessonType.ELECTRIC, TOMORROW, 60));
    }

    @Test
    void pastSlotIsRejected() {
        assertThrows(BusinessRuleException.class, () -> add(NOW.minusHours(1)));
    }

    @Test
    void teacherCannotHaveOverlappingSlots() {
        add(TOMORROW);

        assertThrows(BusinessRuleException.class, () -> add(TOMORROW.plusMinutes(30)));
    }

    @Test
    void missingTeacherIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> service.addSlot(99, LessonType.ACOUSTIC, TOMORROW, 60));
    }

    @Test
    void bookedSlotLeavesFreeListAndEntersSchedule() {
        TimeSlot slot = add(TOMORROW);
        bookings.save(new Booking(0, 1, slot.id(), BookingStatus.CONFIRMED, BigDecimal.TEN, NOW));

        assertEquals(List.of(), service.freeSlotsByTeacher(teacherId));
        assertEquals(List.of(slot), service.studentSchedule(1).stream().map(Lesson::slot).toList());
    }

    @Test
    void allSlotsShowBookedStudentId() {
        TimeSlot slot = add(TOMORROW);
        bookings.save(new Booking(0, 7, slot.id(), BookingStatus.CONFIRMED, BigDecimal.TEN, NOW));

        assertEquals(7, service.allSlotsByType(LessonType.ACOUSTIC).get(0).bookedByStudentId());
        assertEquals(7, service.allSlotsByTeacher(teacherId).get(0).bookedByStudentId());
    }
}
