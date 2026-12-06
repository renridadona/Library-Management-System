# Library Management System

A Java command-line application for managing a small library's book catalogue, student registry, staff, and borrowing/return transactions. The project uses a layered package structure and text-file persistence.

> **Implementation note:** This README describes the source code in the supplied project archive. Recommendations are identified separately from features already present in the code.

## Table of Contents

- [Overview](#overview)
- [Current Features](#current-features)
- [Technology and Requirements](#technology-and-requirements)
- [Project Structure](#project-structure)
- [Architecture and Responsibilities](#architecture-and-responsibilities)
- [Class Relationships](#class-relationships)
- [Business Rules Found in the Code](#business-rules-found-in-the-code)
- [Build and Run with macOS Terminal](#build-and-run-with-macos-terminal)
- [Data Storage](#data-storage)
- [Code Review: Improvements Recommended](#code-review-improvements-recommended)
- [Recommended Implementation Order](#recommended-implementation-order)
- [Testing Checklist](#testing-checklist)

## Overview

The application is started by `library.Main`. It creates a `StudentRegistryService` and a `LibraryService`, connects the services to each other, and starts the console menu through `LibraryService.run()`.

The code is organized into models, services, repositories, console UI, utilities, and a shared checked exception. The repositories coordinate access to the model objects; `FileManager` reads and writes the text data files.

## Current Features

The supplied source contains operations for:

- Adding, updating, searching, and listing books.
- Registering students and hiring staff.
- Listing students and staff.
- Borrowing a book and recording the borrower, staff lender, loan date, and due date.
- Returning a borrowed book.
- Listing loan transactions, pending loans, and overdue loans.
- Loading and saving books, students, users, and loans using text files.
- Validating common user input through `Validator` and reporting business-rule errors through `LibraryException`.

The exact menu prompts and available choices are implemented in `src/library/ui/MainMenu.java`.

## Technology and Requirements

- Java (the source uses modern Java language features, including switch expressions and pattern matching for `instanceof`; use a recent JDK such as JDK 17 or later).
- macOS Terminal, VS Code, or another Java IDE.
- No external third-party library is required by the inspected Java source.

Check the installed JDK:

```bash
java -version
javac -version
```

## Project Structure

```text
Library-Management-System/
├── src/
│   └── library/
│       ├── Main.java
│       ├── exception/
│       │   └── LibraryException.java
│       ├── model/
│       │   ├── Book.java
│       │   ├── Library.java
│       │   ├── LoanTransaction.java
│       │   ├── Staff.java
│       │   ├── Student.java
│       │   ├── StudentRegistry.java
│       │   └── User.java
│       ├── repository/
│       │   ├── LibraryRepository.java
│       │   └── StudentRegistryRepository.java
│       ├── service/
│       │   ├── LibraryService.java
│       │   └── StudentRegistryService.java
│       ├── ui/
│       │   ├── MainMenu.java
│       │   └── TablePrinter.java
│       ├── util/
│       │   ├── FileManager.java
│       │   └── Validator.java
│       └── storage/
│           ├── books.txt
│           ├── loans.txt
│           ├── students.txt
│           └── users.txt
├── bin/                 # generated .class files (not source)
├── .gitignore
└── README.md
```

## Architecture and Responsibilities

| Layer / package | Classes | Responsibility |
|---|---|---|
| Entry point | `library.Main` | Creates and connects the application services, then starts the menu. |
| Model | `library.model.*` | Represents library data and domain concepts. |
| Service | `library.service.*` | Coordinates use cases and applies application/business rules. |
| Repository | `library.repository.*` | Provides access to model data and delegates persistence to `FileManager`. |
| UI | `library.ui.*` | Handles console interaction and tabular output. |
| Utility | `library.util.*` | Input validation and text-file persistence. |
| Exception | `library.exception.LibraryException` | Represents expected validation and business-rule failures. |

### Main execution flow

1. `Main` creates `StudentRegistryService` and `LibraryService`.
2. `Main` connects them using `registry.setLibrary(library)` and `library.setRegistry(registry)`.
3. `LibraryService.run()` creates and starts `MainMenu`.
4. Menu actions call service methods.
5. Services delegate data operations to repositories.
6. Repositories work with model objects and use `FileManager` for persistence.

## Class Relationships

### Inheritance

`Student` and `Staff` extend the abstract `User` class.

- `User` contains shared identity and contact fields: ID, name, gender, age, and phone.
- `Student` adds course and study year, and currently defines a 7-day loan period and a maximum of 3 active loans.
- `Staff` adds hire date, position, and salary, and currently defines a 14-day loan period and a maximum of 5 active loans.

```mermaid
classDiagram
    User <|-- Student
    User <|-- Staff
```

### Associations and object references

- `Library` owns collections of `Book`, `User`, and `LoanTransaction` model objects.
- `StudentRegistry` owns a collection of `Student` records.
- `LoanTransaction` refers to a `Book`, a borrowing `User`, and an assigned `Staff` lender.

```mermaid
classDiagram
    class Library {
      -List~Book~ books
      -List~User~ users
      -List~LoanTransaction~ transactions
    }
    class StudentRegistry {
      -List~Student~ students
    }
    class LoanTransaction {
      -Book bookLoan
      -User borrower
      -Staff assignedLender
      -LocalDate dateLoaned
      -LocalDate dateDue
      -LocalDate dateReturned
    }
    Library "1" o-- "0..*" Book : manages
    Library "1" o-- "0..*" User : registers
    Library "1" o-- "0..*" LoanTransaction : records
    StudentRegistry "1" o-- "0..*" Student : registers
    LoanTransaction "0..*" --> "1" Book : concerns
    LoanTransaction "0..*" --> "1" User : borrower
    LoanTransaction "0..*" --> "1" Staff : processed by
    User <|-- Student
    User <|-- Staff
```

The multiplicities express the intended domain model: a library can manage zero or many books, users, and transactions; each transaction must refer to one book, one borrower, and one staff lender. The code should enforce these constraints whenever transactions are created or loaded.

### Service and repository relationships

`LibraryService` uses `LibraryRepository`, and `StudentRegistryService` uses `StudentRegistryRepository`. These are collaborator relationships, not inheritance relationships. The two services also hold references to one another so that student registration and library-user registration can be coordinated.

```mermaid
classDiagram
    LibraryService --> LibraryRepository : delegates to
    StudentRegistryService --> StudentRegistryRepository : delegates to
    LibraryRepository --> Library : manages
    StudentRegistryRepository --> StudentRegistry : manages
    LibraryService --> StudentRegistryService : coordinates with
    StudentRegistryService --> LibraryService : coordinates with
```

## Business Rules Found in the Code

The following rules are explicitly represented in the supplied source:

| Rule | Current implementation |
|---|---|
| Student loan duration | `Student.getLoanPeriod()` returns 7 days. |
| Student active-loan limit | `Student.getMaxBooks()` returns 3. |
| Staff loan duration | `Staff.getLoanPeriod()` returns 14 days. |
| Staff active-loan limit | `Staff.getMaxBooks()` returns 5. |
| Loan status | A transaction is `RETURNED` when it has a return date; otherwise it can be `OVERDUE` or `BORROWED`. |
| Late days | `LoanTransaction.getDaysLate()` calculates days after the due date, using the return date or today's date. |
| Text-file delimiter | `Validator.text()` rejects pipe characters and line breaks because persistence uses pipe-delimited records. |
| Person names | `Validator.name()` accepts letters, spaces, dots, hyphens, and apostrophes. |
| Phone numbers | `Validator.phone()` accepts 8–15 digits, optionally prefixed by `+`, after removing spaces and hyphens. |

These are current code defaults, not necessarily final business policies. Confirm them with the library owner before production use.

## Build and Run with macOS Terminal

Run the commands from the project root (`Library-Management-System/`). Because the main class declares `package library;`, its fully qualified name is `library.Main`, not `Main`.

### 1. Compile all Java source files

```bash
rm -rf bin
mkdir -p bin
javac -d bin $(find src -name "*.java")
```

### 2. Run the application

```bash
java -cp bin library.Main
```

### 3. Compile and run in one command

```bash
mkdir -p bin && javac -d bin $(find src -name "*.java") && java -cp bin library.Main
```

### 4. Verify the compiled main class

```bash
find bin -name "Main.class"
```

Expected location:

```text
bin/library/Main.class
```

### 5. Clean generated class files

```bash
rm -rf bin
```

Keep `.java` source files in `src/`; compile generated `.class` files into `bin/`. Do not edit `.class` files directly.

## Data Storage

`FileManager` currently defines its storage directory as:

```java
private static final Path STORAGE = Path.of("src/library/storage");
```

Therefore, when running from the project root, the application reads and writes these files:

- `src/library/storage/books.txt`
- `src/library/storage/students.txt`
- `src/library/storage/users.txt`
- `src/library/storage/loans.txt`

The archive also contains a separate `src/storage/` directory. That directory is **not** the path currently configured in `FileManager`. Use `src/library/storage/` as the active data directory unless you deliberately change the code and migrate the files.

The records are pipe-delimited (`|`). Do not manually insert unescaped pipe characters or line breaks into text fields. Back up the storage directory before testing changes to loading or saving.

## Code Review: Improvements Recommended

The following points are recommendations based on review of the supplied source. They are not claims that the changes have already been implemented.

### High priority: data integrity and persistence

1. **Make student removal atomic across registry and library.** `StudentRegistryRepository.removeStudent()` coordinates removal from both stores. Ensure a student with an active loan cannot be removed from one collection while remaining referenced by a loan or disappearing from the other collection. Add tests for both successful removal and blocked removal.
2. **Validate loaded student references.** In `FileManager.load()`, the `MEMBER` user record looks up a student in the registry. Check that the lookup is not `null` before calling `lib.registerStudent(s)`; otherwise a malformed or inconsistent file can pass a null student into registration.
3. **Reconcile book availability with active loans.** A book has a stored availability flag, while active borrowing is also represented in `loans.txt`. On load, detect conflicts (for example, a book marked available but having an unreturned loan) and apply one authoritative rule.
4. **Protect data when loading fails.** Distinguish a first run with missing data files from unreadable or corrupt files. Do not continue into a save operation that could overwrite recoverable data after a failed load.
5. **Check write failures.** `PrintWriter` can suppress write exceptions. Check `PrintWriter.checkError()` or use a writer approach that propagates `IOException`, and report save failure to the caller.
6. **Validate pipe-delimited records consistently.** Use a consistent split policy such as `split("\\|", -1)` when trailing empty fields are meaningful, validate each record's field count, and handle malformed records with clear diagnostics.
7. **Validate loan dates and references.** Ensure the loan date and due date are present, the due date is not before the loan date, the return date is not before the loan date, and referenced book, borrower, and lender exist and have the correct types.
8. **Ensure ID counters remain unique after loading.** Recalculate next IDs from the maximum loaded ID, or persist counters safely, so new records cannot collide with existing IDs after a restart.

### High priority: business rules

9. **Enforce one active loan per physical book.** Prevent a second active transaction for a book that is already borrowed.
10. **Enforce borrower limits consistently.** Check the maximum active-loan count before lending for both Student and Staff, using their respective `getMaxBooks()` values.
11. **Clarify overdue-loan policy.** Confirm whether a borrower with an overdue loan can borrow another book; implement the policy consistently and test it.
12. **Confirm loan periods and limits.** The current defaults are 7 days / 3 books for students and 14 days / 5 books for staff. Make these configurable if the policy changes regularly.
13. **Clarify removal rules for staff.** A staff member referenced as lender in historical transactions should not be deleted in a way that breaks transaction history. Consider deactivation rather than deletion.
14. **Define late-fee policy if required.** The code calculates days late but the reviewed model does not establish a fee amount or payment workflow. Do not imply that fines are implemented until those rules exist.

### Maintainability and architecture

15. **Keep presentation out of repositories.** `LibraryRepository` currently prints tables and writes console messages. Move output formatting to the UI layer and let repositories return data.
16. **Avoid exposing mutable collections.** Service getters return unmodifiable views, but model getters expose their internal lists. Prefer controlled methods or defensive/unmodifiable views to protect invariants.
17. **Avoid bidirectional service coupling where possible.** `LibraryService` and `StudentRegistryService` reference one another. Introduce a focused application coordinator or a registration use case to coordinate cross-service work.
18. **Use consistent naming.** Correct spelling such as `recieveBook` to `receiveBook`, and use consistent lower-camel-case names for variables and methods.
19. **Use structured logging/diagnostics.** Replace scattered `System.out` messages in persistence and repository code with clear error reporting; do not silently skip important corrupt records.
20. **Add automated tests.** Test validation, duplicate IDs, borrowing limits, overdue status, return operations, file loading, file saving, and invalid/corrupt records.

## Recommended Implementation Order

Implement changes in this order to reduce the risk of breaking core library operations:

### Phase 1 — Protect core business rules

- Enforce book availability before lending.
- Enforce borrower active-loan limits.
- Prevent duplicate active loans for the same book.
- Validate borrower, book, and staff references.
- Validate loan and return dates.

**Completion criterion:** invalid lending and return operations are rejected without partially changing application state.

### Phase 2 — Protect student and staff records

- Make student registration/removal consistent across registry and library user records.
- Prevent removal of users whose records are still required by active loans or transaction history.
- Recalculate next IDs after loading.

**Completion criterion:** no orphaned loan references or duplicate IDs are created by normal operations or restart.

### Phase 3 — Harden file persistence

- Validate every file record's field count and data types.
- Handle trailing empty fields correctly.
- Check write failures and report them.
- Separate missing first-run files from read/parse failures.
- Back up data before migration and reconcile book status with active loans.

**Completion criterion:** valid records survive restart, and invalid files do not cause silent data loss.

### Phase 4 — Confirm library policies

- Confirm student/staff loan periods and maximum active loans.
- Decide whether overdue borrowers may borrow.
- Decide whether staff may borrow books and under what conditions.
- Define late fees only if required.

**Completion criterion:** policies are documented and covered by tests.

### Phase 5 — Improve architecture

- Keep console printing in `ui` classes.
- Keep repositories focused on data access.
- Reduce bidirectional service dependencies.
- Protect model collections from uncontrolled modification.

**Completion criterion:** each layer has a clear responsibility and can be tested independently.

### Phase 6 — Add automated testing and quality checks

- Add unit tests for validators and domain rules.
- Add service tests for lending, returning, registration, and removal.
- Add persistence tests using temporary data directories.
- Test empty, malformed, duplicate, and inconsistent records.

**Completion criterion:** the core workflows pass repeatable automated tests.

### Phase 7 — Consider database migration

When the application needs multiple concurrent users, stronger data integrity, reporting, or larger datasets, consider migrating from text files to a relational database such as SQLite or PostgreSQL. Keep the service layer independent of the storage implementation so the repository implementation can be replaced with minimal changes.

**Completion criterion:** database migration preserves existing records and enforces primary keys, foreign keys, and transaction consistency.

## Testing Checklist

Before treating the application as ready for real library records, test at least these scenarios:

- [ ] Compile all source files from a clean `bin/` directory.
- [ ] Start the application with empty/missing storage files.
- [ ] Add a book and verify it remains after restarting.
- [ ] Register a student and verify both registry and library user records remain consistent.
- [ ] Hire a staff member and verify the staff record is saved and loaded.
- [ ] Borrow an available book with a valid student and staff member.
- [ ] Reject borrowing a book that is already on loan.
- [ ] Reject borrowing when the borrower has reached the active-loan limit.
- [ ] Return a book and verify the transaction status and book availability.
- [ ] Verify overdue status and days-late calculation.
- [ ] Reject removal of a student or staff member when it would break active or historical loan references.
- [ ] Load malformed and incomplete lines without corrupting valid records.
- [ ] Simulate a save failure and verify the user receives a clear error.
- [ ] Restart the application and verify all IDs remain unique.

---

## Contributing

1. Create a feature branch.
2. Make a focused change in the appropriate layer.
3. Compile the complete project using the commands above.
4. Run the relevant manual or automated tests.
5. Update this README if architecture, commands, or business rules change.
6. Commit with a descriptive message.

## License

No license is specified in the supplied project files. Add a `LICENSE` file before distributing or reusing the project publicly.
