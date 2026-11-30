package classManager;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import classEntity.Book;
import classEntity.Library;
import classEntity.LoanTransaction;
import classEntity.Staff;
import classEntity.Student;
import classEntity.StudentRegistry;
import classEntity.User;

public class FileManager {
    // Saves in storage in the root directory
    private static final Path STORAGE = Path.of("storage");
    private static final Path BOOKS_FILE = STORAGE.resolve("books.txt");
    private static final Path STUDENTS_FILE = STORAGE.resolve("students.txt");
    private static final Path USERS_FILE = STORAGE.resolve("users.txt");
    private static final Path LOANS_FILE = STORAGE.resolve("loans.txt");

    private static final String splitIndicatorWrite = "|";
    private static final String splitIndicatorRead = "\\|";

    public static void save(Library lib, StudentRegistry reg) throws IOException {
        // Create a directory if there is none
        Files.createDirectories(STORAGE);

        // Save list to books.txt
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(BOOKS_FILE))) {
            for (Book b : lib.getBooks()) 
                out.println(b.getId() + splitIndicatorWrite + 
                            b.getTitle() + splitIndicatorWrite + 
                            b.getAuthor() + splitIndicatorWrite + 
                            b.getYear() + splitIndicatorWrite + 
                            b.getStatus());
        } catch ( NoSuchFileException e ) {
            System.out.println("Unable to find file - save not successful");
        }

        // Save list to students.txt
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(STUDENTS_FILE))) {
            for (Student s : reg.getStudents())
                out.println(s.getId() + splitIndicatorWrite + 
                            s.getName() + splitIndicatorWrite + 
                            s.getGender() + splitIndicatorWrite + 
                            s.getAge() + splitIndicatorWrite + 
                            s.getPhone()  + splitIndicatorWrite + 
                            s.getCourse() + splitIndicatorWrite + 
                            s.getYear());
        } catch ( NoSuchFileException e ) {
            System.out.println("Unable to find file - save not successful");
        }

        // Save list to users.txt - contains both Students and Staff
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(USERS_FILE))) {
            for (User u : lib.getUsers())
                // This is different because it inherits Students and Staff 
                // Since they both have different properties, I find it easier to create a method to call the properties as a List<String>
                // Then join them here
                // Student type only stores two attributes - MEMBER and id
                out.println(String.join(splitIndicatorWrite, u.toFields()));
        } catch ( NoSuchFileException e ) {
            System.out.println("Unable to find file - save not successful");
        }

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
                            returned);
            } 
        } catch ( NoSuchFileException e ) {
            System.out.println("Unable to find file - save not successful");
        }
    }

    public static void load(Library lib, StudentRegistry reg) throws IOException {
        // Load registry
        if (Files.exists(STUDENTS_FILE)) {
            for (String line : Files.readAllLines(STUDENTS_FILE)) {
                try {
                    String[] p = line.split(splitIndicatorRead);
                    int id = Integer.parseInt(p[0]);
                    String name = p[1];
                    String gender = p[2];
                    int age = Integer.parseInt(p[3]);
                    String phone = p[4];
                    String course = p[5];
                    int year = Integer.parseInt(p[6]);

                    if (!reg.enrol(lib, id, name, gender, age, phone, course, year))
                        System.out.print("Duplicate ID, skipping: " + line);
                    
                } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                    System.out.println("Skipping bad line: " + line);
                }
            }
        }

        // Load Books
        if (Files.exists(BOOKS_FILE)) {
            for (String line : Files.readAllLines(BOOKS_FILE)) {
                try {
                    String[] p = line.split(splitIndicatorRead);
                    int id = Integer.parseInt(p[0]);
                    String title = p[1];
                    String author = p[2];
                    int year = Integer.parseInt(p[3]);
                    boolean status = p[4].equals("Available") ? true : false;

                    Book b = new Book(id, title, author, year, status);

                    if (!lib.addBooks(b))
                        System.out.print("Duplicate ID, skipping: " + line);

                } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                    System.out.println("Skipping bad line: " + line);
                }
            }
        }

        // Load Users
        if (Files.exists(USERS_FILE)) {
            for (String line : Files.readAllLines(USERS_FILE)) {
                try {
                    // Because both user types have different array length
                    // Student being 8 in length and Staff 9
                    // The -7 here allows both types to store in an array of 9
                    // Preventing any issues if the last one is used for Student
                    String[] p = line.split(splitIndicatorRead, -7);
                    // Variables of the shared properties
                    int id = Integer.parseInt(p[1]);

                    switch (p[0]) {
                        case "STAFF":
                            String name = p[2];
                            String gender = p[3];
                            int age = Integer.parseInt(p[4]);
                            String phone = p[5];
                            LocalDate hiredDate = LocalDate.parse(p[6]);
                            String position = p[7];
                            double salary = Double.parseDouble(p[8]);

                            if (!lib.hireStaff(reg, id, name, gender, age, phone, hiredDate, position, salary))
                                System.out.println("Duplicate ID, skipping: " + line);
                            break;

                        case "MEMBER":
                            // Takes the id and find the student inside the registry
                            Student s = reg.findStudent(Integer.parseInt(p[1]));
                            
                            if (!lib.registerStudent(s)) {
                                System.out.print("Duplicate ID, skipping: " + line);
                            }
                            break;
                        default :
                            System.out.println("Unknown type, skipping: " + line);
                            continue;
                    }

                } catch (NumberFormatException | ArrayIndexOutOfBoundsException | DateTimeParseException e) {
                    System.out.println("Skipping bad line: " + line);
                }
            }
        }

        // Load Loans
        if (Files.exists(LOANS_FILE)) {
            for (String line : Files.readAllLines(LOANS_FILE)) {
                try {
                    String[] p = line.split(splitIndicatorRead, -1);
                    int id = Integer.parseInt(p[0]);
                    Book bookLoan = lib.findBook(Integer.parseInt(p[1]));
                    User borrower = lib.findUser(Integer.parseInt(p[2]));
                    Staff assignedLender = lib.findStaff(Integer.parseInt(p[3]));
                    LocalDate dateLoaned = LocalDate.parse(p[4]);
                    LocalDate dateDue = LocalDate.parse(p[5]);
                    
                    if (bookLoan == null || borrower == null || assignedLender == null) {
                        System.out.println("Loan refers to a missing record, skipping: " + line);
                        continue;
                    }
                    
                    LoanTransaction t = new LoanTransaction(id, bookLoan, borrower, assignedLender, dateLoaned, dateDue);

                    if (!p[6].isEmpty()) {
                        t.setDateReturned(LocalDate.parse(p[6]));
                    }

                    lib.addLoans(t);

                } catch (NumberFormatException | ArrayIndexOutOfBoundsException | DateTimeParseException e) {
                    System.out.println("Skipping bad line: " + line);
                }
            }
        }
    }
}
