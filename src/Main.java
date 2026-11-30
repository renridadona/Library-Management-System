// import java.time.LocalDate;

// import classEntity.Book;
import classEntity.Library;
// import classEntity.Student;
import classEntity.StudentRegistry;

public class Main {
    public static void main(String[] args) throws Exception {
        // Perminent storage testing - works btw
        StudentRegistry registry = new StudentRegistry("First Registry");
        Library bigL = new Library(1, "Big Boy Library", "PP", "0997342341", 2006);

        // bigL.hireStaff(1, "Son", "Male", 100, "0962833234", LocalDate.of(2025, 12, 1), "Librarian", 1300);
        // registry.enrol(new  Student(2, "Kon", "Female", 21, "09129981723", "IT", 2) );
        // bigL.registerStudent(registry.getStudents().getLast());

        // bigL.addBooks(new Book(bigL.getNextBookId(), "How to basic", "Author man", 2019, true));
        // bigL.addBooks(new Book(bigL.getNextBookId(), "How to basic 2", "Author man", 2021, true));

        // bigL.lendBook(bigL.findBook(1), bigL.findUser(2), bigL.findStaff(1));
        // bigL.lendBook(bigL.findBook(2), bigL.findUser(1), bigL.findStaff(1));

        // bigL.returnBook(2);

        bigL.load(registry);

        bigL.listBooks();
        bigL.listStaff();
        bigL.listStudents();
        bigL.listLoans();
        bigL.trackPendingLoans();

        // bigL.save(registry);
    }
}
