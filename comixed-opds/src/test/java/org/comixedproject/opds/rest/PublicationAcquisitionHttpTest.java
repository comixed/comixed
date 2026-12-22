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

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import org.comixedproject.adaptors.GenericUtilitiesAdaptor;
import org.comixedproject.auth.*;
import org.comixedproject.opds.model.PublicationAcquisition;
import org.comixedproject.opds.service.PublicationAcquisitionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(controllers = PublicationAcquisitionController.class)
@Import({
  PublicationAcquisitionHttpTest.TestApplication.class,
  PublicationAcquisitionController.class,
  ComiXedSecurityConfiguration.class,
  ComiXedAuthenticationFilter.class
})
class PublicationAcquisitionHttpTest {
  @SpringBootConfiguration
  @EnableAutoConfiguration
  @EnableWebSecurity
  static class TestApplication {}

  private static final UUID PUBLICATION_ID =
      UUID.fromString("12345678-1234-5678-1234-567812345678");

  private static final String MEDIA_TYPE = "application/vnd.comicbook+zip";

  @Autowired private MockMvc mockMvc;
  @MockitoBean private PublicationAcquisitionService publicationAcquisitionService;

  @MockitoBean private ComiXedAuthenticationProvider authenticationProvider;
  @MockitoBean private ComiXedUnauthorizedEntryPoint unauthorizedHandler;
  @MockitoBean private ComiXedUserDetailsService userDetailsService;
  @MockitoBean private JwtTokenUtil jwtTokenUtil;
  @MockitoBean private GenericUtilitiesAdaptor genericUtilitiesAdaptor;

  @Test
  void getPublicationFile() throws Exception {
    final byte[] content = "test comic archive".getBytes();
    final Path archive = Files.createTempFile("publication-", ".cbz");
    Files.write(archive, content);

    try {
      when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
          .thenReturn(
              Optional.of(
                  new PublicationAcquisition(
                      PUBLICATION_ID,
                      archive.toFile(),
                      "Amazing Spider-Man #1.cbz",
                      MEDIA_TYPE,
                      content.length)));

      final MvcResult result =
          this.mockMvc
              .perform(
                  get("/opds/publications/{publicationId}/file", PUBLICATION_ID)
                      .with(user("reader").roles("READER")))
              .andExpect(status().isOk())
              .andExpect(header().string("Content-Type", MEDIA_TYPE))
              .andExpect(header().string("Content-Length", String.valueOf(content.length)))
              .andExpect(
                  header()
                      .string(
                          "Content-Disposition",
                          org.hamcrest.Matchers.containsString(
                              "filename=\"Amazing Spider-Man #1.cbz\"")))
              .andReturn();

      assertArrayEquals(content, result.getResponse().getContentAsByteArray());
    } finally {
      Files.deleteIfExists(archive);
    }

    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithAnonymousUser
  void getPublicationFileWithoutAuthentication() throws Exception {
    this.mockMvc
        .perform(get("/opds/publications/{publicationId}/file", PUBLICATION_ID))
        .andExpect(status().isUnauthorized());

    verifyNoInteractions(this.publicationAcquisitionService);
  }

  @Test
  void getPublicationFileWhenPublicationNotFound() throws Exception {
    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.empty());

    this.mockMvc
        .perform(
            get("/opds/publications/{publicationId}/file", PUBLICATION_ID)
                .with(user("reader").roles("READER")))
        .andExpect(status().isNotFound());

    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  void getPublicationFileWhenArchiveDoesNotExist() throws Exception {
    final Path missingArchive = Path.of("missing-publication.cbz");

    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(
            Optional.of(
                new PublicationAcquisition(
                    PUBLICATION_ID,
                    missingArchive.toFile(),
                    "Amazing Spider-Man #1.cbz",
                    MEDIA_TYPE,
                    100L)));

    this.mockMvc
        .perform(
            get("/opds/publications/{publicationId}/file", PUBLICATION_ID)
                .with(user("reader").roles("READER")))
        .andExpect(status().isNotFound());

    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }
}
