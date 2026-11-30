package classEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class StudentRegistry {
    private String name;
    private final List<Student> students = new ArrayList<>();

    public StudentRegistry() {
        this.name = "Unknown";
    }

    public StudentRegistry(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public boolean enrol(Library lib, int id, String name, String gender, int age, String phone, String course, int year) {
        Student s = new Student(id, name, gender, age, phone, course, year);
        if (findStudent(id) != null || lib.findUser(id) != null) return false; // unique ID and checks for duplicate ID in library
        students.add(s);
        return true;
    }

    public Student findStudent(int id) {
        for (Student s : students) if (s.getId() == id) return s;
        return null;
    }

    public List<Student> getStudents() { return Collections.unmodifiableList(students); }
}