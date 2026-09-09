package admingen.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Root of the metamodel: one administrative application. */
public class Model {

    private final String name;
    private final String basePackage;
    private final Integer serverPortOverride;
    private final Integer vitePortOverride;
    private final List<Entity> entities = new ArrayList<>();
    private final List<Enumeration> enumerations = new ArrayList<>();

    public Model(String name, String basePackage) {
        this(name, basePackage, null, null);
    }

    public Model(String name, String basePackage, Integer serverPortOverride, Integer vitePortOverride) {
        this.name = name;
        this.basePackage = basePackage;
        this.serverPortOverride = serverPortOverride;
        this.vitePortOverride = vitePortOverride;
    }

    public String getName() {
        return name;
    }

    public String getBasePackage() {
        return basePackage;
    }

    /** Folder / URL slug: StudentOffice -> student-office. */
    public String getSlug() {
        return slugOf(name);
    }

    public static String slugOf(String name) {
        if (name == null || name.isBlank()) {
            return "model";
        }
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

    /** Java package fragment: student-office -> studentoffice. */
    public static String packageOf(String name) {
        return "com.ftn." + slugOf(name).replace("-", "");
    }

    /** API port. Known showcases keep fixed ports; other models use 8083+ from the slug. */
    public int getServerPort() {
        if (serverPortOverride != null) {
            return serverPortOverride;
        }
        return 8080 + portSlot();
    }

    /** Human title: StudentOffice -> Student Office. */
    public String getTitle() {
        return name.replaceAll("([a-z])([A-Z])", "$1 $2");
    }

    /** Unique Vite port; must match CorsConfig and vite.config.ts. */
    public int getVitePort() {
        if (vitePortOverride != null) {
            return vitePortOverride;
        }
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

    /**
     * Orders entities so each ManyToOne target table is created before the table
     * that references it. Cycles keep remaining entities in their original order.
     */
    public void sortEntitiesForDdl() {
        Map<String, Entity> byName = new LinkedHashMap<>();
        Map<String, Integer> indegree = new LinkedHashMap<>();
        Map<String, List<String>> dependents = new LinkedHashMap<>();
        for (Entity entity : entities) {
            byName.put(entity.getName(), entity);
            indegree.put(entity.getName(), 0);
            dependents.put(entity.getName(), new ArrayList<>());
        }
        for (Entity entity : entities) {
            for (Reference reference : entity.getReferences()) {
                if (!reference.isManyToOne() || reference.getTarget() == null) {
                    continue;
                }
                String target = reference.getTarget().getName();
                if (target.equals(entity.getName()) || !byName.containsKey(target)) {
                    continue;
                }
                dependents.get(target).add(entity.getName());
                indegree.put(entity.getName(), indegree.get(entity.getName()) + 1);
            }
        }
        ArrayDeque<String> ready = new ArrayDeque<>();
        for (Entity entity : entities) {
            if (indegree.get(entity.getName()) == 0) {
                ready.add(entity.getName());
            }
        }
        List<Entity> ordered = new ArrayList<>();
        while (!ready.isEmpty()) {
            String name = ready.removeFirst();
            ordered.add(byName.get(name));
            for (String dependent : dependents.get(name)) {
                int next = indegree.get(dependent) - 1;
                indegree.put(dependent, next);
                if (next == 0) {
                    ready.add(dependent);
                }
            }
        }
        if (ordered.size() != entities.size()) {
            for (Entity entity : entities) {
                if (!ordered.contains(entity)) {
                    ordered.add(entity);
                }
            }
        }
        entities.clear();
        entities.addAll(ordered);
    }
}
