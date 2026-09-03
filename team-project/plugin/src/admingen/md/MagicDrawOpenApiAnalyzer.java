package admingen.md;

import java.io.File;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import com.nomagic.magicdraw.core.Project;
import com.nomagic.uml2.ext.jmi.helpers.ModelHelper;
import com.nomagic.uml2.ext.jmi.helpers.StereotypesHelper;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Class;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Element;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Enumeration;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.EnumerationLiteral;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.NamedElement;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Package;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Property;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Type;
import com.nomagic.uml2.ext.magicdraw.mdprofiles.Stereotype;

/**
 * Walks MagicDraw UML with AdminGenProfile stereotypes and writes
 * the same XML schema consumed by {@code admingen.Generator} / ModelParser.
 */
public final class MagicDrawOpenApiAnalyzer {

    private MagicDrawOpenApiAnalyzer() {
    }

    public static void exportXml(Project project, File outXml) throws Exception {
        Package root = project.getModel();
        if (root == null) {
            throw new IllegalStateException("Project has no root model");
        }

        String modelName = resolveModelName(root);
        String basePackage = "com.ftn." + slugOf(modelName).replace("-", "");

        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<model name=\"").append(esc(modelName))
                .append("\" basePackage=\"").append(esc(basePackage)).append("\">\n\n");

        List<Package> packages = new ArrayList<Package>();
        packages.add(root);
        collectPackages(root, packages);

        for (int i = 0; i < packages.size(); i++) {
            Package pack = packages.get(i);
            for (Element el : pack.getOwnedElement()) {
                if (el instanceof Enumeration && hasStereo(el, "Enumeration")) {
                    appendEnumeration(xml, (Enumeration) el);
                }
            }
        }

        for (int i = 0; i < packages.size(); i++) {
            Package pack = packages.get(i);
            for (Element el : pack.getOwnedElement()) {
                if (el instanceof Class && hasStereo(el, "Entity")) {
                    appendEntity(xml, (Class) el);
                }
            }
        }

        xml.append("</model>\n");

        outXml.getParentFile().mkdirs();
        Writer w = new OutputStreamWriter(Files.newOutputStream(outXml.toPath()), StandardCharsets.UTF_8);
        try {
            w.write(xml.toString());
        } finally {
            w.close();
        }

