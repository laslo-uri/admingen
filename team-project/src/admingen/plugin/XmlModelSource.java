package admingen.plugin;

import java.io.File;

import admingen.model.Model;
import admingen.parser.ModelParser;

/** XML instance of the metamodel. */
public class XmlModelSource implements ModelSource {

    private final File modelFile;

    public XmlModelSource(File modelFile) {
        this.modelFile = modelFile;
    }

    @Override
    public Model load() throws Exception {
        return new ModelParser().parse(modelFile);
    }
}
