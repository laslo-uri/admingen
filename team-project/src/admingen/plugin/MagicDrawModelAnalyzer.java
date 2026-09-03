package admingen.plugin;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;

import admingen.model.Entity;
import admingen.model.EnumLiteral;
import admingen.model.Enumeration;
import admingen.model.Model;
import admingen.model.Property;
import admingen.model.Reference;
import admingen.parser.ModelParser;

/**
 * Walks a live MagicDraw UML model through reflection so this tree compiles
 * without MagicDraw JARs. The deployed plugin uses {@code admingen.md.MagicDrawOpenApiAnalyzer}.
 */
public class MagicDrawModelAnalyzer implements ModelSource {

    private final Object magicDrawProject; // com.nomagic.magicdraw.core.Project
    private final String basePackage;

    public MagicDrawModelAnalyzer(Object magicDrawProject) {
        this(magicDrawProject, null);
    }

    /** {@code basePackage} may be null; then it is derived from the model name. */
    public MagicDrawModelAnalyzer(Object magicDrawProject, String basePackage) {
        this.magicDrawProject = magicDrawProject;
        this.basePackage = basePackage;
    }

    @Override
    public Model load() throws Exception {
        if (magicDrawProject == null) {
            throw new IllegalStateException("MagicDraw project is null");
        }
        try {
            Class.forName("com.nomagic.uml2.ext.jmi.helpers.StereotypesHelper");
        } catch (ClassNotFoundException e) {
            throw new UnsupportedOperationException(
                    "MagicDraw OpenAPI JARs are not on the classpath. "
                            + "Use XmlModelSource / models/*.xml, or run from the MagicDraw plugin with "
                            + "MAGICDRAW_HOME=C:\\MagicDraw1703. Project=" + magicDrawProject, e);
        }

        Object root = invoke(magicDrawProject, "getModel");
        if (root == null) {
            throw new IllegalStateException("Project has no root model");
        }

        String modelName = canonicalModelName(requiredName(root, "Model"));
        Model model = new Model(modelName, basePackage != null
                ? basePackage
                : Model.packageOf(modelName));

        List<Object> packages = new ArrayList<>();
        packages.add(root);
        collectPackages(root, packages);

        for (Object pack : packages) {
            for (Object el : ownedElements(pack)) {
                if (isInstance(el, "com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Enumeration")
                        && hasStereotype(el, "Enumeration")) {
                    model.addEnumeration(toEnumeration(el));
                }
            }
        }

        for (Object pack : packages) {
            for (Object el : ownedElements(pack)) {
                if (isInstance(el, "com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Class")
                        && hasStereotype(el, "Entity")) {
                    model.addEntity(toEntity(el, model));
                }
            }
        }

        for (Entity entity : model.getEntities()) {
            for (Reference ref : entity.getReferences()) {
                ref.setTarget(model.findEntity(ref.getTargetName()));
            }
        }

        ModelParser.validate(model);
        return model;
    }

    private void collectPackages(Object pack, List<Object> out) throws Exception {
        for (Object el : ownedElements(pack)) {
            if (isInstance(el, "com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Package")) {
                out.add(el);
                collectPackages(el, out);
            }
        }
    }

    private Enumeration toEnumeration(Object umlEnum) throws Exception {
        String name = requiredName(umlEnum, "Enumeration");
        String labelEn = firstNonBlank(
                tagString(umlEnum, "Enumeration", "labelEn", null),
                tagString(umlEnum, "Enumeration", "label", null),
                name);
        String labelSr = firstNonBlank(tagString(umlEnum, "Enumeration", "labelSr", null), labelEn);
        Enumeration en = new Enumeration(name, labelEn, labelSr);
        Object literals = invoke(umlEnum, "getOwnedLiteral");
        if (literals instanceof Collection<?> col) {
            for (Object lit : col) {
                en.addLiteral(new EnumLiteral(
                        requiredName(lit, "EnumLiteral"),
                        stringOr(invoke(lit, "getName"), "")));
            }
        }
        return en;
    }

    private Entity toEntity(Object umlClass, Model model) throws Exception {
        String name = requiredName(umlClass, "Class");
        String labelEn = firstNonBlank(
                tagString(umlClass, "Entity", "labelEn", null),
                tagString(umlClass, "Entity", "label", null),
                name);
        String labelSr = firstNonBlank(tagString(umlClass, "Entity", "labelSr", null), labelEn);
        Entity entity = new Entity(
                name,
                tagString(umlClass, "Entity", "tableName", name.toLowerCase()),
                labelEn,
                labelSr,
                tagString(umlClass, "Entity", "pluralLabel", name + "s"),
                tagString(umlClass, "Entity", "pluralLabelSr", null));

        Iterator<?> attrs = attributes(umlClass);
        while (attrs.hasNext()) {
            Object p = attrs.next();
            if (hasStereotype(p, "PersistentProperty")) {
                entity.addProperty(toProperty(p, model));
            } else if (hasStereotype(p, "ManyToOne") || hasStereotype(p, "OneToMany")
                    || hasStereotype(p, "ManyToMany")) {
                entity.addReference(toReference(p));
            }
        }
        return entity;
    }

