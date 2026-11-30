package classManager;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

import businessLogic.LibraryBLL;
import classEntity.Book;
import classEntity.LoanTransaction;
import classEntity.Student;
import classEntity.StudentRegistry;

// ===== Console menu (started by Library.run()) =====

/**
 * Console menu. Only handles input/output; all rules live in Library.
 * Type "cancel" at any prompt to go back to the main menu.
 */
public class MainMenu {

    private final LibraryBLL libService;
    private final StudentRegistry regService;
    private final Scanner in = new Scanner(System.in);

    private static boolean libraryMode = true;

    /** Thrown when the user types "cancel" at a prompt. */
    private static class CancelledException extends RuntimeException {}

    /** Turns raw text into a validated value, or throws LibraryException. */
    private interface Parser<T> {
        T parse(String raw) throws LibraryException;
    }

    public MainMenu(LibraryBLL lib, StudentRegistry reg) {
        this.libService = lib;
        this.regService = reg;
    }

    // =====================================================
    //  Main loop
    // =====================================================

    public void run() {
        try {
            libService.load();
        } catch (LibraryException e) {
            System.out.println("Warning: " + e.getMessage());
            System.out.println("Starting with empty data.");
        }

        try {
            while (true) {
                if (libraryMode) printMenu();
                else printRegistryMenu();
                
                int choice;
                try {
                    choice = Integer.parseInt(prompt("Choose an option"));
                } catch (NumberFormatException e) {
                    System.out.println("  ! Please enter a number from the menu.");
                    continue;
                }
                if (choice == 0) break;
                if (choice == 99) {
                    libraryMode = !libraryMode;
                    continue;
                }

                try {
                    if (libraryMode) dispatch(choice);
                    else dispatchRegistry(choice);
                } catch (Exception e) {
                    System.out.println("Unable to switch modes - try again: \n" + e.getMessage());
                }
                
            }
        } catch (NoSuchElementException e) {
            System.out.println("\nInput closed.");
        }

        try {
            libService.save();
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
                case 5 -> listStaff();
                case 6 -> listStudents();
                case 7 -> registerStudent();
                case 8 -> registerStaff();
                case 9 -> lendBook();
                case 10 -> returnBook();
                case 11 -> listLoans();
                case 12 -> listOverdue();
                default -> System.out.println("  ! Unknown option. Choose 0-12.");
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

    private void dispatchRegistry(int choice) {
        try {
            switch (choice) {
                case 1 -> listBooks();
                case 2 -> searchBooks();
                case 3 -> addBook();
                default -> System.out.println("  ! Unknown option. Choose 0-12.");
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
        System.out.println("========== " + libService.getName() + " ==========");
        System.out.println(" BOOKS");
        System.out.println("   1. List all books");
        System.out.println("   2. Search books");
        System.out.println("   3. Add book");
        System.out.println("   4. Update book");
        System.out.println(" USERS");
        System.out.println("   5. List all Students");
        System.out.println("   6. List all Staff");
        System.out.println("   7. Register student");
        System.out.println("   8. Register staff");
        System.out.println("   9. Remove student");
        System.out.println("  10. Remove staff");
        System.out.println(" LOANS");
        System.out.println("  11. Lend book");
        System.out.println("  12. Return book");
        System.out.println("  13. List all loans");
        System.out.println("  14. List overdue loans");
        System.out.println("   0. Save & exit");
        System.out.println("  99. Switch to Student Registry Menu");
        System.out.println("(type 'cancel' at any prompt to return here)");
    }

    private void printRegistryMenu() {
        System.out.println();
        System.out.println("========== " + regService.getName() + " ==========");
        System.out.println("   1. List all Students");
        System.out.println("   2. Enrol Student");
        System.out.println("   3. Remove Student");
        System.out.println("   0. Save & exit");
        System.out.println("  99. Switch to Library Menu");
        System.out.println("(type 'cancel' at any prompt to return here)");
    }

    // =====================================================
    //  Books
    // =====================================================

    private void listBooks() {
        libService.listBooks();
    }

    private void searchBooks() throws LibraryException {
        String keyword = ask("Search (title or author)", raw -> Validator.required("Keyword", raw));
        List<Book> found = libService.searchBooks(keyword);
        if (found.isEmpty()) System.out.println("  No books match \"" + keyword + "\".");
        else libService.searchBooks(keyword);
    }

    private void addBook() throws LibraryException {
        String title = ask("Title", raw -> Validator.text("Title", raw, 100));
        String author = ask("Author", raw -> Validator.text("Author", raw, 60));
        int year = ask("Year published", raw -> Validator.bookYear(Validator.parseInt("Year", raw)));

        Book b = libService.addBook(title, author, year);
        System.out.println("  Added: " + b);
    }

    private void updateBook() throws LibraryException {
        int id = askId("Book ID");
        Book current = libService.requireBook(id);
        System.out.println("  Editing: " + current);
        System.out.println("  (press Enter to keep the current value)");

        String title = askOptional("New title", raw -> Validator.text("Title", raw, 100));
        String author = askOptional("New author", raw -> Validator.text("Author", raw, 60));
        Integer year = askOptional("New year", raw -> Validator.bookYear(Validator.parseInt("Year", raw)));

        Book b = libService.updateBook(id, title, author, year);
        System.out.println("  Updated: " + b);
    }

    // =====================================================
    //  Users
    // =====================================================

    private void listStaff() {
        libService.listStaff();
    }

    private void  listStudents() {
        libService.listStudents();
    }

    private void enrolStudent() throws LibraryException {
        String name = ask("Name", Validator::name);
        String gender = ask("Gender (Male/Female/Other)", Validator::gender);
        int age = ask("Age", raw -> Validator.studentAge(Validator.parseInt("Age", raw)));
        String phone = ask("Phone", Validator::phone);
        String course = ask("Course", raw -> Validator.text("Course", raw, 60));
        int year = ask("Year of study (1-6)", raw -> Validator.studentYear(Validator.parseInt("Year", raw)));

        regService.enrol(libService, libService.getNextUserId(), name, gender, age, phone, course, year);
        System.out.println("  Enrolled student with ID " + regService.getStudents().getLast().getId() + ".");
    }

    private void registerStudent() throws LibraryException {
        int id = askId("Student ID");
        Student s = regService.findStudent(id);

        libService.registerStudent(s);
        System.out.println("  Registered student with ID " + libService.getUsers().getLast().getId() + ".");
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

        libService.hireStaff(libService.getNextUserId(), name, gender, age, phone, hired.atStartOfDay(), position, salary);
        System.out.println("  Registered staff with ID " + libService.getUsers().getLast().getId() + ".");
    }

    // =====================================================
    //  Loans
    // =====================================================

    private void lendBook() throws LibraryException {
        if (!libService.hasStaff()) {
            System.out.println("  ! No staff registered yet. Register a staff member first (option 7).");
            return;
        }
        int bookId = askId("Book ID");
        int borrowerId = askId("Borrower (user) ID");
        int staffId = askId("Lending staff ID");

        LoanTransaction t = libService.issueBook(bookId, borrowerId, staffId);
        System.out.println("  Loan #" + t.getId() + " created: \"" + t.getBookLoan().getTitle()
                + "\" -> " + t.getBorrower().getName() + ", due " + t.getDateDue() + ".");
    }

    private void returnBook() throws LibraryException {
        int bookId = askId("Book ID to return");
        LoanTransaction t = libService.receiveBook(bookId);
        System.out.println("  Returned: \"" + t.getBookLoan().getTitle() + "\" from " + t.getBorrower().getName() + ".");
        long late = libService.daysLate(t);
        if (late > 0) System.out.println("  Note: returned " + late + " day(s) late.");
    }

    private void listLoans() {
        List<LoanTransaction> loans = libService.getLoans();
        if (loans.isEmpty()) {
            System.out.println("  No loans yet.");
            return;
        }
        printLoans(loans);
    }

    private void listOverdue() {
        List<LoanTransaction> overdue = libService.getOverdueLoans();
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
                    : (libService.isOverdue(t) ? "OVERDUE (" + libService.daysLate(t) + "d)" : "-");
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

