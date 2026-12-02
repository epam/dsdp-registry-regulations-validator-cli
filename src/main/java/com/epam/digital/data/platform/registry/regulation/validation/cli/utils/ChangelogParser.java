/*
 * Copyright 2022 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.epam.digital.data.platform.registry.regulation.validation.cli.utils;

import liquibase.changelog.ChangeLogParameters;
import liquibase.changelog.DatabaseChangeLog;
import liquibase.exception.LiquibaseException;

import liquibase.parser.ChangeLogParser;
import liquibase.parser.ChangeLogParserFactory;
import liquibase.resource.ClassLoaderResourceAccessor;
import liquibase.resource.CompositeResourceAccessor;
import liquibase.resource.FileSystemResourceAccessor;
import liquibase.resource.ResourceAccessor;

import java.io.File;
import java.util.ArrayList;

public final class ChangelogParser {

  public static DatabaseChangeLog parseChangeLog(File changeLogFile) throws LiquibaseException {
    // The main changelog's own <include file="..."> paths are written relative to the
    // regulation root (e.g. "data-model/createTables.xml"), not relative to the changelog's
    // own directory, so both directories must be on the search path.
    var changeLogDir = changeLogFile.getAbsoluteFile().getParentFile();
    var regulationRoot = changeLogDir.getParentFile();

    var accessors = new ArrayList<ResourceAccessor>();
    accessors.add(new FileSystemResourceAccessor(changeLogDir));
    if (regulationRoot != null) {
      accessors.add(new FileSystemResourceAccessor(regulationRoot));
    }
    accessors.add(new ClassLoaderResourceAccessor(ChangelogParser.class.getClassLoader()));
    var fileOpener = new CompositeResourceAccessor(accessors.toArray(new ResourceAccessor[0]));

    String changeLogFileName = changeLogFile.getName();
    ChangeLogParser parser = ChangeLogParserFactory.getInstance()
            .getParser(changeLogFileName, fileOpener);

    return parser.parse(changeLogFileName, new ChangeLogParameters(), fileOpener);
  }

  private ChangelogParser() {}
}
