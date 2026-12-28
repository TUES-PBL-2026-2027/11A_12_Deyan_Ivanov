package bg.guitarschool.ui;

import bg.guitarschool.domain.Booking;
import bg.guitarschool.domain.BookingStatus;
import bg.guitarschool.domain.Level;
import bg.guitarschool.domain.LessonType;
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
import bg.guitarschool.repository.memory.InMemoryWaitingListRepository;
import bg.guitarschool.service.AuthService;
import bg.guitarschool.service.BookingService;
import bg.guitarschool.service.DirectoryService;
import bg.guitarschool.service.OverviewService;
import bg.guitarschool.service.ReportService;
import bg.guitarschool.service.ScheduleService;
import bg.guitarschool.service.WaitingListService;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsoleUiTest {

    private String run(String input) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        new ConsoleUi(null, null, null, null, null, new Scanner(input), out).run();
        return bytes.toString(StandardCharsets.UTF_8);
    }

    @Test
    void unknownOptionDoesNotStopTheMenu() {
        String output = run("abc\n0\n");

        assertTrue(output.contains("Няма такава опция."));
        assertTrue(output.contains("Довиждане!"));
    }

    @Test
    void endOfInputClosesTheMenu() {
        assertTrue(run("").contains("Входът приключи."));
    }

    @Test
    void adminCanViewUpcomingSlotsGroupedByTeacher() {
        var teacherRepository = new InMemoryTeacherRepository();
        var studentRepository = new InMemoryStudentRepository();
        var slotRepository = new InMemorySlotRepository();
        var bookingRepository = new InMemoryBookingRepository();
        var waitingRepository = new InMemoryWaitingListRepository();
        LocalDateTime now = LocalDateTime.of(2027, 1, 1, 12, 0);
        Clock clock = Clock.fixed(now.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        var teacher = teacherRepository.save(new Teacher(0, "Тест преподавател", LessonType.ACOUSTIC));
        var schedule = new ScheduleService(teacherRepository, slotRepository, bookingRepository, clock);
        schedule.addSlot(teacher.id(), LessonType.ACOUSTIC, now.plusDays(2), 45);
        var pricing = new BestPricePricing(List.of(
                new StandardPricing(), new VolumeDiscountPricing(), new PupilDiscountPricing()));
        var booking = new BookingService(
                bookingRepository, slotRepository, studentRepository, teacherRepository, pricing, clock);
        var directory = new DirectoryService(teacherRepository, studentRepository);
        var overview = new OverviewService(
                teacherRepository, studentRepository, slotRepository, bookingRepository, waitingRepository, clock);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        var output = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        var ui = new ConsoleUi(schedule, booking,
                new WaitingListService(waitingRepository, bookingRepository, slotRepository,
                        studentRepository, clock),
                new ReportService(teacherRepository, slotRepository, bookingRepository),
                directory, overview, new AuthService(studentRepository), "admin",
                new Scanner("3\nadmin\n3\n0\n0\n"), output);

        ui.run();

        String text = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(text.contains("Предстоящи часове по преподаватели:"));
        assertTrue(text.contains("Тест преподавател"));
        assertTrue(text.contains("СВОБОДЕН"));
        assertFalse(text.contains("Добави ученик"));
    }

    @Test
    void pupilPriceInfoExplainsWhichDiscountIsApplied() {
        var students = new InMemoryStudentRepository();
        var slots = new InMemorySlotRepository();
        var bookings = new InMemoryBookingRepository();
        LocalDateTime now = LocalDateTime.of(2027, 1, 4, 12, 0);
        Clock clock = Clock.fixed(now.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        var student = students.save(new Student(0, "Алекс", "alex@example.com",
                Level.BEGINNER, true).withCredentials("alex", AuthService.hash("pass")));
        for (int i = 1; i <= 6; i++) {
            TimeSlot slot = slots.save(new TimeSlot(0, 1, LessonType.ACOUSTIC,
                    now.plusDays(i).withHour(14), 45));
            bookings.save(new Booking(0, student.id(), slot.id(), BookingStatus.CONFIRMED,
                    new BigDecimal("25.50"), now));
        }
        var pricing = new BestPricePricing(List.of(
                new StandardPricing(), new VolumeDiscountPricing(), new PupilDiscountPricing()));
        var booking = new BookingService(bookings, slots, students,
                new InMemoryTeacherRepository(), pricing, clock);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        var output = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        var ui = new ConsoleUi(null, booking, null, null, null, null,
                new AuthService(students), null,
                new Scanner("1\nalex\npass\n5\n0\n0\n"), output);

        ui.run();

        String text = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(text.contains("по-изгодната ученическа отстъпка (-15%)"));
        assertTrue(text.contains("Цена на следващия урок: 25.50 EUR"));
    }
}
