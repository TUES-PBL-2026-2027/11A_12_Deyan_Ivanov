package bg.guitarschool.service;

import bg.guitarschool.domain.Level;
import bg.guitarschool.domain.Student;
import bg.guitarschool.repository.StudentRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Регистрация и вход на ученик. Паролите се пазят само като SHA-256 хеш. */
public class AuthService {
    private final StudentRepository students;

    public AuthService(StudentRepository students) {
        this.students = students;
    }

    public Student register(String name, String email, Level level, boolean pupil,
                            String username, String password) {
        if (username == null || username.isBlank()) {
            throw new BusinessRuleException("Потребителското име е задължително");
        }
        if (password == null || password.length() < 4) {
            throw new BusinessRuleException("Паролата трябва да е поне 4 символа");
        }
        if (students.findByUsername(username.trim()).isPresent()) {
            throw new BusinessRuleException("Потребителското име вече е заето");
        }
        if (students.findAll().stream().anyMatch(s -> s.email().equalsIgnoreCase(email.trim()))) {
            throw new BusinessRuleException("Вече има ученик с този имейл");
        }
        Student student = new Student(0, name, email, level, pupil);
        if (!student.email().contains("@")) {
            throw new BusinessRuleException("Невалиден имейл");
        }
        student = student.withCredentials(username.trim(), hash(password));
        return students.save(student);
    }

    public Student login(String username, String password) {
        Student student = students.findByUsername(username)
                .orElseThrow(() -> new BusinessRuleException("Невалидно потребителско име или парола"));
        if (!student.hasCredentials() || !MessageDigest.isEqual(
                student.passwordHash().getBytes(StandardCharsets.UTF_8),
                hash(password).getBytes(StandardCharsets.UTF_8))) {
            throw new BusinessRuleException("Невалидно потребителско име или парола");
        }
        return student;
    }

    public static String hash(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(password.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 не е наличен", e);
        }
    }
}
