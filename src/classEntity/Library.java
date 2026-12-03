package classEntity;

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
    private int nextUserId = 1;    
    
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

    public String getLocation() {
        return location;
    }

    public String getContactNumber() {
        return contactNumber;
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

    public int getNextBookId() {
        return nextBookId;
    }

    public int getNextLoanTransactionId() {
        return nextLoanTransactionId;
    }
    

    public void setNextLoanTransactionId(int nextLoanTransactionId) {
        this.nextLoanTransactionId = nextLoanTransactionId;
    }

    public int getNextUserId() {
        return nextUserId;
    }

    public int setNextBookId(int nextBookId) {
        return this.nextBookId = nextBookId;
    }

    public void setNextUserId(int nextUserId) {
        this.nextUserId = nextUserId;
    }

    public List<Book> getBooks() { return Collections.unmodifiableList(books); }
    public List<User> getUsers() { return Collections.unmodifiableList(users); }
    public List<LoanTransaction> getLoans() { return Collections.unmodifiableList(transactions); }
}

