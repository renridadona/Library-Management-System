package businessLogic;

import java.util.List;

import classEntity.Student;
import classEntity.User;
import classManager.LibraryException;
import classManager.Validator;
import dataAccess.StudentRegistryDAL;

public class StudentRegistryBLL
{
    private final StudentRegistryDAL regDAL;
    private LibraryBLL lib;

    public StudentRegistryBLL() {
        regDAL = null;
        lib = null;
    }

    public StudentRegistryBLL(String name) {
        regDAL =  new StudentRegistryDAL(name);
    }

    public void setLibrary(LibraryBLL lib) {
        this.lib = lib;
    }

    public String getName() {
        return regDAL.getName();
    }

    public void listStudents() {
        if (getStudents().isEmpty()) {
            System.out.println("  No Students yet.");
            return;
        }
        regDAL.listStudents();
    }

    public boolean enrol(int id, String name, String gender, int age, String phone, String course, int year) throws LibraryException {
        id = (lib.requireFreeUserId(id) == 0) ? lib.getNextUserId() : id;
        name = Validator.name(name);
        gender = Validator.gender(gender);
        age = Validator.studentAge(age);
        phone = requireUniquePhone(phone);
        course = Validator.text("Course", course, 100);
        year = Validator.studentYear(year);

        if (requireStudent(id) != null || lib.requireUser(id) != null) return false; // unique ID and checks for duplicate ID in library
        if (!regDAL.enrol(lib, id, name, gender, age, phone, course, year)) return false; // ensures that the next user ID in the library is always greater than the last enrolled student ID
        return true;
    }

    public Student requireStudent(int id) throws LibraryException{
        Student s = regDAL.findStudent(id);
        if (s == null) throw new LibraryException("No student found with ID " + id + ".");
        return s;
    }

    public boolean removeStudent(int id) throws LibraryException {
        if (!regDAL.removeStudent(lib, id)) {
            throw new LibraryException("No student with ID " + id + " to remove");
        }
        return true;
    }

    public List<Student> getStudents() { return regDAL.getStudents(); }

    private String requireUniquePhone(String raw) throws LibraryException {
        String phone = Validator.phone(raw);
        for (User u : regDAL.getStudents())
            if (phone.equals(u.getPhone()))
                throw new LibraryException("Phone " + phone + " is already registered to " + u.getName() + ".");
        return phone;
    }
}
