package library;
import library.service.LibraryService;
import library.service.StudentRegistryService;

public class Main {
    public static void main(String[] args) {
        // Create services
        StudentRegistryService registry = new StudentRegistryService("Student Registry");
        LibraryService library = new LibraryService("Big Boy Library", "PP", "0967890123", 2000);

        // Set dependencies
        registry.setLibrary(library);
        library.setRegistry(registry);

        // Run the program
        library.run();
    }
}