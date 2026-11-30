package classEntity;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;
public class FileManager {
    private static final Path STORAGE = Path.of("storage");
    private static final Path BOOKS_FILE = STORAGE.resolve("books.txt");
    private static final Path USERS_FILE = STORAGE.resolve("users.txt");
    private static final Path LOANS_FILE = STORAGE.resolve("loans.txt");

    public static void save(Library lib) throws IOException {
        Files.createDirectories(STORAGE);
        // Save list to books.txt
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(BOOKS_FILE))) {
            for (Book b : lib.getBooks()) 
                out.println(b.getId() + "|" + 
                            b.getTitle() + "|" + 
                            b.getAuthor() + "|" + 
                            b.getYear() + "|" + 
                            b.getStatus());
        }
        // Save list to users.txt - contains both Students and Staff
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(USERS_FILE))) {
            for (User u : lib.getUsers())
                // This is different because it inherits Students and Staff 
                // Since they both have different properties, I find it easier to create a method to call the properties as a List<String>
                // Then join them here
                out.println(String.join("|", u.toFields()));
        }
        // Save list to loans.txt - all loanTransactions will live here
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(LOANS_FILE))) {
            for (LoanTransaction t : lib.getLoans()){
                String returned = t.isReturned() ? t.getDateReturned().toString() : "";
                out.println(t.getId() + "|" +
                            t.getBookLoan().getId() + "|" + 
                            t.getBorrower().getId() + "|" + 
                            t.getAssignedLender().getId() + "|" + 
                            t.getDateLoaned() + "|" + 
                            t.getDateDue() + "|" + 
                            returned);
            }
        }
    }

    public static void load(Library lib) throws IOException {
        // Load Books
        if (Files.exists(BOOKS_FILE)) {
            for (String line : Files.readAllLines(BOOKS_FILE)) {
                try {
                    String[] p = line.split("\\|");
                    int id = Integer.parseInt(p[0]);
                    String title = p[1];
                    String author = p[2];
                    int year = Integer.parseInt(p[3]);
                    boolean status = p[4].equals("Available") ? true : false;

                    Book b;
                    b = new Book(id, title, author, year, status);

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
                    // The -1 here allows both types to store in an array of 9
                    // Preventing any issues if the last one is used for Student
                    String[] p = line.split("\\|", -1);
                    // Variables of the shared properties
                    int id = Integer.parseInt(p[1]);
                    String name = p[2];
                    String gender = p[3];
                    int age = Integer.parseInt(p[4]);
                    String phone = p[5];

                    User u;

                    switch (p[0]) {
                        case "STUDENT":
                            String course = p[6];
                            int year = Integer.parseInt(p[7]);
                            u = new Student(id, name, gender, age, phone, course, year);
                            break;
                        case "STAFF":
                            LocalDate hiredDate = LocalDate.parse(p[6]);
                            String position = p[7];
                            double salary = Double.parseDouble(p[8]);
                            u = new Staff(id, name, gender, age, phone, hiredDate, position, salary);
                            break;
                        default :
                            System.out.println("Unknown type, skipping: " + line);
                            continue;
                    }
                    if (!lib.addUser(u)) 
                        System.out.println("Duplicate ID, skipping: " + line);

                } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                    System.out.println("Skipping bad line: " + line);
                }
            }
        }

        // Load Loans
        if (Files.exists(LOANS_FILE)) {
            for (String line : Files.readAllLines(LOANS_FILE)) {
                try {
                    String[] p = line.split("\\|", -1);
                    int id = Integer.parseInt(p[0]);
                    Book bookLoan = lib.findBook(Integer.parseInt(p[1]));
                    User borrower = lib.findUser(Integer.parseInt(p[2]));
                    Staff assignedLender = lib.findStaff(Integer.parseInt(p[3]));
                    LocalDate dateLoaned = LocalDate.parse(p[4]);
                    LocalDate dateDue = LocalDate.parse(p[5]);
                    
                    if (bookLoan == null || borrower == null || assignedLender == null) {
                        System.out.print("Loan refers to a missing record, skipping: " + line);
                        continue;
                    }
                    
                    LoanTransaction t;
                    t = new LoanTransaction(id, bookLoan, borrower, assignedLender, dateLoaned, dateDue);

                    if (!p[6].isEmpty()) {
                        t.setDateReturned(LocalDate.parse(p[6]));
                    }

                    lib.addLoans(t);

                } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                    System.out.println("Skipping bad line: " + line);
                }
            }
        }
    }
}

