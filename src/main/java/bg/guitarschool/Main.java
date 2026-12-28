package bg.guitarschool;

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
import bg.guitarschool.service.AuthService;
import bg.guitarschool.service.DirectoryService;
import bg.guitarschool.service.OverviewService;
import bg.guitarschool.service.ReportService;
import bg.guitarschool.service.ScheduleService;
import bg.guitarschool.service.WaitingListService;
import bg.guitarschool.ui.ConsoleUi;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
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
        if (!inMemory) {
            database.ensureStudentAuthSchema();
        }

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
        booking.repriceAllActiveBookings();
        booking.addListener(new WaitingListNotifier(waitingList, students, out::println));
        AuthService auth = new AuthService(students);
        DirectoryService directory = new DirectoryService(teachers, students);
        OverviewService overview = new OverviewService(
                teachers, students, slots, bookings, waitingList, clock);

        new ConsoleUi(schedule, booking,
                new WaitingListService(waitingList, bookings, slots, students, clock),
                new ReportService(teachers, slots, bookings),
                directory, overview, auth, System.getenv("ADMIN_PASSWORD"),
                new Scanner(System.in, StandardCharsets.UTF_8), out).run();
    }
}
