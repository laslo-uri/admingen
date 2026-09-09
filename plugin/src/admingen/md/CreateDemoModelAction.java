package admingen.md;

import java.awt.event.ActionEvent;
import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import javax.swing.JOptionPane;

import com.nomagic.magicdraw.actions.MDAction;
import com.nomagic.magicdraw.core.Application;
import com.nomagic.magicdraw.core.Project;
import com.nomagic.magicdraw.core.project.ProjectDescriptorsFactory;
import com.nomagic.magicdraw.openapi.uml.ModelElementsManager;
import com.nomagic.magicdraw.openapi.uml.SessionManager;
import com.nomagic.uml2.ext.jmi.helpers.StereotypesHelper;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Class;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Element;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Enumeration;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.EnumerationLiteral;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Package;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.PrimitiveType;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Property;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Type;
import com.nomagic.uml2.ext.magicdraw.mdprofiles.Profile;
import com.nomagic.uml2.ext.magicdraw.mdprofiles.Stereotype;
import com.nomagic.uml2.impl.ElementsFactory;

/**
 * Builds AdminGenProfile + Biblioteka demo in the open project and saves
 * {@code metamodel/Biblioteka.mdzip} (+ copy as {@code AdminGenProfile.mdzip}).
 */
@SuppressWarnings("serial")
public class CreateDemoModelAction extends MDAction {

    private final File teamProjectRoot;

