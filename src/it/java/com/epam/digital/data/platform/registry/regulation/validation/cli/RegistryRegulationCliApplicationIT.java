/*
 * Copyright 2023 EPAM Systems.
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

package com.epam.digital.data.platform.registry.regulation.validation.cli;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.epam.digital.data.platform.registry.regulation.validation.cli.support.SystemExit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Verifies that the application's Spring Boot context starts successfully.
 */
@SpringBootTest(classes = RegistryRegulationCliApplication.class)
@ActiveProfiles("local")
class RegistryRegulationCliApplicationIT {

  @MockitoBean
  private SystemExit systemExit;

  /**
   * Checks that CLI startup leaves the test application context active.
   */
  @Test
  @DisplayName("Spring Boot application context loads successfully")
  void contextLoads(ConfigurableApplicationContext context) {
    // then
    assertTrue(context.isActive());
  }
}
