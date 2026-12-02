package admingen;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import admingen.model.Model;
import admingen.parser.ModelParser;

/**
 * Builds the AdminGen console: one React app with a tab per model XML in {@code models/}.
 *
 * <pre>
 *   java -cp "out;lib\freemarker-2.3.35.jar" admingen.HubGenerator [templates] [modelsDir] [outputDir]
 * </pre>
 */
public class HubGenerator {

    public static void main(String[] args) throws Exception {
        File templates = new File(args.length > 0 ? args[0] : "templates");
        File modelsDir = new File(args.length > 1 ? args[1] : "models");
        File output = new File(args.length > 2 ? args[2] : "generated/hub");

        File[] xmlFiles = modelsDir.listFiles((dir, name) ->
                name.endsWith(".xml") && !name.equals("from-magicdraw.xml"));
        if (xmlFiles == null || xmlFiles.length == 0) {
            throw new IllegalStateException("No showcase XML files in " + modelsDir.getPath());
        }
        Arrays.sort(xmlFiles, Comparator.comparing(File::getName));

        ModelParser parser = new ModelParser();
        List<Model> models = new ArrayList<>();
        for (File xml : xmlFiles) {
            models.add(parser.parse(xml));
        }
        System.out.println("AdminGen hub: " + models.size() + " model(s)");
        Generator.generateHub(models, templates, output);
    }
}
