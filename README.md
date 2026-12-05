# Library Management System

A Java console application for managing a library's books, student registry, library users, staff, and book-loan transactions. The project separates domain entities, business services, console interaction, validation, and text-file persistence.

## Features

### Book management
- List all books.
- Search by title or author using partial, case-insensitive matching.
- Add books with automatically generated IDs.
- Update title, author, and publication year.
- Track book availability (`Available` / `Borrowed`).

### Student registry and library users
- Enrol students in a separate student registry.
- Register an enrolled student as a library user.
- List enrolled students and library-registered students.
- Register and list staff members.
- Remove students or library users, subject to loan restrictions.

### Loan management
- Lend an available book to a registered user through a staff member.
- Apply borrower-type loan periods and maximum active-loan limits.
- Prevent additional borrowing when a borrower has an overdue loan.
- Return books and retain loan history.
- List all, pending, and overdue loans.
- Calculate days late.

### Persistence
- Load data at startup and save on exit.
- Store books, registry students, library users, and loans in separate text files.
- Create the storage directory when saving.

## Current business rules in the source

| Rule | Current implementation |
|---|---|
| Book title | Required; maximum 100 characters |
| Book author | Required; maximum 60 characters |
| Publication year | 1000 through current year |
| Person name | Letters, spaces, dots, hyphens, apostrophes; maximum 60 characters |
| Gender | Male, Female, Other |
| Phone | 8–15 digits, optionally prefixed by `+` |
| Student age | 5–100 |
| Student study year | 1–6 |
| Staff age | 18–100 |
| Staff hire date | Required; cannot be in the future |
| Staff salary | Greater than zero |
| Student loan period / limit | 7 days / 3 active books |
| Staff loan period / limit | 14 days / 5 active books |
| Borrowing | Book must be available; borrower and lending staff must exist |
| Overdue restriction | Borrower with an overdue loan cannot borrow another book |
| User removal | Library user with an unreturned loan cannot be removed |


## Project structure

```text
Library-Management-System/
├── src/
│   ├── Main.java
│   ├── businessLogic/
│   │   ├── LibraryBLL.java
│   │   └── StudentRegistryBLL.java
│   ├── classEntity/
│   │   ├── Book.java
│   │   ├── Library.java
│   │   ├── LoanTransaction.java
│   │   ├── Staff.java
│   │   ├── Student.java
│   │   ├── StudentRegistry.java
│   │   └── User.java
│   ├── classManager/
│   │   ├── FileManager.java
│   │   ├── LibraryException.java
│   │   ├── MainMenu.java
│   │   ├── TablePrinter.java
│   │   └── Validator.java
│   └── storage/
│       ├── books.txt
│       ├── loans.txt
│       ├── students.txt
│       └── users.txt
├── .gitignore
└── README.md
```

## Architecture

- **`classEntity`**: Domain objects and collections. `User` is the abstract parent of `Student` and `Staff`. `LoanTransaction` associates a book, borrower, lending staff member, and dates. `Library` owns books, library users, and loans. `StudentRegistry` stores enrolled students.
- **`businessLogic`**: `LibraryBLL` validates and coordinates book, user, and loan operations. `StudentRegistryBLL` exposes registry operations.
- **`classManager`**: `MainMenu` handles console interaction; `Validator` validates input and business constraints; `FileManager` persists data; `TablePrinter` formats tables; `LibraryException` represents expected business-rule failures.
- **`Main.java`**: Creates the registry and library service and starts the application.

## Class relationships

This section describes the relationships implemented by the submitted Java classes. It distinguishes **inheritance** (an `is-a` relationship) from **associations** (one object refers to or uses another object). The diagram is based on the source code; it is not a claim that every relationship is implemented with a database foreign key.

### 1. Inheritance relationships

- `User` is an **abstract superclass**. It defines the shared identity and contact fields (`id`, `name`, `gender`, `age`, and `phone`) and requires subclasses to provide `getLoanPeriod()` and `getMaxBooks()`.
- `Student` **extends** `User`. It adds `course` and study `year`; its current loan policy is 7 days and up to 3 active books.
- `Staff` **extends** `User`. It adds `hiredDate`, `position`, and `salary`; its current loan policy is 14 days and up to 5 active books.
- `LibraryBLL` **extends** `Library` and adds application/business validation around library operations.
- `StudentRegistryBLL` **extends** `StudentRegistry` and currently mainly provides the console-facing empty-list behavior.

### 2. Association and ownership relationships

