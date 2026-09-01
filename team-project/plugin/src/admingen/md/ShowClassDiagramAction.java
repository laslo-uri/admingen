package admingen.md;

import java.awt.Point;
import java.awt.event.ActionEvent;
import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JOptionPane;

import com.nomagic.magicdraw.actions.MDAction;
import com.nomagic.magicdraw.core.Application;
import com.nomagic.magicdraw.core.Project;
import com.nomagic.magicdraw.core.project.ProjectDescriptorsFactory;
import com.nomagic.magicdraw.openapi.uml.ModelElementsManager;
import com.nomagic.magicdraw.openapi.uml.PresentationElementsManager;
import com.nomagic.magicdraw.openapi.uml.SessionManager;
import com.nomagic.magicdraw.uml.DiagramTypeConstants;
import com.nomagic.magicdraw.uml.symbols.DiagramPresentationElement;
import com.nomagic.magicdraw.uml.symbols.shapes.ShapeElement;
import com.nomagic.uml2.ext.jmi.helpers.ModelHelper;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Association;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Class;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Diagram;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Element;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Enumeration;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.NamedElement;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Package;
import com.nomagic.uml2.ext.magicdraw.classes.mdkernel.Property;
import com.nomagic.uml2.impl.ElementsFactory;

/**
 * Rebuilds a clean Class Diagram for Biblioteka: attributes visible, associations drawn,
 * tagged values hidden, sensible layout. Saves over metamodel/Biblioteka.mdzip when possible.
 */
@SuppressWarnings("serial")
public class ShowClassDiagramAction extends MDAction {

    private final File teamProjectRoot;

