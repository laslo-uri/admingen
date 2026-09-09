package admingen.plugin;

import admingen.model.Model;

/** Source of a metamodel instance for the generator. */
public interface ModelSource {
    Model load() throws Exception;
}
