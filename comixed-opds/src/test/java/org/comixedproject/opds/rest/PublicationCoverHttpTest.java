/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2026, The ComiXed Project.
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

package org.comixedproject.opds.rest;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;
import java.util.UUID;
import org.comixedproject.adaptors.GenericUtilitiesAdaptor;
import org.comixedproject.auth.*;
import org.comixedproject.service.comicpages.PageCacheService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(controllers = PublicationCoverController.class)
@Import({
  PublicationCoverHttpTest.TestApplication.class,
  PublicationCoverController.class,
  ComiXedSecurityConfiguration.class,
  ComiXedAuthenticationFilter.class
})
class PublicationCoverHttpTest {
  @SpringBootConfiguration
  @EnableAutoConfiguration
  @EnableWebSecurity
  static class TestApplication {}

  private static final UUID PUBLICATION_ID =
      UUID.fromString("12345678-1234-5678-1234-567812345678");

  @Autowired private MockMvc mockMvc;
  @MockitoBean private PageCacheService pageCacheService;

  @MockitoBean private ComiXedAuthenticationProvider authenticationProvider;
  @MockitoBean private ComiXedUnauthorizedEntryPoint unauthorizedHandler;
  @MockitoBean private ComiXedUserDetailsService userDetailsService;
  @MockitoBean private JwtTokenUtil jwtTokenUtil;
  @MockitoBean private GenericUtilitiesAdaptor genericUtilitiesAdaptor;

  @Test
  @WithMockUser(roles = "READER")
  void getPublicationCover() throws Exception {
    final byte[] content = new byte[] {1, 2, 3, 4};

    when(this.pageCacheService.getCoverPageContent(PUBLICATION_ID))
        .thenReturn(
            Optional.of(
                ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_JPEG)
                    .contentLength(content.length)
                    .header("Cache-Control", "max-age=2073600")
                    .body(content)));

    final MvcResult result =
        this.mockMvc
            .perform(
                get("/opds/publications/{publicationId}/cover", PUBLICATION_ID)
                    .with(user("reader").roles("READER")))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", MediaType.IMAGE_JPEG_VALUE))
            .andExpect(header().string("Content-Length", String.valueOf(content.length)))
            .andExpect(header().string("Cache-Control", "max-age=2073600"))
            .andReturn();

    assertArrayEquals(content, result.getResponse().getContentAsByteArray());

    verify(this.pageCacheService).getCoverPageContent(PUBLICATION_ID);
  }

  @Test
  @WithAnonymousUser
  void getPublicationCoverWithoutAuthentication() throws Exception {
    this.mockMvc
        .perform(get("/opds/publications/{publicationId}/cover", PUBLICATION_ID))
        .andExpect(status().isUnauthorized());

    verifyNoInteractions(this.pageCacheService);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getPublicationCoverWhenPublicationNotFound() throws Exception {
    when(this.pageCacheService.getCoverPageContent(PUBLICATION_ID)).thenReturn(Optional.empty());

    this.mockMvc
        .perform(
            get("/opds/publications/{publicationId}/cover", PUBLICATION_ID)
                .with(user("reader").roles("READER")))
        .andExpect(status().isNotFound());

    verify(this.pageCacheService).getCoverPageContent(PUBLICATION_ID);
  }
}
