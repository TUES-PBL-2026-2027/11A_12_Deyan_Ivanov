package bg.guitarschool.service;

import bg.guitarschool.domain.Booking;
import bg.guitarschool.domain.Teacher;
import bg.guitarschool.repository.BookingRepository;
import bg.guitarschool.repository.SlotRepository;
import bg.guitarschool.repository.TeacherRepository;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

/** Месечен отчет: брой уроци и приходи по преподавател. */
public class ReportService {
    private final TeacherRepository teachers;
    private final SlotRepository slots;
    private final BookingRepository bookings;

    public ReportService(TeacherRepository teachers, SlotRepository slots, BookingRepository bookings) {
        this.teachers = teachers;
        this.slots = slots;
        this.bookings = bookings;
    }

    /** Броят се неотказаните уроци, чиято дата е в месеца. */
    public List<TeacherReport> monthlyReport(YearMonth month) {
        return teachers.findAll().stream().map(teacher -> reportFor(teacher, month)).toList();
    }

    private TeacherReport reportFor(Teacher teacher, YearMonth month) {
        List<Booking> lessons = slots.findByTeacherId(teacher.id()).stream()
                .filter(slot -> YearMonth.from(slot.startTime()).equals(month))
                .flatMap(slot -> bookings.findActiveBySlotId(slot.id()).stream())
                .toList();
        BigDecimal revenue = lessons.stream()
                .map(Booking::price)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new TeacherReport(teacher, lessons.size(), revenue);
    }
}
