package bg.guitarschool.service;

import bg.guitarschool.domain.Booking;
import bg.guitarschool.domain.Student;
import bg.guitarschool.domain.TimeSlot;
import bg.guitarschool.repository.BookingRepository;
import bg.guitarschool.repository.SlotRepository;
import bg.guitarschool.repository.StudentRepository;
import bg.guitarschool.repository.TeacherRepository;
import bg.guitarschool.repository.WaitingListRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

public class OverviewService {
    private final TeacherRepository teachers;
    private final StudentRepository students;
    private final SlotRepository slots;
    private final BookingRepository bookings;
    private final WaitingListRepository waitingList;
    private final Clock clock;

    public OverviewService(TeacherRepository teachers, StudentRepository students, SlotRepository slots,
                           BookingRepository bookings, WaitingListRepository waitingList, Clock clock) {
        this.teachers = teachers;
        this.students = students;
        this.slots = slots;
        this.bookings = bookings;
        this.waitingList = waitingList;
        this.clock = clock;
    }

    public List<LessonOverview> upcomingLessons() {
        LocalDateTime now = LocalDateTime.now(clock);
        return slots.findAll().stream()
                .filter(slot -> slot.startTime().isAfter(now))
                .sorted(Comparator.comparing(TimeSlot::startTime))
                .flatMap(slot -> bookings.findActiveBySlotId(slot.id()).stream()
                        .map(booking -> overview(slot, booking)))
                .toList();
    }

    private LessonOverview overview(TimeSlot slot, Booking booking) {
        List<Student> waiting = waitingList.findBySlotId(slot.id()).stream()
                .map(entry -> students.findById(entry.studentId()).orElseThrow())
                .toList();
        return new LessonOverview(slot, teachers.findById(slot.teacherId()).orElseThrow(),
                students.findById(booking.studentId()).orElseThrow(), waiting);
    }
}
