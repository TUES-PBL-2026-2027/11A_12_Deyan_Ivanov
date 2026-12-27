package bg.guitarschool.service;

import bg.guitarschool.domain.Booking;
import bg.guitarschool.domain.TimeSlot;
import bg.guitarschool.domain.WaitingListEntry;
import bg.guitarschool.repository.BookingRepository;
import bg.guitarschool.repository.SlotRepository;
import bg.guitarschool.repository.StudentRepository;
import bg.guitarschool.repository.WaitingListRepository;

import java.time.Clock;
import java.time.LocalDateTime;

/** Записване в списъка с чакащи за зает час. */
public class WaitingListService {
    private final WaitingListRepository waitingList;
    private final BookingRepository bookings;
    private final SlotRepository slots;
    private final StudentRepository students;
    private final Clock clock;

    public WaitingListService(WaitingListRepository waitingList, BookingRepository bookings,
                              SlotRepository slots, StudentRepository students, Clock clock) {
        this.waitingList = waitingList;
        this.bookings = bookings;
        this.slots = slots;
        this.students = students;
        this.clock = clock;
    }

    public void join(int studentId, int slotId) {
        students.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Няма ученик с id " + studentId));
        TimeSlot slot = slots.findById(slotId)
                .orElseThrow(() -> new IllegalArgumentException("Няма час с id " + slotId));
        LocalDateTime now = LocalDateTime.now(clock);
        if (!slot.startTime().isAfter(now)) {
            throw new BusinessRuleException("Часът вече е минал");
        }
        Booking current = bookings.findActiveBySlotId(slotId)
                .orElseThrow(() -> new BusinessRuleException("Часът е свободен, запишете го направо"));
        if (current.studentId() == studentId) {
            throw new BusinessRuleException("Вече сте записани за този час");
        }
        if (waitingList.findBySlotId(slotId).stream().anyMatch(e -> e.studentId() == studentId)) {
            throw new BusinessRuleException("Вече сте в списъка с чакащи");
        }
        waitingList.save(new WaitingListEntry(0, slotId, studentId, now));
    }
}
