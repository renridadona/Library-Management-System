package businessLogic;

import classEntity.StudentRegistry;

public class StudentRegistryBLL {

    private final StudentRegistry registry;

    public StudentRegistryBLL() {
        registry = null;
    }

    public StudentRegistryBLL(String name) {
        registry = new StudentRegistry("name");
    }

    public String getName() {
        return registry.getName();
    }
}
