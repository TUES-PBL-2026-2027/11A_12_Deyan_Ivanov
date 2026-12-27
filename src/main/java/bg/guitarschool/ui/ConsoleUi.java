package bg.guitarschool.ui;

import bg.guitarschool.domain.LessonType;
import bg.guitarschool.domain.TimeSlot;
import bg.guitarschool.service.BookingService;
import bg.guitarschool.service.BusinessRuleException;
import bg.guitarschool.service.DirectoryService;
import bg.guitarschool.service.ReportService;
import bg.guitarschool.service.ScheduleService;
import bg.guitarschool.service.WaitingListService;

import java.io.PrintStream;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

/** Конзолно меню: само въвеждане и извеждане, без бизнес правила. */
public class ConsoleUi {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MM.yyyy");
    private static final String MENU = """

            === Школа по китара ===
            1. Добави свободен час (преподавател)
            2. Свободни часове по преподавател
            3. Свободни часове по вид китара
            4. Запиши урок
            5. Откажи урок
            6. Моят график
            7. Чакай за зает час
            8. Месечен отчет (администратор)
            0. Изход""";

    private final ScheduleService schedule;
    private final BookingService booking;
    private final WaitingListService waitingList;
    private final ReportService reports;
    private final DirectoryService directory;
    private final Scanner in;
    private final PrintStream out;

    public ConsoleUi(ScheduleService schedule, BookingService booking, WaitingListService waitingList,
                     ReportService reports, DirectoryService directory, Scanner in, PrintStream out) {
        this.schedule = schedule;
        this.booking = booking;
        this.waitingList = waitingList;
        this.reports = reports;
        this.directory = directory;
        this.in = in;
        this.out = out;
    }

    public void run() {
        try {
            String choice;
            do {
                out.println(MENU);
                choice = ask("Избор");
                handle(choice);
            } while (!choice.equals("0"));
        } catch (NoSuchElementException e) {
            out.println("Входът приключи.");
        }
    }

    private void handle(String choice) {
        try {
            switch (choice) {
                case "1" -> addSlot();
                case "2" -> showSlots(schedule.freeSlotsByTeacher(chooseTeacher()));
                case "3" -> showSlots(schedule.freeSlotsByType(chooseType()));
                case "4" -> book();
                case "5" -> cancel();
                case "6" -> showSchedule(chooseStudent());
                case "7" -> waitForSlot();
                case "8" -> showReport();
                case "0" -> out.println("Довиждане!");
                default -> out.println("Няма такава опция.");
            }
        } catch (NumberFormatException e) {
            out.println("Грешка: въведете цяло число.");
        } catch (DateTimeParseException e) {
            out.println("Грешка: невалидна дата.");
        } catch (BusinessRuleException | IllegalArgumentException | IllegalStateException e) {
            out.println("Грешка: " + e.getMessage());
        }
    }

    private void addSlot() {
        int teacherId = chooseTeacher();
        LessonType type = chooseType();
        LocalDateTime start = LocalDateTime.parse(ask("Начало (дд.мм.гггг чч:мм)"), DATE_TIME);
        int minutes = askNumber("Продължителност в минути");
        TimeSlot slot = schedule.addSlot(teacherId, type, start, minutes);
        out.println("Добавен е час номер " + slot.id());
    }

        private void book() {
        int studentId = chooseStudent();
        List<TimeSlot> free = schedule.freeSlotsByType(chooseType());
        showSlots(free);
        if (free.isEmpty()) {
            return;
        }
        int slotId = askNumber("Номер на час");
        if (free.stream().noneMatch(slot -> slot.id() == slotId)) {
            throw new IllegalArgumentException("Изберете номер от показаните часове");
        }
        var result = booking.book(studentId, slotId);
        out.println("Записан урок номер " + result.id() + ", цена " + result.price() + " EUR");
    }

    private void cancel() {
        int studentId = chooseStudent();
        showSchedule(studentId);
        booking.cancel(studentId, askNumber("Номер на урок за отказ"));
        out.println("Урокът е отказан.");
    }

    private void waitForSlot() {
        int studentId = chooseStudent();
        waitingList.join(studentId, askNumber("Номер на зает час"));
        out.println("Добавени сте в списъка с чакащи.");
    }

    private void showSlots(List<TimeSlot> slots) {
        if (slots.isEmpty()) {
            out.println("Няма свободни часове.");
        }
        slots.forEach(slot -> out.println("  час " + slot.id() + ": " + describe(slot)));
    }

    private void showSchedule(int studentId) {
        var lessons = schedule.studentSchedule(studentId);
        if (lessons.isEmpty()) {
            out.println("Нямате записани уроци.");
        }
        lessons.forEach(lesson -> out.println("  урок " + lesson.booking().id() + " (час "
                + lesson.slot().id() + "): " + describe(lesson.slot())
                + ", " + lesson.booking().price() + " EUR"));
    }

    private void showReport() {
        YearMonth month = YearMonth.parse(ask("Месец (мм.гггг)"), MONTH);
        reports.monthlyReport(month).forEach(row -> out.println("  " + row.teacher().name()
                + ": " + row.lessons() + " урока, " + row.revenue() + " EUR"));
    }

    private String describe(TimeSlot slot) {
        return slot.startTime().format(DATE_TIME) + ", " + slot.durationMinutes() + " мин., "
                + slot.lessonType();
    }

    private int chooseTeacher() {
        directory.teachers().forEach(teacher -> out.println(
                "  " + teacher.id() + ". " + teacher.name() + " (" + teacher.specialty() + ")"));
        return askNumber("Номер на преподавател");
    }

    private int chooseStudent() {
        directory.students().forEach(student -> out.println("  " + student.id() + ". " + student.name()));
        return askNumber("Номер на ученик");
    }

    private LessonType chooseType() {
        LessonType[] types = LessonType.values();
        for (int i = 0; i < types.length; i++) {
            out.println("  " + (i + 1) + ". " + types[i]);
        }
        int number = askNumber("Вид китара");
        if (number < 1 || number > types.length) {
            throw new IllegalArgumentException("Няма такъв вид китара");
        }
        return types[number - 1];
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