- `Library` maintains collections of `Book`, `User`, and `LoanTransaction` objects. A library therefore manages many books, many registered users, and many loan records.
- `StudentRegistry` maintains a collection of enrolled `Student` objects. A student must first be enrolled in the registry before the same student can be registered as a library user.
- `Library` and `StudentRegistry` both refer to the enrolled `Student` when that student is also registered as a library user. The current implementation shares the same `Student` object between these collections; it does not create a second student object during registration.
- `LoanTransaction` refers to exactly one `Book`, one borrowing `User`, and one lending `Staff` member. It records the loan date, due date, and optional return date. A `User` may appear in many loan transactions over time; a `Book` may appear in many historical transactions, but should have no more than one active/unreturned loan at a time.
- `StudentRegistry.enrol()` and `StudentRegistry.removeStudent()` receive a `Library` reference and coordinate registry changes with library membership. This is a dependency/use relationship, not inheritance.
- `Main` creates a `StudentRegistryBLL` and a `LibraryBLL`, passes the registry to the library business layer, and starts the application through `library.run()`.

### 3. UML class diagram

```mermaid
classDiagram
    class User {
        <<abstract>>
        -int id
        -String name
        -String gender
        -int age
        -String phone
        +getLoanPeriod()* long
        +getMaxBooks()* int
    }

    class Student {
        -String course
        -int year
        +getLoanPeriod() long
        +getMaxBooks() int
    }

    class Staff {
        -LocalDate hiredDate
        -String position
        -double salary
        +getLoanPeriod() long
        +getMaxBooks() int
    }

    class Book {
        -int id
        -String title
        -String author
        -int year
        -boolean status
    }

    class LoanTransaction {
        -int id
        -LocalDate dateLoaned
        -LocalDate dateDue
        -LocalDate dateReturned
        +isReturned() boolean
        +isOverdue() boolean
        +getDaysLate() long
    }

    class Library {
        -List~Book~ books
        -List~User~ users
        -List~LoanTransaction~ transactions
    }

    class StudentRegistry {
        -String name
        -List~Student~ students
        +enrol(Library, ...) boolean
        +removeStudent(Library, int) boolean
    }

    class LibraryBLL {
        -StudentRegistryBLL reg
        +addBook(...) Book
        +lendBook(...) LoanTransaction
        +recieveBook(int) LoanTransaction
    }

    class StudentRegistryBLL
    class Main

    User <|-- Student
    User <|-- Staff
    Library <|-- LibraryBLL
    StudentRegistry <|-- StudentRegistryBLL

    Library "1" o-- "0..*" Book : manages
    Library "1" o-- "0..*" User : registers
    Library "1" o-- "0..*" LoanTransaction : records
    StudentRegistry "1" o-- "0..*" Student : enrols

    LoanTransaction "0..*" --> "1" Book : bookLoan
    LoanTransaction "0..*" --> "1" User : borrower
    LoanTransaction "0..*" --> "1" Staff : assignedLender

    StudentRegistry ..> Library : enrol/remove coordination
    LibraryBLL --> StudentRegistryBLL : uses registry
    Main ..> LibraryBLL : creates and runs
    Main ..> StudentRegistryBLL : creates
```

**How to read the diagram:** the hollow triangle arrow (`<|--`) indicates inheritance. The open diamond (`o--`) indicates a has-a/collection relationship in this conceptual model. The plain arrow (`-->`) indicates that a loan transaction holds a reference to the related object. The dashed arrow (`..>`) indicates that one class uses another class to perform an operation.

### 4. Example of the real-life relationship flow

1. A student is enrolled in `StudentRegistry` as a `Student` object.
2. The student is registered in `Library`; the library stores that same `Student` object in its `List<User>` because `Student` is a subtype of `User`.
3. A staff member (`Staff`, also a subtype of `User`) processes the borrowing operation.
4. `Library` creates a `LoanTransaction` that references the selected `Book`, borrowing `Student`, and lending `Staff` member.
5. When the book is returned, the transaction receives a return date and the referenced book is marked available again.

### 5. Relationship design recommendations

The current relationships work for a small console application, but the following improvements are recommended as the system grows:

- **Avoid business services inheriting domain entities.** `LibraryBLL extends Library` and `StudentRegistryBLL extends StudentRegistry` mix business-service responsibilities with domain state. Prefer composition: let `LibraryBLL` hold a `Library` reference and let `StudentRegistryBLL` hold a `StudentRegistry` reference. This makes responsibilities clearer and unit testing easier.
- **Make loan references stable.** `LoanTransaction` currently stores direct object references. This is convenient in memory, but the file loader must resolve and validate the book, borrower, and lender IDs when rebuilding each transaction. A relational database version should use foreign keys (`book_id`, `borrower_id`, and `lender_staff_id`).
- **Protect transaction history.** A book or user with historical loans should not be hard-deleted if doing so would make old transactions unreadable. Prefer an active/inactive status or archival policy.
- **Enforce one active loan per book.** The relationship implies a book can have many historical loans but only one unreturned loan at a time. Enforce this rule in the business layer and validate it when loading files.
- **Coordinate student removal.** Since the same `Student` is referenced by both the registry and library, removal must update both sides consistently and must not remove a student who still has an active loan.

