package admingen.md;

import java.io.File;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Headless part of AdminGen → Generate: copy {@code <seed>} rows from
 * {@code models/{slug}.xml} onto a MagicDraw XML export so the demo has data.
 * No MagicDraw JARs. {@code main} is what {@code tests/test-magicdraw.ps1} runs.
 */
public final class SeedMerger {

    private SeedMerger() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("Usage: SeedMerger <exported.xml> [slug]");
            System.exit(2);
        }
        File xml = new File(args[0]);
        String slug = args.length > 1 ? args[1] : slugOf(modelNameFromXml(xml));
        mergeSeedsFromShowcase(xml, slug);
        System.out.println("SeedMerger: merged seeds for slug '" + slug + "' into " + xml.getPath());
    }

    static String modelNameFromXml(File xml) throws Exception {
        byte[] bytes = Files.readAllBytes(xml.toPath());
        String text = new String(bytes, StandardCharsets.UTF_8);
        String marker = "name=\"";
        int modelTag = text.indexOf("<model");
        if (modelTag < 0) {
            return "Library";
        }
        int nameAt = text.indexOf(marker, modelTag);
        if (nameAt < 0) {
            return "Library";
        }
        int start = nameAt + marker.length();
        int end = text.indexOf("\"", start);
        if (end < 0) {
            return "Library";
        }
        return text.substring(start, end);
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

    static String canonicalName(String name) {
        if ("Biblioteka".equalsIgnoreCase(name)) {
            return "Library";
        }
        return name;
    }

    /**
     * Seeds live on the portable XML showcases, not in UML. If
     * {@code models/{slug}.xml} exists, copy {@code <seed>} onto matching entities.
     */
    static void mergeSeedsFromShowcase(File exportedXml, String slug) throws Exception {
        File showcase = new File(exportedXml.getParentFile(), slug + ".xml");
        if (!showcase.isFile()) {
            return;
        }
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setExpandEntityReferences(false);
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
}
