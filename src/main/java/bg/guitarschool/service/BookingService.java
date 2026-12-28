package bg.guitarschool.service;

import bg.guitarschool.domain.Booking;
import bg.guitarschool.domain.BookingStatus;
import bg.guitarschool.domain.Student;
import bg.guitarschool.domain.Teacher;
import bg.guitarschool.domain.TimeSlot;
import bg.guitarschool.notification.SlotListener;
import bg.guitarschool.pricing.PricingStrategy;
import bg.guitarschool.pricing.PupilDiscountPricing;
import bg.guitarschool.pricing.VolumeDiscountPricing;
import bg.guitarschool.repository.BookingRepository;
import bg.guitarschool.repository.SlotRepository;
import bg.guitarschool.repository.StudentRepository;
import bg.guitarschool.repository.TeacherRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Бизнес правилата за записване на уроци. */
public class BookingService {
    static final int MAX_LESSONS_PER_WEEK = 3;
    static final Duration CANCELLATION_NOTICE = Duration.ofHours(24);
    /** Цена на урок преди отстъпките. */
    public static final BigDecimal STANDARD_PRICE = new BigDecimal("30.00");

    private final BookingRepository bookings;
    private final SlotRepository slots;
    private final StudentRepository students;
    private final TeacherRepository teachers;
    private final PricingStrategy pricing;
    private final Clock clock;
    private final List<SlotListener> listeners = new ArrayList<>();

    public BookingService(BookingRepository bookings, SlotRepository slots,
                          StudentRepository students, TeacherRepository teachers,
                          PricingStrategy pricing, Clock clock) {
        this.bookings = bookings;
        this.slots = slots;
        this.students = students;
        this.teachers = teachers;
        this.pricing = pricing;
        this.clock = clock;
    }

    public void addListener(SlotListener listener) {
        listeners.add(listener);
    }

    public PriceInfo priceInfo(int studentId) {
        Student student = students.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Няма ученик с id " + studentId));
        int active = activeSlotsOf(studentId).size();
        return new PriceInfo(STANDARD_PRICE,
                pricing.calculate(STANDARD_PRICE, student, active + 1),
                active,
                Math.max(0, VolumeDiscountPricing.MIN_LESSONS - 1 - active),
                VolumeDiscountPricing.PERCENT,
                PupilDiscountPricing.PERCENT,
                student.isPupil());
    }

    public void repriceAllActiveBookings() {
        students.findAll().forEach(student -> repriceActiveBookings(student.id(), student));
    }

    public Booking book(int studentId, int slotId) {
        Student student = students.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Няма ученик с id " + studentId));
        TimeSlot slot = slots.findById(slotId)
                .orElseThrow(() -> new IllegalArgumentException("Няма час с id " + slotId));
        LocalDateTime now = LocalDateTime.now(clock);

        checkSlotIsBookable(slot, now);
        List<TimeSlot> booked = activeSlotsOf(studentId);
        checkNoOverlap(slot, booked);
        checkWeeklyLimit(slot, booked);

        return bookings.save(new Booking(0, studentId, slotId, BookingStatus.CONFIRMED,
                pricing.calculate(STANDARD_PRICE, student, booked.size() + 1), now));
    }

    /** Отказ е позволен най-късно 24 часа преди началото (включително). */
    public Booking cancel(int studentId, int bookingId) {
        Booking booking = bookings.findById(bookingId)
                .filter(found -> found.studentId() == studentId)
                .orElseThrow(() -> new IllegalArgumentException("Нямате записване с id " + bookingId));
        if (!booking.isActive()) {
            throw new BusinessRuleException("Записването вече е отказано");
        }
        TimeSlot slot = slots.findById(booking.slotId()).orElseThrow();
        LocalDateTime deadline = slot.startTime().minus(CANCELLATION_NOTICE);
        if (LocalDateTime.now(clock).isAfter(deadline)) {
            throw new BusinessRuleException("Отказът е възможен най-късно 24 часа преди урока");
        }
        Student student = students.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Няма ученик с id " + studentId));
        Booking cancelled = booking.cancelled();
        cancelAndReprice(studentId, student, cancelled);
        listeners.forEach(listener -> listener.onSlotFreed(slot));
        return cancelled;
    }

    private void cancelAndReprice(int studentId, Student student, Booking cancelled) {
        List<Booking> active = bookings.findByStudentId(studentId).stream()
                .filter(existing -> existing.isActive() && existing.id() != cancelled.id())
                .sorted(Comparator.comparing(Booking::createdAt).thenComparingInt(Booking::id))
                .toList();
        List<Booking> updates = new ArrayList<>(active.size() + 1);
        updates.add(cancelled);
        updates.addAll(repriced(active, student));
        bookings.saveAll(updates);
    }

    private void repriceActiveBookings(int studentId, Student student) {
        List<Booking> active = bookings.findByStudentId(studentId).stream()
                .filter(Booking::isActive)
                .sorted(Comparator.comparing(Booking::createdAt).thenComparingInt(Booking::id))
                .toList();
        bookings.saveAll(repriced(active, student));
    }

    private List<Booking> repriced(List<Booking> active, Student student) {
        List<Booking> updates = new ArrayList<>(active.size());
        for (int i = 0; i < active.size(); i++) {
            Booking existing = active.get(i);
            updates.add(existing.withPrice(pricing.calculate(STANDARD_PRICE, student, i + 1)));
        }
        return updates;
    }

    private void checkSlotIsBookable(TimeSlot slot, LocalDateTime now) {
        if (!slot.startTime().isAfter(now)) {
            throw new BusinessRuleException("Часът вече е започнал или е минал");
        }
        if (bookings.findActiveBySlotId(slot.id()).isPresent()) {
            throw new BusinessRuleException("Часът вече е зает");
        }
        Teacher teacher = teachers.findById(slot.teacherId()).orElseThrow();
        if (teacher.specialty() != slot.lessonType()) {
            throw new BusinessRuleException("Преподавателят води само уроци по своята специалност");
        }
    }

    private void checkNoOverlap(TimeSlot slot, List<TimeSlot> booked) {
        if (booked.stream().anyMatch(slot::overlaps)) {
            throw new BusinessRuleException("Ученикът има друг урок по това време");
        }
    }

    /** Седмицата е от понеделник до неделя според датата на урока. */
    private void checkWeeklyLimit(TimeSlot slot, List<TimeSlot> booked) {
        LocalDate week = mondayOf(slot);
        long inSameWeek = booked.stream().filter(other -> mondayOf(other).equals(week)).count();
        if (inSameWeek >= MAX_LESSONS_PER_WEEK) {
            throw new BusinessRuleException(
                    "Най-много " + MAX_LESSONS_PER_WEEK + " записвания на седмица");
        }
    }

    private static LocalDate mondayOf(TimeSlot slot) {
        return slot.startTime().toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private List<TimeSlot> activeSlotsOf(int studentId) {
        return bookings.findByStudentId(studentId).stream()
                .filter(Booking::isActive)
                .map(booking -> slots.findById(booking.slotId()).orElseThrow())
                .toList();
    }
}
