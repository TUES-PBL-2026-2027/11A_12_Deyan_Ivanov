package bg.guitarschool;

import bg.guitarschool.domain.LessonType;
import bg.guitarschool.domain.Level;
import bg.guitarschool.domain.Student;
import bg.guitarschool.domain.Teacher;
import bg.guitarschool.notification.WaitingListNotifier;
import bg.guitarschool.pricing.BestPricePricing;
import bg.guitarschool.pricing.PricingStrategy;
import bg.guitarschool.pricing.PupilDiscountPricing;
import bg.guitarschool.pricing.StandardPricing;
import bg.guitarschool.pricing.VolumeDiscountPricing;
import bg.guitarschool.repository.BookingRepository;
import bg.guitarschool.repository.SlotRepository;
import bg.guitarschool.repository.StudentRepository;
import bg.guitarschool.repository.TeacherRepository;
import bg.guitarschool.repository.WaitingListRepository;
import bg.guitarschool.repository.jdbc.Database;
import bg.guitarschool.repository.jdbc.JdbcBookingRepository;
import bg.guitarschool.repository.jdbc.JdbcSlotRepository;
import bg.guitarschool.repository.jdbc.JdbcStudentRepository;
import bg.guitarschool.repository.jdbc.JdbcTeacherRepository;
import bg.guitarschool.repository.jdbc.JdbcWaitingListRepository;
import bg.guitarschool.repository.memory.InMemoryBookingRepository;
import bg.guitarschool.repository.memory.InMemorySlotRepository;
import bg.guitarschool.repository.memory.InMemoryStudentRepository;
import bg.guitarschool.repository.memory.InMemoryTeacherRepository;
import bg.guitarschool.repository.memory.InMemoryWaitingListRepository;
import bg.guitarschool.service.BookingService;
import bg.guitarschool.service.DirectoryService;
import bg.guitarschool.service.ReportService;
import bg.guitarschool.service.ScheduleService;
import bg.guitarschool.service.WaitingListService;
import bg.guitarschool.ui.ConsoleUi;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;

/** Сглобява зависимостите и стартира менюто. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        Clock clock = Clock.systemDefaultZone();

        // Единственото място, което знае кое хранилище се ползва.
        String url = System.getenv("DB_URL");
        boolean inMemory = url == null;
        Database database = inMemory ? null
                : new Database(url, System.getenv("DB_USER"), System.getenv("DB_PASSWORD"));

        TeacherRepository teachers = inMemory
                ? new InMemoryTeacherRepository() : new JdbcTeacherRepository(database);
        StudentRepository students = inMemory
                ? new InMemoryStudentRepository() : new JdbcStudentRepository(database);
        SlotRepository slots = inMemory
                ? new InMemorySlotRepository() : new JdbcSlotRepository(database);
        BookingRepository bookings = inMemory
                ? new InMemoryBookingRepository() : new JdbcBookingRepository(database);
        WaitingListRepository waitingList = inMemory
                ? new InMemoryWaitingListRepository() : new JdbcWaitingListRepository(database);

        PricingStrategy pricing = new BestPricePricing(List.of(
                new StandardPricing(), new VolumeDiscountPricing(), new PupilDiscountPricing()));
        ScheduleService schedule = new ScheduleService(teachers, slots, bookings, clock);
        BookingService booking = new BookingService(bookings, slots, students, teachers, pricing, clock);
        booking.addListener(new WaitingListNotifier(waitingList, students, out::println));

        if (inMemory) {
            addDemoData(teachers, students, schedule, clock);
        }

        new ConsoleUi(schedule, booking,
                new WaitingListService(waitingList, bookings, slots, students, clock),
                new ReportService(teachers, slots, bookings),
                new DirectoryService(teachers, students),
                new Scanner(System.in, StandardCharsets.UTF_8), out).run();
    }

    /** Примерни данни за работа в паметта; същите хора са и в db/init.sql. */
    private static void addDemoData(TeacherRepository teachers, StudentRepository students,
                                    ScheduleService schedule, Clock clock) {
        students.save(new Student(0, "Алекс Стоянов", "alex@example.com", Level.BEGINNER, true));
        students.save(new Student(0, "Елена Тодорова", "elena@example.com", Level.INTERMEDIATE, false));
        List<Teacher> added = List.of(
                teachers.save(new Teacher(0, "Иван Петров", LessonType.ACOUSTIC)),
                teachers.save(new Teacher(0, "Мария Георгиева", LessonType.ELECTRIC)),
                teachers.save(new Teacher(0, "Николай Димитров", LessonType.CLASSICAL)));
        LocalDate firstDay = LocalDate.now(clock).plusDays(2);
        for (Teacher teacher : added) {
            schedule.addSlot(teacher.id(), teacher.specialty(), firstDay.atTime(10, 0), 60);
            schedule.addSlot(teacher.id(), teacher.specialty(), firstDay.plusDays(1).atTime(16, 0), 60);
        }
    }
}
