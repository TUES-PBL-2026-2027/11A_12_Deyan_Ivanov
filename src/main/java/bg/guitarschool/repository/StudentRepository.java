package bg.guitarschool.repository;

import bg.guitarschool.domain.Student;

import java.util.List;
import java.util.Optional;

public interface StudentRepository {
    Student save(Student student);

    Optional<Student> findById(int id);

    Optional<Student> findByUsername(String username);

    List<Student> findAll();
}