## Data files

The application uses the relative directory `storage/` (resolved from the process working directory). **Important source-layout mismatch:** the submitted sample data files are located in `src/storage/`, but `FileManager` reads and writes `storage/` at the project root. Running from the project root therefore does not automatically load the sample files in `src/storage/`. Before using existing records, move/copy the four data files into a root-level `storage/` directory, or update `FileManager` to use one consistent configured path. Do not let the application create a new empty root-level data set and then mistake it for the supplied records.

| File | Contents |
|---|---|
| `books.txt` | Book IDs, title, author, year, availability |
| `students.txt` | Student registry records |
| `users.txt` | Library-registered members and staff |
| `loans.txt` | Loan transaction IDs, related IDs, dates, return date |

The current delimiter is the pipe character (`|`). Text fields must not contain that delimiter or line breaks. Back up the `storage/` directory before editing or migrating records.

## Requirements

- JDK 21 or later recommended (the code uses modern switch syntax and `List.getLast()`).
- Visual Studio Code with the Java Extension Pack, or another Java IDE.

Check Java:

```bash
java -version
javac -version
```

## Compile and run

Run these commands from the project root:

```bash
javac -d out $(find src -name "*.java")
java -cp out Main
```

Run from the project root so the relative `storage/` path points to the project's `storage` directory.

## Main menu

```text
LIBRARY MENU
 1. List all books
 2. Search books
 3. Add book
 4. Update book
 5. List all Students
 6. List all Staff
 7. Register student
 8. Register staff
 9. Remove User
10. Lend book
11. Return book
12. List all loans
13. List pending loans
14. List overdue loans
 0. Save & exit
99. Switch to Student Registry Menu
```

The Student Registry menu provides options to list students, enrol a student, remove a student, and switch back to the Library menu. Typing `cancel` at an input prompt returns to the menu.

## Code review: business logic that should be updated

The following are findings from the submitted source. They are recommended changes, not claims that the changes have already been made.

### Critical: fix before relying on real records

1. **Student removal can orphan active loans.**  
   In `StudentRegistry.removeStudent()`, the result of `lib.removeUser(id)` is ignored. The registry student is then removed even if the library refuses removal because the student has an unreturned loan. Change this method to remove the registry record only if the library-side removal succeeds, and report a clear failure otherwise. Consider a single coordinated service operation so both collections remain consistent.

2. **Staff ID validation uses the wrong logical operator.**  
   `LibraryBLL.requireFreeUserId()` checks `findUser(id) != null && reg.findStudent(id) != null`. This only rejects an ID found in both places. A duplicate should be rejected if it exists in either collection. Use `||`, and guard against a null registry.

3. **Student registry and library membership are not the same lifecycle.**  
   The code says students must be enrolled before they can be registered as library users. Define whether removing a student from the registry should also remove library membership, and what happens when loans are active. Implement that policy consistently.

4. **Loan due dates need validation.**  
   The overloaded `Library.lendBook(..., LocalDate DateDue)` does not validate a null or past due date. Validate that the due date is present and is not before the loan date. If this overload is not needed, remove it to avoid an unvalidated path.

5. **Book availability can conflict with loan history.**  
   Availability is persisted in `books.txt`, while active loan records are persisted in `loans.txt`. On load, reconcile each book's status with its active loan. A book with an active, unreturned loan should not load as available; a book with no active loan should not remain borrowed. Detect and report conflicting or duplicate active loans.

6. **Do not continue with empty in-memory data after a genuine load failure and then overwrite files.**  
   `MainMenu.run()` currently reports a load warning and says it is starting with empty data. If files exist but cannot be read, a later save may overwrite recoverable data. Distinguish first-run missing files from unreadable/corrupt files; block normal saving until the operator resolves a failed load.

### High priority: persistence and integrity

7. **`PrintWriter` can hide write errors.**  
   `FileManager.save()` uses `PrintWriter`; write failures may not propagate as `IOException`. Prefer `BufferedWriter` or check `PrintWriter.checkError()` so the application can report failed saves reliably.

