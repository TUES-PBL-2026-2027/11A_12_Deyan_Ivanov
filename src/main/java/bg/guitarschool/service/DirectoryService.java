package bg.guitarschool.service;

import bg.guitarschool.domain.LessonType;
import bg.guitarschool.domain.Student;
import bg.guitarschool.domain.Teacher;
import bg.guitarschool.repository.StudentRepository;
import bg.guitarschool.repository.TeacherRepository;

import java.util.List;

/** Списъци с преподаватели и ученици за менюто. */
public class DirectoryService {
    private final TeacherRepository teachers;
    private final StudentRepository students;

    public DirectoryService(TeacherRepository teachers, StudentRepository students) {
        this.teachers = teachers;
        this.students = students;
    }

    public List<Teacher> teachers() {
        return teachers.findAll();
    }

    public List<Student> students() {
        return students.findAll();
    }

    public Teacher addTeacher(String name, LessonType specialty) {
        return teachers.save(new Teacher(0, name, specialty));
    }

}
