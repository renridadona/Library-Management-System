package dataAccess;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import classEntity.Library;
import classEntity.Student;
import classEntity.StudentRegistry;
import classManager.TablePrinter;

public class StudentRegistryDAL {

    private final StudentRegistry registry;
    private List<String[]> rows = new ArrayList<>();

    public StudentRegistryDAL() {
        registry = null;
    }

    public StudentRegistryDAL(String name) {
        registry = new StudentRegistry(name);
    }

    // Business logic
    // students must be enrolled into the registry first before they are able to be registered into the library
    public boolean enrol(Library lib, int id, String name, String gender, int age, String phone, String course, int year) {
        Student s = new Student(id, name, gender, age, phone, course, year);
        if (findStudent(id) != null || lib.findUser(id) != null) return false; // unique ID and checks for duplicate ID in library
        registry.getStudents().add(s);
        if (s.getId() >= lib.getNextUserId())
            lib.setNextUserId(s.getId() + 1); // ensures that the next user ID in the library is always greater than the last enrolled student ID
        return true;
    }

    // Data access
    public Student findStudent(int id) {
        for (Student s : registry.getStudents()) if (s.getId() == id) return s;
        return null;
    }

    // Data access
    // removes the student from both the library and registry
    public boolean removeStudent(Library lib, int id) {
        lib.removeUser(id);
        return registry.getStudents().removeIf(u -> u.getId() == id);
    }

    // Data access
    public void listStudents() {
        String[] headers = {"ID", "Name", "Gender", "Age", "Phone Number", "Course", "Year"};
        System.out.println("\n======Enrolled Students======");
        
        for (Student s : registry.getStudents()) {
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

    public List<Student> getStudents() { return registry.getStudents(); }
}