package library.util;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import library.exception.LibraryException;
import library.model.Book;
import library.model.LoanTransaction;
import library.model.Staff;
import library.model.Student;
import library.model.User;
import library.service.LibraryService;
import library.service.StudentRegistryService;

public class FileManager {
    @FunctionalInterface 
    private interface LineHandler {
    /** @return false if the record was rejected as a duplicate */
    boolean handle(String[] p) throws LibraryException;
    }

    // Saves in storage in the root directory
    private static final Path STORAGE = Path.of("src/library/storage");
    private static final Path BOOKS_FILE = STORAGE.resolve("books.txt");
    private static final Path STUDENTS_FILE = STORAGE.resolve("students.txt");
    private static final Path USERS_FILE = STORAGE.resolve("users.txt");
    private static final Path LOANS_FILE = STORAGE.resolve("loans.txt");

    private static final String splitIndicatorWrite = "|";
    private static final String splitIndicatorRead = "\\|";

    public static void save(LibraryService lib, StudentRegistryService reg) throws IOException {
        // Create a directory if there is none
        Files.createDirectories(STORAGE);

        saveBooks(lib);
        saveStudents(reg);
        saveUsers(lib);
        saveLoans(lib);
    }

    public static void load(LibraryService lib, StudentRegistryService reg) throws IOException, LibraryException {
        // Load registry
        loadFile(STUDENTS_FILE, p -> reg.enrol(
            Integer.parseInt(p[0]), // id
            p[1], // name
            p[2], //gender
            Integer.parseInt(p[3]), // age
            p[4], // phone
            p[6], // course
            Integer.parseInt(p[7]), // year
            Boolean.parseBoolean(p[5])) // active
        ); 

        // Load books
        loadFile(BOOKS_FILE, p -> lib.addBook(
            Integer.parseInt(p[0]), // id
            p[1], // title
            p[2], // author
            Integer.parseInt(p[3]), // year
            p[4].equals("AVAILABLE") // status
        ) != null
        );

        // Load Users
        loadFile(USERS_FILE, p -> {
            int id = Integer.parseInt(p[1]);
            switch (p[0]) {
                case "STAFF":
                    return lib.hireStaff(id, p[2], p[3], Integer.parseInt(p[4]), p[5],
                        LocalDate.parse(p[7]), p[8], Double.parseDouble(p[9]),
                        Boolean.parseBoolean(p[6]));
                case "MEMBER":
                    Student s = reg.findStudent(id);
                    if (s == null)
                        throw new IllegalArgumentException("student " + id + " not in registry");
                    return lib.registerStudent(s);
                default:
                    throw new IllegalArgumentException("unknown type '" + p[0] + "'");
            }
        });

        // Load Loans
        loadFile(LOANS_FILE, p -> {
            int id = Integer.parseInt(p[0]);
            Book bookLoan = lib.requireBook(Integer.parseInt(p[1]));
            User borrower = reg.findStudent(Integer.parseInt(p[2]));
            Staff assignedLender = lib.requireStaff(Integer.parseInt(p[3]));
            LocalDate dateLoaned = LocalDate.parse(p[4]);
            LocalDate dateDue = LocalDate.parse(p[5]);
            LocalDate dateReturned = p[6].isEmpty() ? null : LocalDate.parse(p[6]);
            double rate = Double.parseDouble(p[7]);

            if (bookLoan == null || borrower == null || assignedLender == null) {
                throw new IllegalArgumentException("Loan refers to a missing record, skipping: " + id);
            }

            return lib.addLoans(id, bookLoan, borrower, assignedLender, dateLoaned, dateDue, dateReturned, rate);
        });
    }

    public static void saveBooks(LibraryService lib) throws IOException {
        // Save list to books.txt
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(BOOKS_FILE))) {
            for (Book b : lib.getBooks()) 
                out.println(b.getId() + splitIndicatorWrite + 
                            b.getTitle() + splitIndicatorWrite + 
                            b.getAuthor() + splitIndicatorWrite + 
                            b.getYear() + splitIndicatorWrite + 
                            b.getStatus());
        }
    }

    public static void saveStudents(StudentRegistryService reg) throws IOException {
        // Save list to students.txt
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(STUDENTS_FILE))) {
            for (Student s : reg.getStudents())
                out.println(s.getId() + splitIndicatorWrite + 
                            s.getName() + splitIndicatorWrite + 
                            s.getGender() + splitIndicatorWrite + 
                            s.getAge() + splitIndicatorWrite + 
                            s.getPhone() + splitIndicatorWrite + 
                            s.isActive() + splitIndicatorWrite +
                            s.getCourse() + splitIndicatorWrite + 
                            s.getYear());
        }
    }

    public static void saveUsers(LibraryService lib) throws IOException {
        // Save list to users.txt - contains both Students and Staff
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(USERS_FILE))) {
            for (User u : lib.getUsers())
                // This is different because it inherits Students and Staff 
                // Since they both have different properties, I find it easier to create a method to call the properties as a List<String>
                // Then join them here
                // Student type only stores two attributes - MEMBER and id
                out.println(String.join(splitIndicatorWrite, u.toFields()));
        }
    }

    public static void saveLoans(LibraryService lib) throws IOException {
        // Save list to loans.txt - all loanTransactions will live here
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(LOANS_FILE))) {
            for (LoanTransaction t : lib.getLoans()){
                String returned = t.isReturned() ? t.getDateReturned().toString() : "";
                out.println(t.getId() + splitIndicatorWrite +
                            t.getBookLoan().getId() + splitIndicatorWrite + 
                            t.getBorrower().getId() + splitIndicatorWrite + 
                            t.getAssignedLender().getId() + splitIndicatorWrite + 
                            t.getDateLoaned() + splitIndicatorWrite + 
                            t.getDateDue() + splitIndicatorWrite + 
                            returned + splitIndicatorWrite +
                            t.getRate());
            } 
        }
    }

    private static void loadFile(Path file, LineHandler handler) throws IOException {
        if (!Files.exists(file)) return;

        int loaded = 0, skipped = 0, lineNo = 0;
        for (String line : Files.readAllLines(file)) {
            lineNo++;

            if (line.isBlank()) continue;

            try {
                String[] p = line.split(splitIndicatorRead, -1);
                if (handler.handle(p)) {
                    loaded++;
                } else {
                    System.out.println(file.getFileName() + ":" + lineNo + " duplicate ID, skipping: " + line);
                }
            } catch (LibraryException | RuntimeException e) {
                skipped++;
                System.out.println(file.getFileName() + ":" + lineNo + " skipped ("
                    + e.getClass().getSimpleName() + ": " + e.getMessage() + "): " + line);
            }
        }
        System.out.println(file.getFileName() + ": " + loaded + " loaded, " + skipped + " skipped");
    }
}
