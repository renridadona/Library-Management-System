package businessLogic;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import classEntity.Book;
import classEntity.LoanTransaction;
import classEntity.Staff;
import classEntity.Student;
import classEntity.User;
import classManager.LibraryException;
import classManager.MainMenu;
import classManager.Validator;
import dataAccess.LibraryDAL;

public class LibraryBLL{

    private final LibraryDAL libDAL;
    private StudentRegistryBLL reg;

    public LibraryBLL() {
        libDAL = null;
        reg = null;
    }

    public LibraryBLL(int id, String name, String location, String contactNumber, int yearEst) {
        libDAL = new LibraryDAL(id, name, location, contactNumber, yearEst);
    }

    public void setRegistry(StudentRegistryBLL reg) {
        this.reg = reg;
    }

    public String getName() {
        return libDAL.getName();
    }

    public int getNextUserId() {
        return libDAL.getNextUserId();
    }

    /** Start the console menu. */
    public void run() { new MainMenu(this, reg).run(); }

    public void load() throws LibraryException {
        try {
            libDAL.load(this, reg);
        } catch (IOException e) {
            throw new LibraryException("Could not read the data files: " + e.getMessage(), e);
        }
    }

    public void save() throws LibraryException {
        try {
            libDAL.save(this, reg);
        } catch (IOException e) {
            throw new LibraryException("Could not save to disk: " + e.getMessage(), e);
        }
    }

    // ---- Lookups ----
    public Book requireBook(int id) throws LibraryException {
        Book b = libDAL.findBook(id);
        if (b == null) throw new LibraryException("No book found with ID " + id + ".");
        return b;
    }

    public User requireUser(int id) throws LibraryException {
        User u = libDAL.findUser(id);
        if (u == null) throw new LibraryException("No user found with ID " + id + ".");
        return u;
    }

    public Staff requireStaff(int id) throws LibraryException {
        User u = requireUser(id);
        Staff s = libDAL.findStaff(id);
        if (s == null)
            throw new LibraryException(u.getName() + " (ID " + id + ") is not a staff member and cannot lend books.");
        return s;
    }



    public boolean searchBooks(String keyword) throws LibraryException {
        String k = Validator.required("Keyword", keyword).toLowerCase();
        
        return libDAL.searchBooks(k);
    }

    public Book addBook(String title, String author, int year) throws LibraryException {
        int id = libDAL.getNextBookId();
        title = Validator.text("Title", title, 250);
        author = Validator.text("Author", author, 60);
        year = Validator.bookYear(year);

        Book book = libDAL.addBook(id, title, author, year, true);

        if (book == null)
            throw new LibraryException("A book with ID " + id + " already exists.");
        save();
        return book;
    }

