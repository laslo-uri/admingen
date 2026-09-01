package admingen.model;

import java.util.ArrayList;
import java.util.List;

/** Root of the metamodel: one administrative application. */
public class Model {

    private final String name;
    private final String basePackage;
    private final List<Entity> entities = new ArrayList<>();
    private final List<Enumeration> enumerations = new ArrayList<>();

    public Model(String name, String basePackage) {
        this.name = name;
        this.basePackage = basePackage;
    }

    public String getName() {
        return name;
    }

    public String getBasePackage() {
        return basePackage;
    }

    /** Folder / URL slug: StudentOffice -> student-office. */
    public String getSlug() {
        StringBuilder slug = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (i > 0 && Character.isUpperCase(c) && Character.isLowerCase(name.charAt(i - 1))) {
                slug.append('-');
            }
            slug.append(Character.toLowerCase(c));
        }
        return slug.toString();
    }

    /** API port. Known showcases keep fixed ports; other models use 8083+ from the slug. */
    public int getServerPort() {
        return 8080 + portSlot();
    }

    /** Human title: StudentOffice -> Student Office. */
    public String getTitle() {
        return name.replaceAll("([a-z])([A-Z])", "$1 $2");
    }

    /** Unique Vite port; must match CorsConfig and vite.config.ts. */
    public int getVitePort() {
        return 5173 + portSlot();
    }

    private int portSlot() {
        return switch (getSlug()) {
            case "library" -> 0;
            case "student-office" -> 1;
            case "event-ticketing" -> 2;
            default -> 3 + Math.abs(getSlug().hashCode() % 20);
        };
    }

    public List<Entity> getEntities() {
        return entities;
    }

    public List<Enumeration> getEnumerations() {
        return enumerations;
    }

    public void addEntity(Entity entity) {
        entities.add(entity);
    }

    public void addEnumeration(Enumeration enumeration) {
        enumerations.add(enumeration);
    }

    public Entity findEntity(String entityName) {
        return entities.stream()
                .filter(e -> e.getName().equals(entityName))
                .findFirst()
                .orElse(null);
    }

    public Enumeration findEnumeration(String enumName) {
        return enumerations.stream()
                .filter(e -> e.getName().equals(enumName))
                .findFirst()
                .orElse(null);
    }
}
