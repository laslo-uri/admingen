package admingen.model;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/** Business entity; corresponds to the «Entity» stereotype on a UML class. */
public class Entity {

    private final String name;
    private final String tableName;
    private final String label;
    private final String pluralLabel;
    private final List<Property> properties = new ArrayList<>();
    private final List<Reference> references = new ArrayList<>();
    private final List<SeedRow> seedRows = new ArrayList<>();
    private final List<SeedLink> seedLinks = new ArrayList<>();
    private final List<String> seedColumns = new ArrayList<>();

    public Entity(String name, String tableName, String label, String pluralLabel) {
        this.name = name;
        this.tableName = tableName;
        this.label = label;
        this.pluralLabel = pluralLabel;
    }

    public String getName() {
        return name;
    }

    public String getTableName() {
        return tableName;
    }

    public String getLabel() {
        return label;
    }

    public String getPluralLabel() {
        return pluralLabel;
    }

    public List<Property> getProperties() {
        return properties;
    }

    public List<Reference> getReferences() {
        return references;
    }

    public void addProperty(Property property) {
        properties.add(property);
    }

    public void addReference(Reference reference) {
        references.add(reference);
    }

    /** Sample rows declared in the model; rendered into data.sql. */
    public List<SeedRow> getSeedRows() {
        return seedRows;
    }

    public void addSeedRow(SeedRow row) {
        seedRows.add(row);
    }

    /** Join-table rows for owning «ManyToMany» references of this entity. */
    public List<SeedLink> getSeedLinks() {
        return seedLinks;
    }

    public void addSeedLink(SeedLink link) {
        seedLinks.add(link);
    }

    /** Column list shared by every seed INSERT of this entity. */
    public List<String> getSeedColumns() {
        return seedColumns;
    }

    public Property findProperty(String propertyName) {
        return properties.stream().filter(p -> p.getName().equals(propertyName)).findFirst().orElse(null);
    }

    public Reference findReference(String referenceName) {
        return references.stream().filter(r -> r.getName().equals(referenceName)).findFirst().orElse(null);
    }

    /** Attribute representing the entity in drop-down lists («DisplayName»). */
    public Property getDisplayNameProperty() {
        return properties.stream().filter(Property::isDisplayName).findFirst().orElse(null);
    }

    /** Attributes included in list search («Searchable»). */
    public List<Property> getSearchableProperties() {
        return properties.stream().filter(Property::isSearchable).toList();
    }

    /** Distinct Java types of all attributes; templates use it for imports. */
    public List<String> getPropertyTypes() {
        return new ArrayList<>(new LinkedHashSet<>(properties.stream().map(Property::getType).toList()));
    }

    /** Collection-valued reference names, used to break Jackson recursion. */
    public List<String> getCollectionReferenceNames() {
        return references.stream().filter(r -> !r.isManyToOne()).map(Reference::getName).toList();
    }
}
