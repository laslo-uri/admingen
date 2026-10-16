package admingen.parser;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import admingen.model.Entity;
import admingen.model.Model;

/** Headless checks for ModelParser (no JUnit). Exit 1 on failure. */
public class ModelParserTest {

    private static int failed;

    public static void main(String[] args) throws Exception {
        File fixtures = new File(args.length > 0 ? args[0] : "tests/parser/fixtures");
        File models = new File(args.length > 1 ? args[1] : "models");

        testShowcase(new File(models, "library.xml"), "Library", 4);
        testShowcase(new File(models, "student-office.xml"), "StudentOffice", 5);
        testShowcase(new File(models, "event-ticketing.xml"), "EventTicketing", 5);
        testLabelSrFallback(new File(fixtures, "label-sr-only.xml"));
        testMappedByRejected(new File(fixtures, "bad-mappedby.xml"));
        testFkOrder(new File(fixtures, "fk-order.xml"));
        check("UML int type", "Integer".equals(ModelParser.normalizeType("int")));
        check("UML date type", "LocalDate".equals(ModelParser.normalizeType("date")));
        testValidationRules();

        if (failed > 0) {
            System.out.println("ModelParserTest: " + failed + " failed");
            System.exit(1);
        }
        System.out.println("ModelParserTest: all passed");
    }

    private static void testShowcase(File xml, String name, int entities) throws Exception {
        Model model = new ModelParser().parse(xml);
        check(name + " name", name.equals(model.getName()));
        check(name + " entities", model.getEntities().size() == entities);
        check(name + " basePackage", model.getBasePackage() != null && !model.getBasePackage().isBlank());
    }

    private static void testLabelSrFallback(File xml) throws Exception {
        Model model = new ModelParser().parse(xml);
        Entity item = model.findEntity("Item");
        check("labelSr becomes label", "Stavka".equals(item.getLabel()));
        check("labelSr stored", "Stavka".equals(item.getLabelSr()));
        check("enum labelSr", "Vrsta".equals(model.findEnumeration("Kind").getLabel()));
    }

    private static void testMappedByRejected(File xml) {
        try {
            new ModelParser().parse(xml);
            fail("mappedBy should fail validation");
        } catch (IllegalStateException ex) {
            check("mappedBy error mentions noSuchEnd", ex.getMessage().contains("noSuchEnd"));
        } catch (Exception ex) {
            fail("mappedBy: unexpected " + ex);
        }
    }

    private static void testFkOrder(File xml) throws Exception {
        Model model = new ModelParser().parse(xml);
        check("Parent before Child for DDL",
                "Parent".equals(model.getEntities().get(0).getName())
                        && "Child".equals(model.getEntities().get(1).getName()));
    }

    /** One minimal valid entity body; negative cases below break exactly one rule each. */
    private static final String OK_PROPS =
            "<property name=\"name\" type=\"String\" nullable=\"false\" displayName=\"true\"/>";