// ===== Console menu (started by Library.run()) =====

/**
 * Console menu. Only handles input/output; all rules live in Library.
 * Type "cancel" at any prompt to go back to the main menu.
 */
class MainMenu {

    private final Library service;
    private final Scanner in = new Scanner(System.in);

    /** Thrown when the user types "cancel" at a prompt. */
    private static class CancelledException extends RuntimeException {}

    /** Turns raw text into a validated value, or throws LibraryException. */
    private interface Parser<T> {
        T parse(String raw) throws LibraryException;
    }

    public MainMenu(Library service) {
        this.service = service;
    }

    // =====================================================
    //  Main loop
    // =====================================================

    public void run() {
        try {
            service.loadData();
        } catch (LibraryException e) {
            System.out.println("Warning: " + e.getMessage());
            System.out.println("Starting with empty data.");
        }

        try {
            while (true) {
                printMenu();
                int choice;
                try {
                    choice = Integer.parseInt(prompt("Choose an option"));
                } catch (NumberFormatException e) {
                    System.out.println("  ! Please enter a number from the menu.");
                    continue;
                }
                if (choice == 0) break;
                dispatch(choice);
            }
        } catch (NoSuchElementException e) {
            System.out.println("\nInput closed.");
        }

        try {
            service.saveData();
            System.out.println("Data saved. Goodbye!");
        } catch (LibraryException e) {
            System.out.println("  ! " + e.getMessage());
        }
    }

