package admingen.parser;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.NodeList;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import admingen.model.Entity;
import admingen.model.EnumLiteral;
import admingen.model.Enumeration;
import admingen.model.Model;
import admingen.model.Property;
import admingen.model.Reference;
import admingen.model.SeedLink;
import admingen.model.SeedRow;

/**
 * Parses AdminGen XML (DOM) and checks static semantics (see {@code metamodel.md}).
 * Accepts both the portable showcase shape ({@code label}) and the MagicDraw export
 * shape ({@code labelSr}/{@code labelEn}).
 */
public class ModelParser {

    private static final Set<String> PRIMITIVE_TYPES = Set.of(
            "String", "Integer", "Long", "Boolean", "LocalDate", "LocalDateTime", "BigDecimal");

    public Model parse(File file) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setExpandEntityReferences(false);
        DocumentBuilder builder = factory.newDocumentBuilder();
        // The default handler also prints "[Fatal Error] ..." to stderr before the
        // SAXParseException is thrown; the exception already carries the message.
        builder.setErrorHandler(new ErrorHandler() {
            @Override public void warning(SAXParseException e) { }
            @Override public void error(SAXParseException e) throws SAXException { throw e; }
            @Override public void fatalError(SAXParseException e) throws SAXException { throw e; }
        });
        Document doc = builder.parse(file);
        Element root = doc.getDocumentElement();
        if (root == null || !"model".equals(root.getTagName())) {
            throw new IllegalStateException("Root element must be <model>: " + file.getPath());
        }

        String modelName = requiredAttr(root, "name");
        String basePackage = firstNonBlank(
                attr(root, "basePackage", null),
                Model.packageOf(modelName));
        Model model = new Model(
                modelName,
                basePackage,
                optionalInt(root, "serverPort"),
                optionalInt(root, "vitePort"));

        for (Element el : children(root, "enumeration")) {
            String name = requiredAttr(el, "name");
            String labelEn = firstNonBlank(attr(el, "labelEn", null), attr(el, "label", null),
                    attr(el, "labelSr", null), name);
            String labelSr = firstNonBlank(attr(el, "labelSr", null), labelEn);
            Enumeration en = new Enumeration(name, labelEn, labelSr);
            for (Element lit : children(el, "literal")) {
                String litName = requiredAttr(lit, "name");
                en.addLiteral(new EnumLiteral(litName, attr(lit, "label", litName)));
            }
            model.addEnumeration(en);
        }

        for (Element el : children(root, "entity")) {
            String name = requiredAttr(el, "name");
            String tableName = firstNonBlank(attr(el, "tableName", null), name.toLowerCase());
            String labelEn = firstNonBlank(attr(el, "labelEn", null), attr(el, "label", null),
                    attr(el, "labelSr", null), name);
            String labelSr = firstNonBlank(attr(el, "labelSr", null), labelEn);
            String pluralEn = firstNonBlank(attr(el, "pluralLabel", null), name + "s");
            String pluralSr = firstNonBlank(attr(el, "pluralLabelSr", null), pluralEn);
            Entity entity = new Entity(name, tableName, labelEn, labelSr, pluralEn, pluralSr);

            for (Element pe : children(el, "property")) {
                String propName = requiredAttr(pe, "name");
                Property p = new Property(
                        propName,
                        normalizeType(requiredAttr(pe, "type")),
                        attr(pe, "columnName", propName),
                        boolAttr(pe, "nullable", true),
                        boolAttr(pe, "unique", false),
                        intAttr(pe, "length", 255),
                        boolAttr(pe, "searchable", false),
                        boolAttr(pe, "displayName", false));
                p.setEnumRef(model.findEnumeration(p.getType()));
                entity.addProperty(p);
            }

            for (Element re : children(el, "reference")) {
                String refName = requiredAttr(re, "name");
                entity.addReference(new Reference(
                        refName,
                        requiredAttr(re, "target"),
                        requiredAttr(re, "kind"),
                        attr(re, "mappedBy", null),
                        attr(re, "fetch", "LAZY"),
                        attr(re, "cascade", null),
                        boolAttr(re, "nullable", true),
                        attr(re, "joinColumn", refName + "_id"),
                        attr(re, "joinTable", null)));
            }

            for (Element seed : children(el, "seed")) {
                for (Element rowEl : children(seed, "row")) {
                    SeedRow row = new SeedRow();
                    NamedNodeMap attrs = rowEl.getAttributes();
                    for (int i = 0; i < attrs.getLength(); i++) {
                        row.putRawValue(attrs.item(i).getNodeName(), attrs.item(i).getNodeValue());
                    }
                    entity.addSeedRow(row);
                }
            }

            model.addEntity(entity);
        }

