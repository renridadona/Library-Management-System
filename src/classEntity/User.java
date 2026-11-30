package classEntity;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
public abstract class User {
    private final int id;
    private String name;
    private String gender;
    private int age;
    private String phone;

    public User() {
        this.id = 0;
        this.name = "Unknown";
        this.gender = "Unknown";
        this.age = 0;
        this.phone = "N/A";
    }
    
    public User(int id, String name, String gender, int age, String phone) {
        this.id = id;
        this.name = name;
        this.gender = gender;
        this.age = age;
        this.phone = phone;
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
    public String getGender() {
        return gender;
    }
    public void setGender(String gender) {
        this.gender = gender;
    }
    public int getAge() {
        return age;
    }
    public void setAge(int age) {
        this.age = age;
    }
    public String getPhone() {
        return phone;
    }
    public void setPhone(String phone) {
        this.phone = phone;
    }

    String getType() { return "USER"; }

    public abstract long getLoanPeriod();
    public abstract int getMaxBooks();

    public List<String> toFields() {
        return new ArrayList<>(List.of(
            getType(), String.valueOf(id), name, gender, String.valueOf(age), phone
        ));
    }

    @Override public String toString() {
        return getId() + " | " + getName() + " | " + getGender() + " | " + getAge() + " | " + getPhone();
    }
}
// ===== Shared error type and validation rules (used by Library and MainMenu) =====

/**
 * Thrown whenever a business rule or validation rule is broken.
 * The message is always written so it can be shown directly to the user.
 */
class LibraryException extends Exception {

    public LibraryException(String message) {
        super(message);
    }

    public LibraryException(String message, Throwable cause) {
        super(message, cause);
    }
}

/**
 * Stateless input validation. Every method either returns the cleaned value
 * or throws a LibraryException with a user-friendly message.
 */
final class Validator {

    private static final Pattern NAME_PATTERN = Pattern.compile("[\\p{L} .'-]+");
    private static final Pattern PHONE_PATTERN = Pattern.compile("\\+?\\d{8,15}");

    private Validator() {}

    // ---------- Generic helpers ----------

    public static String required(String field, String raw) throws LibraryException {
        if (raw == null || raw.isBlank())
            throw new LibraryException(field + " cannot be empty.");
        return raw.trim();
    }

    /** Non-empty text, limited length, and safe for the '|' delimited storage files. */
    public static String text(String field, String raw, int maxLength) throws LibraryException {
        String v = required(field, raw);
        if (v.length() > maxLength)
            throw new LibraryException(field + " must be at most " + maxLength + " characters.");
        if (v.indexOf('|') >= 0 || v.indexOf('\n') >= 0 || v.indexOf('\r') >= 0)
            throw new LibraryException(field + " cannot contain the '|' character or line breaks.");
        return v;
    }

    public static int parseInt(String field, String raw) throws LibraryException {
        String v = required(field, raw);
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            throw new LibraryException(field + " must be a whole number.", e);
        }
    }

    public static double parseDouble(String field, String raw) throws LibraryException {
        String v = required(field, raw);
        try {
            return Double.parseDouble(v);
        } catch (NumberFormatException e) {
            throw new LibraryException(field + " must be a number.", e);
        }
    }

    public static LocalDate parseDate(String field, String raw) throws LibraryException {
        String v = required(field, raw);
        try {
            return LocalDate.parse(v);
        } catch (DateTimeParseException e) {
            throw new LibraryException(field + " must be a valid date in YYYY-MM-DD format.", e);
        }
    }

    public static int positiveId(String field, int id) throws LibraryException {
        if (id <= 0) throw new LibraryException(field + " must be a positive number.");
        return id;
    }

    public static int id(String field, String raw) throws LibraryException {
        int id = parseInt(field, raw);
        if (id <= 0) throw new LibraryException(field + " must be a positive number.");
        return id;
    }

    // ---------- Book rules ----------

    public static int bookYear(int year) throws LibraryException {
        int current = LocalDate.now().getYear();
        if (year < 1000 || year > current)
            throw new LibraryException("Year must be between 1000 and " + current + ".");
        return year;
    }

    // ---------- Person rules ----------

    public static String name(String raw) throws LibraryException {
        String v = text("Name", raw, 60);
        if (!NAME_PATTERN.matcher(v).matches())
            throw new LibraryException("Name can only contain letters, spaces, dots, hyphens and apostrophes.");
        return v;
    }

    public static String gender(String raw) throws LibraryException {
        String v = required("Gender", raw).toLowerCase();
        return switch (v) {
            case "male" -> "Male";
            case "female" -> "Female";
            case "other" -> "Other";
            default -> throw new LibraryException("Gender must be Male, Female or Other.");
        };
    }

    /** Returns the phone number with spaces/dashes removed. */
    public static String phone(String raw) throws LibraryException {
        String v = required("Phone", raw).replaceAll("[\\s-]", "");
        if (!PHONE_PATTERN.matcher(v).matches())
            throw new LibraryException("Phone must be 8-15 digits (optionally starting with +).");
        return v;
    }

    // ---------- Student rules ----------

    public static int studentAge(int age) throws LibraryException {
        return range("Student age", age, 5, 100);
    }

    public static int studentYear(int year) throws LibraryException {
        return range("Student year", year, 1, 6);
    }

    // ---------- Staff rules ----------

    public static int staffAge(int age) throws LibraryException {
        return range("Staff age", age, 18, 100);
    }

    public static LocalDate hiredDate(LocalDate date) throws LibraryException {
        if (date == null) throw new LibraryException("Hired date is required.");
        if (date.isAfter(LocalDate.now()))
            throw new LibraryException("Hired date cannot be in the future.");
        return date;
    }

    public static double salary(double salary) throws LibraryException {
        if (!Double.isFinite(salary) || salary <= 0)
            throw new LibraryException("Salary must be greater than 0.");
        return salary;
    }

    private static int range(String field, int value, int min, int max) throws LibraryException {
        if (value < min || value > max)
            throw new LibraryException(field + " must be between " + min + " and " + max + ".");
        return value;
    }
}

