package admingen.md;

import java.awt.event.ActionEvent;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.JOptionPane;

import com.nomagic.magicdraw.actions.MDAction;
import com.nomagic.magicdraw.core.Application;
import com.nomagic.magicdraw.core.Project;

/**
 * AdminGen → Generate: export stereotyped UML to XML, then run generate.ps1
 * with an external JDK (MagicDraw 17 ships Java 8; the FreeMarker generator needs 17+).
 */
@SuppressWarnings("serial")
public class AdminGenGenerateAction extends MDAction {

    private final File teamProjectRoot;

    public AdminGenGenerateAction(File teamProjectRoot) {
        super("ADMINGEN_GENERATE", "Generate AdminGen app", null, null);
        this.teamProjectRoot = teamProjectRoot;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        Project project = Application.getInstance().getProject();
        if (project == null) {
            JOptionPane.showMessageDialog(null, "Open an AdminGen / Biblioteka project first.");
            return;
        }
        if (teamProjectRoot == null || !new File(teamProjectRoot, "generate.ps1").isFile()) {
            JOptionPane.showMessageDialog(null,
                    "ADMINGEN_HOME is not set to the AdminGen root (generate.ps1 missing).");
            return;
        }
        try {
            File xml = new File(teamProjectRoot, "models/from-magicdraw.xml");
            MagicDrawOpenApiAnalyzer.exportXml(project, xml);

            String slug = slugFromXml(xml);
            File outDir = new File(teamProjectRoot, "generated/" + slug);
            int code = runGenerate(xml, outDir, slug);
            if (code == 0) {
                JOptionPane.showMessageDialog(null,
                        "AdminGen generation finished.\n"
                                + "Model XML: " + xml.getAbsolutePath() + "\n"
                                + "Output: " + outDir.getAbsolutePath() + "\n"
                                + "Run: .\\run.ps1 " + slug);
            } else {
                JOptionPane.showMessageDialog(null,
                        "generate.ps1 exited with code " + code + ".\n"
                                + "Check MagicDraw messages / console. XML was written to:\n"
                                + xml.getAbsolutePath());
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null, "AdminGen failed:\n" + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private int runGenerate(File xml, File outDir, String slug) throws Exception {
        File ps1 = new File(teamProjectRoot, "generate.ps1");
        List<String> cmd = new ArrayList<String>();
        cmd.add("powershell.exe");
        cmd.add("-NoProfile");
        cmd.add("-ExecutionPolicy");
        cmd.add("Bypass");
        cmd.add("-File");
        cmd.add(ps1.getAbsolutePath());
        cmd.add(xml.getAbsolutePath());
        cmd.add(new File(teamProjectRoot, "templates").getAbsolutePath());
        cmd.add(outDir.getAbsolutePath());
        File handwritten = new File(teamProjectRoot, "handwritten/" + slug);
        if (handwritten.isDirectory()) {
            cmd.add(handwritten.getAbsolutePath());
        }

        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.directory(teamProjectRoot);
        pb.redirectErrorStream(true);
        Process p = pb.start();
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8));
        String line;
        while ((line = reader.readLine()) != null) {
            Application.getInstance().getGUILog().log("[AdminGen] " + line);
        }
        return p.waitFor();
    }

    private static String slugFromXml(File xml) throws Exception {
        byte[] bytes = Files.readAllBytes(xml.toPath());
        String text = new String(bytes, StandardCharsets.UTF_8);
        Matcher matcher = Pattern.compile("<model\\s+[^>]*name=\"([^\"]+)\"").matcher(text);
        String name = matcher.find() ? matcher.group(1) : "Library";
        return MagicDrawOpenApiAnalyzer.slugOf(name);
    }
}
