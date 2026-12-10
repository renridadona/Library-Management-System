package library.service;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

import library.exception.LibraryException;
import library.model.Student;
import library.model.User;
import library.repository.StudentRegistryRepository;
import library.util.Validator;

public class StudentRegistryService
{
    private final StudentRegistryRepository regRepo;
    private LibraryService libService;

    public StudentRegistryService() {
        regRepo = null;
        libService = null;
    }

    public StudentRegistryService(String name) {
        regRepo =  new StudentRegistryRepository(name);
    }

    public void setLibrary(LibraryService libService) {
        this.libService = libService;
    }

    public String getName() {
        return regRepo.getName();
    }

    public void listStudents() {
        if (getStudents().isEmpty()) {
            System.out.println("  No Students yet.");
            return;
        }
        regRepo.listStudents();
    }

    // method from FileManager
    public void saveStudents() throws LibraryException {
        try {
            regRepo.saveStudents(this);
        } catch (IOException e) {
            throw new LibraryException("Could not save students to disk: " + e.getMessage(), e);
        }
    }

    // used for user input
    public boolean enrol(String name, String gender, int age, String phone, String course, int year) throws LibraryException {
        int id = libService.getNextUserId();
        name = Validator.name(name);
        gender = Validator.gender(gender);
        age = Validator.studentAge(age);
        phone = requireUniquePhone(phone);
        course = Validator.text("Course", course, 100);
        year = Validator.studentYear(year);

        if (findStudent(id) != null || libService.findUser(id) != null) 
            throw new LibraryException("Student with ID" + id + "is already enrolled."); // unique ID and checks for duplicate ID in library
        if (!regRepo.enrol(libService, id, name, gender, age, phone, course, year, true)) {
            throw new LibraryException("Unable to enrol student " + name);
        }; // ensures that the next user ID in the library is always greater than the last enrolled student ID
        saveStudents();
        return true;
    }

    // used in FileManager
    public boolean enrol(int id, String name, String gender, int age, String phone, String course, int year, boolean active) throws LibraryException {
        id = (findStudent(id) == null || libService.findUser(id) == null) ? id : 0;
        name = Validator.name(name);
        gender = Validator.gender(gender);
        age = Validator.studentAge(age);
        phone = requireUniquePhone(phone);
        course = Validator.text("Course", course, 100);
        year = Validator.studentYear(year);

        if (id != 0) {
            if (!regRepo.enrol(libService, id, name, gender, age, phone, course, year, active)) 
                throw new LibraryException("Unable to enrol student: " + name); // ensures that the next user ID in the library is always greater than the last enrolled student ID
        } else {
            throw new LibraryException("A student with ID " + (id) + " already exists.");
        }
        return true;
    }

    public Student findStudent(int id) throws LibraryException{
        return regRepo.findStudent(id);
    }

    public boolean removeStudent(int id) throws LibraryException {
        // checks if the library has the user and if it's not a staff
        if (libService.findUser(id) != null && libService.findStaff(id) == null) {
            libService.removeUser(id);
        }
        // then soft delete the student in the registry
        if (!regRepo.removeStudent(id)) {
            throw new LibraryException("No student with ID " + id + " to remove");
        }

        libService.saveUsers();
        saveStudents();
        return true;
    }

    public List<Student> getStudents() { return Collections.unmodifiableList(regRepo.getStudents()); }

    private String requireUniquePhone(String raw) throws LibraryException {
        String phone = Validator.phone(raw);
        for (User u : regRepo.getStudents())
            if (phone.equals(u.getPhone()))
                throw new LibraryException("Phone " + phone + " is already registered to " + u.getName() + ".");
        return phone;
    }
}
