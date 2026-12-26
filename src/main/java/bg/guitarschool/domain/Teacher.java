package bg.guitarschool.domain;

/** Преподавател с една специалност. id = 0 означава, че още не е записан. */
public record Teacher(int id, String name, LessonType specialty) {

    public Teacher {
        name = Validate.notBlank(name, "name");
        Validate.notNull(specialty, "specialty");
    }

    public Teacher withId(int newId) {
        return new Teacher(newId, name, specialty);
    }
}
