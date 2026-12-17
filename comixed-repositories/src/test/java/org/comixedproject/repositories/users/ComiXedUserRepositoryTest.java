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

import org.comixedproject.model.user.ComiXedUser;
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
class ComiXedUserRepositoryTest extends AbstractRepositoryTest {
  private static final long TEST_USER_ID = 1000L;
  private static final long INVALID_USER_ID = 9999L;

  @Autowired private ComiXedUserRepository repository;

  @Test
  void getById_invalidId() {
    final ComiXedUser result = repository.getById(INVALID_USER_ID);

    assertNull(result);
  }

  @Test
  void getById() {
    final ComiXedUser result = repository.getById(TEST_USER_ID);

    assertNotNull(result);
    assertEquals(TEST_USER_ID, result.getComixedUserId());
    assertFalse(result.getRoles().isEmpty());
    assertTrue(result.getRoles().stream().anyMatch(role -> role.getName().equals("READER")));
    assertTrue(result.getRoles().stream().noneMatch(role -> role.getName().equals("ADMIN")));
    assertFalse(result.getReadComics().isEmpty());
  }
}