        mergeSeedsFromShowcase(outXml, slugOf(modelName));
    }

    static String slugOf(String name) {
        if (name == null || name.length() == 0) {
            return "model";
        }
        StringBuilder slug = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (i > 0 && Character.isUpperCase(c) && Character.isLowerCase(name.charAt(i - 1))) {
                slug.append('-');
            }
            slug.append(Character.toLowerCase(c));
        }
        return slug.toString();
    }

    static String resolveModelName(Package root) {
        String rootName = nvl(root.getName(), "");
        if (isUsableModelName(rootName)) {
            return canonicalName(rootName);
        }
        for (Element el : root.getOwnedElement()) {
            if (el instanceof Package) {
                Package child = (Package) el;
                if (packageHasEntity(child)) {
                    return canonicalName(nvl(child.getName(), "Library"));
                }
            }
        }
        return "Library";
    }

    private static boolean packageHasEntity(Package pack) {
        for (Element el : pack.getOwnedElement()) {
            if (el instanceof Class && hasStereo(el, "Entity")) {
                return true;
            }
        }
        return false;
    }

    private static boolean isUsableModelName(String name) {
        if (name == null || name.trim().length() == 0) {
            return false;
        }
        if ("Data".equalsIgnoreCase(name) || "Model".equalsIgnoreCase(name)) {
            return false;
        }
        return true;
    }

    private static String canonicalName(String name) {
        if ("Biblioteka".equalsIgnoreCase(name)) {
            return "Library";
        }
        return name;
    }

    private static void appendEnumeration(StringBuilder xml, Enumeration en) {
        String name = requiredName(en, "Enumeration");
        String labelEn = firstNonBlank(tag(en, "Enumeration", "labelEn", null),
                tag(en, "Enumeration", "label", null), name);
        String labelSr = firstNonBlank(tag(en, "Enumeration", "labelSr", null), labelEn);
        xml.append("    <enumeration name=\"").append(esc(name))
                .append("\" label=\"").append(esc(labelEn))
                .append("\" labelEn=\"").append(esc(labelEn))
                .append("\" labelSr=\"").append(esc(labelSr)).append("\">\n");
        for (EnumerationLiteral lit : en.getOwnedLiteral()) {
            if (lit.getName() != null) {
                xml.append("        <literal name=\"").append(esc(lit.getName()))
                        .append("\" label=\"").append(esc(lit.getName())).append("\"/>\n");
            }
        }
        xml.append("    </enumeration>\n\n");
    }

    private static void appendEntity(StringBuilder xml, Class cl) {
        String name = requiredName(cl, "Class");
        String labelEn = firstNonBlank(tag(cl, "Entity", "labelEn", null),
                tag(cl, "Entity", "label", null), name);
        String labelSr = firstNonBlank(tag(cl, "Entity", "labelSr", null), labelEn);
        String plural = tag(cl, "Entity", "pluralLabel", name + "s");
        xml.append("    <entity name=\"").append(esc(name))
                .append("\" tableName=\"").append(esc(tag(cl, "Entity", "tableName", name.toLowerCase())))
                .append("\" label=\"").append(esc(labelEn))
                .append("\" labelEn=\"").append(esc(labelEn))
                .append("\" labelSr=\"").append(esc(labelSr))
                .append("\" pluralLabel=\"").append(esc(plural))
                .append("\">\n");

        Iterator<Property> it = ModelHelper.attributes(cl);
        while (it.hasNext()) {
            Property p = it.next();
            if (hasStereo(p, "PersistentProperty")) {
                appendProperty(xml, p);
            } else if (hasStereo(p, "ManyToOne") || hasStereo(p, "OneToMany") || hasStereo(p, "ManyToMany")) {
                appendReference(xml, p);
            }
        }
        xml.append("    </entity>\n\n");
    }

    private static void appendProperty(StringBuilder xml, Property p) {
        String name = requiredName(p, "Property");
        Type t = p.getType();
        String typeName = t != null && t.getName() != null ? t.getName() : "String";
        xml.append("        <property name=\"").append(esc(name))
                .append("\" type=\"").append(esc(typeName))
                .append("\" columnName=\"").append(esc(tag(p, "PersistentProperty", "columnName", name)))
                .append("\" nullable=\"").append(tagBool(p, "PersistentProperty", "nullable", true))
                .append("\" unique=\"").append(tagBool(p, "PersistentProperty", "unique", false))
                .append("\" length=\"").append(tagInt(p, "PersistentProperty", "length", 255)).append("\"");
        if (hasStereo(p, "Searchable")) {
            xml.append(" searchable=\"true\"");
        }
        if (hasStereo(p, "DisplayName")) {
            xml.append(" displayName=\"true\"");
        }
        xml.append("/>\n");
    }

    private static void appendReference(StringBuilder xml, Property p) {
        String name = requiredName(p, "Reference");
        Type t = p.getType();
        String target = t != null ? t.getName() : null;
        String kind = hasStereo(p, "ManyToOne") ? "ManyToOne"
                : hasStereo(p, "OneToMany") ? "OneToMany" : "ManyToMany";
        xml.append("        <reference name=\"").append(esc(name))
                .append("\" target=\"").append(esc(nvl(target, "")))
                .append("\" kind=\"").append(kind).append("\"");
        String mappedBy = tag(p, kind, "mappedBy", null);
        if (mappedBy != null) {
            xml.append(" mappedBy=\"").append(esc(mappedBy)).append("\"");
        }
        String joinTable = tag(p, kind, "joinTable", null);
        if (joinTable != null) {
            xml.append(" joinTable=\"").append(esc(joinTable)).append("\"");
        }
        String joinColumn = tag(p, kind, "joinColumn", null);
        if (joinColumn != null) {
            xml.append(" joinColumn=\"").append(esc(joinColumn)).append("\"");
        }
        String cascade = tag(p, kind, "cascade", null);
        if (cascade != null) {
            xml.append(" cascade=\"").append(esc(cascade)).append("\"");
        }
        xml.append(" fetch=\"").append(esc(tag(p, kind, "fetchType", "LAZY"))).append("\"");
        if ("ManyToOne".equals(kind)) {
            xml.append(" nullable=\"").append(tagBool(p, kind, "nullable", true)).append("\"");
        }
        xml.append("/>\n");
    }

    /**
     * Seeds are declared on the portable XML showcases, not in UML. If
     * {@code models/{slug}.xml} exists, copy {@code <seed>} blocks onto matching entities
     * so MagicDraw Generate produces a demoable app.
     */
    static void mergeSeedsFromShowcase(File exportedXml, String slug) throws Exception {
        File showcase = new File(exportedXml.getParentFile(), slug + ".xml");
        if (!showcase.isFile()) {
            return;
        }
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        Document exported = factory.newDocumentBuilder().parse(exportedXml);
        Document source = factory.newDocumentBuilder().parse(showcase);
        org.w3c.dom.Element exportedRoot = exported.getDocumentElement();
        org.w3c.dom.Element sourceRoot = source.getDocumentElement();
        NodeList sourceEntities = sourceRoot.getElementsByTagName("entity");
        NodeList exportedEntities = exportedRoot.getElementsByTagName("entity");
        boolean copied = false;
        for (int i = 0; i < exportedEntities.getLength(); i++) {
            org.w3c.dom.Element dest = (org.w3c.dom.Element) exportedEntities.item(i);
            String name = dest.getAttribute("name");
            org.w3c.dom.Element src = findEntityByName(sourceEntities, name);
            if (src == null) {
                continue;
            }
            org.w3c.dom.Element seed = firstChild(src, "seed");
            if (seed == null) {
                continue;
            }
            if (firstChild(dest, "seed") != null) {
                continue;
            }
            dest.appendChild(exported.importNode(seed, true));
            copied = true;
        }
        if (!copied) {
            return;
        }
        Transformer transformer = TransformerFactory.newInstance().newTransformer();
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no");
        Writer w = new OutputStreamWriter(Files.newOutputStream(exportedXml.toPath()), StandardCharsets.UTF_8);
        try {
            transformer.transform(new DOMSource(exported), new StreamResult(w));
        } finally {
            w.close();
        }
    }

    private static org.w3c.dom.Element findEntityByName(NodeList entities, String name) {
        for (int i = 0; i < entities.getLength(); i++) {
            org.w3c.dom.Element el = (org.w3c.dom.Element) entities.item(i);
            if (name.equals(el.getAttribute("name"))) {
                return el;
            }
        }
        return null;
    }

    private static org.w3c.dom.Element firstChild(org.w3c.dom.Element parent, String tag) {
        NodeList nodes = parent.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            Node node = nodes.item(i);
            if (node instanceof org.w3c.dom.Element && tag.equals(((org.w3c.dom.Element) node).getTagName())) {
                return (org.w3c.dom.Element) node;
            }
        }
        return null;
    }

    private static void collectPackages(Package pack, List<Package> out) {
        for (Element el : pack.getOwnedElement()) {
            if (el instanceof Package) {
                Package child = (Package) el;
                out.add(child);
                collectPackages(child, out);
            }
        }
    }

    private static boolean hasStereo(Element el, String name) {
        return StereotypesHelper.getAppliedStereotypeByString(el, name) != null;
    }

    private static String tag(Element el, String stereo, String tag, String def) {
        Stereotype st = StereotypesHelper.getAppliedStereotypeByString(el, stereo);
        if (st == null) {
            return def;
        }
        List<?> values = StereotypesHelper.getStereotypePropertyValue(el, st, tag);
        if (values == null || values.isEmpty() || values.get(0) == null) {
            return def;
        }
        return String.valueOf(values.get(0));
    }

    private static boolean tagBool(Element el, String stereo, String tag, boolean def) {
        String v = tag(el, stereo, tag, null);
        if (v == null) {
            return def;
        }
        return Boolean.parseBoolean(v);
    }

    private static int tagInt(Element el, String stereo, String tag, int def) {
        String v = tag(el, stereo, tag, null);
        if (v == null) {
            return def;
        }
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static String requiredName(NamedElement ne, String what) {
        if (ne.getName() == null || ne.getName().trim().length() == 0) {
            throw new IllegalStateException(what + " must have a name");
        }
        return ne.getName();
    }

    private static String nvl(String v, String def) {
        return v != null ? v : def;
    }

    private static String firstNonBlank(String a, String b, String c) {
        if (a != null && a.trim().length() > 0) {
            return a;
        }
        if (b != null && b.trim().length() > 0) {
            return b;
        }
        return c;
    }

    private static String firstNonBlank(String a, String b) {
        if (a != null && a.trim().length() > 0) {
            return a;
        }
        return b;
    }

    private static String esc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;");
    }
}
