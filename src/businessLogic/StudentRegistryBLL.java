package businessLogic;

import classEntity.StudentRegistry;

public class StudentRegistryBLL extends StudentRegistry {
    public StudentRegistryBLL() {
        super();
    }

    public StudentRegistryBLL(String name) {
        super(name);
    }

    @Override 
    public void listStudents() {
        if (getStudents().isEmpty()) {
            System.out.println("  No Students yet.");
            return;
        }
        super.listStudents();
    }
}
