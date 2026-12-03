package dataAccess;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import classEntity.Book;
import classEntity.Library;
import classEntity.LoanTransaction;
import classEntity.Staff;
import classEntity.Student;
import classEntity.StudentRegistry;
import classEntity.User;
import classManager.FileManager;
import classManager.LibraryException;
import classManager.TablePrinter;

public class LibraryDAL {
   
    private final Library library;

    private String[] bookHeaders = {"ID", "Title", "Author", "Year", "Status"};

    private List<String[]> rows = new ArrayList<>();
    
    public LibraryDAL() {
        library = null;
    }
    
    public LibraryDAL(int id, String name, String location, String contactNumber, int yearEst) {
        library = new Library(id, name, location, contactNumber, yearEst);
    }

    // Data access
    // find an object and return it from the id
    public Book findBook(int id) {
        for (Book b : library.getBooks()) if (b.getId() == id) return b;
        return null;
    }


    public User findUser(int id) {
        for (User u : library.getUsers()) if (u.getId() == id) return u;
        return null; 
    }

    public Staff findStaff(int id) {
        User u = findUser(id);
        return (u instanceof Staff s) ? s : null;
    }

    // search book by author or title
    public boolean searchBooks(String title) throws LibraryException {
        System.out.println("\n======Search result======");
        for (Book b : library.getBooks()) {
            if (b.getTitle().toLowerCase().contains(title) || b.getAuthor().toLowerCase().contains(title)) {
                rows.add(new String[] {
                    String.valueOf(b.getId()),
                    b.getTitle(),
                    b.getAuthor(),
                    String.valueOf(b.getYear()),
                    b.getStatus()
                });
            }
        }
        if (rows.isEmpty()) {
            return false;
        }
        TablePrinter.print(bookHeaders, rows);
        rows.clear();
        return true;
    }

     // shows every book in the list
    public void listBooks() {
        System.out.println("\n======Listed Books======");
        
        for (Book b : library.getBooks()) {
            rows.add(new String[] {
                String.valueOf(b.getId()),
                b.getTitle(),
                b.getAuthor(),
                String.valueOf(b.getYear()),
                b.getStatus()
            });
        }
        if (rows.isEmpty()) {
            return;
        }
        TablePrinter.print(bookHeaders, rows);
        rows.clear();
    }

    public void listStaff() {
        String[] headers = {"ID", "Name", "Gender", "Age", "Phone Number", "Hired Date", "Position", "Salary"};
        System.out.println("\n======Hired Staff======");
        
        for (User u : library.getUsers()) {
            if (u instanceof Staff s) {
                rows.add(new String[] {
                    String.valueOf(s.getId()),
                    s.getName(),
                    s.getGender(),
                    String.valueOf(s.getAge()),
                    s.getPhone(),
                    String.valueOf(s.getHiredDate()),
                    s.getPosition(),
                    "$" + String.valueOf(s.getSalary())
                });
            }
        }
        if (rows.isEmpty()){
            return;
        }
        TablePrinter.print(headers, rows);
        rows.clear();
    }

    public void listStudents() {
        String[] headers = {"ID", "Name", "Gender", "Age", "Phone Number", "Course", "Year"};
        System.out.println("\n======Registered Students======");
        
        for (User u : library.getUsers()) {
            if (u instanceof Student s) {
                rows.add(new String[] {
                    String.valueOf(s.getId()),
                    s.getName(),
                    s.getGender(),
                    String.valueOf(s.getAge()),
                    s.getPhone(),
                    s.getCourse(),
                    String.valueOf(s.getYear())
                });
            }
        }
        if (rows.isEmpty()){
            return;
        }
        TablePrinter.print(headers, rows);
        rows.clear();
    }

    public void listLoans() {
        String[] headers = {"ID", "Book", "Borrower", "Lender", "Date Loaned", "Date Due", "Date Returned", "Status"};
        System.out.println("\n======Listed Loans======");
        
        for (LoanTransaction t : library.getLoans()) {
            rows.add(new String[] {
                String.valueOf(t.getId()),
                t.getBookLoan().getTitle(),
                t.getBorrower().getName(),
                t.getAssignedLender().getName(),
                String.valueOf(t.getDateLoaned()),
                String.valueOf(t.getDateDue()),
                String.valueOf(t.getDateReturned()),
                t.getStatus()
            });
        }
        if (rows.isEmpty()){
            return;
        }
        TablePrinter.print(headers, rows);
        rows.clear();
    }

