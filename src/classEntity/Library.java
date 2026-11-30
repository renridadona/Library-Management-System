package classEntity;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
public class Library {
    private final int id;
    private String name;
    private String location;
    private String contactNumber;
    private int capacity;
    private int yearEst;
    private final List<Book> books = new ArrayList<>();
    private final List<LoanTransaction> transactions = new ArrayList<>();
    private final List<User> users = new ArrayList<>();

    private int nextBookId = 1;
    private int nextLoanTransactionId = 1;
    
    public Library() {
        this.id = 0;
        this.name = "Unknown";
        this.location = "Unknown";
        this.contactNumber = "N/A";
        this.capacity = 0;
        this.yearEst = 0;
    }
    
    public Library(int id, String name, String location, String contactNumber, int yearEst) {
        this.id = id;
        this.name = name;
        this.location = location;
        this.contactNumber = contactNumber;
        this.capacity = 0;
        this.yearEst = yearEst;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getContactNumber() {
        return contactNumber;
    }

    public void setContactNumber(String contactNumber) {
        this.contactNumber = contactNumber;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public int getYearEst() {
        return yearEst;
    }

    public void setYearEst(int yearEst) {
        this.yearEst = yearEst;
    }

    public int getNextBookId() {
        return nextBookId;
    }

    public int getNextLoanTransactionId() {
        return nextLoanTransactionId;
    }

    public Book findBook(int id) {
        for (Book b : books) if (b.getId() == id) return b;
        return null;
    }

    public User findUser(int id) {
        for (User u : users) if (u.getId() == id) return u;
        return null; 
    }

    public Staff findStaff(int id) {
        User u = findUser(id);
        return (u instanceof Staff s) ? s : null;
    }

    public void lendBook(Book bookloan, User borrower, Staff assignedLender) {
         lendBook(bookloan, borrower, assignedLender,
                 LocalDate.now(), LocalDate.now().plusDays(borrower.getLoanPeriod()));
    }

    public void lendBook(Book bookloan, User borrower, Staff assignedLender,
                     LocalDate dateLoaned, LocalDate dateDue) {
        if (bookloan.getStatusBool() == false){
            return;
    }
        addLoans(new LoanTransaction(nextLoanTransactionId, bookloan, borrower, assignedLender,
                 dateLoaned, dateDue));
        bookloan.setStatus(false);
    }
    public void returnBook(int id) {
        for (LoanTransaction t : transactions) 
            if (t.getBookLoan().getId() == id && t.getDateReturned() == null) {
                t.setDateReturned(LocalDate.now());
                t.getBookLoan().setStatus(true);
            }
    }

    public boolean addBooks(Book b) {
        if (findBook(b.getId()) != null) return false;
        books.add(b);
        capacity++;
        if (b.getId() >= nextBookId) 
            nextBookId = b.getId() + 1;
        return true;
    }

    public boolean addUser(User u) {
        if (findUser(u.getId()) != null) return false;
        users.add(u);
        return true;
    }

    public void addLoans(LoanTransaction t) {
        transactions.add(t);
        if (t.getId() >= nextLoanTransactionId) 
            nextLoanTransactionId = t.getId() + 1;
    }

    public List<Book> getBooks() { return Collections.unmodifiableList(books); }
    public List<User> getUsers() { return Collections.unmodifiableList(users); }
    public List<LoanTransaction> getLoans() { return Collections.unmodifiableList(transactions); }

    public void load() throws IOException { FileManager.load(this); }
    public void save() throws IOException { FileManager.save(this); }


     // =====================================================================
    //  Business logic with validation (used by the menu)
    //  Every rule failure throws a LibraryException with a readable message.
    // =====================================================================

    /** Start the console menu. */
    public void run() { new MainMenu(this).run(); }

    public void loadData() throws LibraryException {
        try {
            load();
        } catch (IOException e) {
            throw new LibraryException("Could not read the data files: " + e.getMessage(), e);
        }
    }

    public void saveData() throws LibraryException {
        try {
            save();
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

    public List<Book> searchBooks(String keyword) throws LibraryException {
        String k = Validator.required("Keyword", keyword).toLowerCase();
        List<Book> result = new ArrayList<>();
        for (Book b : books)
            if (b.getTitle().toLowerCase().contains(k) || b.getAuthor().toLowerCase().contains(k))
                result.add(b);
        return result;
    }

    // ---- Books ----
    public void listBooks() {
        if (books.isEmpty()) {
            System.out.println("  No books yet.");
            return;
        }
        System.out.printf("%-5s %-30s %-22s %-6s %s%n", "ID", "Title", "Author", "Year", "Status");
        System.out.println("-".repeat(78));
        for (Book b : books)
            System.out.printf("%-5d %-30s %-22s %-6d %s%n",
                    b.getId(), cut(b.getTitle(), 30), cut(b.getAuthor(), 22), b.getYear(), b.getStatus());
    }

    public Book addBook(String title, String author, int year) throws LibraryException {
        title = Validator.text("Title", title, 100);
        author = Validator.text("Author", author, 60);
        year = Validator.bookYear(year);

        Book book = new Book(nextBookId, title, author, year, true);
        if (!addBooks(book))
            throw new LibraryException("A book with ID " + book.getId() + " already exists.");
        saveData();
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
        saveData();
        return book;
    }

    // ---- Users ----
    public Student registerStudent(int id, String name, String gender, int age, String phone,
                                   String course, int year) throws LibraryException {
        id = requireFreeUserId(id);
        name = Validator.name(name);
        gender = Validator.gender(gender);
        age = Validator.studentAge(age);
        phone = requireUniquePhone(phone);
        course = Validator.text("Course", course, 60);
        year = Validator.studentYear(year);

        Student s = new Student(id, name, gender, age, phone, course, year);
        addUserOrFail(s);
        return s;
    }

    public Staff hireStaff(int id, String name, String gender, int age, String phone,
        LocalDateTime hiredDate, String position, double salary) throws LibraryException {
        id = requireFreeUserId(id);
        name = Validator.name(name);
        gender = Validator.gender(gender);
        age = Validator.staffAge(age);
        phone = requireUniquePhone(phone);
        LocalDate hired = Validator.hiredDate(hiredDate == null ? null : hiredDate.toLocalDate());
        position = Validator.text("Position", position, 60);
        salary = Validator.salary(salary);

        Staff s = new Staff(id, name, gender, age, phone, hired, position, salary);
        addUserOrFail(s);
        return s;
    }

    public boolean hasStaff() {
        for (User u : users) if (u instanceof Staff) return true;
        return false;
    }

    // ---- Loans ----
    public LoanTransaction issueBook(int bookId, int borrowerId, int staffId) throws LibraryException {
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

        lendBook(book, borrower, lender);
        LoanTransaction loan = findActiveLoan(bookId);
        if (loan == null)
            throw new LibraryException("The loan could not be created. Please try again.");
        saveData();
        return loan;
    }

    public LoanTransaction receiveBook(int bookId) throws LibraryException {
        Book book = requireBook(bookId);
        LoanTransaction loan = findActiveLoan(bookId);
        if (loan == null)
            throw new LibraryException("\"" + book.getTitle() + "\" is not currently borrowed.");

        returnBook(bookId);
        saveData();
        return loan;
    }

    public List<LoanTransaction> getOverdueLoans() {
        List<LoanTransaction> result = new ArrayList<>();
        for (LoanTransaction t : transactions)
            if (isOverdue(t)) result.add(t);
        return result;
    }

    /** Days past the due date (0 if on time). Uses today's date if not yet returned. */
    public long daysLate(LoanTransaction t) {
        LocalDate end = t.isReturned() ? t.getDateReturned() : LocalDate.now();
        return Math.max(0, ChronoUnit.DAYS.between(t.getDateDue(), end));
    }

    public boolean isOverdue(LoanTransaction t) {
        return !t.isReturned() && LocalDate.now().isAfter(t.getDateDue());
    }

    // ---- Private helpers ----
    private static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "~";
    }

    private LoanTransaction findActiveLoan(int bookId) {
        for (LoanTransaction t : transactions)
            if (!t.isReturned() && t.getBookLoan().getId() == bookId) return t;
        return null;
    }

    private int countActiveLoans(User u) {
        int count = 0;
        for (LoanTransaction t : transactions)
            if (!t.isReturned() && t.getBorrower().getId() == u.getId()) count++;
        return count;
    }

    private boolean hasOverdueLoan(User u) {
        for (LoanTransaction t : transactions)
            if (t.getBorrower().getId() == u.getId() && isOverdue(t)) return true;
        return false;
    }

    /** Next free user ID (highest existing ID + 1). */
    public int getNextUserId() {
        int max = 0;
        for (User u : users) max = Math.max(max, u.getId());
        return max + 1;
    }

    private int requireFreeUserId(int id) throws LibraryException {
        Validator.positiveId("User ID", id);
        if (findUser(id) != null)
            throw new LibraryException("A user with ID " + id + " already exists.");
        return id;
    }

    private String requireUniquePhone(String raw) throws LibraryException {
        String phone = Validator.phone(raw);
        for (User u : users)
            if (phone.equals(u.getPhone()))
                throw new LibraryException("Phone " + phone + " is already registered to " + u.getName() + ".");
        return phone;
    }

    private void addUserOrFail(User u) throws LibraryException {
        if (!addUser(u))
            throw new LibraryException("A user with ID " + u.getId() + " already exists.");
        saveData();
    }
}

