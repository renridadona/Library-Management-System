package businessLogic;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;

import classEntity.Book;
import classEntity.Library;
import classEntity.LoanTransaction;
import classEntity.Staff;
import classEntity.User;
import classManager.LibraryException;
import classManager.MainMenu;
import classManager.Validator;

public class LibraryBLL extends Library{

    private final StudentRegistryBLL reg;

    public LibraryBLL() {
        super();
        reg = null;
    }

    public LibraryBLL(int id, String name, String location, String contactNumber, int yearEst, StudentRegistryBLL reg) {
        super(id, name, location, contactNumber, yearEst);
        this.reg = reg;
    }
    // =====================================================================
    //  Business logic with validation (used by the menu)
    //  Every rule failure throws a LibraryException with a readable message.
    // =====================================================================

    /** Start the console menu. */
    public void run() { new MainMenu(this, reg).run(); }

    public void load() throws LibraryException {
        try {
            super.load(reg);
        } catch (IOException e) {
            throw new LibraryException("Could not read the data files: " + e.getMessage(), e);
        }
    }

    public void save() throws LibraryException {
        try {
            super.save(reg);
        } catch (IOException e) {
            throw new LibraryException("Could not save to disk: " + e.getMessage(), e);
        }
    }

    // ---- Lookups ----
    public Book requireBook(int id) throws LibraryException {
        Book b = findBook(id);
        if (b == null) throw new LibraryException("No book found with ID " + id + ".");
        return b;
    }

    public User requireUser(int id) throws LibraryException {
        User u = findUser(id);
        if (u == null) throw new LibraryException("No user found with ID " + id + ".");
        return u;
    }

    public Staff requireStaff(int id) throws LibraryException {
        User u = requireUser(id);
        Staff s = findStaff(id);
        if (s == null)
            throw new LibraryException(u.getName() + " (ID " + id + ") is not a staff member and cannot lend books.");
        return s;
    }

    @Override 
    public boolean searchBooks(String keyword) throws LibraryException {
        String k = Validator.required("Keyword", keyword).toLowerCase();
        
        return super.searchBooks(k);
    }

    public Book addBook(String title, String author, int year) throws LibraryException {
        title = Validator.text("Title", title, 100);
        author = Validator.text("Author", author, 60);
        year = Validator.bookYear(year);

        Book book = new Book(getNextBookId(), title, author, year, true);
        if (!addBook(book))
            throw new LibraryException("A book with ID " + book.getId() + " already exists.");
        save();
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
        save();
        return book;
    }

    // ---- Users ----
    // Since register student accepts an object, there's no point of putting it in the logic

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

        if (!super.hireStaff(reg, id, name, gender, age, phone, hired, position, salary)) {
            throw new LibraryException("Unable to create Staff: " + name);
        }
    }

    // ---- Show lists ----
    @Override 
    public void listBooks() {
        if (getBooks().isEmpty()) {
            System.out.println("  No books yet.");
            return;
        }
        super.listBooks();
    }

    @Override 
    public void listStudents() {
        if (getUsers().isEmpty()) {
            System.out.println("  No Users yet.");
            return;
        }
        super.listStudents();
    }

    @Override 
    public void listStaff() {
        if (getUsers().isEmpty()) {
            System.out.println("  No Users yet.");
            return;
        }
        super.listStaff();
    }

    @Override
    public void listLoans() {
        checkLoanList();
        super.listLoans();
    }

    @Override
    public void listPendingLoans() {
        checkLoanList();
        super.listPendingLoans();
    }

    @Override
    public void listOverDueLoans() {
        checkLoanList();
        super.listOverDueLoans();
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

        LoanTransaction loan = super.lendBook(book, borrower, lender);
        loan = findActiveLoan(bookId);
        if (loan == null)
            throw new LibraryException("The loan could not be created. Please try again.");
        save();

        return loan;
    }

    // Todo: add another lendBook validate that utilize the Due Date override

    public LoanTransaction recieveBook(int bookId) throws LibraryException {
        Book book = requireBook(bookId);
        LoanTransaction loan = findActiveLoan(bookId);
        if (loan == null) 
            throw new LibraryException("\"" + book.getTitle() + "\" is not currently borrowed.");

        super.returnBook(bookId);
        save();
        return loan;
    }

    // ---- Private Helpers ----
    private boolean checkLoanList() {
        if (getLoans().isEmpty()) {
            System.out.println("  No Loans yet.");
            return false;
        }
        return true;
    }

    private LoanTransaction findActiveLoan(int bookId) {
        for (LoanTransaction t : getLoans())
            if (!t.isReturned() && t.getBookLoan().getId() == bookId) return t;
        return null;
    }

    private int countActiveLoans(User u) {
        int count = 0;
        for (LoanTransaction t : getLoans())
            if (!t.isReturned() && t.getBorrower().getId() == u.getId()) count++;
        return count;
    }

    private boolean hasOverdueLoan(User u) {
        for (LoanTransaction t : getLoans())
            if (t.getBorrower().getId() == u.getId() && t.isOverdue()) return true;
        return false;
    }

    private int requireFreeUserId(int id) throws LibraryException {
        Validator.positiveId("User ID", id);
        if (findUser(id) != null && reg.findStudent(id) != null)
            throw new LibraryException("A user with ID " + id + " already exists.");
        return id;
    }

    private String requireUniquePhone(String raw) throws LibraryException {
        String phone = Validator.phone(raw);
        for (User u : getUsers())
            if (phone.equals(u.getPhone()))
                throw new LibraryException("Phone " + phone + " is already registered to " + u.getName() + ".");
        return phone;
    }
}
