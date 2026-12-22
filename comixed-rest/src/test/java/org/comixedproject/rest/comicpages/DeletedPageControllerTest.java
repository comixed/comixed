/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2023, The ComiXed Project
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

package org.comixedproject.rest.comicpages;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.comixedproject.model.comicpages.DeletedPage;
import org.comixedproject.service.comicpages.ComicPageException;
import org.comixedproject.service.comicpages.DeletedPageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeletedPageControllerTest {
  @InjectMocks private DeletedPageController controller;
  @Mock private DeletedPageService deletedPageService;
  @Mock private List<DeletedPage> deletedPageList;

  @Test
  void loadAll() throws ComicPageException {
    when(deletedPageService.loadAll()).thenReturn(deletedPageList);

    final List<DeletedPage> result = controller.loadAll();

    assertNotNull(result);
    assertSame(deletedPageList, result);

    verify(deletedPageService).loadAll();
  }
}
