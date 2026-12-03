package classEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import classManager.TablePrinter;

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

    // Business logic
    // students must be enrolled into the registry first before they are able to be registered into the library
    public boolean enrol(Library lib, int id, String name, String gender, int age, String phone, String course, int year) {
        Student s = new Student(id, name, gender, age, phone, course, year);
        if (findStudent(id) != null || lib.findUser(id) != null) return false; // unique ID and checks for duplicate ID in library
        students.add(s);
        if (s.getId() >= lib.getNextUserId())
            lib.setNextUserId(s.getId() + 1); // ensures that the next user ID in the library is always greater than the last enrolled student ID
        return true;
    }

    // Data access
    public Student findStudent(int id) {
        for (Student s : students) if (s.getId() == id) return s;
        return null;
    }

    // Data access
    // removes the student from both the library and registry
    public boolean removeStudent(Library lib, int id) {
        lib.removeUser(id);
        return students.removeIf(u -> u.getId() == id);
    }

    // Data access
    public void listStudents() {
        String[] headers = {"ID", "Name", "Gender", "Age", "Phone Number", "Course", "Year"};
        System.out.println("\n======Enrolled Students======");
        
        for (Student s : students) {
            rows.add(new String[] {
                        String.valueOf(s.getId()),
                        s.getName(),
                        s.getGender(),
                        String.valueOf(s.getAge()),
                        s.getPhone(),
                        s.getCourse(),
                        String.valueOf(s.getYear())
                    });
        }
        if (rows.isEmpty()){
            return;
        }
        TablePrinter.print(headers, rows);
        rows.clear();
    }

    public List<Student> getStudents() { return Collections.unmodifiableList(students); }
}