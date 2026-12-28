package bg.guitarschool.service;

import bg.guitarschool.domain.Booking;
import bg.guitarschool.domain.LessonType;
import bg.guitarschool.domain.Teacher;
import bg.guitarschool.domain.TimeSlot;
import bg.guitarschool.repository.BookingRepository;
import bg.guitarschool.repository.SlotRepository;
import bg.guitarschool.repository.TeacherRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/** Обявяване и разглеждане на часове, график на ученика. */
public class ScheduleService {
    private final TeacherRepository teachers;
    private final SlotRepository slots;
    private final BookingRepository bookings;
    private final Clock clock;

    public ScheduleService(TeacherRepository teachers, SlotRepository slots,
                           BookingRepository bookings, Clock clock) {
        this.teachers = teachers;
        this.slots = slots;
        this.bookings = bookings;
        this.clock = clock;
    }

    public TimeSlot addSlot(int teacherId, LessonType lessonType,
                            LocalDateTime start, int durationMinutes) {
        Teacher teacher = teachers.findById(teacherId)
                .orElseThrow(() -> new IllegalArgumentException("Няма преподавател с id " + teacherId));
        TimeSlot slot = new TimeSlot(0, teacherId, lessonType, start, durationMinutes);
        if (teacher.specialty() != lessonType) {
            throw new BusinessRuleException("Преподавателят води само уроци по своята специалност");
        }
        if (!start.isAfter(LocalDateTime.now(clock))) {
            throw new BusinessRuleException("Часът трябва да е в бъдещето");
        }
        if (slots.findByTeacherId(teacherId).stream().anyMatch(slot::overlaps)) {
            throw new BusinessRuleException("Преподавателят вече има час по това време");
        }
        return slots.save(slot);
    }

    public List<TimeSlot> freeSlotsByTeacher(int teacherId) {
        return onlyFree(slots.findByTeacherId(teacherId));
    }

    public List<TimeSlot> freeSlotsByType(LessonType lessonType) {
        return onlyFree(slots.findAll().stream()
                .filter(slot -> slot.lessonType() == lessonType)
                .toList());
    }

    public List<SlotStatus> allSlotsByTeacher(int teacherId) {
        return withStatus(slots.findByTeacherId(teacherId));
    }

    public List<SlotStatus> allSlotsByType(LessonType lessonType) {
        return withStatus(slots.findAll().stream()
                .filter(slot -> slot.lessonType() == lessonType)
                .toList());
    }

    private List<SlotStatus> withStatus(List<TimeSlot> candidates) {
        LocalDateTime now = LocalDateTime.now(clock);
        return candidates.stream()
                .filter(slot -> slot.startTime().isAfter(now))
                .sorted(Comparator.comparing(TimeSlot::startTime))
                .map(slot -> new SlotStatus(slot,
                        teachers.findById(slot.teacherId()).orElseThrow(),
                        bookings.findActiveBySlotId(slot.id()).map(Booking::studentId).orElse(0)))
                .toList();
    }

    /** Активните уроци на ученика, подредени по начало. */
    public List<Lesson> studentSchedule(int studentId) {
        return bookings.findByStudentId(studentId).stream()
                .filter(Booking::isActive)
                .map(booking -> new Lesson(booking, slots.findById(booking.slotId()).orElseThrow()))
                .sorted(Comparator.comparing(lesson -> lesson.slot().startTime()))
                .toList();
    }

    private List<TimeSlot> onlyFree(List<TimeSlot> candidates) {
        LocalDateTime now = LocalDateTime.now(clock);
        return candidates.stream()
                .filter(slot -> slot.startTime().isAfter(now))
                .filter(slot -> bookings.findActiveBySlotId(slot.id()).isEmpty())
                .sorted(Comparator.comparing(TimeSlot::startTime))
                .toList();
    }
}