    private void dispatch(int choice) {
        try {
            switch (choice) {
                case 1 -> listBooks();
                case 2 -> searchBooks();
                case 3 -> addBook();
                case 4 -> updateBook();
                case 5 -> listUsers();
                case 6 -> registerStudent();
                case 7 -> registerStaff();
                case 8 -> lendBook();
                case 9 -> returnBook();
                case 10 -> listLoans();
                case 11 -> listOverdue();
                default -> System.out.println("  ! Unknown option. Choose 0-11.");
            }
        } catch (CancelledException e) {
            System.out.println("  Cancelled.");
        } catch (LibraryException e) {
            System.out.println("  ! " + e.getMessage());
        } catch (NoSuchElementException e) {
            throw e; // input stream closed: let run() shut down cleanly
        } catch (RuntimeException e) {
            // last line of defence so one bug never crashes the whole program
            System.out.println("  ! Unexpected error: " + e);
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println("========== " + service.getName() + " ==========");
        System.out.println(" BOOKS");
        System.out.println("   1. List all books");
        System.out.println("   2. Search books");
        System.out.println("   3. Add book");
        System.out.println("   4. Update book");
        System.out.println(" USERS");
        System.out.println("   5. List users");
        System.out.println("   6. Register student");
        System.out.println("   7. Register staff");
        System.out.println(" LOANS");
        System.out.println("   8. Lend book");
        System.out.println("   9. Return book");
        System.out.println("  10. List all loans");
        System.out.println("  11. List overdue loans");
        System.out.println("   0. Save & exit");
        System.out.println("(type 'cancel' at any prompt to return here)");
    }

    // =====================================================
    //  Books
    // =====================================================

    private void listBooks() {
        service.listBooks();
    }

    private void searchBooks() throws LibraryException {
        String keyword = ask("Search (title or author)", raw -> Validator.required("Keyword", raw));
        List<Book> found = service.searchBooks(keyword);
        if (found.isEmpty()) System.out.println("  No books match \"" + keyword + "\".");
        else printBooks(found);
    }

    private void addBook() throws LibraryException {
        String title = ask("Title", raw -> Validator.text("Title", raw, 100));
        String author = ask("Author", raw -> Validator.text("Author", raw, 60));
        int year = ask("Year published", raw -> Validator.bookYear(Validator.parseInt("Year", raw)));

        Book b = service.addBook(title, author, year);
        System.out.println("  Added: " + b);
    }

    private void updateBook() throws LibraryException {
        int id = askId("Book ID");
        Book current = service.requireBook(id);
        System.out.println("  Editing: " + current);
        System.out.println("  (press Enter to keep the current value)");

        String title = askOptional("New title", raw -> Validator.text("Title", raw, 100));
        String author = askOptional("New author", raw -> Validator.text("Author", raw, 60));
        Integer year = askOptional("New year", raw -> Validator.bookYear(Validator.parseInt("Year", raw)));

        Book b = service.updateBook(id, title, author, year);
        System.out.println("  Updated: " + b);
    }

    // =====================================================
    //  Users
    // =====================================================

    private void listUsers() {
        List<User> users = service.getUsers();
        if (users.isEmpty()) {
            System.out.println("  No users yet.");
            return;
        }
        System.out.printf("%-5s %-8s %-22s %-7s %-4s %-16s %s%n",
                "ID", "Type", "Name", "Gender", "Age", "Phone", "Details");
        System.out.println("-".repeat(95));
        for (User u : users) {
            String type = "?";
            String details = "";
            if (u instanceof Student s) {
                type = "Student";
                details = s.getCourse() + ", year " + s.getYear();
            } else if (u instanceof Staff st) {
                type = "Staff";
                details = st.getPosition() + ", hired " + st.getHiredDate();
            }
            System.out.printf("%-5d %-8s %-22s %-7s %-4d %-16s %s%n",
                    u.getId(), type, cut(u.getName(), 22), u.getGender(), u.getAge(), u.getPhone(), details);
        }
    }

    private void registerStudent() throws LibraryException {
        String name = ask("Name", Validator::name);
        String gender = ask("Gender (Male/Female/Other)", Validator::gender);
        int age = ask("Age", raw -> Validator.studentAge(Validator.parseInt("Age", raw)));
        String phone = ask("Phone", Validator::phone);
        String course = ask("Course", raw -> Validator.text("Course", raw, 60));
        int year = ask("Year of study (1-6)", raw -> Validator.studentYear(Validator.parseInt("Year", raw)));

        Student s = service.registerStudent(service.getNextUserId(), name, gender, age, phone, course, year);
        System.out.println("  Registered student with ID " + s.getId() + ".");
    }

    private void registerStaff() throws LibraryException {
        String name = ask("Name", Validator::name);
        String gender = ask("Gender (Male/Female/Other)", Validator::gender);
        int age = ask("Age", raw -> Validator.staffAge(Validator.parseInt("Age", raw)));
        String phone = ask("Phone", Validator::phone);
        LocalDate hired = ask("Hired date (YYYY-MM-DD)",
                raw -> Validator.hiredDate(Validator.parseDate("Hired date", raw)));
        String position = ask("Position", raw -> Validator.text("Position", raw, 60));
        double salary = ask("Salary", raw -> Validator.salary(Validator.parseDouble("Salary", raw)));

        Staff s = service.hireStaff(service.getNextUserId(), name, gender, age, phone, hired.atStartOfDay(), position, salary);
        System.out.println("  Registered staff with ID " + s.getId() + ".");
    }

    // =====================================================
    //  Loans
    // =====================================================

    private void lendBook() throws LibraryException {
        if (!service.hasStaff()) {
            System.out.println("  ! No staff registered yet. Register a staff member first (option 7).");
            return;
        }
        int bookId = askId("Book ID");
        int borrowerId = askId("Borrower (user) ID");
        int staffId = askId("Lending staff ID");

        LoanTransaction t = service.issueBook(bookId, borrowerId, staffId);
        System.out.println("  Loan #" + t.getId() + " created: \"" + t.getBookLoan().getTitle()
                + "\" -> " + t.getBorrower().getName() + ", due " + t.getDateDue() + ".");
    }

    private void returnBook() throws LibraryException {
        int bookId = askId("Book ID to return");
        LoanTransaction t = service.receiveBook(bookId);
        System.out.println("  Returned: \"" + t.getBookLoan().getTitle() + "\" from " + t.getBorrower().getName() + ".");
        long late = service.daysLate(t);
        if (late > 0) System.out.println("  Note: returned " + late + " day(s) late.");
    }

    private void listLoans() {
        List<LoanTransaction> loans = service.getLoans();
        if (loans.isEmpty()) {
            System.out.println("  No loans yet.");
            return;
        }
        printLoans(loans);
    }

    private void listOverdue() {
        List<LoanTransaction> overdue = service.getOverdueLoans();
        if (overdue.isEmpty()) {
            System.out.println("  No overdue loans.");
            return;
        }
        printLoans(overdue);
    }

    // =====================================================
    //  Table printing
    // =====================================================

    private void printBooks(List<Book> books) {
        System.out.printf("%-5s %-30s %-22s %-6s %s%n", "ID", "Title", "Author", "Year", "Status");
        System.out.println("-".repeat(78));
        for (Book b : books)
            System.out.printf("%-5d %-30s %-22s %-6d %s%n",
                    b.getId(), cut(b.getTitle(), 30), cut(b.getAuthor(), 22), b.getYear(), b.getStatus());
    }

    private void printLoans(List<LoanTransaction> loans) {
        System.out.printf("%-5s %-24s %-18s %-18s %-11s %-11s %s%n",
                "ID", "Book", "Borrower", "Lender", "Loaned", "Due", "Returned");
        System.out.println("-".repeat(104));
        for (LoanTransaction t : loans) {
            String returned = t.isReturned() ? t.getDateReturned().toString()
                    : (service.isOverdue(t) ? "OVERDUE (" + service.daysLate(t) + "d)" : "-");
            System.out.printf("%-5d %-24s %-18s %-18s %-11s %-11s %s%n",
                    t.getId(), cut(t.getBookLoan().getTitle(), 24), cut(t.getBorrower().getName(), 18),
                    cut(t.getAssignedLender().getName(), 18), t.getDateLoaned(), t.getDateDue(), returned);
        }
    }

    private static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "~";
    }

    // =====================================================
    //  Input helpers
    // =====================================================

    private String prompt(String label) {
        System.out.print(label + ": ");
        return in.nextLine().trim();
    }

    /** Keeps asking until the parser accepts the input. "cancel" aborts. */
    private <T> T ask(String label, Parser<T> parser) {
        while (true) {
            String raw = prompt(label);
            if (raw.equalsIgnoreCase("cancel")) throw new CancelledException();
            try {
                return parser.parse(raw);
            } catch (LibraryException e) {
                System.out.println("  ! " + e.getMessage());
            }
        }
    }

    /** Like ask(), but an empty answer returns null (meaning "keep current value"). */
    private <T> T askOptional(String label, Parser<T> parser) {
        while (true) {
            String raw = prompt(label);
            if (raw.equalsIgnoreCase("cancel")) throw new CancelledException();
            if (raw.isEmpty()) return null;
            try {
                return parser.parse(raw);
            } catch (LibraryException e) {
                System.out.println("  ! " + e.getMessage());
            }
        }
    }

    private int askId(String label) {
        return ask(label, raw -> Validator.id(label, raw));
    }
}
