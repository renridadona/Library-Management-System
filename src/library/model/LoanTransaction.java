package library.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class LoanTransaction {
    private final int id;
    private Book bookLoan;
    private User borrower;
    private Staff assignedLender;
    private LocalDate dateLoaned;
    private LocalDate dateDue;
    private LocalDate dateReturned;

    public LoanTransaction() {
        this.id = 0;
        this.bookLoan = null;
        this.borrower = null;
        this.assignedLender = null;
        this.dateLoaned = null;
        this.dateDue = null;
        this.dateReturned = null;
    }

    public LoanTransaction(int id, Book bookloan, User borrower, Staff assignedLender) {
            this.id = id;
            this.bookLoan = bookloan;
            this.borrower = borrower;
            this.assignedLender = assignedLender;
            this.dateLoaned = LocalDate.now();
            this.dateDue = LocalDate.now().plusDays(borrower.getLoanPeriod());
            this.dateReturned = null;
    }

    // used for loading from file
    public LoanTransaction(int id, Book bookloan, User borrower, Staff assignedLender, LocalDate dateLoaned, LocalDate dateDue, LocalDate dateReturned) {
        this.id = id;
        this.bookLoan = bookloan;
        this.borrower = borrower;
        this.assignedLender = assignedLender;
        this.dateLoaned = dateLoaned;
        this.dateDue = dateDue;
        this.dateReturned = dateReturned;
    }

    public int getId() {
        return id;
    }

    public Book getBookLoan() {
        return bookLoan;
    }

    public void setBookLoan(Book bookLoan) {
        this.bookLoan = bookLoan;
    }

    public User getBorrower() {
        return borrower;
    }

    public void setBorrower(User borrower) {
        this.borrower = borrower;
    }

    public Staff getAssignedLender() {
        return assignedLender;
    }

    public void setAssignedLender(Staff assignedLender) {
        this.assignedLender = assignedLender;
    }

    public LocalDate getDateLoaned() {
        return dateLoaned;
    }

    public void setDateLoaned(LocalDate dateLoaned) {
        this.dateLoaned = dateLoaned;
    }

    public LocalDate getDateDue() {
        return dateDue;
    }

    public void setDateDue(LocalDate dateDue) {
        this.dateDue = dateDue;
    }

    public LocalDate getDateReturned() {
        return dateReturned;
    }

    public void setDateReturned(LocalDate dateReturned) {
        this.dateReturned = dateReturned;
    }

    public boolean isReturned() {
        return dateReturned != null;
    }

    public boolean isOverdue() {
        return !isReturned() && LocalDate.now().isAfter(dateDue);
    }

    public String getStatus() {
        if (isReturned()) return "RETURNED";
        if (isOverdue()) return "OVERDUE";
        return "BORROWED";
    }

    /** Days past the due date (0 if on time). Uses today's date if not yet returned. */
    public long getDaysLate() {
        LocalDate end = isReturned() ? dateReturned : LocalDate.now();
        return Math.max(0, ChronoUnit.DAYS.between((dateDue), end));
    }

    @Override
    public String toString() {
        return getId() + " | " + getBookLoan().getTitle() + " | " + getBorrower().getName() + " | " + getAssignedLender().getName() + " | " + getDateLoaned() + " | " + getDateDue() + " | " + getDateReturned();
    }
}
