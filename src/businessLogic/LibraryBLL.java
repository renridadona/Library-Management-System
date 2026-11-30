package businessLogic;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import classEntity.Book;
import classEntity.Library;
import classEntity.LoanTransaction;
import classEntity.Staff;
import classEntity.Student;
import classEntity.StudentRegistry;
import classEntity.User;
import classManager.LibraryException;
import classManager.MainMenu;
import classManager.Validator;

public class LibraryBLL{

    private final Library lib;
    private final StudentRegistry reg;

    public LibraryBLL() {
        lib = null;
        reg = null;
    }

    public LibraryBLL(int id, String name, String location, String contactNumber, int yearEst, StudentRegistry reg) {
        lib = new Library(id, name, location, contactNumber, yearEst);
        this.reg = reg;
    }
    // =====================================================================
    //  Business logic with validation (used by the menu)
    //  Every rule failure throws a LibraryException with a readable message.
    // =====================================================================

    public String getName() {
        return lib.getName();
    }

    // ---- AutoID ----
    public int getNextBookId() {
        return lib.getNextBookId();
    }

    public int getNextLoanTransactionId() {
        return lib.getNextLoanTransactionId();
    }

    public List<Book> getBooks() { return lib.getBooks(); }
    public List<User> getUsers() { return lib.getUsers(); }
    public List<LoanTransaction> getLoans() { return lib.getLoans(); }

    /** Start the console menu. */
    public void run() { new MainMenu(this, reg).run(); }

    public void load(StudentRegistry reg) throws LibraryException {
        try {
            lib.load(reg);
        } catch (IOException e) {
            throw new LibraryException("Could not read the data files: " + e.getMessage(), e);
        }
    }

    public void save(StudentRegistry reg) throws LibraryException {
        try {
            lib.save(reg);
        } catch (IOException e) {
            throw new LibraryException("Could not save to disk: " + e.getMessage(), e);
        }
    }

    // ---- Lookups ----
    public Book requireBook(int id) throws LibraryException {
        Book b = lib.findBook(id);
        if (b == null) throw new LibraryException("No book found with ID " + id + ".");
        return b;
    }

    public User requireUser(int id) throws LibraryException {
        User u = lib.findUser(id);
        if (u == null) throw new LibraryException("No user found with ID " + id + ".");
        return u;
    }

    public Staff requireStaff(int id) throws LibraryException {
        User u = requireUser(id);
        Staff s = lib.findStaff(id);
        if (s == null)
            throw new LibraryException(u.getName() + " (ID " + id + ") is not a staff member and cannot lend books.");
        return s;
    }

    public void searchBooks(String keyword) throws LibraryException {
        String k = Validator.required("Keyword", keyword).toLowerCase();
        
        lib.searchBook(k);
    }

    // ---- Books ----
    public void listBooks() {
        if (lib.getBooks().isEmpty()) {
            System.out.println("  No books yet.");
            return;
        }
        lib.listBooks();
    }

    public Book addBook(String title, String author, int year) throws LibraryException {
        title = Validator.text("Title", title, 100);
        author = Validator.text("Author", author, 60);
        year = Validator.bookYear(year);

        Book book = new Book(lib.getNextBookId(), title, author, year, true);
        if (!lib.addBook(book))
            throw new LibraryException("A book with ID " + book.getId() + " already exists.");
        save(reg);
        return book;
    }

    /** Pass null for any field that should stay unchanged. */
    public Book updateBook(int id, String title, String author, Integer year) throws LibraryException {
        Book book = requireBook(id);
        // validate everything first so a bad value never leaves the book half-updated
        String newTitle = title == null ? null : Validator.text("Title", title, 100);
        String newAuthor = author == null ? null : Validator.text("Author", author, 60);
        Integer newYear = year == null ? null : Validator.bookYear(year);

        if (newTitle != null) book.setTitle(newTitle);
        if (newAuthor != null) book.setAuthor(newAuthor);
        if (newYear != null) book.setYear(newYear);
        save(reg);
        return book;
    }

