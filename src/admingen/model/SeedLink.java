package admingen.model;

/** One join-table row connecting two seed rows of an owning «ManyToMany» reference. */
public class SeedLink {

    private final String referenceName;
    private final String joinTable;
    private final String leftColumn;
    private final String rightColumn;
    private final int leftId;
    private final int rightId;

    public SeedLink(String referenceName, String joinTable, String leftColumn, String rightColumn,
                    int leftId, int rightId) {
        this.referenceName = referenceName;
        this.joinTable = joinTable;
        this.leftColumn = leftColumn;
        this.rightColumn = rightColumn;
        this.leftId = leftId;
        this.rightId = rightId;
    }

    /** Reference the link belongs to; an entity may own several ManyToMany references. */
    public String getReferenceName() {
        return referenceName;
    }

    public String getJoinTable() {
        return joinTable;
    }

    public String getLeftColumn() {
        return leftColumn;
    }

    public String getRightColumn() {
        return rightColumn;
    }

    public int getLeftId() {
        return leftId;
    }

    public int getRightId() {
        return rightId;
    }
}