    public CreateDemoModelAction(File teamProjectRoot) {
        super("ADMINGEN_CREATE_DEMO", "Create Demo Biblioteka Model", null, null);
        this.teamProjectRoot = teamProjectRoot;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        Project project = Application.getInstance().getProject();
        if (project == null) {
            JOptionPane.showMessageDialog(null,
                    "Open a blank MagicDraw project first (File → New Project), then run this again.");
            return;
        }

        File metamodelDir = resolveMetamodelDir();
        if (metamodelDir == null) {
            JOptionPane.showMessageDialog(null,
                    "Cannot find metamodel/.\nSet ADMINGEN_HOME to the AdminGen project root (the folder with generate.ps1).");
            return;
        }
        metamodelDir.mkdirs();

        try {
            createSession(project);
            try {
                buildModel(project);
            } finally {
                closeSession(project);
            }

            // Clean diagram (attributes + associations, no tagged-value clutter)
            ShowClassDiagramAction.rebuildNiceDiagram(project);

            File modelFile = new File(metamodelDir, "Biblioteka.mdzip");
            File profileFile = new File(metamodelDir, "AdminGenProfile.mdzip");
            saveAs(project, modelFile);
            Files.copy(modelFile.toPath(), profileFile.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);

            JOptionPane.showMessageDialog(null,
                    "AdminGen demo model created:\n"
                            + modelFile.getAbsolutePath() + "\n"
                            + profileFile.getAbsolutePath() + "\n\n"
                            + "Next: AdminGen → Generate AdminGen app");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null, "Create demo failed:\n" + ex.getMessage());
            ex.printStackTrace();
        }
    }

    /** Programmatic entry used by -Dadmingen.autobuild=true bootstrap. */
    public static void buildAndSave(Project project, File metamodelDir) throws Exception {
        metamodelDir.mkdirs();
        createSession(project);
        try {
            new CreateDemoModelAction(null).buildModel(project);
        } finally {
            closeSession(project);
        }
        // Build a proper Class Diagram (attributes + association lines + layout)
        ShowClassDiagramAction.rebuildNiceDiagram(project);

        File modelFile = new File(metamodelDir, "Biblioteka.mdzip");
        File profileFile = new File(metamodelDir, "AdminGenProfile.mdzip");
        saveAs(project, modelFile);
        Files.copy(modelFile.toPath(), profileFile.toPath(),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        Files.write(new File(metamodelDir, "nice-diagram.done").toPath(), "ok".getBytes("UTF-8"));
    }

    private File resolveMetamodelDir() {
        if (teamProjectRoot != null) {
            return new File(teamProjectRoot, "metamodel");
        }
        String home = System.getenv("ADMINGEN_HOME");
        if (home != null) {
            return new File(home, "metamodel");
        }
        return null;
    }

    private static void saveAs(Project project, File file) throws Exception {
        Application.getInstance().getProjectsManager().saveProject(
                ProjectDescriptorsFactory.createLocalProjectDescriptor(project, file), true);
    }

    static void createSession(Project project) {
        SessionManager sm = SessionManager.getInstance();
        try {
            sm.createSession(project, "AdminGen create demo model");
        } catch (Throwable t) {
            sm.createSession("AdminGen create demo model");
        }
    }

    static void closeSession(Project project) {
        SessionManager sm = SessionManager.getInstance();
        try {
            if (sm.isSessionCreated(project)) {
                sm.closeSession(project);
            }
        } catch (Throwable t) {
            try {
                if (sm.isSessionCreated()) {
                    sm.closeSession();
                }
            } catch (Throwable closeFailed) {
                // Session may already be closed by MagicDraw.
            }
        }
    }

    private void buildModel(Project project) throws Exception {
        ElementsFactory factory = project.getElementsFactory();
        Package root = project.getModel();
        if (root.getName() == null || "Data".equals(root.getName()) || "Model".equals(root.getName())) {
            root.setName("Library");
        }
        ModelElementsManager mem = ModelElementsManager.getInstance();

        Profile profile = factory.createProfileInstance();
        profile.setName("AdminGenProfile");
        mem.addElement(profile, root);

        Map<String, Stereotype> stereotypes = new HashMap<String, Stereotype>();
        stereotypes.put("Entity", createStereotype(factory, mem, profile, "Entity", "Class",
                new String[] {"tableName", "labelSr", "labelEn", "pluralLabel"}));
        stereotypes.put("PersistentProperty", createStereotype(factory, mem, profile, "PersistentProperty",
                "Property", new String[] {"columnName", "unique", "nullable", "length"}));
        stereotypes.put("Searchable", createStereotype(factory, mem, profile, "Searchable", "Property", null));
        stereotypes.put("DisplayName", createStereotype(factory, mem, profile, "DisplayName", "Property", null));
        stereotypes.put("Enumeration", createStereotype(factory, mem, profile, "Enumeration", "Enumeration",
                new String[] {"labelSr"}));
        stereotypes.put("ManyToOne", createStereotype(factory, mem, profile, "ManyToOne", "Property",
                new String[] {"fetchType", "cascade", "joinColumn", "nullable"}));
        stereotypes.put("OneToMany", createStereotype(factory, mem, profile, "OneToMany", "Property",
                new String[] {"mappedBy", "fetchType", "cascade"}));
        stereotypes.put("ManyToMany", createStereotype(factory, mem, profile, "ManyToMany", "Property",
                new String[] {"mappedBy", "joinTable", "fetchType"}));

        if (StereotypesHelper.canApplyProfile(root, profile)) {
            StereotypesHelper.applyProfile(root, profile);
        }

        Package types = factory.createPackageInstance();
        types.setName("AdminGenTypes");
        mem.addElement(types, root);
        PrimitiveType stringType = createPrimitive(factory, mem, types, "String");
        PrimitiveType intType = createPrimitive(factory, mem, types, "Integer");
        PrimitiveType dateType = createPrimitive(factory, mem, types, "LocalDate");

        Package domain = factory.createPackageInstance();
        domain.setName("Biblioteka");
        mem.addElement(domain, root);

        Enumeration status = factory.createEnumerationInstance();
        status.setName("MembershipStatus");
        mem.addElement(status, domain);
        applyStereo(status, stereotypes.get("Enumeration"));
        setTag(status, stereotypes.get("Enumeration"), "labelSr", "Status članstva");
        addLiteral(factory, mem, status, "ACTIVE");
        addLiteral(factory, mem, status, "EXPIRED");
        addLiteral(factory, mem, status, "BANNED");

        Class author = createEntity(factory, mem, domain, stereotypes, "Author", "author", "Autor", "Author", "Autori");
        Class book = createEntity(factory, mem, domain, stereotypes, "Book", "book", "Knjiga", "Book", "Knjige");
        Class member = createEntity(factory, mem, domain, stereotypes, "Member", "member", "Član", "Member", "Članovi");
        Class loan = createEntity(factory, mem, domain, stereotypes, "Loan", "loan", "Pozajmica", "Loan", "Pozajmice");

        addPersistent(factory, mem, author, stereotypes, "firstName", stringType, "first_name", false, false, 60, true, false);
        addPersistent(factory, mem, author, stereotypes, "lastName", stringType, "last_name", false, false, 60, true, true);
        addPersistent(factory, mem, author, stereotypes, "birthYear", intType, "birth_year", true, false, 255, false, false);

        addPersistent(factory, mem, book, stereotypes, "title", stringType, "title", false, false, 200, true, true);
        addPersistent(factory, mem, book, stereotypes, "isbn", stringType, "isbn", false, true, 20, true, false);
        addPersistent(factory, mem, book, stereotypes, "publishedYear", intType, "published_year", true, false, 255, false, false);
        addPersistent(factory, mem, book, stereotypes, "pageCount", intType, "page_count", true, false, 255, false, false);

        addPersistent(factory, mem, member, stereotypes, "cardNumber", stringType, "card_number", false, true, 20, true, false);
        addPersistent(factory, mem, member, stereotypes, "fullName", stringType, "full_name", false, false, 120, true, true);
        addPersistent(factory, mem, member, stereotypes, "email", stringType, "email", true, false, 120, false, false);
        addPersistent(factory, mem, member, stereotypes, "status", status, "status", false, false, 255, false, false);

        addPersistent(factory, mem, loan, stereotypes, "loanDate", dateType, "loan_date", false, false, 255, false, true);
        addPersistent(factory, mem, loan, stereotypes, "dueDate", dateType, "due_date", false, false, 255, false, false);
        addPersistent(factory, mem, loan, stereotypes, "returnDate", dateType, "return_date", true, false, 255, false, false);

        addRelation(factory, mem, author, stereotypes, "books", book, "ManyToMany", "authors", null, null, true);
        addRelation(factory, mem, book, stereotypes, "authors", author, "ManyToMany", null, "book_author", null, true);
        addRelation(factory, mem, book, stereotypes, "loans", loan, "OneToMany", "book", null, null, true);
        addRelation(factory, mem, member, stereotypes, "loans", loan, "OneToMany", "member", null, null, true);
        addRelation(factory, mem, loan, stereotypes, "book", book, "ManyToOne", null, null, "book_id", false);
        addRelation(factory, mem, loan, stereotypes, "member", member, "ManyToOne", null, null, "member_id", false);
        // Class diagram is created after the session by ShowClassDiagramAction.rebuildNiceDiagram
    }

    /**
     * Creates a Class Diagram under the Biblioteka package and places entity shapes on it.
     * Safe to call from an already-open project (session must be open).
     */
    static void createClassDiagram(Project project, Package domain, Element[] elements) throws Exception {
        ModelElementsManager mem = ModelElementsManager.getInstance();
        com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Diagram diagram = mem.createDiagram(
                com.nomagic.magicdraw.uml.DiagramTypeConstants.UML_CLASS_DIAGRAM, domain);
        diagram.setName("Biblioteka");

        com.nomagic.magicdraw.uml.symbols.DiagramPresentationElement dpe = project.getDiagram(diagram);
        if (dpe == null) {
            return;
        }
        com.nomagic.magicdraw.openapi.uml.PresentationElementsManager pem =
                com.nomagic.magicdraw.openapi.uml.PresentationElementsManager.getInstance();
        int x = 40;
        int y = 40;
        for (int i = 0; i < elements.length; i++) {
            if (elements[i] == null) {
                continue;
            }
            pem.createShapeElement(elements[i], dpe, true, new java.awt.Point(x, y));
            x += 220;
            if (x > 700) {
                x = 40;
                y += 180;
            }
        }
        try {
            dpe.open();
        } catch (Throwable openFailed) {
            // Diagram is created even if the editor cannot open it right away.
        }
    }

    /** Add / refresh a Class Diagram for an already-built Biblioteka package. */
    public static void ensureClassDiagram(Project project) throws Exception {
        ShowClassDiagramAction.rebuildNiceDiagram(project);
    }

    private Stereotype createStereotype(ElementsFactory factory, ModelElementsManager mem,
                                        Profile profile, String name, String metaClassName, String[] tags)
            throws Exception {
        Stereotype st = factory.createStereotypeInstance();
        st.setName(name);
        mem.addElement(st, profile);
        StereotypesHelper.deriveStereotypeFromMetaClassesByNames(st, Arrays.asList(new String[] { metaClassName }));

        if (tags != null) {
            for (int i = 0; i < tags.length; i++) {
                Property p = factory.createPropertyInstance();
                p.setName(tags[i]);
                mem.addElement(p, st);
            }
        }
        return st;
    }

    private Class createEntity(ElementsFactory factory, ModelElementsManager mem, Package domain,
                               Map<String, Stereotype> stereotypes, String name, String table,
                               String labelSr, String labelEn, String plural) throws Exception {
        Class cl = factory.createClassInstance();
        cl.setName(name);
        mem.addElement(cl, domain);
        Stereotype entity = stereotypes.get("Entity");
        applyStereo(cl, entity);
        setTag(cl, entity, "tableName", table);
        setTag(cl, entity, "labelSr", labelSr);
        setTag(cl, entity, "labelEn", labelEn);
        setTag(cl, entity, "pluralLabel", plural);
        return cl;
    }

    private void addPersistent(ElementsFactory factory, ModelElementsManager mem, Class owner,
                               Map<String, Stereotype> stereotypes, String name, Type type,
                               String column, boolean nullable, boolean unique, int length,
                               boolean searchable, boolean displayName) throws Exception {
        Property p = factory.createPropertyInstance();
        p.setName(name);
        p.setType(type);
        mem.addElement(p, owner);

        Stereotype pp = stereotypes.get("PersistentProperty");
        applyStereo(p, pp);
        setTag(p, pp, "columnName", column);
        setTag(p, pp, "nullable", Boolean.valueOf(nullable));
        setTag(p, pp, "unique", Boolean.valueOf(unique));
        setTag(p, pp, "length", Integer.valueOf(length));
        if (searchable) {
            applyStereo(p, stereotypes.get("Searchable"));
        }
        if (displayName) {
            applyStereo(p, stereotypes.get("DisplayName"));
        }
    }

    private void addRelation(ElementsFactory factory, ModelElementsManager mem, Class owner,
                             Map<String, Stereotype> stereotypes, String name, Type target,
                             String kind, String mappedBy, String joinTable, String joinColumn,
                             boolean nullable)
            throws Exception {
        Property p = factory.createPropertyInstance();
        p.setName(name);
        p.setType(target);
        mem.addElement(p, owner);

        Stereotype st = stereotypes.get(kind);
        applyStereo(p, st);
        if (mappedBy != null) {
            setTag(p, st, "mappedBy", mappedBy);
        }
        if (joinTable != null) {
            setTag(p, st, "joinTable", joinTable);
        }
        if (joinColumn != null) {
            setTag(p, st, "joinColumn", joinColumn);
        }
        String fetch = ("book".equals(name) && "ManyToOne".equals(kind)) ? "EAGER" : "LAZY";
        setTag(p, st, "fetchType", fetch);
        if ("ManyToOne".equals(kind)) {
            setTag(p, st, "nullable", Boolean.valueOf(nullable));
        }
    }

    private void addLiteral(ElementsFactory factory, ModelElementsManager mem, Enumeration en, String name)
            throws Exception {
        EnumerationLiteral lit = factory.createEnumerationLiteralInstance();
        lit.setName(name);
        mem.addElement(lit, en);
    }

    private PrimitiveType createPrimitive(ElementsFactory factory, ModelElementsManager mem, Package types, String name)
            throws Exception {
        PrimitiveType pt = factory.createPrimitiveTypeInstance();
        pt.setName(name);
        mem.addElement(pt, types);
        return pt;
    }

    private static void applyStereo(Element el, Stereotype st) {
        if (st != null && !StereotypesHelper.hasStereotype(el, st)) {
            StereotypesHelper.addStereotype(el, st);
        }
    }

    private static void setTag(Element el, Stereotype st, String tag, Object value) {
        if (st == null || value == null) {
            return;
        }
        try {
            StereotypesHelper.setStereotypePropertyValue(el, st, tag, value);
        } catch (Throwable ignored) {
            // tag may not resolve on a brand-new stereotype definition
        }
    }
}
