package admingen.model;

/** Enumeration literal. */
public class EnumLiteral {

    private final String name;
    private final String label;

    public EnumLiteral(String name, String label) {
        this.name = name;
        this.label = label;
    }

    public String getName() {
        return name;
    }

    public String getLabel() {
        return label;
    }
}