        for (Entity entity : model.getEntities()) {
            for (Reference ref : entity.getReferences()) {
                ref.setTarget(model.findEntity(ref.getTargetName()));
            }
        }

        validate(model);
        model.sortEntitiesForDdl();
        buildSeedData(model);
        return model;
    }

    /** Static semantics rules: the counterpart of the OCL invariants over the UML profile. */
    public static void validate(Model model) {
        List<String> errors = new ArrayList<>();
        Set<String> entityNames = new HashSet<>();
        Set<String> tableNames = new HashSet<>();

        if (model.getName() == null || model.getName().isBlank()) {
            errors.add("Model name is required");
        }
        if (model.getBasePackage() == null || model.getBasePackage().isBlank()) {
            errors.add("Model basePackage is required");
        }

        for (Entity entity : model.getEntities()) {
            if (!entityNames.add(entity.getName())) {
                errors.add("Duplicate entity name: " + entity.getName());
            }
            if (!tableNames.add(entity.getTableName())) {
                errors.add("Duplicate table name: " + entity.getTableName());
            }

            long displayNames = entity.getProperties().stream().filter(Property::isDisplayName).count();
            if (displayNames != 1) {
                errors.add("Entity " + entity.getName() + " must have exactly one displayName property (has "
                        + displayNames + ")");
            }

            Set<String> memberNames = new HashSet<>();
            for (Property p : entity.getProperties()) {
                if (!memberNames.add(p.getName())) {
                    errors.add("Entity " + entity.getName() + ": duplicate property '" + p.getName() + "'");
                }
                if (!PRIMITIVE_TYPES.contains(p.getType()) && !p.isEnumType()) {
                    errors.add("Entity " + entity.getName() + ", property " + p.getName()
                            + ": unknown type '" + p.getType() + "'");
                }
            }

            for (Reference ref : entity.getReferences()) {
                if (!memberNames.add(ref.getName())) {
                    errors.add("Entity " + entity.getName() + ": duplicate member '" + ref.getName() + "'");
                }
                if (ref.getTarget() == null) {
                    errors.add("Entity " + entity.getName() + ", reference " + ref.getName()
                            + ": target entity '" + ref.getTargetName() + "' does not exist");
                }
                if (ref.isOneToMany() && ref.getMappedBy() == null) {
                    errors.add("Entity " + entity.getName() + ", reference " + ref.getName()
                            + ": OneToMany requires mappedBy");
                }
                if (ref.isManyToMany() && ref.isOwning() && ref.getJoinTable() == null) {
                    errors.add("Entity " + entity.getName() + ", reference " + ref.getName()
                            + ": owning ManyToMany requires joinTable");
                }
            }

            validateSeedRows(entity, errors);
        }

        for (Entity entity : model.getEntities()) {
            for (Reference ref : entity.getReferences()) {
                if (ref.getMappedBy() == null || ref.getTarget() == null) {
                    continue;
                }
                if (ref.getTarget().findReference(ref.getMappedBy()) == null) {
                    errors.add("Entity " + entity.getName() + ", reference " + ref.getName()
                            + ": mappedBy '" + ref.getMappedBy() + "' does not exist on "
                            + ref.getTargetName());
                }
            }
        }

        if (!errors.isEmpty()) {
            throw new IllegalStateException("Model validation failed:\n  - " + String.join("\n  - ", errors));
        }
    }

    /**
     * Seed rows are part of the model, so they are checked like every other constraint:
     * only known attributes, mandatory values present, enum literals and foreign-key row
     * numbers in range.
     */
    private static void validateSeedRows(Entity entity, List<String> errors) {
        int rowNumber = 0;
        for (SeedRow row : entity.getSeedRows()) {
            rowNumber++;
            String where = "Entity " + entity.getName() + ", seed row " + rowNumber;

            for (Map.Entry<String, String> raw : row.getRawValues().entrySet()) {
                String name = raw.getKey();
                Property property = entity.findProperty(name);
                Reference reference = entity.findReference(name);

                if (property == null && reference == null) {
                    errors.add(where + ": unknown attribute '" + name + "'");
                    continue;
                }
                if (property != null) {
                    validateSeedPropertyValue(property, raw.getValue(), where, errors);
                    continue;
                }
                if (reference.isOneToMany() || (reference.isManyToMany() && !reference.isOwning())) {
                    errors.add(where + ": reference '" + name + "' is an inverse side and cannot be seeded");
                    continue;
                }
                if (reference.getTarget() == null) {
                    continue;
                }
                for (String index : raw.getValue().split(",")) {
                    validateSeedRowNumber(reference, index.trim(), where, errors);
                }
            }

            for (Property property : entity.getProperties()) {
                if (!property.isNullable() && !row.getRawValues().containsKey(property.getName())) {
                    errors.add(where + ": missing value for mandatory property '" + property.getName() + "'");
                }
            }
            for (Reference reference : entity.getReferences()) {
                if (reference.isManyToOne() && !reference.isNullable()
                        && !row.getRawValues().containsKey(reference.getName())) {
                    errors.add(where + ": missing value for mandatory reference '" + reference.getName() + "'");
                }
            }
        }
    }

    private static void validateSeedPropertyValue(Property property, String value, String where,
                                                  List<String> errors) {
        if (property.isEnumType()) {
            if (!property.getEnumRef().hasLiteral(value)) {
                errors.add(where + ": property '" + property.getName() + "' value '" + value
                        + "' is not a literal of " + property.getEnumRef().getName());
            }
            return;
        }
        switch (property.getType()) {
            case "Integer", "Long" -> {
                if (!value.matches("-?\\d+")) {
                    errors.add(where + ": property '" + property.getName() + "' expects an integer, got '"
                            + value + "'");
                }
            }
            case "BigDecimal" -> {
                if (!value.matches("-?\\d+(\\.\\d+)?")) {
                    errors.add(where + ": property '" + property.getName() + "' expects a decimal, got '"
                            + value + "'");
                }
            }
            case "Boolean" -> {
                if (!value.equals("true") && !value.equals("false")) {
                    errors.add(where + ": property '" + property.getName() + "' expects true/false, got '"
                            + value + "'");
                }
            }
            case "LocalDate" -> {
                if (!value.matches("\\d{4}-\\d{2}-\\d{2}")) {
                    errors.add(where + ": property '" + property.getName() + "' expects yyyy-MM-dd, got '"
                            + value + "'");
                }
            }
            case "LocalDateTime" -> {
                if (!value.matches("\\d{4}-\\d{2}-\\d{2}[ T]\\d{2}:\\d{2}(:\\d{2})?")) {
                    errors.add(where + ": property '" + property.getName()
                            + "' expects yyyy-MM-dd HH:mm[:ss], got '" + value + "'");
                }
            }
            default -> {
            }
        }
    }

    /** Seed references point at the n-th seed row of the target entity (1-based). */
    private static void validateSeedRowNumber(Reference reference, String value, String where,
                                              List<String> errors) {
        if (!value.matches("\\d+")) {
            errors.add(where + ": reference '" + reference.getName()
                    + "' expects seed row number(s), got '" + value + "'");
            return;
        }
        int target = Integer.parseInt(value);
        int available = reference.getTarget().getSeedRows().size();
        if (target < 1 || target > available) {
            errors.add(where + ": reference '" + reference.getName() + "' points at row " + target + " of "
                    + reference.getTargetName() + ", which declares " + available + " seed row(s)");
        }
    }

    /** Turns validated seed rows into SQL literals and join-table rows for the templates. */
    private static void buildSeedData(Model model) {
        for (Entity entity : model.getEntities()) {
            if (entity.getSeedRows().isEmpty()) {
                continue;
            }

            List<Property> seededProperties = entity.getProperties().stream()
                    .filter(p -> usedInSeed(entity, p.getName()))
                    .toList();
            List<Reference> seededReferences = entity.getReferences().stream()
                    .filter(Reference::isManyToOne)
                    .filter(r -> usedInSeed(entity, r.getName()))
                    .toList();

            seededProperties.forEach(p -> entity.getSeedColumns().add(p.getColumnName()));
            seededReferences.forEach(r -> entity.getSeedColumns().add(r.getJoinColumn()));

            for (SeedRow row : entity.getSeedRows()) {
                for (Property property : seededProperties) {
                    row.addLiteral(sqlLiteral(property, row.getRawValues().get(property.getName())));
                }
                for (Reference reference : seededReferences) {
                    String value = row.getRawValues().get(reference.getName());
                    row.addLiteral(value == null ? "NULL" : value.trim());
                }
            }

            buildSeedLinks(entity);
        }
    }

    private static void buildSeedLinks(Entity entity) {
        for (Reference reference : entity.getReferences()) {
            if (!reference.isManyToMany() || !reference.isOwning()) {
                continue;
            }
            int leftId = 0;
            for (SeedRow row : entity.getSeedRows()) {
                leftId++;
                String value = row.getRawValues().get(reference.getName());
                if (value == null || value.isBlank()) {
                    continue;
                }
                for (String index : value.split(",")) {
                    entity.addSeedLink(new SeedLink(
                            reference.getName(),
                            reference.getJoinTable(),
                            entity.getTableName() + "_id",
                            reference.getTarget().getTableName() + "_id",
                            leftId,
                            Integer.parseInt(index.trim())));
                }
            }
        }
    }

    private static boolean usedInSeed(Entity entity, String name) {
        return entity.getSeedRows().stream().anyMatch(r -> r.getRawValues().containsKey(name));
    }

    private static String sqlLiteral(Property property, String value) {
        if (value == null) {
            return "NULL";
        }
        if (property.isEnumType() || property.getType().equals("String")) {
            return quote(value);
        }
        return switch (property.getType()) {
            case "LocalDate" -> "DATE " + quote(value);
            case "LocalDateTime" -> "TIMESTAMP " + quote(value.replace('T', ' '));
            default -> value;
        };
    }

    private static String quote(String value) {
        return "'" + value.replace("'", "''") + "'";
    }

    private static List<Element> children(Element parent, String tagName) {
        List<Element> result = new ArrayList<>();
        NodeList nodes = parent.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            if (nodes.item(i) instanceof Element el && el.getTagName().equals(tagName)) {
                result.add(el);
            }
        }
        return result;
    }

    private static String attr(Element el, String name, String defaultValue) {
        return el.hasAttribute(name) ? el.getAttribute(name) : defaultValue;
    }

    private static String requiredAttr(Element el, String name) {
        String value = attr(el, name, null);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required attribute '" + name + "' on <"
                    + el.getTagName() + ">");
        }
        return value;
    }

    /** MagicDraw UML primitives and portable XML names map to the same AdminGen types. */
    static String normalizeType(String type) {
        if (type == null) {
            return "String";
        }
        String n = type.trim();
        return switch (n.toLowerCase()) {
            case "int", "integer" -> "Integer";
            case "long" -> "Long";
            case "bool", "boolean" -> "Boolean";
            case "date" -> "LocalDate";
            case "datetime", "timestamp" -> "LocalDateTime";
            case "decimal", "number" -> "BigDecimal";
            case "str", "string" -> "String";
            default -> n;
        };
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private static boolean boolAttr(Element el, String name, boolean defaultValue) {
        return el.hasAttribute(name) ? Boolean.parseBoolean(el.getAttribute(name)) : defaultValue;
    }

    private static int intAttr(Element el, String name, int defaultValue) {
        return el.hasAttribute(name) ? Integer.parseInt(el.getAttribute(name)) : defaultValue;
    }

    private static Integer optionalInt(Element el, String name) {
        if (!el.hasAttribute(name) || el.getAttribute(name).isBlank()) {
            return null;
        }
        return Integer.parseInt(el.getAttribute(name));
    }
}
