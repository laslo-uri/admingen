package admingen.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One sample row of an entity, declared in the model as {@code <seed><row .../></seed>}.
 *
 * <p>{@code rawValues} holds the attributes exactly as written in the model. The parser
 * turns them into SQL literals aligned with {@link Entity#getSeedColumns()} once
 * reference targets are resolved.
 */
public class SeedRow {

    private final Map<String, String> rawValues = new LinkedHashMap<>();
    private final List<String> literals = new ArrayList<>();

    public void putRawValue(String name, String value) {
        rawValues.put(name, value);
    }

    public Map<String, String> getRawValues() {
        return rawValues;
    }

    /** SQL literals in the order of {@link Entity#getSeedColumns()}. */
    public List<String> getLiterals() {
        return literals;
    }

    public void addLiteral(String literal) {
        literals.add(literal);
    }
}
