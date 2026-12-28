package bg.guitarschool.service;

import bg.guitarschool.domain.Booking;
import bg.guitarschool.domain.BookingStatus;
import bg.guitarschool.domain.LessonType;
import bg.guitarschool.domain.Level;
import bg.guitarschool.domain.Student;
import bg.guitarschool.domain.Teacher;
import bg.guitarschool.domain.TimeSlot;
import bg.guitarschool.pricing.BestPricePricing;
import bg.guitarschool.pricing.PupilDiscountPricing;
import bg.guitarschool.pricing.StandardPricing;
import bg.guitarschool.pricing.VolumeDiscountPricing;
import bg.guitarschool.repository.memory.InMemoryBookingRepository;
import bg.guitarschool.repository.memory.InMemorySlotRepository;
import bg.guitarschool.repository.memory.InMemoryStudentRepository;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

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
        return bookLessonAt(service, start);
    }

    private Booking bookLessonAt(BookingService target, LocalDateTime start) {
        return bookLessonAt(target, alex, start);
    }

    private Booking bookLessonAt(BookingService target, int studentId, LocalDateTime start) {
        int slotId = slots.save(new TimeSlot(0, teacherId, LessonType.ACOUSTIC, start, 60)).id();
        return target.book(studentId, slotId);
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

    @Test
    void cancellingBelowFiveRepricesAllRemainingActiveBookings() {
        BookingService discounted = new BookingService(bookings, slots, students, teachers,
                new BestPricePricing(List.of(
                        new StandardPricing(), new VolumeDiscountPricing(), new PupilDiscountPricing())),
                Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
        List<Booking> original = List.of(
                bookLessonAt(discounted, elena, NOW.plusDays(3)),
                bookLessonAt(discounted, elena, NOW.plusDays(4)),
                bookLessonAt(discounted, elena, NOW.plusDays(5)),
                bookLessonAt(discounted, elena, NOW.plusDays(10)),
                bookLessonAt(discounted, elena, NOW.plusDays(11)));

        assertEquals(new BigDecimal("27.00"), original.get(4).price());

        discounted.cancel(elena, original.get(0).id());

        List<Booking> active = bookings.findByStudentId(elena).stream()
                .filter(Booking::isActive)
                .toList();
        assertEquals(4, active.size());
        assertTrue(active.stream().allMatch(
                booking -> booking.price().compareTo(new BigDecimal("30.00")) == 0));
        assertEquals(new BigDecimal("27.00"), discounted.priceInfo(elena).nextPrice());

        Booking fifthActive = bookLessonAt(discounted, elena, NOW.plusDays(12));
        assertEquals(new BigDecimal("27.00"), fifthActive.price());
    }
}
