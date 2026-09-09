package admingen.model;

/** Persistent attribute; «PersistentProperty», optionally «Searchable» and «DisplayName». */
public class Property {

    private final String name;
    private final String type;
    private final String columnName;
    private final boolean nullable;
    private final boolean unique;
    private final int length;
    private final boolean searchable;
    private final boolean displayName;
    private Enumeration enumRef; // != null ako je tip enumeracija iz modela

    public Property(String name, String type, String columnName, boolean nullable,
                    boolean unique, int length, boolean searchable, boolean displayName) {
        this.name = name;
        this.type = type;
        this.columnName = columnName;
        this.nullable = nullable;
        this.unique = unique;
        this.length = length;
        this.searchable = searchable;
        this.displayName = displayName;
    }

    public String getName() {
        return name;
    }

    /** Human form label: {@code firstName} -> {@code First name}. */
    public String getHumanLabel() {
        if (name == null || name.isBlank()) {
            return "";
        }
        String spaced = name.replaceAll("([a-z])([A-Z])", "$1 $2");
        return Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }

    public String getType() {
        return type;
    }

    public String getColumnName() {
        return columnName;
    }

    public boolean isNullable() {
        return nullable;
    }

    public boolean isUnique() {
        return unique;
    }

    public int getLength() {
        return length;
    }

    public boolean isSearchable() {
        return searchable;
    }

    public boolean isDisplayName() {
        return displayName;
    }

    public boolean isEnumType() {
        return enumRef != null;
    }

    public Enumeration getEnumRef() {
        return enumRef;
    }

    public void setEnumRef(Enumeration enumRef) {
        this.enumRef = enumRef;
    }

    /** JSON literal used in generated Postman examples. */
    public String getSampleJson() {
        if (enumRef != null && !enumRef.getLiterals().isEmpty()) {
            return "\"" + enumRef.getLiterals().get(0).getName() + "\"";
        }
        return switch (type) {
            case "String" -> "\"Sample " + name + "\"";
            case "Integer", "Long" -> "1";
            case "Boolean" -> "true";
            case "LocalDate" -> "\"2026-09-05\"";
            case "LocalDateTime" -> "\"2026-09-05T10:00:00\"";
            case "BigDecimal" -> "\"9.99\"";
            default -> "null";
        };
    }

    /** SQL column type for the DDL template. */
    public String getSqlType() {
        if (enumRef != null) {
            return "VARCHAR(50)";
        }
        return switch (type) {
            case "String" -> "VARCHAR(" + length + ")";
            case "Integer" -> "INTEGER";
            case "Long" -> "BIGINT";
            case "Boolean" -> "BOOLEAN";
            case "LocalDate" -> "DATE";
            case "LocalDateTime" -> "TIMESTAMP";
            case "BigDecimal" -> "NUMERIC(19,2)";
            default -> throw new IllegalStateException("Unknown property type: " + type);
        };
    }
}
