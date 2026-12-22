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

package org.comixedproject.rest.plugin;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import org.comixedproject.model.net.plugin.PluginLanguage;
import org.comixedproject.service.plugin.PluginLanguageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PluginLanguageControllerTest {
  @InjectMocks private PluginLanguageController controller;
  @Mock private PluginLanguageService pluginLanguageService;
  @Mock private List<PluginLanguage> pluginLanguageList;

  @Test
  void loadAllPluginLanguages() {
    Mockito.when(pluginLanguageService.getPluginLanguageList()).thenReturn(pluginLanguageList);

    final List<PluginLanguage> result = controller.loadPluginLanguageList();

    assertNotNull(result);
    assertSame(pluginLanguageList, result);

    Mockito.verify(pluginLanguageService, Mockito.times(1)).getPluginLanguageList();
  }
}