    /** Negative cases: every check in ModelParser.parse / validate must reject a broken model. */
    private static void testValidationRules() throws Exception {
        // Baseline: the minimal model itself is valid.
        try {
            parseXml(model("<entity name=\"A\">" + OK_PROPS + "</entity>"));
            check("minimal model is valid", true);
        } catch (Exception ex) {
            fail("minimal model is valid: " + ex.getMessage());
        }

        // Document shape and required attributes
        expectInvalid("root must be <model>", "<?xml version=\"1.0\"?><notmodel name=\"X\"/>",
                "Root element must be <model>");
        expectInvalid("model name required", "<?xml version=\"1.0\"?><model/>",
                "Missing required attribute 'name'");
        expectInvalid("DOCTYPE rejected",
                "<?xml version=\"1.0\"?><!DOCTYPE model [<!ENTITY x \"y\">]><model name=\"X\"/>",
                "DOCTYPE");
        expectInvalid("property type required",
                model("<entity name=\"A\"><property name=\"name\" displayName=\"true\"/></entity>"),
                "Missing required attribute 'type'");
        expectInvalid("reference kind required",
                model("<entity name=\"A\">" + OK_PROPS + "<reference name=\"b\" target=\"A\"/></entity>"),
                "Missing required attribute 'kind'");
        try {
            ModelParser.validate(new Model("X", " "));
            fail("basePackage required: expected rejection");
        } catch (IllegalStateException ex) {
            check("basePackage required", ex.getMessage().contains("basePackage is required"));
        }

        // Entities and members
        expectInvalid("duplicate entity name",
                model("<entity name=\"A\" tableName=\"a1\">" + OK_PROPS + "</entity>"
                        + "<entity name=\"A\" tableName=\"a2\">" + OK_PROPS + "</entity>"),
                "Duplicate entity name: A");
        expectInvalid("duplicate table name",
                model("<entity name=\"A\" tableName=\"t\">" + OK_PROPS + "</entity>"
                        + "<entity name=\"B\" tableName=\"t\">" + OK_PROPS + "</entity>"),
                "Duplicate table name: t");
        expectInvalid("displayName missing",
                model("<entity name=\"A\"><property name=\"name\" type=\"String\"/></entity>"),
                "exactly one displayName property (has 0)");
        expectInvalid("displayName twice",
                model("<entity name=\"A\">" + OK_PROPS
                        + "<property name=\"code\" type=\"String\" displayName=\"true\"/></entity>"),
                "exactly one displayName property (has 2)");
        expectInvalid("duplicate property",
                model("<entity name=\"A\">" + OK_PROPS + "<property name=\"name\" type=\"Integer\"/></entity>"),
                "duplicate property 'name'");
        expectInvalid("unknown type",
                model("<entity name=\"A\">" + OK_PROPS + "<property name=\"x\" type=\"Money\"/></entity>"),
                "unknown type 'Money'");
        expectInvalid("reference name clashes with property",
                model("<entity name=\"A\">" + OK_PROPS
                        + "<reference name=\"name\" target=\"A\" kind=\"ManyToOne\"/></entity>"),
                "duplicate member 'name'");
        expectInvalid("unknown reference target",
                model("<entity name=\"A\">" + OK_PROPS
                        + "<reference name=\"b\" target=\"Nope\" kind=\"ManyToOne\"/></entity>"),
                "target entity 'Nope' does not exist");
        expectInvalid("OneToMany needs mappedBy",
                model("<entity name=\"A\">" + OK_PROPS
                        + "<reference name=\"bs\" target=\"B\" kind=\"OneToMany\"/></entity>"
                        + "<entity name=\"B\">" + OK_PROPS
                        + "<reference name=\"a\" target=\"A\" kind=\"ManyToOne\"/></entity>"),
                "OneToMany requires mappedBy");
        expectInvalid("owning ManyToMany needs joinTable",
                model("<entity name=\"A\">" + OK_PROPS
                        + "<reference name=\"bs\" target=\"B\" kind=\"ManyToMany\"/></entity>"
                        + "<entity name=\"B\">" + OK_PROPS
                        + "<reference name=\"as\" target=\"A\" kind=\"ManyToMany\" mappedBy=\"bs\"/></entity>"),
                "owning ManyToMany requires joinTable");

        // Seed rows: %s is replaced by the attribute(s) under test.
        String seeded = "<enumeration name=\"Kind\"><literal name=\"BIG\"/></enumeration>"
                + "<entity name=\"P\">" + OK_PROPS + "<seed><row name=\"p1\"/></seed></entity>"
                + "<entity name=\"A\">" + OK_PROPS
                + "<property name=\"n\" type=\"Integer\"/>"
                + "<property name=\"d\" type=\"BigDecimal\"/>"
                + "<property name=\"b\" type=\"Boolean\"/>"
                + "<property name=\"day\" type=\"LocalDate\"/>"
                + "<property name=\"at\" type=\"LocalDateTime\"/>"
                + "<property name=\"kind\" type=\"Kind\"/>"
                + "<reference name=\"p\" target=\"P\" kind=\"ManyToOne\" nullable=\"false\"/>"
                + "<seed><row name=\"a1\" %s/></seed></entity>";
        try {
            parseXml(model(String.format(seeded, "p=\"1\" n=\"3\" d=\"2.50\" b=\"true\" day=\"2026-10-16\""
                    + " at=\"2026-10-16 10:30\" kind=\"BIG\"")));
            check("valid seed row accepted", true);
        } catch (Exception ex) {
            fail("valid seed row accepted: " + ex.getMessage());
        }
        expectInvalid("seed unknown attribute", model(String.format(seeded, "p=\"1\" colour=\"red\"")),
                "unknown attribute 'colour'");
        expectInvalid("seed integer", model(String.format(seeded, "p=\"1\" n=\"1.5\"")), "expects an integer");
        expectInvalid("seed decimal", model(String.format(seeded, "p=\"1\" d=\"abc\"")), "expects a decimal");
        expectInvalid("seed boolean", model(String.format(seeded, "p=\"1\" b=\"yes\"")), "expects true/false");
        expectInvalid("seed date", model(String.format(seeded, "p=\"1\" day=\"16.10.2026\"")),
                "expects yyyy-MM-dd");
        expectInvalid("seed datetime", model(String.format(seeded, "p=\"1\" at=\"2026-10-16\"")),
                "expects yyyy-MM-dd HH:mm");
        expectInvalid("seed enum literal", model(String.format(seeded, "p=\"1\" kind=\"SMALL\"")),
                "is not a literal of Kind");
        expectInvalid("seed row number not numeric", model(String.format(seeded, "p=\"x\"")),
                "expects seed row number");
        expectInvalid("seed row number out of range", model(String.format(seeded, "p=\"2\"")),
                "points at row 2 of P");
        expectInvalid("seed missing mandatory reference", model(String.format(seeded, "")),
                "missing value for mandatory reference 'p'");
        expectInvalid("seed missing mandatory property",
                model("<entity name=\"A\">" + OK_PROPS + "<seed><row/></seed></entity>"),
                "missing value for mandatory property 'name'");
        expectInvalid("seed inverse side",
                model("<entity name=\"A\">" + OK_PROPS
                        + "<reference name=\"bs\" target=\"B\" kind=\"OneToMany\" mappedBy=\"a\"/>"
                        + "<seed><row name=\"a1\" bs=\"1\"/></seed></entity>"
                        + "<entity name=\"B\">" + OK_PROPS
                        + "<reference name=\"a\" target=\"A\" kind=\"ManyToOne\"/></entity>"),
                "inverse side and cannot be seeded");
    }

    private static String model(String body) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?><model name=\"Neg\" basePackage=\"com.ftn.neg\">"
                + body + "</model>";
    }

    private static Model parseXml(String xml) throws Exception {
        File tmp = File.createTempFile("admingen-neg", ".xml");
        try {
            Files.writeString(tmp.toPath(), xml, StandardCharsets.UTF_8);
            return new ModelParser().parse(tmp);
        } finally {
            tmp.delete();
        }
    }

    private static void expectInvalid(String name, String xml, String expected) {
        try {
            parseXml(xml);
            fail(name + ": expected rejection");
        } catch (Exception ex) {
            String msg = String.valueOf(ex.getMessage());
            if (msg.contains(expected)) {
                check(name, true);
            } else {
                fail(name + ": message did not mention '" + expected + "': " + msg);
            }
        }
    }

    private static void check(String msg, boolean ok) {
        if (ok) {
            System.out.println("  OK   " + msg);
        } else {
            fail(msg);
        }
    }

    private static void fail(String msg) {
        failed++;
        System.out.println("  FAIL " + msg);
    }
}
