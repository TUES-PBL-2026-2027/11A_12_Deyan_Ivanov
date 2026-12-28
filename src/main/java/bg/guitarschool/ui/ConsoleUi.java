package bg.guitarschool.ui;

import bg.guitarschool.domain.LessonType;
import bg.guitarschool.domain.Level;
import bg.guitarschool.domain.Student;
import bg.guitarschool.domain.TimeSlot;
import bg.guitarschool.service.AuthService;
import bg.guitarschool.service.BookingService;
import bg.guitarschool.service.BusinessRuleException;
import bg.guitarschool.service.DirectoryService;
import bg.guitarschool.service.OverviewService;
import bg.guitarschool.service.PriceInfo;
import bg.guitarschool.service.ReportService;
import bg.guitarschool.service.ScheduleService;
import bg.guitarschool.service.SlotStatus;
import bg.guitarschool.service.WaitingListService;

import java.io.PrintStream;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.stream.Collectors;

/** Конзолно меню за вход, ученици и администратора. */
public class ConsoleUi {
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final DateTimeFormatter MONTH_NAME =
            DateTimeFormatter.ofPattern("LLLL", new Locale("bg"));

    private final ScheduleService schedule;
    private final BookingService booking;
    private final WaitingListService waitingList;
    private final ReportService reports;
    private final DirectoryService directory;
    private final OverviewService overview;
    private final AuthService auth;
    private final String adminPassword;
    private final Scanner in;
    private final PrintStream out;

    public ConsoleUi(ScheduleService schedule, BookingService booking, WaitingListService waitingList,
                     ReportService reports, DirectoryService directory, Scanner in, PrintStream out) {
        this(schedule, booking, waitingList, reports, directory, null, null, null, in, out);
    }

    public ConsoleUi(ScheduleService schedule, BookingService booking, WaitingListService waitingList,
                     ReportService reports, DirectoryService directory, OverviewService overview,
                     AuthService auth, String adminPassword, Scanner in, PrintStream out) {
        this.schedule = schedule;
        this.booking = booking;
        this.waitingList = waitingList;
        this.reports = reports;
        this.directory = directory;
        this.overview = overview;
        this.auth = auth;
        this.adminPassword = adminPassword;
        this.in = in;
        this.out = out;
    }

    public void run() {
        try {
            if (auth == null) {
                legacyRun();
                return;
            }
            String choice;
            do {
                out.println("""

                        === Вход / регистрация ===
                        1. Вход като ученик
                        2. Регистрация като ученик
                        3. Вход като администратор
                        0. Изход""");
                choice = ask("Избор");
                switch (choice) {
                    case "1" -> studentLogin();
                    case "2" -> register();
                    case "3" -> admin();
                    case "0" -> out.println("Довиждане!");
                    default -> out.println("Няма такава опция.");
                }
            } while (!choice.equals("0"));
        } catch (NoSuchElementException e) {
            out.println("Входът приключи.");
        }
    }

    private void legacyRun() {
        String choice;
        do {
            out.println("""

                    === Школа по китара ===
                    1. Добави час
                    2. Свободни часове
                    3. Запиши урок
                    0. Изход""");
            choice = ask("Избор");
            try {
                switch (choice) {
                    case "1" -> addSlot();
                    case "2" -> showSlots(schedule.freeSlotsByType(chooseType()));
                    case "3" -> out.println("Използвайте вход, за да се регистрирате като ученик.");
                    case "0" -> out.println("Довиждане!");
                    default -> out.println("Няма такава опция.");
                }
            } catch (BusinessRuleException | IllegalArgumentException | IllegalStateException
                     | DateTimeParseException e) {
                out.println("Грешка: " + e.getMessage());
            }
        } while (!choice.equals("0"));
    }

