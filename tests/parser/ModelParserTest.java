package admingen.parser;

import java.io.File;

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
