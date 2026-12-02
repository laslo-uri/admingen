package admingen;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import admingen.model.Entity;
import admingen.model.Enumeration;
import admingen.model.Model;
import admingen.parser.ModelParser;
import freemarker.template.Configuration;
import freemarker.template.Template;

/**
 * Loads a metamodel instance (XML), applies FreeMarker templates, and writes
 * Spring Boot, React, and SQL. Existing hand-written {@code *Service.java} files
 * are not overwritten (Generation Gap).
 *
 * <p>Before rendering, stale generated files are removed from the output
 * directory (see {@link #cleanStaleOutput}). Concrete services for entities that
 * are still in the model are kept, and {@code handwritten/} sources are copied
 * again on every run, so the Generation Gap survives the cleaning.
 *
 * <pre>
 *   java -cp "out;lib\freemarker-2.3.35.jar" admingen.Generator [model.xml] [templatesDir] [outputDir] [handwrittenDir]
 * </pre>
 */
public class Generator {

    public static void main(String[] args) throws Exception {
        File modelFile = new File(args.length > 0 ? args[0] : "models/library.xml");
        File templateDir = new File(args.length > 1 ? args[1] : "templates");
        File outputDir = new File(args.length > 2 ? args[2] : "generated/library");
        File handwrittenDir = args.length > 3 ? new File(args[3]) : null;

        System.out.println("AdminGen - model-driven CRUD generator");
        System.out.println("  model:       " + modelFile.getPath());
        System.out.println("  templates:   " + templateDir.getPath());
        System.out.println("  output:      " + outputDir.getPath());
        if (handwrittenDir != null) {
            System.out.println("  handwritten: " + handwrittenDir.getPath());
        }

        Model model = new ModelParser().parse(modelFile);
        generate(model, templateDir, outputDir, handwrittenDir);
    }

    /** Entry used by the XML CLI, the MagicDraw plugin, and the BESSER bridge. */
    public static void generate(Model model, File templateDir, File outputDir, File handwrittenDir) throws Exception {
        System.out.println("Parsed model '" + model.getName() + "': "
                + model.getEntities().size() + " entities, "
                + model.getEnumerations().size() + " enumerations. Validation OK.");

        Configuration cfg = new Configuration(Configuration.VERSION_2_3_32);
        cfg.setDirectoryForTemplateLoading(templateDir);
        cfg.setDefaultEncoding("UTF-8");
        cfg.setNumberFormat("computer");

        String packagePath = model.getBasePackage().replace('.', '/');
        File javaRoot = new File(outputDir, "backend/src/main/java/" + packagePath);
        File resourcesRoot = new File(outputDir, "backend/src/main/resources");
        File frontendRoot = new File(outputDir, "frontend");

        Map<String, Object> modelData = Map.of("model", model);

        cleanStaleOutput(model, outputDir, javaRoot);

        // Spring Boot project skeleton
        render(cfg, "pom.ftl", modelData, new File(outputDir, "backend/pom.xml"), true);
        render(cfg, "application.ftl", modelData,
                new File(javaRoot, model.getName() + "Application.java"), true);
        render(cfg, "application_properties.ftl", modelData,
                new File(resourcesRoot, "application.properties"), true);
        render(cfg, "cors_config.ftl", modelData,
                new File(javaRoot, "config/CorsConfig.java"), true);
        render(cfg, "rest_exception_handler.ftl", modelData,
                new File(javaRoot, "config/RestExceptionHandler.java"), true);
        render(cfg, "schema.ftl", modelData, new File(outputDir, "sql/schema.sql"), true);
        render(cfg, "data_sql.ftl", modelData, new File(resourcesRoot, "data.sql"), true);
        render(cfg, "schema.ftl", modelData, new File(resourcesRoot, "schema.sql"), true);

        // Hand-written sources first so they win over generated service stubs.
        copyHandwrittenSources(handwrittenDir, javaRoot);

        // Domain and API per entity / enum
        for (Enumeration enumeration : model.getEnumerations()) {
            render(cfg, "enumeration.ftl",
                    Map.of("model", model, "enumeration", enumeration),
                    new File(javaRoot, "model/" + enumeration.getName() + ".java"), true);
        }

        for (Entity entity : model.getEntities()) {
            Map<String, Object> data = new HashMap<>();
            data.put("model", model);
            data.put("entity", entity);

            render(cfg, "entity.ftl", data, new File(javaRoot, "model/" + entity.getName() + ".java"), true);
            render(cfg, "repository.ftl", data,
                    new File(javaRoot, "repository/" + entity.getName() + "Repository.java"), true);
            render(cfg, "service_abstract.ftl", data,
                    new File(javaRoot, "service/generated/Abstract" + entity.getName() + "Service.java"), true);
            // Do not overwrite an existing concrete service.
            render(cfg, "service_concrete.ftl", data,
                    new File(javaRoot, "service/" + entity.getName() + "Service.java"), false);
            render(cfg, "controller.ftl", data,
                    new File(javaRoot, "controller/" + entity.getName() + "Controller.java"), true);
        }

        // Model-specific React files; shared static sources are copied next.
        render(cfg, "frontend/package.json.ftl", modelData, new File(frontendRoot, "package.json"), true);
        render(cfg, "frontend/index.html.ftl", modelData, new File(frontendRoot, "index.html"), true);
        render(cfg, "frontend/App.tsx.ftl", modelData, new File(frontendRoot, "src/App.tsx"), true);
        copyStaticFiles(new File(templateDir, "frontend/static"), frontendRoot);
        render(cfg, "frontend/vite.config.ts.ftl", modelData, new File(frontendRoot, "vite.config.ts"), true);
        render(cfg, "frontend/config.ts.ftl", modelData, new File(frontendRoot, "src/config.ts"), true);
        writePostman(templateDir, modelData,
                new File(outputDir, "postman/" + model.getSlug() + ".postman_collection.json"));

        System.out.println("Generation finished successfully.");
        System.out.println("Next:");
        System.out.println("  Backend:  cd " + new File(outputDir, "backend").getPath()
                + " && mvn spring-boot:run   (port " + model.getServerPort() + ")");
        System.out.println("  Frontend: cd " + frontendRoot.getPath()
                + " && npm install && npm run dev   (http://127.0.0.1:" + model.getVitePort() + ")");
    }

