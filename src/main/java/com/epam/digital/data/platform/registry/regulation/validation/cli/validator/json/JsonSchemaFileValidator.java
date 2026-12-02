/*
 * Copyright 2022 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.epam.digital.data.platform.registry.regulation.validation.cli.validator.json;

import com.epam.digital.data.platform.registry.regulation.validation.cli.model.RegulationFileType;
import com.epam.digital.data.platform.registry.regulation.validation.cli.validator.RegulationValidator;
import com.epam.digital.data.platform.registry.regulation.validation.cli.validator.ValidationContext;
import com.epam.digital.data.platform.registry.regulation.validation.cli.validator.ValidationError;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.io.File;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.SneakyThrows;
import org.springframework.core.io.ResourceLoader;
import tools.jackson.databind.ObjectMapper;

public class JsonSchemaFileValidator implements RegulationValidator<File> {

  private static final SpecificationVersion JSON_SCHEMA_VERSION = SpecificationVersion.DRAFT_4;

  private final Schema schema;
  private final ObjectMapper fileObjectMapper;

  public JsonSchemaFileValidator(String jsonSchemaLocation, ResourceLoader resourceLoader, ObjectMapper fileObjectMapper) {
    this.schema = loadSchema(jsonSchemaLocation, resourceLoader);
    this.fileObjectMapper = fileObjectMapper;
  }

  @Override
  public Set<ValidationError> validate(File regulationFile, ValidationContext validationContext) {
    try {
      var jsonNode = fileObjectMapper.readTree(regulationFile);
      return validateSchema(regulationFile, jsonNode, validationContext.getRegulationFileType());
    } catch (JacksonException ex) {
      return Collections.singleton(
          ValidationError.of(validationContext.getRegulationFileType(), regulationFile, "File processing failure", ex)
      );
    }
  }

  protected Set<ValidationError> validateSchema(File regulationFile, JsonNode jsonNode, RegulationFileType regulationFileType) {
    var validationMessages = schema.validate(jsonNode);
    var errors = new LinkedHashSet<ValidationError>();
    validationMessages.forEach(
        validationMessage -> errors.add(ValidationError.of(regulationFileType, regulationFile, validationMessage.getMessage()))
    );
    return errors;
  }

  @SneakyThrows
  private Schema loadSchema(String jsonSchemaLocation, ResourceLoader resourceLoader) {
    var resource = resourceLoader.getResource(jsonSchemaLocation);
    var registry = SchemaRegistry.withDefaultDialect(JSON_SCHEMA_VERSION);
    return registry.getSchema(resource.getInputStream());
  }
}