    // Used when repopulating the objects from the file
    public Book addBook(int id, String title, String author, int year, boolean status) throws LibraryException {
        id = requireBook(id) == null ? id : 0;
        title = Validator.text("Title", title, 250);
        author = Validator.text("Author", author, 60);
        year = Validator.bookYear(year);

        Book book;

        if (id != 0) 
            book = libDAL.addBook(id, title, author, year, status);
        else
            throw new LibraryException("A book with ID " + (id) + " already exists.");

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
    public boolean registerStudent(Student s) throws LibraryException{
        if (libDAL.registerStudent(s)) 
            throw new LibraryException("Unable to register Student: " + s.getName());
        return true;

    }

    public boolean hireStaff(int id, String name, String gender, int age, String phone,
        LocalDate hiredDate, String position, double salary) throws LibraryException {
        id = (requireFreeUserId(id) == 0) ? libDAL.getNextUserId() : id;
        name = Validator.name(name);
        gender = Validator.gender(gender);
        age = Validator.staffAge(age);
        phone = requireUniquePhone(phone);
        LocalDate hired = Validator.hiredDate(hiredDate == null ? null : hiredDate);
        position = Validator.text("Position", position, 60);
        salary = Validator.salary(salary);

        if (!libDAL.hireStaff(reg, id, name, gender, age, phone, hired, position, salary)) {
            throw new LibraryException("Unable to create Staff: " + name);
        }
        return true;
    }

    public boolean removeUser(int id) throws LibraryException{
        if (!libDAL.removeUser(id)) {
            throw new LibraryException("No user with ID " + id + " to remove");
        }
        return true;
    }

    // ---- Show lists ----
    public void listBooks() {
        if (libDAL.getBooks().isEmpty()) {
            System.out.println("  No books yet.");
            return;
        }
        libDAL.listBooks();
    }

    public void listStudents() {
        if (libDAL.getUsers().isEmpty()) {
            System.out.println("  No Users yet.");
            return;
        }
        libDAL.listStudents();
    }

    public void listStaff() {
        if (libDAL.getUsers().isEmpty()) {
            System.out.println("  No Users yet.");
            return;
        }
        libDAL.listStaff();
    }

    public void listLoans() {
        checkLoanList();
        libDAL.listLoans();
    }

    public void listPendingLoans() {
        checkLoanList();
        libDAL.listPendingLoans();
    }

    public void listOverDueLoans() {
        checkLoanList();
        libDAL.listOverDueLoans();
    }

    // ---- Loans ----
    public LoanTransaction lendBook(int bookId, int borrowerId, int staffId) throws LibraryException {
        Book book = requireBook(bookId);
        User borrower = requireUser(borrowerId);
        Staff lender = requireStaff(staffId);

        if (!book.getStatusBool())
            throw new LibraryException("\"" + book.getTitle() + "\" is already borrowed.");

        int active = libDAL.countActiveLoans(borrower);
        if (active >= borrower.getMaxBooks())
            throw new LibraryException(borrower.getName() + " already has " + active
                    + " book(s) borrowed (limit is " + borrower.getMaxBooks() + ").");

        if (libDAL.hasOverdueLoan(borrower))
            throw new LibraryException(borrower.getName() + " has an overdue book and must return it first.");

        LoanTransaction loan = libDAL.lendBook(book, borrower, lender);
        loan = libDAL.findActiveLoan(bookId);
        if (loan == null)
            throw new LibraryException("The loan could not be created. Please try again.");
        save();

        return loan;
    }

    public void addLoans(int id, Book bookLoan, User borrower, Staff assignedLender, LocalDate dateLoaned, LocalDate dateDue, LocalDate dateReturned) {
        libDAL.addLoans(id, bookLoan, borrower, assignedLender, dateLoaned, dateDue, dateReturned);
    }

    // Todo: add another lendBook validate that utilize the Due Date override

    public LoanTransaction recieveBook(int bookId) throws LibraryException {
        Book book = requireBook(bookId);
        LoanTransaction loan = libDAL.findActiveLoan(bookId);
        if (loan == null) 
            throw new LibraryException("\"" + book.getTitle() + "\" is not currently borrowed.");

        libDAL.returnBook(bookId);
        save();
        return loan;
    }

    public int requireFreeUserId(int id) throws LibraryException {
        Validator.positiveId("User ID", id);
        if (requireUser(id) != null && reg.requireStudent(id) != null)
            throw new LibraryException("A user with ID " + id + " already exists.");
        return id;
    }

    public boolean hasStaff() {
        for (User u : getUsers()) 
            if (u instanceof Staff) return true;
        return false;
    }

    public boolean incrementUserId(Student s) {
        if (s.getId() >= libDAL.getNextUserId()) {
            libDAL.setNextUserId(s.getId() + 1);
            return true;
        }
        return false;
    }

    public List<Book> getBooks() { return libDAL.getBooks(); }
    public List<User> getUsers() { return libDAL.getUsers(); }
    public List<LoanTransaction> getLoans() { return libDAL.getLoans(); }

    // ---- Private Helpers ----
    private boolean checkLoanList() {
        if (libDAL.getLoans().isEmpty()) {
            System.out.println("  No Loans yet.");
            return false;
        }
        return true;
    }

    private String requireUniquePhone(String raw) throws LibraryException {
        String phone = Validator.phone(raw);
        for (User u : getUsers())
            if (phone.equals(u.getPhone()))
                throw new LibraryException("Phone " + phone + " is already registered to " + u.getName() + ".");
        return phone;
    }

}
