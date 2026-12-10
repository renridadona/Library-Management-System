package library.model;

import java.util.ArrayList;
import java.util.List;

public class StudentRegistry {
    private final String name;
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

    public List<Student> getStudents() { return students; }
}