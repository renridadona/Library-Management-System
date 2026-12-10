package library.service;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import library.exception.LibraryException;
import library.model.Book;
import library.model.LoanTransaction;
import library.model.Staff;
import library.model.Student;
import library.model.User;
import library.repository.LibraryRepository;
import library.ui.MainMenu;
import library.util.Validator;

public class LibraryService{

    private final LibraryRepository libRepo;
    private StudentRegistryService regService;

    public LibraryService() {
        libRepo = null;
        regService = null;
    }

    public LibraryService(int id, String name, String location, String contactNumber, int yearEst) {
        libRepo = new LibraryRepository(id, name, location, contactNumber, yearEst);
    }

    public void setRegistry(StudentRegistryService regService) {
        this.regService = regService;
    }

    public String getName() {
        return libRepo.getName();
    }

    public int getNextUserId() {
        return libRepo.getNextUserId();
    }

    /** Start the console menu. */
    public void run() { new MainMenu(this, regService).run(); }

    public void load() throws LibraryException {
        try {
            libRepo.load(this, regService);
        } catch (IOException e) {
            throw new LibraryException("Could not read the data files: " + e.getMessage(), e);
        }
    }

    // ----- Saves -----

    public void save() throws LibraryException {
        try {
            libRepo.save(this, regService);
        } catch (IOException e) {
            throw new LibraryException("Could not save to disk: " + e.getMessage(), e);
        }
    }

    public void saveBooks() throws LibraryException {
        try {
            libRepo.saveBooks(this);
        } catch (IOException e) {
            throw new LibraryException("Could not save books to disk: " + e.getMessage(), e);
        }
    }

    public void saveUsers() throws LibraryException {
        try {
            libRepo.saveUsers(this);
        } catch (IOException e) {
            throw new LibraryException("Could not save users to disk: " + e.getMessage(), e);
        }
    }