    public ShowClassDiagramAction(File teamProjectRoot) {
        super("ADMINGEN_SHOW_DIAGRAM", "Show Class Diagram", null, null);
        this.teamProjectRoot = teamProjectRoot;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        Project project = Application.getInstance().getProject();
        if (project == null) {
            JOptionPane.showMessageDialog(null, "Open Biblioteka.mdzip first.");
            return;
        }
        try {
            DiagramPresentationElement dpe = rebuildNiceDiagram(project);
            maybeSave(project);
            JOptionPane.showMessageDialog(null,
                    "Clean Class Diagram created"
                            + (dpe != null ? ": " + dpe.getName() : "")
                            + "\nAttributes + types shown; tagged values hidden.\n"
                            + "Save the project (Ctrl+S) if prompted.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null, "Failed:\n" + ex.getMessage());
            ex.printStackTrace();
        }
    }

    static DiagramPresentationElement rebuildNiceDiagram(Project project) throws Exception {
        Package domain = findPackage(project.getModel(), "Biblioteka");
        if (domain == null) {
            throw new IllegalStateException("Package 'Biblioteka' not found.");
        }

        Map<String, Class> classes = new HashMap<String, Class>();
        Enumeration status = null;
        for (Element el : domain.getOwnedElement()) {
            if (el instanceof Class) {
                classes.put(((Class) el).getName(), (Class) el);
            } else if (el instanceof Enumeration) {
                status = (Enumeration) el;
            }
        }

        CreateDemoModelAction.createSession(project);
        DiagramPresentationElement dpe;
        try {
            // Remove previous auto diagrams named Biblioteka / Untitled*
            removeOldDiagrams(domain);

            ensureVisualAssociations(project, domain, classes);

            ModelElementsManager mem = ModelElementsManager.getInstance();
            Diagram diagram = mem.createDiagram(DiagramTypeConstants.UML_CLASS_DIAGRAM, domain);
            diagram.setName("Biblioteka Domain");
            dpe = project.getDiagram(diagram);
            if (dpe == null) {
                return null;
            }

            PresentationElementsManager pem = PresentationElementsManager.getInstance();
            Map<String, ShapeElement> shapes = new HashMap<String, ShapeElement>();

            // Two-row layout; tagged values stay hidden.
            // Author -------- Book
            // Member -------- Loan -------- MembershipStatus
            place(pem, dpe, shapes, classes.get("Author"), 60, 50);
            place(pem, dpe, shapes, classes.get("Book"), 420, 50);
            place(pem, dpe, shapes, classes.get("Member"), 60, 300);
            place(pem, dpe, shapes, classes.get("Loan"), 420, 300);
            if (status != null) {
                place(pem, dpe, shapes, status, 780, 300);
            }

            // Draw only the dedicated diagram associations (diag_*), not every random link
            for (Element el : domain.getOwnedElement()) {
                if (!(el instanceof Association)) {
                    continue;
                }
                Association assoc = (Association) el;
                String an = assoc.getName();
                if (an == null || !an.startsWith("diag_")) {
                    continue;
                }
                Property e1 = ModelHelper.getFirstMemberEnd(assoc);
                Property e2 = ModelHelper.getSecondMemberEnd(assoc);
                if (e1 == null || e2 == null || e1.getType() == null || e2.getType() == null) {
                    continue;
                }
                ShapeElement s1 = shapes.get(e1.getType().getName());
                ShapeElement s2 = shapes.get(e2.getType().getName());
                if (s1 != null && s2 != null) {
                    try {
                        pem.createPathElement(assoc, s1, s2);
                    } catch (Throwable pathFailed) {
                        // Association may already be shown on the diagram.
                    }
                }
            }

            try {
                dpe.open();
            } catch (Throwable openFailed) {
                // Diagram is created even if the editor cannot open it right away.
            }
        } finally {
            CreateDemoModelAction.closeSession(project);
        }
        return dpe;
    }

    private void maybeSave(Project project) {
        try {
            File metamodel = null;
            if (teamProjectRoot != null) {
                metamodel = new File(teamProjectRoot, "metamodel");
            }
            if (metamodel != null && metamodel.isDirectory()) {
                File out = new File(metamodel, "Biblioteka.mdzip");
                Application.getInstance().getProjectsManager().saveProject(
                        ProjectDescriptorsFactory.createLocalProjectDescriptor(project, out), true);
                File profileCopy = new File(metamodel, "AdminGenProfile.mdzip");
                java.nio.file.Files.copy(out.toPath(), profileCopy.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Throwable saveFailed) {
            // Caller can save manually with Ctrl+S.
        }
    }

    private static void place(PresentationElementsManager pem, DiagramPresentationElement dpe,
                              Map<String, ShapeElement> shapes, NamedElement el, int x, int y)
            throws Exception {
        if (el == null) {
            return;
        }
        ShapeElement shape = pem.createShapeElement(el, dpe, true, new Point(x, y));
        beautifyShape(shape);
        shapes.put(el.getName(), shape);
    }

    private static void beautifyShape(ShapeElement shape) {
        if (shape == null) {
            return;
        }
        try {
            // Hide class-level tagged-value compartment
            Method setTv = shape.getClass().getMethod("setTaggedValuesDisplayMode", String.class);
            setTv.invoke(shape, "DO_NOT_DISPLAY");
        } catch (Throwable unavailable) {
            // API differs slightly across MagicDraw builds.
        }
        try {
            Method setStereo = shape.getClass().getMethod("setShowTaggedValuesStereotypes", boolean.class);
            setStereo.invoke(shape, Boolean.FALSE);
        } catch (Throwable unavailable) {
            // Optional display tweak.
        }

        // Attribute compartment: show name + type only (no «Stereo» / {tags})
        try {
            Method getHelper = shape.getClass().getMethod("getAttributesCompartmentHelper");
            Object helper = getHelper.invoke(shape);
            if (helper != null) {
                helper.getClass().getMethod("setSuppressAttributes", boolean.class)
                        .invoke(helper, Boolean.FALSE);
                try {
                    helper.getClass().getMethod("setShowType", boolean.class)
                            .invoke(helper, Boolean.TRUE);
                } catch (Throwable unavailable) {
                    // Method not present on this MagicDraw build.
                }
                try {
                    helper.getClass().getMethod("setShowAttributesVisibility", boolean.class)
                            .invoke(helper, Boolean.FALSE);
                } catch (Throwable unavailable) {
                    // Method not present on this MagicDraw build.
                }
                try {
                    helper.getClass().getMethod("setShowAttributesStereotype", boolean.class)
                            .invoke(helper, Boolean.FALSE);
                } catch (Throwable unavailable) {
                    // Method not present on this MagicDraw build.
                }
                try {
                    helper.getClass().getMethod("setShowAttributesProperties", boolean.class)
                            .invoke(helper, Boolean.FALSE);
                } catch (Throwable unavailable) {
                    // Method not present on this MagicDraw build.
                }
                try {
                    helper.getClass().getMethod("setShowAttributesConstraints", boolean.class)
                            .invoke(helper, Boolean.FALSE);
                } catch (Throwable unavailable) {
                    // Method not present on this MagicDraw build.
                }
                try {
                    helper.getClass().getMethod("setShowInitValue", boolean.class)
                            .invoke(helper, Boolean.FALSE);
                } catch (Throwable unavailable) {
                    // Method not present on this MagicDraw build.
                }
                try {
                    helper.getClass().getMethod("silentApply").invoke(helper);
                } catch (Throwable unavailable) {
                    // Method not present on this MagicDraw build.
                }
            }
        } catch (Throwable unavailable) {
            // Not every shape exposes a classifier attribute compartment.
        }

        // Suppress operations compartment
        try {
            Method getOps = shape.getClass().getMethod("getOperationsCompartmentHelper");
            Object ops = getOps.invoke(shape);
            if (ops != null) {
                try {
                    ops.getClass().getMethod("setSuppressMethods", boolean.class)
                            .invoke(ops, Boolean.TRUE);
                } catch (Throwable t) {
                    ops.getClass().getMethod("setSuppressCompartment", boolean.class)
                            .invoke(ops, Boolean.TRUE);
                }
                try {
                    ops.getClass().getMethod("silentApply").invoke(ops);
                } catch (Throwable unavailable) {
                    // Method not present on this MagicDraw build.
                }
            }
        } catch (Throwable unavailable) {
            // Operations helper is not available on every symbol type.
        }
    }

    private static void removeOldDiagrams(Package domain) throws Exception {
        ModelElementsManager mem = ModelElementsManager.getInstance();
        List<Diagram> toRemove = new ArrayList<Diagram>();
        for (Element el : domain.getOwnedElement()) {
            if (el instanceof Diagram) {
                Diagram d = (Diagram) el;
                String n = d.getName();
                if (n == null || n.startsWith("Untitled") || n.startsWith("Biblioteka")) {
                    toRemove.add(d);
                }
            }
        }
        for (Diagram d : toRemove) {
            try {
                mem.removeElement(d);
            } catch (Throwable removeFailed) {
                // Skip diagrams MagicDraw refuses to delete while locked.
            }
        }
    }

    /**
     * Adds real UML Associations (for drawing lines) without changing AdminGen property stereotypes.
     */
    private static void ensureVisualAssociations(Project project, Package domain, Map<String, Class> classes)
            throws Exception {
        ElementsFactory factory = project.getElementsFactory();
        ModelElementsManager mem = ModelElementsManager.getInstance();

        // Skip if we already created diagram associations
        for (Element el : domain.getOwnedElement()) {
            if (el instanceof Association && "diag_Author_Book".equals(((Association) el).getName())) {
                return;
            }
        }

        createAssoc(factory, mem, domain, classes, "diag_Author_Book", "Author", "Book", "authors", "books");
        createAssoc(factory, mem, domain, classes, "diag_Book_Loan", "Book", "Loan", "loans", "book");
        createAssoc(factory, mem, domain, classes, "diag_Member_Loan", "Member", "Loan", "loans", "member");

        Enumeration en = null;
        for (Element el : domain.getOwnedElement()) {
            if (el instanceof Enumeration) {
                en = (Enumeration) el;
                break;
            }
        }
        if (en != null && classes.get("Member") != null) {
            Association a = factory.createAssociationInstance();
            a.setName("diag_Member_Status");
            mem.addElement(a, domain);
            Property end1 = ModelHelper.getFirstMemberEnd(a);
            Property end2 = ModelHelper.getSecondMemberEnd(a);
            if (end1 != null && end2 != null) {
                end1.setType(classes.get("Member"));
                end1.setName("member");
                end2.setType(en);
                end2.setName("status");
            }
        }
    }

    private static void createAssoc(ElementsFactory factory, ModelElementsManager mem, Package domain,
                                    Map<String, Class> classes, String name,
                                    String type1, String type2, String end1Name, String end2Name)
            throws Exception {
        Class c1 = classes.get(type1);
        Class c2 = classes.get(type2);
        if (c1 == null || c2 == null) {
            return;
        }
        Association a = factory.createAssociationInstance();
        a.setName(name);
        mem.addElement(a, domain);
        Property end1 = ModelHelper.getFirstMemberEnd(a);
        Property end2 = ModelHelper.getSecondMemberEnd(a);
        if (end1 != null && end2 != null) {
            end1.setType(c1);
            end1.setName(end1Name != null ? end1Name : type1.toLowerCase());
            end2.setType(c2);
            end2.setName(end2Name != null ? end2Name : type2.toLowerCase());
        }
    }

    private static Package findPackage(Package root, String name) {
        if (root == null) {
            return null;
        }
        if (name.equals(root.getName())) {
            return root;
        }
        for (Element el : root.getOwnedElement()) {
            if (el instanceof Package) {
                Package found = findPackage((Package) el, name);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
