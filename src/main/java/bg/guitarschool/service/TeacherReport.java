package bg.guitarschool.service;

import bg.guitarschool.domain.Teacher;

import java.math.BigDecimal;

/** Ред от месечния отчет. */
public record TeacherReport(Teacher teacher, int lessons, BigDecimal revenue) {
}