    private Property toProperty(Object p, Model model) throws Exception {
        String name = requiredName(p, "Property");
        Object type = invoke(p, "getType");
        String typeName = type != null ? stringOr(invoke(type, "getName"), "String") : "String";
        Property prop = new Property(
                name,
                typeName,
                tagString(p, "PersistentProperty", "columnName", name),
                tagBool(p, "PersistentProperty", "nullable", true),
                tagBool(p, "PersistentProperty", "unique", false),
                tagInt(p, "PersistentProperty", "length", 255),
                hasStereotype(p, "Searchable"),
                hasStereotype(p, "DisplayName"));
        prop.setEnumRef(model.findEnumeration(typeName));
        return prop;
    }

    private Reference toReference(Object p) throws Exception {
        String name = requiredName(p, "Reference");
        Object type = invoke(p, "getType");
        String target = type != null ? stringOr(invoke(type, "getName"), null) : null;
        String kind = hasStereotype(p, "ManyToOne") ? "ManyToOne"
                : hasStereotype(p, "OneToMany") ? "OneToMany" : "ManyToMany";
        String stereo = kind;
        return new Reference(
                name,
                target,
                kind,
                tagString(p, stereo, "mappedBy", null),
                tagString(p, stereo, "fetchType", "LAZY"),
                tagString(p, stereo, "cascade", null),
                tagBool(p, stereo, "nullable", true),
                tagString(p, stereo, "joinColumn", name + "_id"),
                tagString(p, stereo, "joinTable", null));
    }

    private static String canonicalModelName(String raw) {
        if (raw == null || raw.isBlank() || raw.equalsIgnoreCase("Data") || raw.equalsIgnoreCase("Model")) {
            return "Library";
        }
        if (raw.equalsIgnoreCase("Biblioteka")) {
            return "Library";
        }
        return raw;
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private static Iterator<?> attributes(Object umlClass) throws Exception {
        Class<?> helper = Class.forName("com.nomagic.uml2.ext.jmi.helpers.ModelHelper");
        Method m = helper.getMethod("attributes",
                Class.forName("com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Classifier"));
        return (Iterator<?>) m.invoke(null, umlClass);
    }

    private static boolean hasStereotype(Object element, String name) throws Exception {
        Class<?> helper = Class.forName("com.nomagic.uml2.ext.jmi.helpers.StereotypesHelper");
        Method m = helper.getMethod("getAppliedStereotypeByString",
                Class.forName("com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Element"), String.class);
        return m.invoke(null, element, name) != null;
    }

    private static String tagString(Object element, String stereo, String tag, String def) throws Exception {
        Object v = firstTagValue(element, stereo, tag);
        return v != null ? String.valueOf(v) : def;
    }

    private static boolean tagBool(Object element, String stereo, String tag, boolean def) throws Exception {
        Object v = firstTagValue(element, stereo, tag);
        if (v == null) {
            return def;
        }
        if (v instanceof Boolean b) {
            return b;
        }
        return Boolean.parseBoolean(String.valueOf(v));
    }

    private static int tagInt(Object element, String stereo, String tag, int def) throws Exception {
        Object v = firstTagValue(element, stereo, tag);
        if (v == null) {
            return def;
        }
        if (v instanceof Number n) {
            return n.intValue();
        }
        return Integer.parseInt(String.valueOf(v));
    }

    @SuppressWarnings("unchecked")
    private static Object firstTagValue(Object element, String stereo, String tag) throws Exception {
        Class<?> helper = Class.forName("com.nomagic.uml2.ext.jmi.helpers.StereotypesHelper");
        Class<?> elementCl = Class.forName("com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Element");
        Object st = helper.getMethod("getAppliedStereotypeByString", elementCl, String.class)
                .invoke(null, element, stereo);
        if (st == null) {
            return null;
        }
        List<?> values = (List<?>) helper.getMethod("getStereotypePropertyValue", elementCl,
                Class.forName("com.nomagic.uml2.ext.magicdraw.mdprofiles.Stereotype"), String.class)
                .invoke(null, element, st, tag);
        if (values == null || values.isEmpty()) {
            return null;
        }
        return values.get(0);
    }

    private static List<Object> ownedElements(Object pack) throws Exception {
        Object owned = invoke(pack, "getOwnedElement");
        List<Object> list = new ArrayList<>();
        if (owned instanceof Collection<?> col) {
            list.addAll(col);
        }
        return list;
    }

    private static boolean isInstance(Object o, String className) throws Exception {
        return Class.forName(className).isInstance(o);
    }

    private static Object invoke(Object target, String method) throws Exception {
        return target.getClass().getMethod(method).invoke(target);
    }

    private static String requiredName(Object named, String what) throws Exception {
        String n = stringOr(invoke(named, "getName"), null);
        if (n == null || n.isBlank()) {
            throw new IllegalStateException(what + " must have a name");
        }
        return n;
    }

    private static String stringOr(Object v, String def) {
        return v != null ? String.valueOf(v) : def;
    }
}
