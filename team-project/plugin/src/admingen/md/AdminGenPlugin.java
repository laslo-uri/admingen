package admingen.md;

import java.io.File;

import com.nomagic.actions.NMAction;
import com.nomagic.magicdraw.actions.ActionsConfiguratorsManager;
import com.nomagic.magicdraw.plugins.Plugin;

/** MagicDraw plugin: AdminGen menu (Create Demo Model, Generate). */
public class AdminGenPlugin extends Plugin {

    public static final String PLUGIN_ID = "rs.uns.ftn.admingen";

    private File teamProjectRoot;

    @Override
    public void init() {
        teamProjectRoot = resolveTeamProjectRoot();
        ActionsConfiguratorsManager.getInstance()
                .addMainMenuConfigurator(new MainMenuConfigurator(submenuActions()));
        ApplicationLog.info("AdminGen plugin loaded. ADMINGEN_HOME="
                + (teamProjectRoot != null ? teamProjectRoot.getAbsolutePath() : "(unset)"));

        File flag = new File(getDescriptor().getPluginDirectory(), "autobuild.flag");
        File niceFlag = new File(getDescriptor().getPluginDirectory(), "nice-diagram.flag");
        if (flag.isFile() || "true".equalsIgnoreCase(System.getProperty("admingen.autobuild"))) {
            if (flag.isFile()) {
                flag.delete();
            }
            scheduleAutobuild();
        } else if (niceFlag.isFile() || "true".equalsIgnoreCase(System.getProperty("admingen.nicediagram"))) {
            if (niceFlag.isFile()) {
                niceFlag.delete();
            }
            scheduleNiceDiagram();
        }
    }

    private void scheduleNiceDiagram() {
        final File root = teamProjectRoot;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final File doneMarker = new File(root, "metamodel/nice-diagram.done");
                try {
                    Thread.sleep(14000);
                    javax.swing.SwingUtilities.invokeAndWait(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                File mdzip = new File(root, "metamodel/Biblioteka.mdzip");
                                com.nomagic.magicdraw.core.project.ProjectsManager pm =
                                        com.nomagic.magicdraw.core.Application.getInstance().getProjectsManager();
                                pm.loadProject(
                                        com.nomagic.magicdraw.core.project.ProjectDescriptorsFactory
                                                .createProjectDescriptor(mdzip.toURI()),
                                        true);
                                com.nomagic.magicdraw.core.Project project =
                                        com.nomagic.magicdraw.core.Application.getInstance().getProject();
                                ShowClassDiagramAction.rebuildNiceDiagram(project);
                                pm.saveProject(
                                        com.nomagic.magicdraw.core.project.ProjectDescriptorsFactory
                                                .createLocalProjectDescriptor(project, mdzip),
                                        true);
                                java.nio.file.Files.copy(
                                        mdzip.toPath(),
                                        new File(root, "metamodel/AdminGenProfile.mdzip").toPath(),
                                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                                java.nio.file.Files.write(
                                        doneMarker.toPath(),
                                        "ok".getBytes("UTF-8"));
                                ApplicationLog.info("Nice diagram saved to " + mdzip.getAbsolutePath());
                            } catch (Exception ex) {
                                ApplicationLog.info("Nice diagram failed: " + ex.getMessage());
                                ex.printStackTrace();
                            }
                        }
                    });
                } catch (Exception ex) {
                    ex.printStackTrace();
                } finally {
                    try {
                        Thread.sleep(2500);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                    }
                    System.exit(0);
                }
            }
        }, "admingen-nice-diagram").start();
    }

    private void scheduleAutobuild() {
        final File root = teamProjectRoot;
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(12000);
                    javax.swing.SwingUtilities.invokeAndWait(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                com.nomagic.magicdraw.core.project.ProjectsManager pm =
                                        com.nomagic.magicdraw.core.Application.getInstance().getProjectsManager();
                                com.nomagic.magicdraw.core.Project project = pm.createProject();
                                File metamodel = new File(root, "metamodel");
                                CreateDemoModelAction.buildAndSave(project, metamodel);
                                ApplicationLog.info("Autobuild saved mdzip under " + metamodel.getAbsolutePath());
                            } catch (Exception ex) {
                                ApplicationLog.info("Autobuild failed: " + ex.getMessage());
                                ex.printStackTrace();
                            }
                        }
                    });
                } catch (Exception ex) {
                    ex.printStackTrace();
                } finally {
                    try {
                        Thread.sleep(2000);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                    }
                    System.exit(0);
                }
            }
        }, "admingen-autobuild").start();
    }

    private NMAction[] submenuActions() {
        return new NMAction[] {
                new CreateDemoModelAction(teamProjectRoot),
                new ShowClassDiagramAction(teamProjectRoot),
                new AdminGenGenerateAction(teamProjectRoot)
        };
    }

    private File resolveTeamProjectRoot() {
        String env = System.getenv("ADMINGEN_HOME");
        if (env != null && env.trim().length() > 0) {
            File f = new File(env.trim());
            if (f.isDirectory() && new File(f, "generate.ps1").exists()) {
                return f;
            }
        }
        // Walk up from the plugin directory looking for generate.ps1
        File pluginDir = getDescriptor().getPluginDirectory();
        if (pluginDir != null) {
            File cursor = pluginDir;
            for (int i = 0; i < 8 && cursor != null; i++) {
                if (new File(cursor, "generate.ps1").exists()) {
                    try {
                        return cursor.getCanonicalFile();
                    } catch (Exception e) {
                        return cursor;
                    }
                }
                cursor = cursor.getParentFile();
            }
        }
        return null;
    }

    @Override
    public boolean close() {
        return true;
    }

    @Override
    public boolean isSupported() {
        return true;
    }

    /** Writes to the MagicDraw GUI log when available. */
    static final class ApplicationLog {
        static void info(String msg) {
            try {
                com.nomagic.magicdraw.core.Application.getInstance().getGUILog().log("[AdminGen] " + msg);
            } catch (Throwable t) {
                System.out.println("[AdminGen] " + msg);
            }
        }
    }
}
