package bg.guitarschool.service;

import bg.guitarschool.domain.Booking;
import bg.guitarschool.domain.BookingStatus;
import bg.guitarschool.domain.LessonType;
import bg.guitarschool.domain.Teacher;
import bg.guitarschool.domain.TimeSlot;
import bg.guitarschool.repository.memory.InMemoryBookingRepository;
import bg.guitarschool.repository.memory.InMemorySlotRepository;
import bg.guitarschool.repository.memory.InMemoryTeacherRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReportServiceTest {
    private final InMemoryTeacherRepository teachers = new InMemoryTeacherRepository();
    private final InMemorySlotRepository slots = new InMemorySlotRepository();
    private final InMemoryBookingRepository bookings = new InMemoryBookingRepository();
    private final ReportService service = new ReportService(teachers, slots, bookings);

    private void lesson(int teacherId, LocalDateTime start, BookingStatus status, String price) {
        int slot = slots.save(new TimeSlot(0, teacherId, LessonType.ACOUSTIC, start, 60)).id();
        bookings.save(new Booking(0, 1, slot, status, new BigDecimal(price), start.minusDays(7)));
    }

    @Test
    void countsOnlyActiveLessonsFromTheMonth() {
        int teacher = teachers.save(new Teacher(0, "Иван", LessonType.ACOUSTIC)).id();
        LocalDateTime january = LocalDateTime.of(2027, 1, 10, 10, 0);
        lesson(teacher, january, BookingStatus.CONFIRMED, "30.00");
        lesson(teacher, january.plusDays(1), BookingStatus.CONFIRMED, "25.50");
        lesson(teacher, january.plusDays(2), BookingStatus.CANCELLED, "30.00");
        lesson(teacher, january.plusMonths(1), BookingStatus.CONFIRMED, "30.00");

        TeacherReport report = service.monthlyReport(YearMonth.of(2027, 1)).get(0);

        assertEquals(2, report.lessons());
        assertEquals(new BigDecimal("55.50"), report.revenue());
    }
}
