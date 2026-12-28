package bg.guitarschool.service;

import bg.guitarschool.domain.Student;
import bg.guitarschool.domain.Teacher;
import bg.guitarschool.domain.TimeSlot;

import java.util.List;

public record LessonOverview(TimeSlot slot, Teacher teacher, Student student, List<Student> waiting) {
}
