package admingen.md;

import java.io.File;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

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

        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<model name=\"").append(esc(nvl(root.getName(), "Library")))
                .append("\" basePackage=\"com.ftn.library\">\n\n");

        List<Package> packages = new ArrayList<Package>();
        packages.add(root);
        collectPackages(root, packages);

        for (Package pack : packages) {
            for (Element el : pack.getOwnedElement()) {
                if (el instanceof Enumeration && hasStereo(el, "Enumeration")) {
                    appendEnumeration(xml, (Enumeration) el);
                }
            }
        }

        for (Package pack : packages) {
            for (Element el : pack.getOwnedElement()) {
                if (el instanceof Class && hasStereo(el, "Entity")) {
                    appendEntity(xml, (Class) el);
                }
            }
        }

        xml.append("</model>\n");

        outXml.getParentFile().mkdirs();
        try (Writer w = new OutputStreamWriter(Files.newOutputStream(outXml.toPath()), StandardCharsets.UTF_8)) {
            w.write(xml.toString());
        }
    }

    private static void appendEnumeration(StringBuilder xml, Enumeration en) {
        String name = requiredName(en, "Enumeration");
        String label = tag(en, "Enumeration", "labelSr", name);
        xml.append("    <enumeration name=\"").append(esc(name))
                .append("\" labelSr=\"").append(esc(label)).append("\">\n");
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
        xml.append("    <entity name=\"").append(esc(name))
                .append("\" tableName=\"").append(esc(tag(cl, "Entity", "tableName", name.toLowerCase())))
                .append("\" labelSr=\"").append(esc(tag(cl, "Entity", "labelSr", name)))
                .append("\" labelEn=\"").append(esc(tag(cl, "Entity", "labelEn", name)))
                .append("\" pluralLabel=\"").append(esc(tag(cl, "Entity", "pluralLabel", name + "s")))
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
        String fetch = tag(p, kind, "fetchType", "LAZY");
        if (fetch != null) {
            xml.append(" fetch=\"").append(esc(fetch)).append("\"");
        }
        xml.append("/>\n");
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
        if (ne.getName() == null || ne.getName().trim().isEmpty()) {
            throw new IllegalStateException(what + " must have a name");
        }
        return ne.getName();
    }

    private static String nvl(String v, String def) {
        return v != null ? v : def;
    }

    private static String esc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;");
    }
}