    public void listPendingLoans() {
        String[] headers = {"ID", "Book", "Borrower", "Date Loaned", "Date Due", "Status", "Days Late"};
        System.out.println("\n======Pending Loans======");
        
        for (LoanTransaction t : library.getLoans()) {
            if (t.getDateReturned() == null) {
                    rows.add(new String[] {
                    String.valueOf(t.getId()),
                    t.getBookLoan().getTitle(),
                    t.getBorrower().getName(),
                    String.valueOf(t.getDateLoaned()),
                    String.valueOf(t.getDateDue()),
                    t.getStatus(),
                    String.valueOf(t.getDaysLate())
                });
            }
        } 
        if (rows.isEmpty()){
            return;
        }
        TablePrinter.print(headers, rows);
        rows.clear();
    }

    public void listOverDueLoans() {
        String[] headers = {"ID", "Book", "Borrower", "Date Loaned", "Date Due", "Days Late"};
        System.out.println("\n======OverDue Loans======");
        
        for (LoanTransaction t : library.getLoans()) {
            if (t.isOverdue()) {
                    rows.add(new String[] {
                    String.valueOf(t.getId()),
                    t.getBookLoan().getTitle(),
                    t.getBorrower().getName(),
                    String.valueOf(t.getDateLoaned()),
                    String.valueOf(t.getDateDue()),
                    String.valueOf(t.getDaysLate())
                });
            }
        } 
        if (rows.isEmpty()){
            return;
        }
        TablePrinter.print(headers, rows);
        rows.clear();
    }

    // method lend book
    public LoanTransaction lendBook(Book bookloan, User borrower, Staff assignedLender) {
        if (bookloan.getStatusBool() == false){
            return null;
        }
        LoanTransaction t = new LoanTransaction(library.getNextLoanTransactionId(), bookloan, borrower, assignedLender);
        addLoans(t);
        bookloan.setStatus(false);
        return t;
    }

    // lend book (overrides the default users' due date)
    public void lendBook(Book bookloan, User borrower, Staff assignedLender, LocalDate DateDue) {
        if (bookloan.getStatusBool() == false){
            return;
        }
        addLoans(new LoanTransaction(library.getNextLoanTransactionId(), bookloan, borrower, assignedLender, LocalDate.now(), DateDue));
        bookloan.setStatus(false);
    }

    // return the book
    public boolean returnBook(int id) throws LibraryException {
        for (LoanTransaction t : library.getLoans()) 
            if (t.getBookLoan().getId() == id && t.getDateReturned() == null) {
                t.setDateReturned(LocalDate.now());
                t.getBookLoan().setStatus(true);
                return true;
            }
        return false;
    }

    // add new library.getBooks() into the library
    public boolean addBook(Book b) {
        if (findBook(b.getId()) != null) return false;
        library.getBooks().add(b);
        library.setCapacity(library.getCapacity() + 1);
        if (b.getId() >= library.getNextBookId()) 
            library.setNextBookId(b.getId() + 1);
        return true;
    }

    // Business logic
    public void addUser(User s) {
        library.getUsers().add(s);
        if (s.getId() >= library.getNextUserId())
            library.setNextUserId(s.getId() + 1);
    }

    // add staff into the list (composition)
    public boolean hireStaff(StudentRegistryDAL reg, int id, String name, String gender, int age, String phone, LocalDate hiredDate, String position, double salary) {
        User s = new Staff(id, name, gender, age, phone, hiredDate, position, salary);
        if (findUser(s.getId()) != null | reg.findStudent(id) != null) return false; // Because they will be in the same list, this just makes it easier to manage
        addUser(s);
        return true;
    }

    // add users into the list (aggregation)
    public boolean registerStudent(Student s) {
        if (findUser(s.getId()) != null) return false;
        addUser(s);
        return true;
    }

    // create the transaction
    public void addLoans(LoanTransaction t) {
        library.getLoans().add(t);
        if (t.getId() >= library.getNextLoanTransactionId()) 
            library.setNextLoanTransactionId(t.getId() + 1);
    }

    public boolean removeUser(int id) {
        // refuse if user has loans not yet returned
        for (LoanTransaction t : library.getLoans())
            if (t.getBorrower().getId() == id && !t.isReturned()) return false;
        return library.getUsers().removeIf(u -> u.getId() == id);
    }

    public boolean hasStaff() {
        for (User u : library.getUsers()) 
            if (u instanceof Staff) return true;
        return false;
    }

    public void load(StudentRegistry reg) throws IOException { FileManager.load(library, reg); }
    public void save(StudentRegistry reg) throws IOException { FileManager.save(library, reg); }
}

