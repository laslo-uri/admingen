package ${model.basePackage}.service;

import org.springframework.stereotype.Service;

import ${model.basePackage}.model.${entity.name};
import ${model.basePackage}.repository.${entity.name}Repository;
import ${model.basePackage}.service.generated.Abstract${entity.name}Service;

/**
 * Hand-extendable service class for ${entity.name} (${entity.label}).
 * The generator writes this file ONLY when it does not exist, so hand-written changes
 * survive regeneration. Override beforeSave / afterSave / beforeDelete / afterDelete as needed.
 */
@Service
public class ${entity.name}Service extends Abstract${entity.name}Service {

    public ${entity.name}Service(${entity.name}Repository repository) {
        super(repository);
    }

    // Hook overrides (hand-written changes). The ADMIN_GEN_MANUAL_* lines below are
    // visual markers only: the generator never parses or merges them. This file is
    // kept because it is written only when missing (Generation Gap).
    // ADMIN_GEN_MANUAL_BEGIN beforeSave
    // @Override
    // protected void beforeSave(${entity.name} entity) { }
    // ADMIN_GEN_MANUAL_END beforeSave
}
