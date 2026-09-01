package admingen.model;

import java.util.ArrayList;
import java.util.List;

/** Enumeration in the model; corresponds to the «Enumeration» stereotype. */
public class Enumeration {

    private final String name;
    private final String label;
    private final List<EnumLiteral> literals = new ArrayList<>();

    public Enumeration(String name, String label) {
        this.name = name;
        this.label = label;
    }

    public String getName() {
        return name;
    }

    public String getLabel() {
        return label;
    }

    public List<EnumLiteral> getLiterals() {
        return literals;
    }

    public void addLiteral(EnumLiteral literal) {
        literals.add(literal);
    }

    public boolean hasLiteral(String literalName) {
        return literals.stream().anyMatch(l -> l.getName().equals(literalName));
    }
}
