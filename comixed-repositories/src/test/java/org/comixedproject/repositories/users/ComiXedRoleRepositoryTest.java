/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses>
 */

package org.comixedproject.repositories.users;

import static org.junit.jupiter.api.Assertions.*;

import org.comixedproject.model.user.ComiXedRole;
import org.comixedproject.repositories.AbstractRepositoryTest;
import org.comixedproject.repositories.RepositoryTestApp;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ContextConfiguration;

@DataJpaTest
@ContextConfiguration(classes = RepositoryTestApp.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ComiXedRoleRepositoryTest extends AbstractRepositoryTest {
  private static final String TEST_ROLE_NAME = "READER";

  @Autowired private ComiXedRoleRepository repository;

  @Test
  void findByName_invalidName() {
    final ComiXedRole result = repository.findByName(TEST_ROLE_NAME.substring(1));

    assertNull(result);
  }

  @Test
  void findByName() {
    final ComiXedRole result = repository.findByName(TEST_ROLE_NAME);

    assertNotNull(result);
    assertEquals(TEST_ROLE_NAME, result.getName());
  }
}