    // ---- Users ----
    public void registerStudent(Student s) throws LibraryException {
        lib.registerStudent(s);
    }

    public void hireStaff(int id, String name, String gender, int age, String phone,
        LocalDateTime hiredDate, String position, double salary) throws LibraryException {
        id = requireFreeUserId(id);
        name = Validator.name(name);
        gender = Validator.gender(gender);
        age = Validator.staffAge(age);
        phone = requireUniquePhone(phone);
        LocalDate hired = Validator.hiredDate(hiredDate == null ? null : hiredDate.toLocalDate());
        position = Validator.text("Position", position, 60);
        salary = Validator.salary(salary);

        lib.hireStaff(reg, id, name, gender, age, phone, hired, position, salary);
    }

    public void listStudents() {
        if (lib.getUsers().isEmpty()) {
            System.out.println("  No Users yet.");
            return;
        }
        lib.listStudents();
    }

    public void listStaff() {
        if (lib.getUsers().isEmpty()) {
            System.out.println("  No Users yet.");
            return;
        }
        lib.listStaff();
    }

    // ---- Loans ----
    public LoanTransaction lendBook(int bookId, int borrowerId, int staffId) throws LibraryException {
        Book book = requireBook(bookId);
        User borrower = requireUser(borrowerId);
        Staff lender = requireStaff(staffId);

        if (!book.getStatusBool())
            throw new LibraryException("\"" + book.getTitle() + "\" is already borrowed.");

        int active = countActiveLoans(borrower);
        if (active >= borrower.getMaxBooks())
            throw new LibraryException(borrower.getName() + " already has " + active
                    + " book(s) borrowed (limit is " + borrower.getMaxBooks() + ").");

        if (hasOverdueLoan(borrower))
            throw new LibraryException(borrower.getName() + " has an overdue book and must return it first.");

        lib.lendBook(book, borrower, lender);
        LoanTransaction loan = findActiveLoan(bookId);
        if (loan == null)
            throw new LibraryException("The loan could not be created. Please try again.");
        save(reg);
        return loan;
    }

    public LoanTransaction returnBook(int bookId) throws LibraryException {
        Book book = requireBook(bookId);
        LoanTransaction loan = findActiveLoan(bookId);
        if (loan == null)
            throw new LibraryException("\"" + book.getTitle() + "\" is not currently borrowed.");

        lib.returnBook(bookId);
        save(reg);
        return loan;
    }

    /** Days past the due date (0 if on time). Uses today's date if not yet returned. */
    public long daysLate(LoanTransaction t) {
        LocalDate end = t.isReturned() ? t.getDateReturned() : LocalDate.now();
        return Math.max(0, ChronoUnit.DAYS.between(t.getDateDue(), end));
    }

    // ---- Private Helpers ----
    private LoanTransaction findActiveLoan(int bookId) {
        for (LoanTransaction t : lib.getLoans())
            if (!t.isReturned() && t.getBookLoan().getId() == bookId) return t;
        return null;
    }

    private int countActiveLoans(User u) {
        int count = 0;
        for (LoanTransaction t : lib.getLoans())
            if (!t.isReturned() && t.getBorrower().getId() == u.getId()) count++;
        return count;
    }

    private boolean hasOverdueLoan(User u) {
        for (LoanTransaction t : lib.getLoans())
            if (t.getBorrower().getId() == u.getId() && t.isOverdue()) return true;
        return false;
    }

    private int requireFreeUserId(int id) throws LibraryException {
        Validator.positiveId("User ID", id);
        if (lib.findUser(id) != null && reg.findStudent(id) != null)
            throw new LibraryException("A user with ID " + id + " already exists.");
        return id;
    }

    private String requireUniquePhone(String raw) throws LibraryException {
        String phone = Validator.phone(raw);
        for (User u : lib.getUsers())
            if (phone.equals(u.getPhone()))
                throw new LibraryException("Phone " + phone + " is already registered to " + u.getName() + ".");
        return phone;
    }
}
