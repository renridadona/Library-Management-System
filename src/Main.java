import businessLogic.LibraryBLL;
import businessLogic.StudentRegistryBLL;

public class Main {
    public static void main(String[] args) {
        StudentRegistryBLL registry = new StudentRegistryBLL("Student Registry");
        LibraryBLL library = new LibraryBLL(1, "Big Boy Library", "PP", "0997342341", 2006);

        registry.setLibrary(library);
        library.setRegistry(registry);

        library.run();
    }
}