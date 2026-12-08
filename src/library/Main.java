package library;
import library.service.LibraryService;
import library.service.StudentRegistryService;

public class Main {
    public static void main(String[] args) {
        StudentRegistryService registry = new StudentRegistryService("Student Registry");
        LibraryService library = new LibraryService(1, "Big Boy Library", "PP", "0967890123", 2000);

        registry.setLibrary(library);
        library.setRegistry(registry);

        library.run();
    }
}