8. **Make multi-file saves safer.**  
   Saving books, students, users, and loans one by one can leave the files inconsistent if a later write fails. Write temporary files, verify all writes, then replace the originals. Keep backups or a recovery strategy.

9. **Validate loaded data and duplicate IDs.**  
   The loader should validate field counts, IDs, dates, numeric ranges, allowed status values, and duplicate IDs. Validate cross-file references before accepting a loan record. Continue past a bad row with a useful file name and line number.

10. **Validate all relationships on load.**  
    A `MEMBER` row in `users.txt` should only load if the corresponding student exists in the registry. The current loader can pass a null student into `registerStudent()` when the registry entry is missing.

11. **Avoid `String.split()` pitfalls in the storage format.**  
    Use `split("\\|", -1)` where empty trailing fields must be preserved. Define escaping or reject the delimiter consistently for every persisted text field.

### Business policy decisions to confirm

12. **Confirm borrower limits and periods.**  
    Current code gives students 7 days and 3 books, and staff 14 days and 5 books. Confirm whether staff may borrow books and whether book type or membership status should affect these limits.

13. **Decide whether late fees are required.**  
    The program calculates days late but does not assess or record fines. If the real library charges fines, define the fee per day, grace period, maximum fine, waiver process, and payment status before coding it.

14. **Confirm phone-number uniqueness.**  
    `LibraryBLL.requireUniquePhone()` blocks duplicate phone numbers among library users. This may be too restrictive if family members share a phone number. Decide whether uniqueness is a real business rule.

15. **Define user deactivation and history retention.**  
    Instead of permanently removing users, consider an active/inactive status. Historical loans should continue to show the original borrower and staff details even after a person leaves.

16. **Add authentication and authorization before deployment.**  
    There is no login or role-based access control in the current program. A real deployment should distinguish librarian and administrator permissions and record who performed sensitive actions.

### Maintainability and user experience

17. **Move console printing out of the entity layer.**  
    `Library` currently prints tables directly. Return data from the entity/service layer and let `MainMenu` display it. This will make the business logic testable and reusable in a GUI or web application.

18. **Catch expected exceptions rather than swallowing broad exceptions.**  
    `MainMenu` catches broad `Exception` and `RuntimeException` in dispatch. Catch expected errors explicitly; log unexpected failures with context rather than treating programming defects as routine user errors.

19. **Correct menu feedback.**  
    `MainMenu.dispatch()` has a default message saying “Choose 0-12” although the menu includes options through 14. Update the message to match the actual menu.

20. **Remove generated `.class` files from the source tree.**  
    Compile into `out/` or `bin/`, ignore those folders and `*.class` in Git, and commit Java source rather than generated binaries.

### CLI-specific review and recommended fixes

The following items are especially important when building and running this project from macOS Terminal. They are review recommendations; the Java source has not been changed by this README update.

21. **Fix the storage directory mismatch before first run.** `FileManager` defines `Path.of("storage")`, while the submitted sample files are under `src/storage/`. Standard commands run from the repository root will read/write the root-level `storage/` directory. Choose one canonical location, migrate the sample files safely, and document the working-directory requirement.

22. **Correct the duplicate user-ID condition.** `LibraryBLL.requireFreeUserId()` currently uses `findUser(id) != null && reg.findStudent(id) != null`. It should reject an ID if it exists in either collection (`||`). Also handle a null registry explicitly rather than risking a `NullPointerException`.

23. **Do not swallow file-save failures.** Each `PrintWriter` wrapper should be replaced with a writer that propagates `IOException`, or its error state must be checked. The current `NoSuchFileException` catch prints a message and allows the save method to continue, which can make a partial save appear successful.

24. **Preserve empty trailing fields when reading loan records.** `loans.txt` stores an empty return-date field for an active loan. Use `split("\\|", -1)` so Java does not discard that trailing empty field. Apply consistent field-count validation to every data file.

25. **Make startup fail safely.** If loading existing data fails, do not continue as though the system were empty and then save over the existing files on exit. Provide a clear recovery/backup path and distinguish a first-time installation from a damaged or unreadable data set.

## Minimum acceptance tests

- Add a book, restart, and verify it persists.
- Enrol a student, register them as a library user, and verify both records.
- Attempt duplicate student and staff IDs.
- Attempt to lend an unavailable book.
- Attempt to borrow beyond the user's active-loan limit.
- Attempt to borrow while an overdue loan exists.
- Return a book and verify its availability and loan history.
- Attempt to remove a borrower with an active loan.
- Restart and verify loan dates, return dates, and book availability are consistent.
- Test missing, malformed, and unreadable storage files.