    private void register() {
        try {
            String name = ask("Име и фамилия");
            String email = ask("Имейл");
            Level level = choose("Ниво", Level.values());
            boolean pupil = askYesNo("Ученик ли сте в училище?");
            String username = ask("Потребителско име");
            String password = ask("Парола (поне 4 символа)");
            Student student = auth.register(name, email, level, pupil, username, password);
            out.println("Регистрацията е успешна. Вече сте влезли като " + student.username() + ".");
            studentMenu(student);
        } catch (BusinessRuleException | IllegalArgumentException | IllegalStateException e) {
            out.println("Грешка: " + e.getMessage());
        }
    }

    private void studentLogin() {
        try {
            Student student = auth.login(ask("Потребителско име"), ask("Парола"));
            out.println("Добре дошли, " + student.name() + "!");
            studentMenu(student);
        } catch (BusinessRuleException | IllegalArgumentException | IllegalStateException e) {
            out.println("Грешка: " + e.getMessage());
        }
    }

    private void studentMenu(Student student) {
        String choice;
        do {
            out.println("""

                    --- Ученик ---
                    1. Всички часове по вид китара
                    2. Свободни часове по преподавател
                    3. Записани уроци
                    4. Откажи урок
                    5. Информация за цени и отстъпки
                    0. Изход""");
            choice = ask("Избор");
            try {
                switch (choice) {
                    case "1" -> browseAllSlots(student);
                    case "2" -> showSlots(schedule.freeSlotsByTeacher(chooseTeacher()));
                    case "3" -> showSchedule(student.id());
                    case "4" -> cancel(student);
                    case "5" -> showPriceInfo(booking.priceInfo(student.id()));
                    case "0" -> out.println("Изход от профила.");
                    default -> out.println("Няма такава опция.");
                }
            } catch (BusinessRuleException | IllegalArgumentException | IllegalStateException
                     | DateTimeParseException e) {
                out.println("Грешка: " + e.getMessage());
            }
        } while (!choice.equals("0"));
    }

    private void browseAllSlots(Student student) {
        showPriceInfo(booking.priceInfo(student.id()));
        List<SlotStatus> slots = schedule.allSlotsByType(chooseType());
        showSlots(slots, student.id());
        if (slots.isEmpty()) {
            return;
        }
        if (!askYesNo("Искате ли да изберете час от списъка?")) {
            return;
        }
        SlotStatus chosen = pick(slots, askNumber("Номер на час"));
        if (chosen.isFree()) {
            var result = booking.book(student.id(), chosen.slot().id());
            out.println("Записан урок номер " + result.id() + ", цена " + result.price() + " EUR");
        } else if (chosen.bookedByStudentId() == student.id()) {
            out.println("Вече сте записани за този час.");
        } else if (askYesNo("Часът е зает. Искате ли да чакате за него?")) {
            waitingList.join(student.id(), chosen.slot().id());
            out.println("Добавени сте в списъка с чакащи.");
        }
    }

    private void showPriceInfo(PriceInfo info) {
        out.println("Стандартна цена: " + info.basePrice()
                + " EUR. Ученическа отстъпка: -" + info.pupilPercent()
                + "%. Отстъпка за 5+ урока: -" + info.volumePercent()
                + "%. Отстъпките не се сумират.");
        out.println("Имате " + info.activeLessons() + " активни урока.");
        if (info.lessonsUntilVolumeDiscount() == 0) {
            if (info.pupil()) {
                out.println("Имате право на отстъпка за 5+ урока (-" + info.volumePercent()
                        + "%), но тя не се сумира с ученическата. Прилага се по-изгодната "
                        + "ученическа отстъпка (-" + info.pupilPercent() + "%).");
            } else {
                out.println("Прилага се отстъпката за 5+ урока (-" + info.volumePercent() + "%).");
            }
        } else {
            out.println("Още " + info.lessonsUntilVolumeDiscount()
                    + " урока до отстъпката за 5+ урока.");
            if (info.pupil()) {
                out.println("В момента се прилага ученическата отстъпка (-"
                        + info.pupilPercent() + "%).");
            }
        }
        out.println("Цена на следващия урок: " + info.nextPrice() + " EUR");
    }

