package admingen.model;

/** Association end; «ManyToOne», «OneToMany», or «ManyToMany». */
public class Reference {

    private final String name;
    private final String targetName;
    private final String kind; // ManyToOne | OneToMany | ManyToMany
    private final String mappedBy;
    private final String fetch;
    private final String cascade;
    private final boolean nullable;
    private final String joinColumn;
    private final String joinTable;
    private Entity target; // resolved by the parser on the second pass

    public Reference(String name, String targetName, String kind, String mappedBy,
                     String fetch, String cascade, boolean nullable,
                     String joinColumn, String joinTable) {
        this.name = name;
        this.targetName = targetName;
        this.kind = kind;
        this.mappedBy = mappedBy;
        this.fetch = fetch;
        this.cascade = cascade;
        this.nullable = nullable;
        this.joinColumn = joinColumn;
        this.joinTable = joinTable;
    }

    public String getName() {
        return name;
    }

    public String getTargetName() {
        return targetName;
    }

    public String getKind() {
        return kind;
    }

    public String getMappedBy() {
        return mappedBy;
    }

    public String getFetch() {
        return fetch;
    }

    public String getCascade() {
        return cascade;
    }

    public boolean isNullable() {
        return nullable;
    }

    public String getJoinColumn() {
        return joinColumn;
    }

    public String getJoinTable() {
        return joinTable;
    }

    public Entity getTarget() {
        return target;
    }

    public void setTarget(Entity target) {
        this.target = target;
    }

    public boolean isManyToOne() {
        return "ManyToOne".equals(kind);
    }

    public boolean isOneToMany() {
        return "OneToMany".equals(kind);
    }

    public boolean isManyToMany() {
        return "ManyToMany".equals(kind);
    }

    /** Owning side of the association (no mappedBy). */
    public boolean isOwning() {
        return mappedBy == null;
    }
}
