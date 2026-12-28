package bg.guitarschool.notification;

import bg.guitarschool.domain.TimeSlot;
import bg.guitarschool.domain.WaitingListEntry;
import bg.guitarschool.repository.StudentRepository;
import bg.guitarschool.repository.WaitingListRepository;

import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

/** Уведомява чакащите еднократно и ги маха от списъка. Начинът на изпращане се подава отвън. */
public class WaitingListNotifier implements SlotListener {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final WaitingListRepository waitingList;
    private final StudentRepository students;
    private final Consumer<String> sender;

    public WaitingListNotifier(WaitingListRepository waitingList, StudentRepository students,
                               Consumer<String> sender) {
        this.waitingList = waitingList;
        this.students = students;
        this.sender = sender;
    }

    @Override
    public void onSlotFreed(TimeSlot slot) {
        for (WaitingListEntry entry : waitingList.findBySlotId(slot.id())) {
            students.findById(entry.studentId()).ifPresent(student -> sender.accept(
                    "Известие до " + student.email() + ": часът на "
                            + slot.startTime().format(FORMAT) + " (номер " + slot.id() + ") е свободен"));
            waitingList.delete(slot.id(), entry.studentId());
        }
    }
}