    private void cancel(Student student) {
        showSchedule(student.id());
        booking.cancel(student.id(), askNumber("Номер на урок за отказ"));
        out.println("Урокът е отказан.");
    }

    private void admin() {
        if (adminPassword == null || adminPassword.isBlank()) {
            out.println("Не е зададена администраторска парола (ADMIN_PASSWORD).");
            return;
        }
        if (!adminPassword.equals(ask("Администраторска парола"))) {
            out.println("Грешна парола.");
            return;
        }
        String choice;
        do {
            out.println("""

                    --- Администратор ---
                    1. Добави преподавател
                    2. Добави свободен час
                    3. Всички уроци по преподаватели
                    4. Записани уроци и чакащи
                    5. Месечен отчет
                    0. Назад""");
            choice = ask("Избор");
            try {
                switch (choice) {
                    case "1" -> addTeacher();
                    case "2" -> addSlot();
                    case "3" -> showAllTeacherSchedules();
                    case "4" -> showLessons();
                    case "5" -> showReport();
                    case "0" -> out.println("Изход от администратора.");
                    default -> out.println("Няма такава опция.");
                }
            } catch (BusinessRuleException | IllegalArgumentException | IllegalStateException
                     | DateTimeParseException e) {
                out.println("Грешка: " + e.getMessage());
            }
        } while (!choice.equals("0"));
    }

    private void addTeacher() {
        var teacher = directory.addTeacher(ask("Име на преподавател"), chooseType());
        out.println("Добавен е преподавател номер " + teacher.id());
    }

    private void addSlot() {
        int teacherId = chooseTeacher();
        showTeacherSchedule(teacherId);
        LessonType type = chooseType();
        LocalDateTime start = LocalDateTime.parse(
                ask("Начало (дд.мм.гггг чч:мм)"), DATE_TIME);
        int minutes = askNumber("Продължителност в минути");
        TimeSlot slot = schedule.addSlot(teacherId, type, start, minutes);
        out.println("Добавен е час номер " + slot.id());
    }

    private void showTeacherSchedule(int teacherId) {
        List<SlotStatus> teacherSlots = schedule.allSlotsByTeacher(teacherId);
        out.println("Бъдещи часове на преподавателя:");
        if (teacherSlots.isEmpty()) {
            out.println("  Няма други обявени часове.");
            return;
        }
        teacherSlots.forEach(status -> out.println("  час " + status.slot().id() + ": "
                + describe(status.slot()) + " - "
                + (status.isFree() ? "СВОБОДЕН" : "ЗАЕТ")));
    }

    private void showAllTeacherSchedules() {
        var teachers = directory.teachers();
        if (teachers.isEmpty()) {
            out.println("Няма добавени преподаватели.");
            return;
        }
        out.println("Предстоящи часове по преподаватели:");
        var studentsById = directory.students().stream()
                .collect(Collectors.toMap(Student::id, student -> student));
        teachers.forEach(teacher -> {
            out.println("Преподавател: " + teacher.name() + " (" + teacher.specialty() + ")");
            List<SlotStatus> slots = schedule.allSlotsByTeacher(teacher.id());
            if (slots.isEmpty()) {
                out.println("  Няма предстоящи часове.");
                return;
            }
            slots.forEach(status -> {
                Student bookedBy = studentsById.get(status.bookedByStudentId());
                String state = status.isFree() ? "СВОБОДЕН"
                        : bookedBy == null ? "ЗАЕТ" : "ЗАПИСАН: " + bookedBy.name();
                out.println("  час " + status.slot().id() + ": "
                        + describe(status.slot()) + " - " + state);
            });
        });
    }