    public void saveLoans() throws LibraryException {
        try {
            libRepo.saveLoans(this);
        } catch (IOException e) {
            throw new LibraryException("Could not save loans to disk: " + e.getMessage(), e);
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

    public Book findBook(int id) {
        return libRepo.findBook(id);
    }

    public User findUser(int id) {
        return libRepo.findUser(id);
    }

    public Staff findStaff(int id) {
        return libRepo.findStaff(id);
    }

    // ----- Books -----

    public boolean searchBooks(String keyword) throws LibraryException {
        String k = Validator.required("Keyword", keyword).toLowerCase();
        
        return libRepo.searchBooks(k);
    }

    // Used for user input
    public Book addBook(String title, String author, int year) throws LibraryException {
        int id = libRepo.getNextBookId();
        title = Validator.text("Title", title, 250);
        author = Validator.text("Author", author, 60);
        year = Validator.bookYear(year);

        Book book = libRepo.addBook(id, title, author, year, true);

        if (book == null)
            throw new LibraryException("A book with ID " + (id) + " already exists.");
        saveBooks();
        return book;
    }

    // Used when repopulating the objects from the file
    public Book addBook(int id, String title, String author, int year, boolean status) throws LibraryException {
        id = findBook(id) == null ? id : 0;
        title = Validator.text("Title", title, 250);
        author = Validator.text("Author", author, 60);
        year = Validator.bookYear(year);

        Book book;

        if (id != 0) {
            book = libRepo.addBook(id, title, author, year, status);
        } else {
            throw new LibraryException("A book with ID " + (id) + " already exists.");
        }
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
        saveBooks();
        return book;
    }

    // ---- Users ----

    public boolean registerStudent(Student s) throws LibraryException{
        // avoids a raw exception error message if there's no object found
        if (s == null) {
            throw new LibraryException("No Student with this ID is in the registry.");
        }
        // if found - checks if it can be registered
        if (!libRepo.registerStudent(s)) {
            // if not - checks if it's still active
            if (!s.isActive()) {
                // throws exception message if student is found but it's been soft deleted
                throw new LibraryException("No Student with ID " + s.getId() + " is in the registry.");
            }
            // thows when the student is already registered in the library
            throw new LibraryException("This student " + s.getName() + " is already registered in the library.");
        }
            
        saveUsers();
        return true;
    }

    // Used for user input
    public boolean hireStaff(String name, String gender, int age, String phone,
        LocalDate hiredDate, String position, double salary) throws LibraryException {
        int id = libRepo.getNextUserId();
        name = Validator.name(name);
        gender = Validator.gender(gender);
        age = Validator.staffAge(age);
        phone = requireUniquePhone(phone);
        LocalDate hired = Validator.hiredDate(hiredDate == null ? null : hiredDate);
        position = Validator.text("Position", position, 60);
        salary = Validator.salary(salary);

        if (!libRepo.hireStaff(regService, id, name, gender, age, phone, hired, position, salary, true)) {
            throw new LibraryException("Unable to create Staff: " + name);
        }
        saveUsers();
        return true;
    }

    // Used by FileManager
    public boolean hireStaff(int id, String name, String gender, int age, String phone,
        LocalDate hiredDate, String position, double salary, boolean active) throws LibraryException {
        id = (findUser(id) == null || regService.findStudent(id) == null) ? id : 0;
        name = Validator.name(name);
        gender = Validator.gender(gender);
        age = Validator.staffAge(age);
        phone = requireUniquePhone(phone);
        LocalDate hired = Validator.hiredDate(hiredDate == null ? null : hiredDate);
        position = Validator.text("Position", position, 60);
        salary = Validator.salary(salary);

        if (id != 0) {
            if (!libRepo.hireStaff(regService, id, name, gender, age, phone, hired, position, salary, active)) return false;
        } else {
            throw new LibraryException("Unable to create Staff: " + name);
        }
        return true;
    }

    public boolean removeUser(int id) throws LibraryException{
        // refuse if user has loans not yet returned any books
        for (LoanTransaction t : libRepo.getLoans())
            if (t.getBorrower().getId() == id && !t.isReturned()) {
                throw new LibraryException("Cannot remove user. User still have loan(s).");
            };

        if (!libRepo.removeUser(id)) {
            throw new LibraryException("No user with ID " + id + " to remove");
        }
        saveUsers();
        return true;
    }

    // ---- Show lists ----

    public void listBooks() {
        if (libRepo.getBooks().isEmpty()) {
            System.out.println("  No books yet.");
            return;
        }
        libRepo.listBooks();
    }

    public void listStudents() {
        if (libRepo.getUsers().isEmpty()) {
            System.out.println("  No Users yet.");
            return;
        }
        libRepo.listStudents();
    }

    public void listStaff() {
        if (libRepo.getUsers().isEmpty()) {
            System.out.println("  No Users yet.");
            return;
        }
        libRepo.listStaff();
    }

    public void listLoans() {
        checkLoanList();
        libRepo.listLoans();
    }

    public void listPendingLoans() {
        checkLoanList();
        libRepo.listPendingLoans();
    }

    public void listOverDueLoans() {
        checkLoanList();
        libRepo.listOverDueLoans();
    }

    // ---- Loans ----

    public LoanTransaction lendBook(int bookId, int borrowerId, int staffId, double rate) throws LibraryException {
        Book book = requireBook(bookId);
        User borrower = requireUser(borrowerId);
        Staff lender = requireStaff(staffId);
        rate = Validator.positiveValue("Fee's Rate", rate);

        // if book is currently borrowed
        if (!book.getStatusBool())
            throw new LibraryException("\"" + book.getTitle() + "\" is already borrowed.");

        // if user has borrowed more than the allowed amount
        int active = libRepo.countActiveLoans(borrower);
        if (active >= borrower.getMaxBooks())
            throw new LibraryException(borrower.getName() + " already has " + active
                    + " book(s) borrowed (limit is " + borrower.getMaxBooks() + ").");

        // no more loans if there's an overdue loan
        if (libRepo.hasOverdueLoan(borrower))
            throw new LibraryException(borrower.getName() + " has an overdue book and must return it first.");

        LoanTransaction loan = libRepo.lendBook(book, borrower, lender, rate);
        
        // if object successfully been created
        if (loan == null)
            throw new LibraryException("The loan could not be created. Please try again.");
        
        saveLoans();
        saveBooks();
        return loan;
    }

    // Used by FileManager
    public boolean addLoans(int id, Book bookLoan, User borrower, Staff assignedLender, LocalDate dateLoaned, LocalDate dateDue, LocalDate dateReturned, double rate) {
        return libRepo.addLoans(id, bookLoan, borrower, assignedLender, dateLoaned, dateDue, dateReturned, rate);
    }

    // TODO: add another lendBook validate that utilize the Due Date override

    public LoanTransaction recieveBook(int bookId) throws LibraryException {
        Book book = requireBook(bookId);
        LoanTransaction loan = libRepo.findActiveLoan(bookId);
        if (loan == null) 
            throw new LibraryException("\"" + book.getTitle() + "\" is not currently borrowed.");

        libRepo.returnBook(bookId);

        saveLoans();
        saveBooks();
        return loan;
    }

    public boolean hasStaff() {
        for (User u : getUsers()) 
            if (u instanceof Staff) return true;
        return false;
    }

    public boolean incrementUserId(Student s) {
        if (s.getId() >= libRepo.getNextUserId()) {
            libRepo.setNextUserId(s.getId() + 1);
            return true;
        }
        return false;
    }

    public List<Book> getBooks() { return Collections.unmodifiableList(libRepo.getBooks()); }
    public List<User> getUsers() { return Collections.unmodifiableList(libRepo.getUsers()); }
    public List<LoanTransaction> getLoans() { return Collections.unmodifiableList(libRepo.getLoans()); }

    // ---- Private Helpers ----
    private boolean checkLoanList() {
        if (libRepo.getLoans().isEmpty()) {
            System.out.println("  No Loans yet.");
            return false;
        }
        return true;
    }

    private String requireUniquePhone(String raw) throws LibraryException {
        String phone = Validator.phone(raw);
        for (User u : getUsers())
            if (phone.equals(u.getPhone()) && !u.isActive())
                throw new LibraryException("Phone " + phone + " is already registered to " + u.getName() + ".");
        return phone;
    }

}
