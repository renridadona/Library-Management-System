package library.repository;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import library.exception.LibraryException;
import library.model.Student;
import library.model.StudentRegistry;
import library.service.LibraryService;
import library.service.StudentRegistryService;
import library.ui.TablePrinter;
import library.util.FileManager;

public class StudentRegistryRepository {

    private final StudentRegistry registry;
    private List<String[]> rows = new ArrayList<>();

    public StudentRegistryRepository() {
        registry = null;
    }

    public StudentRegistryRepository(String name) {
        registry = new StudentRegistry(name);
    }

    public String getName() {
        return registry.getName();
    }

    // students must be enrolled into the registry first before they are able to be registered into the library
    public boolean enrol(LibraryService lib, int id, String name, String gender, int age, String phone, String course, int year, boolean active) throws LibraryException {
        Student s = new Student(id, name, gender, age, phone, course, year, active);
        registry.getStudents().add(s);
        if (!lib.incrementUserId(s)) return false; // ensures that the next user ID in the library is always greater than the last enrolled student ID
        return true;
    }

    public Student findStudent(int id) {
        for (Student s : registry.getStudents()) if (s.getId() == id) return s;
        return null;
    }

    // removes the student from both the library and registry
    public boolean removeStudent(int id) throws LibraryException {
        Student s = findStudent(id);
        if (s == null) return false;
        s.deactivate();
        return true;
    }

    public void listStudents() {
        String[] headers = {"ID", "Name", "Gender", "Age", "Phone Number", "Course", "Year"};
        int count = 0;
        
        for (Student s : registry.getStudents().stream().filter(s -> s.isActive()).toList()) {
            rows.add(new String[] {
                        String.valueOf(s.getId()),
                        s.getName(),
                        s.getGender(),
                        String.valueOf(s.getAge()),
                        s.getPhone(),
                        s.getCourse(),
                        String.valueOf(s.getYear())
                    });
            count++;
        }
        if (rows.isEmpty()){
            return;
        }
        System.out.println("\n====== " + count + " Enrolled Students ======");

        TablePrinter.print(headers, rows);
        rows.clear();
    }

    public List<Student> getStudents() { return registry.getStudents(); }

    public void saveStudents(StudentRegistryService reg) throws IOException { FileManager.saveStudents(reg); }
}