    private void showLessons() {
        var lessons = overview.upcomingLessons();
        if (lessons.isEmpty()) {
            out.println("Няма предстоящи записани уроци.");
            return;
        }
        lessons.forEach(lesson -> {
            out.println("  " + describe(lesson.slot()) + ", " + lesson.teacher().name()
                    + " - записан: " + lesson.student().name());
            if (!lesson.waiting().isEmpty()) {
                out.println("      чакащи: " + lesson.waiting().stream()
                        .map(Student::name).collect(Collectors.joining(", ")));
            }
        });
    }

    private void showReport() {
        List<YearMonth> months = reports.availableMonths();
        if (months.isEmpty()) {
            out.println("Още няма записани уроци за отчет.");
            return;
        }
        List<Integer> years = months.stream().map(YearMonth::getYear).distinct().sorted().toList();
        int year = choose("Година", years.toArray(new Integer[0]));
        List<YearMonth> inYear = months.stream()
                .filter(month -> month.getYear() == year).sorted().toList();
        String[] names = inYear.stream().map(MONTH_NAME::format).toArray(String[]::new);
        String name = choose("Месец", names);
        YearMonth month = inYear.get(List.of(names).indexOf(name));
        out.println("Отчет за " + name + " " + year + " г.:");
        reports.monthlyReport(month).forEach(row -> out.println("  " + row.teacher().name()
                + ": уроци " + row.lessons() + ", приходи " + row.revenue() + " EUR"));
    }

    private void showSlots(List<TimeSlot> slots) {
        if (slots.isEmpty()) {
            out.println("Няма свободни часове.");
        }
        slots.forEach(slot -> out.println("  час " + slot.id() + ": " + describe(slot)));
    }

    private void showSlots(List<SlotStatus> slots, int studentId) {
        if (slots.isEmpty()) {
            out.println("Няма обявени часове.");
        }
        slots.forEach(status -> out.println("  час " + status.slot().id() + ": "
                + describe(status.slot()) + ", " + status.teacher().name() + " - "
                + (status.isFree() ? "СВОБОДЕН"
                : status.bookedByStudentId() == studentId ? "ВАШ" : "ЗАЕТ")));
    }

    private SlotStatus pick(List<SlotStatus> shown, int slotId) {
        return shown.stream()
                .filter(status -> status.slot().id() == slotId)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Изберете номер от показаните часове"));
    }

    private void showSchedule(int studentId) {
        var lessons = schedule.studentSchedule(studentId);
        if (lessons.isEmpty()) {
            out.println("Нямате записани уроци.");
            return;
        }
        lessons.forEach(lesson -> out.println("  урок " + lesson.booking().id()
                + " (час " + lesson.slot().id() + "): " + describe(lesson.slot())
                + ", " + lesson.booking().price() + " EUR"));
    }

    private String describe(TimeSlot slot) {
        return slot.startTime().format(DATE_TIME) + ", " + slot.durationMinutes()
                + " мин., " + slot.lessonType();
    }

    private int chooseTeacher() {
        var teachers = directory.teachers();
        if (teachers.isEmpty()) {
            throw new IllegalStateException("Няма преподаватели. Добавете ги от администратора.");
        }
        teachers.forEach(teacher -> out.println("  " + teacher.id() + ". "
                + teacher.name() + " (" + teacher.specialty() + ")"));
        return askNumber("Номер на преподавател");
    }

    private LessonType chooseType() {
        return choose("Вид китара", LessonType.values());
    }

    private <T> T choose(String prompt, T[] options) {
        for (int i = 0; i < options.length; i++) {
            out.println("  " + (i + 1) + ". " + options[i]);
        }
        int number = askNumber(prompt);
        if (number < 1 || number > options.length) {
            throw new IllegalArgumentException("Няма такава опция");
        }
        return options[number - 1];
    }

    private boolean askYesNo(String question) {
        return ask(question + " (1 = да, 0 = не)").equals("1");
    }

    private int askNumber(String prompt) {
        return Integer.parseInt(ask(prompt));
    }

    private String ask(String prompt) {
        out.print(prompt + ": ");
        out.flush();
        return in.nextLine().trim();
    }
}
