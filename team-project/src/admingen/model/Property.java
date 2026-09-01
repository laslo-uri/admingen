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