    /** One AdminGen console with a tab per generated model. */
    public static void generateHub(List<Model> models, File templateDir, File outputDir) throws Exception {
        if (models == null || models.isEmpty()) {
            throw new IllegalArgumentException("Hub needs at least one model");
        }
        Configuration cfg = new Configuration(Configuration.VERSION_2_3_32);
        cfg.setDirectoryForTemplateLoading(templateDir);
        cfg.setDefaultEncoding("UTF-8");
        cfg.setNumberFormat("computer");

        Map<String, Object> data = Map.of("models", models);
        copyStaticFiles(new File(templateDir, "frontend/static"), outputDir);
        render(cfg, "hub/package.json.ftl", data, new File(outputDir, "package.json"), true);
        render(cfg, "hub/index.html.ftl", data, new File(outputDir, "index.html"), true);
        render(cfg, "hub/App.tsx.ftl", data, new File(outputDir, "src/App.tsx"), true);
        render(cfg, "hub/vite.config.ts.ftl", data, new File(outputDir, "vite.config.ts"), true);
        render(cfg, "hub/config.ts.ftl", data, new File(outputDir, "src/config.ts"), true);
        System.out.println("Hub ready: http://127.0.0.1:5100/  (tabs for "
                + models.size() + " showcases)");
    }

    /** Copies the model-independent part of the React app into the output. */
    private static void copyStaticFiles(File staticDir, File targetRoot) throws Exception {
        if (!staticDir.isDirectory()) {
            throw new IllegalStateException("Missing static frontend directory: " + staticDir.getPath());
        }
        Path source = staticDir.toPath();
        try (Stream<Path> files = Files.walk(source)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                File target = new File(targetRoot, source.relativize(file).toString());
                target.getParentFile().mkdirs();
                Files.copy(file, target.toPath(), StandardCopyOption.REPLACE_EXISTING);
                System.out.println("  copied    " + target.getPath());
            }
        }
    }

    /** Copies hand-written sources into the backend. Files in {@code handwritten/} win. */
    private static void copyHandwrittenSources(File handwrittenDir, File javaRoot) throws Exception {
        if (handwrittenDir == null || !handwrittenDir.isDirectory()) {
            return;
        }
        Path source = handwrittenDir.toPath();
        try (Stream<Path> files = Files.walk(source)) {
            List<Path> javaFiles = files.filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".java"))
                    .toList();
            for (Path file : javaFiles) {
                File target = new File(javaRoot, source.relativize(file).toString());
                target.getParentFile().mkdirs();
                Files.copy(file, target.toPath(), StandardCopyOption.REPLACE_EXISTING);
                System.out.println("  handwritten  " + target.getPath() + " (Generation Gap)");
            }
        }
    }

    /**
     * Writes the optional Postman collection into {@code <outputDir>/postman/}.
     * The template still lives in {@code legacy/postman/templates/}.
     */
    private static void writePostman(File templateDir, Map<String, Object> modelData, File dest)
            throws Exception {
        File legacyTemplates = new File(templateDir.getAbsoluteFile().getParentFile(), "legacy/postman/templates");
        if (!legacyTemplates.isDirectory()) {
            System.out.println("  skipped   Postman (no legacy/postman/templates)");
            return;
        }
        Configuration postmanCfg = new Configuration(Configuration.VERSION_2_3_32);
        postmanCfg.setDirectoryForTemplateLoading(legacyTemplates);
        postmanCfg.setDefaultEncoding("UTF-8");
        postmanCfg.setNumberFormat("computer");
        render(postmanCfg, "postman_collection.ftl", modelData, dest, true);
    }

    /**
     * Removes files that a previous run generated, so renamed or deleted entities
     * do not leave stale classes behind. Only generator-owned folders are touched
     * ({@code backend/src}, {@code sql}, {@code postman}, {@code frontend/src},
     * {@code frontend/public}); {@code node_modules}, {@code target}, {@code dist},
     * IDE files and lock files stay.
     *
     * <p>Kept on purpose: concrete {@code service/<Entity>Service.java} files whose
     * entity is still in the model (they may hold hand-written code and are never
     * overwritten). A concrete service of an entity that left the model is removed
     * only while it is still the untouched stub (no active {@code @Override});
     * otherwise it is kept and reported. Files from {@code handwritten/} are copied
     * in again after the cleaning.
     */
    static void cleanStaleOutput(Model model, File outputDir, File javaRoot) throws Exception {
        if (!outputDir.isDirectory()) {
            return;
        }
        Path serviceDir = new File(javaRoot, "service").toPath().toAbsolutePath().normalize();
        Set<String> keptServices = new HashSet<>();
        for (Entity entity : model.getEntities()) {
            keptServices.add(entity.getName() + "Service.java");
        }
        String[] owned = { "backend/src", "sql", "postman", "frontend/src", "frontend/public" };
        int removed = 0;
        for (String rel : owned) {
            Path root = new File(outputDir, rel).toPath();
            if (!Files.isDirectory(root)) {
                continue;
            }
            List<Path> paths;
            try (Stream<Path> walk = Files.walk(root)) {
                paths = walk.sorted(Comparator.reverseOrder()).toList();
            }
            for (Path path : paths) {
                if (Files.isDirectory(path)) {
                    try (Stream<Path> children = Files.list(path)) {
                        if (children.findAny().isEmpty()) {
                            Files.delete(path);
                        }
                    }
                    continue;
                }
                Path abs = path.toAbsolutePath().normalize();
                if (serviceDir.equals(abs.getParent()) && abs.getFileName().toString().endsWith("Service.java")) {
                    String name = abs.getFileName().toString();
                    if (keptServices.contains(name)) {
                        continue;
                    }
                    String text = Files.readString(abs, StandardCharsets.UTF_8);
                    if (text.lines().anyMatch(l -> l.trim().equals("@Override"))) {
                        System.out.println("  kept      " + abs + " (entity gone, but file has hand-written code)");
                        continue;
                    }
                }
                Files.delete(path);
                removed++;
            }
        }
        if (removed > 0) {
            System.out.println("  cleaned   " + removed + " previously generated file(s) in " + outputDir.getPath());
        }
    }

    /** When {@code overwrite} is false, an existing target file is left unchanged. */
    private static void render(Configuration cfg, String templateName,
                               Map<String, Object> data, File outFile, boolean overwrite) throws Exception {
        if (!overwrite && outFile.exists()) {
            System.out.println("  kept      " + outFile.getPath() + " (hand-written / already present)");
            return;
        }
        outFile.getParentFile().mkdirs();
        Template template = cfg.getTemplate(templateName);
        try (Writer out = new OutputStreamWriter(new FileOutputStream(outFile), StandardCharsets.UTF_8)) {
            template.process(data, out);
        }
        System.out.println("  generated " + outFile.getPath());
    }
}
