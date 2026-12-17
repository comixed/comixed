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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.IntStream;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.comixedproject.adaptors.GenericUtilitiesAdaptor;
import org.comixedproject.auth.*;
import org.comixedproject.model.archives.ArchiveType;
import org.comixedproject.model.comicbooks.ComicTagType;
import org.comixedproject.model.comicbooks.PublisherSummary;
import org.comixedproject.model.comicbooks.SeriesSummary;
import org.comixedproject.opds.config.OPDS1XmlMapper;
import org.comixedproject.opds.model.*;
import org.comixedproject.opds.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

@WebMvcTest(controllers = CatalogNavigationController.class)
@Import({
  CatalogNavigationHttpTest.TestApplication.class,
  CatalogNavigationController.class,
  ComiXedSecurityConfiguration.class,
  ComiXedAuthenticationFilter.class,
  OPDS1XmlMapper.class,
  OPDS1NavigationFeedMapper.class,
  OPDS2NavigationFeedMapper.class,
  OPDS1PublicationFeedMapper.class,
  OPDS2PublicationFeedMapper.class
})
class CatalogNavigationHttpTest {
  @SpringBootConfiguration
  @EnableAutoConfiguration
  static class TestApplication {}

  private static final UUID PUBLICATION_ID =
      UUID.fromString("12345678-1234-5678-1234-567812345678");
  private static final String ACQUISITION_RELATION = "http://opds-spec.org/acquisition";

  private static final String COVER_RELATION = "http://opds-spec.org/image";
  private static final String COVER_URL = "/opds/publications/" + PUBLICATION_ID + "/cover";
  private static final String ACQUISITION_URL = "/opds/publications/" + PUBLICATION_ID + "/file";
  private static final String PUBLICATION_URL = "/opds/catalog/publications/" + PUBLICATION_ID;
  private static final String ARCHIVE_FILENAME = "amazing-spider-man-001.cbz";
  private static final String ARCHIVE_MEDIA_TYPE = "application/vnd.comicbook+zip";
  private static final long ARCHIVE_LENGTH = 123456L;
  private static final String ATOM_NAMESPACE = "http://www.w3.org/2005/Atom";
  private static final String DC_NAMESPACE = "http://purl.org/dc/terms/";

  @Autowired private MockMvc mockMvc;

  @MockitoBean private CatalogNavigationService catalogNavigationService;
  @MockitoBean private PublicationCatalogService publicationCatalogService;
  @MockitoBean private PublicationAcquisitionService publicationAcquisitionService;

  @MockitoBean private ComiXedAuthenticationProvider authenticationProvider;
  @MockitoBean private ComiXedUnauthorizedEntryPoint unauthorizedHandler;
  @MockitoBean private ComiXedUserDetailsService userDetailsService;
  @MockitoBean private JwtTokenUtil jwtTokenUtil;
  @MockitoBean private GenericUtilitiesAdaptor genericUtilitiesAdaptor;

  @TempDir Path tempDir;

  private PublisherSummary publisher;
  private SeriesSummary series;
  private Publication publication;
  private PublicationAcquisition acquisition;

  @BeforeEach
  void setUp() throws IOException {
    final Path archivePath = this.tempDir.resolve(ARCHIVE_FILENAME);
    Files.writeString(archivePath, "test archive contents");

    this.acquisition =
        new PublicationAcquisition(
            PUBLICATION_ID,
            archivePath.toFile(),
            ARCHIVE_FILENAME,
            ARCHIVE_MEDIA_TYPE,
            ARCHIVE_LENGTH);

    this.publisher = new PublisherSummary("marvel", "Marvel");
    this.series = new SeriesSummary("amazing-spider-man", "Amazing Spider-Man");
    this.publication =
        new Publication(
            PUBLICATION_ID,
            "Amazing Spider-Man #1",
            "The beginning of a legendary series.",
            "Marvel",
            null,
            "Amazing Spider-Man",
            null,
            "1",
            null,
            new Date(),
            null,
            new Date(),
            new Date(),
            ArchiveType.CBZ,
            32,
            Map.of());

    when(this.catalogNavigationService.findRoot())
        .thenReturn(new CatalogNavigation("root", "Catalog", List.of()));

    when(this.catalogNavigationService.findPublishers())
        .thenReturn(
            new CatalogNavigation(
                "publishers",
                "Publishers",
                List.of(
                    new CatalogNavigationEntry(
                        "marvel",
                        "Marvel",
                        null,
                        List.of(
                            new CatalogNavigationLink(
                                "children",
                                "/opds/catalog/publishers/marvel/series",
                                OPDS2NavigationFeed.MEDIA_TYPE,
                                "Marvel",
                                CatalogNavigationLink.TargetType.NAVIGATION))))));

    when(this.publicationCatalogService.findPublisherByName("marvel"))
        .thenReturn(Optional.of(this.publisher));

    when(this.catalogNavigationService.findSeriesByPublisher(this.publisher))
        .thenReturn(
            new CatalogNavigation(
                "series",
                "Marvel Series",
                List.of(
                    new CatalogNavigationEntry(
                        "amazing-spider-man",
                        "Amazing Spider-Man",
                        null,
                        List.of(
                            new CatalogNavigationLink(
                                "subsection",
                                "/opds/catalog/publishers/marvel/series/amazing-spider-man",
                                OPDS2NavigationFeed.MEDIA_TYPE,
                                "Amazing Spider-Man",
                                CatalogNavigationLink.TargetType.NAVIGATION))))));

    when(this.publicationCatalogService.findSeriesByName(this.publisher, "amazing-spider-man"))
        .thenReturn(Optional.of(this.series));

    when(this.publicationCatalogService.findByPublisherAndSeries(
            this.publisher, this.series, PageRequest.of(0, 20)))
        .thenReturn(new PageImpl<>(List.of(this.publication), PageRequest.of(0, 20), 1));

    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.of(this.acquisition));
  }

  @Test
  @WithAnonymousUser
  void getRootCatalogWithoutAuthentication() throws Exception {
    this.mockMvc
        .perform(get("/opds/catalog").accept(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @WithMockUser(roles = "READER")
  void getRootCatalogAsOPDS1() throws Exception {
    this.mockMvc
        .perform(get("/opds/catalog").accept(OPDS1Feed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentType(MediaType.parseMediaType(OPDS1Feed.MEDIA_TYPE)))
        .andExpect(content().string(containsString("<feed")))
        .andExpect(content().string(containsString("xmlns=\"http://www.w3.org/2005/Atom\"")))
        .andExpect(content().string(containsString("<id>")))
        .andExpect(content().string(containsString("<title>Catalog</title>")))
        .andExpect(content().string(containsString("<updated>")))
        .andExpect(content().string(containsString("<author>")))
        .andExpect(content().string(containsString("<name>ComiXed</name>")))
        .andExpect(content().string(containsString("<link")))
        .andExpect(content().string(containsString("rel=\"self\"")))
        .andExpect(content().string(containsString("rel=\"start\"")));
  }

  @Test
  @WithMockUser(roles = "READER")
  void getRootCatalogAsOPDS2() throws Exception {
    this.mockMvc
        .perform(get("/opds/catalog").accept(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentType(MediaType.parseMediaType(OPDS2NavigationFeed.MEDIA_TYPE)))
        .andExpect(content().string(containsString("\"metadata\"")))
        .andExpect(content().string(containsString("\"title\":\"Catalog\"")));
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsCategoriesAsOPDS1() throws Exception {
    when(this.catalogNavigationService.findCategories("all"))
        .thenReturn(
            new CatalogNavigation(
                "all",
                "All Comics",
                List.of(
                    new CatalogNavigationEntry(
                        "publishers",
                        "Publishers",
                        null,
                        List.of(
                            new CatalogNavigationLink(
                                "children",
                                "/opds/catalog/all/publishers",
                                OPDS2NavigationFeed.MEDIA_TYPE,
                                "Publishers",
                                CatalogNavigationLink.TargetType.NAVIGATION))))));

    this.mockMvc
        .perform(get("/opds/catalog/all").accept(OPDS1Feed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentType(MediaType.parseMediaType(OPDS1Feed.MEDIA_TYPE)))
        .andExpect(content().string(containsString("<title>All Comics</title>")))
        .andExpect(content().string(containsString("Publishers")))
        .andExpect(content().string(containsString("/opds/catalog/all/publishers")));

    verify(this.catalogNavigationService).findCategories("all");
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsCategoriesAsOPDS2() throws Exception {
    when(this.catalogNavigationService.findCategories("all"))
        .thenReturn(
            new CatalogNavigation(
                "all",
                "All Comics",
                List.of(
                    new CatalogNavigationEntry(
                        "series",
                        "Series",
                        null,
                        List.of(
                            new CatalogNavigationLink(
                                "children",
                                "/opds/catalog/all/series",
                                OPDS2NavigationFeed.MEDIA_TYPE,
                                "Series",
                                CatalogNavigationLink.TargetType.NAVIGATION))))));

    this.mockMvc
        .perform(get("/opds/catalog/all").accept(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"title\":\"All Comics\"")))
        .andExpect(content().string(containsString("\"title\":\"Series\"")))
        .andExpect(content().string(containsString("/opds/catalog/all/series")));

    verify(this.catalogNavigationService).findCategories("all");
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadComicsCategoriesAsOPDS1() throws Exception {
    when(this.catalogNavigationService.findCategories("unread"))
        .thenReturn(
            new CatalogNavigation(
                "unread",
                "Unread Comics",
                List.of(
                    new CatalogNavigationEntry(
                        "characters",
                        "Characters",
                        null,
                        List.of(
                            new CatalogNavigationLink(
                                "children",
                                "/opds/catalog/unread/characters",
                                OPDS2NavigationFeed.MEDIA_TYPE,
                                "Characters",
                                CatalogNavigationLink.TargetType.NAVIGATION))))));

    this.mockMvc
        .perform(get("/opds/catalog/unread").accept(OPDS1Feed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentType(MediaType.parseMediaType(OPDS1Feed.MEDIA_TYPE)))
        .andExpect(content().string(containsString("<title>Unread Comics</title>")))
        .andExpect(content().string(containsString("Characters")))
        .andExpect(content().string(containsString("/opds/catalog/unread/characters")));

    verify(this.catalogNavigationService).findCategories("unread");
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadComicsCategoriesAsOPDS2() throws Exception {
    when(this.catalogNavigationService.findCategories("unread"))
        .thenReturn(
            new CatalogNavigation(
                "unread",
                "Unread Comics",
                List.of(
                    new CatalogNavigationEntry(
                        "stories",
                        "Stories",
                        null,
                        List.of(
                            new CatalogNavigationLink(
                                "children",
                                "/opds/catalog/unread/stories",
                                OPDS2NavigationFeed.MEDIA_TYPE,
                                "Stories",
                                CatalogNavigationLink.TargetType.NAVIGATION))))));

    this.mockMvc
        .perform(get("/opds/catalog/unread").accept(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"title\":\"Unread Comics\"")))
        .andExpect(content().string(containsString("\"title\":\"Stories\"")))
        .andExpect(content().string(containsString("/opds/catalog/unread/stories")));

    verify(this.catalogNavigationService).findCategories("unread");
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsTagValuesAsOPDS1() throws Exception {
    when(this.catalogNavigationService.findTagValues(
            "all", "characters", null, ComicTagType.CHARACTER))
        .thenReturn(characterNavigation("all"));

    this.mockMvc
        .perform(get("/opds/catalog/all/characters").accept(OPDS1Feed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS1Feed.MEDIA_TYPE))
        .andExpect(content().string(containsString("<title>All Comics Characters</title>")))
        .andExpect(content().string(containsString("Batman")))
        .andExpect(content().string(containsString("/opds/catalog/all/characters/batman")));

    verify(this.catalogNavigationService)
        .findTagValues("all", "characters", null, ComicTagType.CHARACTER);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsTagValuesAsOPDS2() throws Exception {
    when(this.catalogNavigationService.findTagValues(
            "all", "characters", null, ComicTagType.CHARACTER))
        .thenReturn(characterNavigation("all"));

    this.mockMvc
        .perform(get("/opds/catalog/all/characters").accept(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"title\":\"All Comics Characters\"")))
        .andExpect(content().string(containsString("\"title\":\"Batman\"")))
        .andExpect(content().string(containsString("/opds/catalog/all/characters/batman")));

    verify(this.catalogNavigationService)
        .findTagValues("all", "characters", null, ComicTagType.CHARACTER);
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadComicsTagValuesAsOPDS1() throws Exception {
    when(this.catalogNavigationService.findTagValues(
            "unread", "characters", "reader@example.com", ComicTagType.CHARACTER))
        .thenReturn(characterNavigation("unread"));

    this.mockMvc
        .perform(get("/opds/catalog/unread/characters").accept(OPDS1Feed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS1Feed.MEDIA_TYPE))
        .andExpect(content().string(containsString("<title>Unread Comics Characters</title>")))
        .andExpect(content().string(containsString("Batman")))
        .andExpect(content().string(containsString("/opds/catalog/unread/characters/batman")));

    verify(this.catalogNavigationService)
        .findTagValues("unread", "characters", "reader@example.com", ComicTagType.CHARACTER);
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadComicsTagValuesAsOPDS2() throws Exception {
    when(this.catalogNavigationService.findTagValues(
            "unread", "characters", "reader@example.com", ComicTagType.CHARACTER))
        .thenReturn(characterNavigation("unread"));

    this.mockMvc
        .perform(get("/opds/catalog/unread/characters").accept(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"title\":\"Unread Comics Characters\"")))
        .andExpect(content().string(containsString("\"title\":\"Batman\"")))
        .andExpect(content().string(containsString("/opds/catalog/unread/characters/batman")));

    verify(this.catalogNavigationService)
        .findTagValues("unread", "characters", "reader@example.com", ComicTagType.CHARACTER);
  }

  @Test
  @WithAnonymousUser
  void getUnreadComicsTagValuesWithoutAuthentication() throws Exception {
    this.mockMvc
        .perform(get("/opds/catalog/unread/characters").accept(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(status().isUnauthorized());

    verifyNoInteractions(this.catalogNavigationService);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsSeriesAsOPDS1() throws Exception {
    when(this.catalogNavigationService.findSeries("all", null))
        .thenReturn(
            new CatalogNavigation(
                "all-series",
                "All Comics Series",
                List.of(
                    new CatalogNavigationEntry(
                        "amazing-spider-man",
                        "Amazing Spider-Man",
                        null,
                        List.of(
                            new CatalogNavigationLink(
                                "children",
                                "/opds/catalog/all/series/amazing-spider-man",
                                OPDS2NavigationFeed.MEDIA_TYPE,
                                "Amazing Spider-Man",
                                CatalogNavigationLink.TargetType.NAVIGATION))))));

    this.mockMvc
        .perform(get("/opds/catalog/all/series").accept(OPDS1Feed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS1Feed.MEDIA_TYPE))
        .andExpect(content().string(containsString("<title>All Comics Series</title>")))
        .andExpect(content().string(containsString("Amazing Spider-Man")))
        .andExpect(content().string(containsString("/opds/catalog/all/series/amazing-spider-man")));

    verify(this.catalogNavigationService).findSeries("all", null);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsSeriesAsOPDS2() throws Exception {
    when(this.catalogNavigationService.findSeries("all", null))
        .thenReturn(
            new CatalogNavigation(
                "all-series",
                "All Comics Series",
                List.of(
                    new CatalogNavigationEntry(
                        "amazing-spider-man",
                        "Amazing Spider-Man",
                        null,
                        List.of(
                            new CatalogNavigationLink(
                                "children",
                                "/opds/catalog/all/series/amazing-spider-man",
                                OPDS2NavigationFeed.MEDIA_TYPE,
                                "Amazing Spider-Man",
                                CatalogNavigationLink.TargetType.NAVIGATION))))));

    this.mockMvc
        .perform(get("/opds/catalog/all/series").accept(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"title\":\"All Comics Series\"")))
        .andExpect(content().string(containsString("\"title\":\"Amazing Spider-Man\"")))
        .andExpect(content().string(containsString("/opds/catalog/all/series/amazing-spider-man")));

    verify(this.catalogNavigationService).findSeries("all", null);
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadComicsSeriesAsOPDS1() throws Exception {
    when(this.catalogNavigationService.findSeries("unread", "reader@example.com"))
        .thenReturn(
            new CatalogNavigation(
                "unread-series",
                "Unread Comics Series",
                List.of(
                    new CatalogNavigationEntry(
                        "amazing-spider-man",
                        "Amazing Spider-Man",
                        null,
                        List.of(
                            new CatalogNavigationLink(
                                "children",
                                "/opds/catalog/unread/series/amazing-spider-man",
                                OPDS2NavigationFeed.MEDIA_TYPE,
                                "Amazing Spider-Man",
                                CatalogNavigationLink.TargetType.NAVIGATION))))));

    this.mockMvc
        .perform(get("/opds/catalog/unread/series").accept(OPDS1Feed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS1Feed.MEDIA_TYPE))
        .andExpect(content().string(containsString("<title>Unread Comics Series</title>")))
        .andExpect(content().string(containsString("Amazing Spider-Man")))
        .andExpect(
            content().string(containsString("/opds/catalog/unread/series/amazing-spider-man")));

    verify(this.catalogNavigationService).findSeries("unread", "reader@example.com");
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadComicsSeriesAsOPDS2() throws Exception {
    when(this.catalogNavigationService.findSeries("unread", "reader@example.com"))
        .thenReturn(
            new CatalogNavigation(
                "unread-series",
                "Unread Comics Series",
                List.of(
                    new CatalogNavigationEntry(
                        "amazing-spider-man",
                        "Amazing Spider-Man",
                        null,
                        List.of(
                            new CatalogNavigationLink(
                                "children",
                                "/opds/catalog/unread/series/amazing-spider-man",
                                OPDS2NavigationFeed.MEDIA_TYPE,
                                "Amazing Spider-Man",
                                CatalogNavigationLink.TargetType.NAVIGATION))))));

    this.mockMvc
        .perform(get("/opds/catalog/unread/series").accept(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"title\":\"Unread Comics Series\"")))
        .andExpect(content().string(containsString("\"title\":\"Amazing Spider-Man\"")))
        .andExpect(
            content().string(containsString("/opds/catalog/unread/series/amazing-spider-man")));

    verify(this.catalogNavigationService).findSeries("unread", "reader@example.com");
  }

  @Test
  @WithAnonymousUser
  void getUnreadComicsSeriesAsOPDS1WithoutAuthentication() throws Exception {
    this.mockMvc
        .perform(get("/opds/catalog/unread/series").accept(OPDS1Feed.MEDIA_TYPE))
        .andExpect(status().isUnauthorized());

    verifyNoInteractions(this.catalogNavigationService);
  }

  @Test
  @WithAnonymousUser
  void getUnreadComicsSeriesAsOPDS2WithoutAuthentication() throws Exception {
    this.mockMvc
        .perform(get("/opds/catalog/unread/series").accept(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(status().isUnauthorized());

    verifyNoInteractions(this.catalogNavigationService);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getRootCatalogWithUnsupportedAcceptHeader() throws Exception {
    this.mockMvc
        .perform(get("/opds/catalog").accept(MediaType.APPLICATION_PDF))
        .andExpect(status().isNotAcceptable());
  }

  @Test
  @WithMockUser(roles = "READER")
  void getPublishersAsOPDS1() throws Exception {
    this.mockMvc
        .perform(get("/opds/catalog/publishers").accept(OPDS1Feed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentType(MediaType.parseMediaType(OPDS1Feed.MEDIA_TYPE)))
        .andExpect(content().string(containsString("<feed")))
        .andExpect(content().string(containsString("Publishers")))
        .andExpect(content().string(containsString("Marvel")));
  }

  @Test
  @WithMockUser(roles = "READER")
  void getPublishersAsOPDS2() throws Exception {
    this.mockMvc
        .perform(get("/opds/catalog/publishers").accept(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentType(MediaType.parseMediaType(OPDS2NavigationFeed.MEDIA_TYPE)))
        .andExpect(content().string(containsString("\"metadata\"")))
        .andExpect(content().string(containsString("\"title\":\"Publishers\"")))
        .andExpect(content().string(containsString("\"title\":\"Marvel\"")));
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsPublishersAsOPDS1() throws Exception {
    when(this.catalogNavigationService.findPublishers("all", null))
        .thenReturn(
            new CatalogNavigation(
                "all-publishers",
                "All Comics Publishers",
                List.of(
                    new CatalogNavigationEntry(
                        "marvel",
                        "Marvel",
                        null,
                        List.of(
                            new CatalogNavigationLink(
                                "children",
                                "/opds/catalog/all/publishers/marvel/series",
                                OPDS2NavigationFeed.MEDIA_TYPE,
                                "Marvel",
                                CatalogNavigationLink.TargetType.NAVIGATION))))));

    this.mockMvc
        .perform(get("/opds/catalog/all/publishers").accept(OPDS1Feed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS1Feed.MEDIA_TYPE))
        .andExpect(content().string(containsString("<title>All Comics Publishers</title>")))
        .andExpect(content().string(containsString("Marvel")))
        .andExpect(content().string(containsString("/opds/catalog/all/publishers/marvel/series")));

    verify(this.catalogNavigationService).findPublishers("all", null);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsPublishersAsOPDS2() throws Exception {
    when(this.catalogNavigationService.findPublishers("all", null))
        .thenReturn(
            new CatalogNavigation(
                "all-publishers",
                "All Comics Publishers",
                List.of(
                    new CatalogNavigationEntry(
                        "marvel",
                        "Marvel",
                        null,
                        List.of(
                            new CatalogNavigationLink(
                                "children",
                                "/opds/catalog/all/publishers/marvel/series",
                                OPDS2NavigationFeed.MEDIA_TYPE,
                                "Marvel",
                                CatalogNavigationLink.TargetType.NAVIGATION))))));

    this.mockMvc
        .perform(get("/opds/catalog/all/publishers").accept(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"title\":\"All Comics Publishers\"")))
        .andExpect(content().string(containsString("\"title\":\"Marvel\"")))
        .andExpect(content().string(containsString("/opds/catalog/all/publishers/marvel/series")));

    verify(this.catalogNavigationService).findPublishers("all", null);
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadComicsPublishersAsOPDS1() throws Exception {
    when(this.catalogNavigationService.findPublishers("unread", "reader@example.com"))
        .thenReturn(
            new CatalogNavigation(
                "unread-publishers",
                "Unread Comics Publishers",
                List.of(
                    new CatalogNavigationEntry(
                        "marvel",
                        "Marvel",
                        null,
                        List.of(
                            new CatalogNavigationLink(
                                "children",
                                "/opds/catalog/unread/publishers/marvel/series",
                                OPDS2NavigationFeed.MEDIA_TYPE,
                                "Marvel",
                                CatalogNavigationLink.TargetType.NAVIGATION))))));

    this.mockMvc
        .perform(get("/opds/catalog/unread/publishers").accept(OPDS1Feed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS1Feed.MEDIA_TYPE))
        .andExpect(content().string(containsString("<title>Unread Comics Publishers</title>")))
        .andExpect(content().string(containsString("Marvel")))
        .andExpect(
            content().string(containsString("/opds/catalog/unread/publishers/marvel/series")));

    verify(this.catalogNavigationService).findPublishers("unread", "reader@example.com");
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadComicsPublishersAsOPDS2() throws Exception {
    when(this.catalogNavigationService.findPublishers("unread", "reader@example.com"))
        .thenReturn(
            new CatalogNavigation(
                "unread-publishers",
                "Unread Comics Publishers",
                List.of(
                    new CatalogNavigationEntry(
                        "marvel",
                        "Marvel",
                        null,
                        List.of(
                            new CatalogNavigationLink(
                                "children",
                                "/opds/catalog/unread/publishers/marvel/series",
                                OPDS2NavigationFeed.MEDIA_TYPE,
                                "Marvel",
                                CatalogNavigationLink.TargetType.NAVIGATION))))));

    this.mockMvc
        .perform(get("/opds/catalog/unread/publishers").accept(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"title\":\"Unread Comics Publishers\"")))
        .andExpect(content().string(containsString("\"title\":\"Marvel\"")))
        .andExpect(
            content().string(containsString("/opds/catalog/unread/publishers/marvel/series")));

    verify(this.catalogNavigationService).findPublishers("unread", "reader@example.com");
  }

  @Test
  @WithMockUser(roles = "READER")
  void getPublisherSeriesAsOPDS1() throws Exception {
    this.mockMvc
        .perform(get("/opds/catalog/publishers/marvel/series").accept(OPDS1Feed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentType(MediaType.parseMediaType(OPDS1Feed.MEDIA_TYPE)))
        .andExpect(content().string(containsString("<feed")))
        .andExpect(content().string(containsString("Marvel Series")))
        .andExpect(content().string(containsString("Amazing Spider-Man")));

    verify(this.publicationCatalogService).findPublisherByName("marvel");
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsPublisherSeriesAsOPDS1() throws Exception {
    when(this.catalogNavigationService.findSeriesByPublisher("all", null, this.publisher))
        .thenReturn(
            new CatalogNavigation(
                "marvel",
                "Marvel",
                List.of(
                    new CatalogNavigationEntry(
                        "amazing-spider-man",
                        "Amazing Spider-Man",
                        null,
                        List.of(
                            new CatalogNavigationLink(
                                "children",
                                "/opds/catalog/all/publishers/marvel/series/amazing-spider-man",
                                OPDS2NavigationFeed.MEDIA_TYPE,
                                "Amazing Spider-Man",
                                CatalogNavigationLink.TargetType.NAVIGATION))))));

    this.mockMvc
        .perform(get("/opds/catalog/all/publishers/marvel/series").accept(OPDS1Feed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS1Feed.MEDIA_TYPE))
        .andExpect(content().string(containsString("<title>Marvel</title>")))
        .andExpect(content().string(containsString("Amazing Spider-Man")))
        .andExpect(
            content()
                .string(
                    containsString(
                        "/opds/catalog/all/publishers/marvel/series/amazing-spider-man")));

    verify(this.publicationCatalogService).findPublisherByName("marvel");
    verify(this.catalogNavigationService).findSeriesByPublisher("all", null, this.publisher);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsPublisherSeriesAsOPDS2() throws Exception {
    when(this.catalogNavigationService.findSeriesByPublisher("all", null, this.publisher))
        .thenReturn(
            new CatalogNavigation(
                "marvel",
                "Marvel",
                List.of(
                    new CatalogNavigationEntry(
                        "amazing-spider-man",
                        "Amazing Spider-Man",
                        null,
                        List.of(
                            new CatalogNavigationLink(
                                "children",
                                "/opds/catalog/all/publishers/marvel/series/amazing-spider-man",
                                OPDS2NavigationFeed.MEDIA_TYPE,
                                "Amazing Spider-Man",
                                CatalogNavigationLink.TargetType.NAVIGATION))))));

    this.mockMvc
        .perform(
            get("/opds/catalog/all/publishers/marvel/series")
                .accept(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"title\":\"Marvel\"")))
        .andExpect(content().string(containsString("\"title\":\"Amazing Spider-Man\"")))
        .andExpect(
            content()
                .string(
                    containsString(
                        "/opds/catalog/all/publishers/marvel/series/amazing-spider-man")));

    verify(this.publicationCatalogService).findPublisherByName("marvel");
    verify(this.catalogNavigationService).findSeriesByPublisher("all", null, this.publisher);
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadComicsPublisherSeriesAsOPDS1() throws Exception {
    when(this.catalogNavigationService.findSeriesByPublisher(
            "unread", "reader@example.com", this.publisher))
        .thenReturn(
            new CatalogNavigation(
                "marvel",
                "Marvel",
                List.of(
                    new CatalogNavigationEntry(
                        "amazing-spider-man",
                        "Amazing Spider-Man",
                        null,
                        List.of(
                            new CatalogNavigationLink(
                                "children",
                                "/opds/catalog/unread/publishers/marvel/series/amazing-spider-man",
                                OPDS2NavigationFeed.MEDIA_TYPE,
                                "Amazing Spider-Man",
                                CatalogNavigationLink.TargetType.NAVIGATION))))));

    this.mockMvc
        .perform(get("/opds/catalog/unread/publishers/marvel/series").accept(OPDS1Feed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS1Feed.MEDIA_TYPE))
        .andExpect(content().string(containsString("<title>Marvel</title>")))
        .andExpect(content().string(containsString("Amazing Spider-Man")))
        .andExpect(
            content()
                .string(
                    containsString(
                        "/opds/catalog/unread/publishers/marvel/series/amazing-spider-man")));

    verify(this.publicationCatalogService).findPublisherByName("marvel");
    verify(this.catalogNavigationService)
        .findSeriesByPublisher("unread", "reader@example.com", this.publisher);
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadComicsPublisherSeriesAsOPDS2() throws Exception {
    when(this.catalogNavigationService.findSeriesByPublisher(
            "unread", "reader@example.com", this.publisher))
        .thenReturn(
            new CatalogNavigation(
                "marvel",
                "Marvel",
                List.of(
                    new CatalogNavigationEntry(
                        "amazing-spider-man",
                        "Amazing Spider-Man",
                        null,
                        List.of(
                            new CatalogNavigationLink(
                                "children",
                                "/opds/catalog/unread/publishers/marvel/series/amazing-spider-man",
                                OPDS2NavigationFeed.MEDIA_TYPE,
                                "Amazing Spider-Man",
                                CatalogNavigationLink.TargetType.NAVIGATION))))));

    this.mockMvc
        .perform(
            get("/opds/catalog/unread/publishers/marvel/series")
                .accept(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"title\":\"Marvel\"")))
        .andExpect(content().string(containsString("\"title\":\"Amazing Spider-Man\"")))
        .andExpect(
            content()
                .string(
                    containsString(
                        "/opds/catalog/unread/publishers/marvel/series/amazing-spider-man")));

    verify(this.publicationCatalogService).findPublisherByName("marvel");
    verify(this.catalogNavigationService)
        .findSeriesByPublisher("unread", "reader@example.com", this.publisher);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getPublisherSeriesAsOPDS2() throws Exception {
    this.mockMvc
        .perform(
            get("/opds/catalog/publishers/marvel/series").accept(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"metadata\"")))
        .andExpect(content().string(containsString("\"title\":\"Marvel Series\"")))
        .andExpect(content().string(containsString("\"title\":\"Amazing Spider-Man\"")));

    verify(this.publicationCatalogService).findPublisherByName("marvel");
  }

  @Test
  @WithMockUser(roles = "READER")
  void getSeriesPublicationsAsOPDS1() throws Exception {
    final MvcResult result =
        this.mockMvc
            .perform(
                get("/opds/catalog/publishers/marvel/series/amazing-spider-man")
                    .accept(OPDS1PublicationFeed.MEDIA_TYPE))
            .andExpect(status().isOk())
            .andExpect(
                content().contentType(MediaType.parseMediaType(OPDS1PublicationFeed.MEDIA_TYPE)))
            .andExpect(content().string(containsString("<feed")))
            .andExpect(content().string(containsString("xmlns=\"http://www.w3.org/2005/Atom\"")))
            .andExpect(content().string(containsString("Amazing Spider-Man #1")))
            .andExpect(content().string(containsString("The beginning of a legendary series.")))
            .andExpect(content().string(containsString(COVER_URL)))
            .andExpect(content().string(containsString(COVER_RELATION)))
            .andExpect(content().string(containsString(ACQUISITION_URL)))
            .andExpect(content().string(containsString("rel=\"http://opds-spec.org/acquisition\"")))
            .andExpect(content().string(containsString(ARCHIVE_MEDIA_TYPE)))
            .andExpect(content().string(containsString(ARCHIVE_FILENAME)))
            .andReturn();

    final String responseXml = result.getResponse().getContentAsString();

    assertXmlElementText(responseXml, DC_NAMESPACE, "publisher", "Marvel");
    assertXmlElementText(responseXml, DC_NAMESPACE, "isPartOf", "Amazing Spider-Man");
    assertXmlElementText(responseXml, DC_NAMESPACE, "identifier", PUBLICATION_ID.toString());

    verify(this.publicationCatalogService).findPublisherByName("marvel");
    verify(this.publicationCatalogService).findSeriesByName(this.publisher, "amazing-spider-man");
    verify(this.publicationCatalogService)
        .findByPublisherAndSeries(this.publisher, this.series, PageRequest.of(0, 20));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadSeriesPublicationsByPublisherAsOPDS1() throws Exception {
    when(this.publicationCatalogService.findUnreadByPublisherAndSeries(
            "reader@example.com", this.publisher, this.series, PageRequest.of(0, 20)))
        .thenReturn(new PageImpl<>(List.of(this.publication), PageRequest.of(0, 20), 1));

    this.mockMvc
        .perform(
            get("/opds/catalog/unread/publishers/marvel/series/amazing-spider-man")
                .accept(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("<feed")))
        .andExpect(content().string(containsString("Amazing Spider-Man #1")))
        .andExpect(content().string(containsString(COVER_URL)))
        .andExpect(content().string(containsString(ACQUISITION_URL)));

    verify(this.publicationCatalogService).findPublisherByName("marvel");
    verify(this.publicationCatalogService).findSeriesByName(this.publisher, "amazing-spider-man");
    verify(this.publicationCatalogService)
        .findUnreadByPublisherAndSeries(
            "reader@example.com", this.publisher, this.series, PageRequest.of(0, 20));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadSeriesPublicationsByPublisherAsOPDS2() throws Exception {
    when(this.publicationCatalogService.findUnreadByPublisherAndSeries(
            "reader@example.com", this.publisher, this.series, PageRequest.of(0, 20)))
        .thenReturn(new PageImpl<>(List.of(this.publication), PageRequest.of(0, 20), 1));

    this.mockMvc
        .perform(
            get("/opds/catalog/unread/publishers/marvel/series/amazing-spider-man")
                .accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"title\":\"Amazing Spider-Man #1\"")))
        .andExpect(content().string(containsString(COVER_URL)))
        .andExpect(content().string(containsString(COVER_RELATION)))
        .andExpect(content().string(containsString(ACQUISITION_URL)));

    verify(this.publicationCatalogService).findPublisherByName("marvel");
    verify(this.publicationCatalogService).findSeriesByName(this.publisher, "amazing-spider-man");
    verify(this.publicationCatalogService)
        .findUnreadByPublisherAndSeries(
            "reader@example.com", this.publisher, this.series, PageRequest.of(0, 20));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsTagPublicationsWithCustomPagination() throws Exception {
    final Pageable pageable = PageRequest.of(2, 5);

    when(this.publicationCatalogService.findByTagValue(ComicTagType.CHARACTER, "batman", pageable))
        .thenReturn(new PageImpl<>(List.of(), pageable, 0));

    this.mockMvc
        .perform(
            get("/opds/catalog/all/characters/batman")
                .param("page", "2")
                .param("size", "5")
                .accept(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS1PublicationFeed.MEDIA_TYPE));

    verify(this.publicationCatalogService)
        .findByTagValue(ComicTagType.CHARACTER, "batman", pageable);
    verifyNoInteractions(this.publicationAcquisitionService);
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadComicsTagPublicationsWithCustomPagination() throws Exception {
    final Pageable pageable = PageRequest.of(2, 5);

    when(this.publicationCatalogService.findUnreadByTagValue(
            "reader@example.com", ComicTagType.CHARACTER, "batman", pageable))
        .thenReturn(new PageImpl<>(List.of(), pageable, 0));

    this.mockMvc
        .perform(
            get("/opds/catalog/unread/characters/batman")
                .param("page", "2")
                .param("size", "5")
                .accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2PublicationFeed.MEDIA_TYPE));

    verify(this.publicationCatalogService)
        .findUnreadByTagValue("reader@example.com", ComicTagType.CHARACTER, "batman", pageable);
    verifyNoInteractions(this.publicationAcquisitionService);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsTagPublicationsWithCustomPaginationAsOPDS2() throws Exception {
    final Pageable pageable = PageRequest.of(2, 5);

    when(this.publicationCatalogService.findByTagValue(ComicTagType.CHARACTER, "batman", pageable))
        .thenReturn(new PageImpl<>(List.of(), pageable, 0));

    this.mockMvc
        .perform(
            get("/opds/catalog/all/characters/batman")
                .param("page", "2")
                .param("size", "5")
                .accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2PublicationFeed.MEDIA_TYPE));

    verify(this.publicationCatalogService)
        .findByTagValue(ComicTagType.CHARACTER, "batman", pageable);
    verifyNoInteractions(this.publicationAcquisitionService);
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadComicsTagPublicationsWithCustomPaginationAsOPDS1() throws Exception {
    final Pageable pageable = PageRequest.of(2, 5);

    when(this.publicationCatalogService.findUnreadByTagValue(
            "reader@example.com", ComicTagType.CHARACTER, "batman", pageable))
        .thenReturn(new PageImpl<>(List.of(), pageable, 0));

    this.mockMvc
        .perform(
            get("/opds/catalog/unread/characters/batman")
                .param("page", "2")
                .param("size", "5")
                .accept(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS1PublicationFeed.MEDIA_TYPE));

    verify(this.publicationCatalogService)
        .findUnreadByTagValue("reader@example.com", ComicTagType.CHARACTER, "batman", pageable);
    verifyNoInteractions(this.publicationAcquisitionService);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsUnsupportedTagCategoryAsOPDS2ReturnsBadRequest() throws Exception {
    this.mockMvc
        .perform(get("/opds/catalog/all/unsupported").accept(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(this.catalogNavigationService);
    verifyNoInteractions(this.publicationCatalogService);
    verifyNoInteractions(this.publicationAcquisitionService);
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadComicsUnsupportedTagCategoryAsOPDS1ReturnsBadRequest() throws Exception {
    this.mockMvc
        .perform(get("/opds/catalog/unread/unsupported").accept(OPDS1Feed.MEDIA_TYPE))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(this.catalogNavigationService);
    verifyNoInteractions(this.publicationCatalogService);
    verifyNoInteractions(this.publicationAcquisitionService);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsUnsupportedTagPublicationCategoryAsOPDS1ReturnsBadRequest() throws Exception {
    this.mockMvc
        .perform(
            get("/opds/catalog/all/unsupported/batman").accept(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(this.publicationCatalogService);
    verifyNoInteractions(this.publicationAcquisitionService);
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadComicsUnsupportedTagPublicationCategoryAsOPDS2ReturnsBadRequest() throws Exception {
    this.mockMvc
        .perform(
            get("/opds/catalog/unread/unsupported/batman").accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(this.publicationCatalogService);
    verifyNoInteractions(this.publicationAcquisitionService);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsTagPublicationsWithNegativePageReturnsBadRequest() throws Exception {
    this.mockMvc
        .perform(
            get("/opds/catalog/all/characters/batman")
                .param("page", "-1")
                .accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(this.publicationCatalogService);
    verifyNoInteractions(this.publicationAcquisitionService);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsTagPublicationsWithZeroSizeReturnsBadRequest() throws Exception {
    this.mockMvc
        .perform(
            get("/opds/catalog/all/characters/batman")
                .param("size", "0")
                .accept(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(this.publicationCatalogService);
    verifyNoInteractions(this.publicationAcquisitionService);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsUnsupportedTagCategoryReturnsBadRequest() throws Exception {
    this.mockMvc
        .perform(get("/opds/catalog/all/unsupported").accept(OPDS1Feed.MEDIA_TYPE))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(this.catalogNavigationService);
    verifyNoInteractions(this.publicationCatalogService);
    verifyNoInteractions(this.publicationAcquisitionService);
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadComicsUnsupportedTagCategoryReturnsBadRequest() throws Exception {
    this.mockMvc
        .perform(get("/opds/catalog/unread/unsupported").accept(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(this.catalogNavigationService);
    verifyNoInteractions(this.publicationCatalogService);
    verifyNoInteractions(this.publicationAcquisitionService);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsUnsupportedTagPublicationCategoryReturnsBadRequest() throws Exception {
    this.mockMvc
        .perform(
            get("/opds/catalog/all/unsupported/batman").accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(this.publicationCatalogService);
    verifyNoInteractions(this.publicationAcquisitionService);
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadComicsUnsupportedTagPublicationCategoryReturnsBadRequest() throws Exception {
    this.mockMvc
        .perform(
            get("/opds/catalog/unread/unsupported/batman").accept(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(this.publicationCatalogService);
    verifyNoInteractions(this.publicationAcquisitionService);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsTagPublicationsAsOPDS1() throws Exception {
    when(this.publicationCatalogService.findByTagValue(
            ComicTagType.CHARACTER, "batman", PageRequest.of(0, 20)))
        .thenReturn(new PageImpl<>(List.of(this.publication), PageRequest.of(0, 20), 1));

    this.mockMvc
        .perform(get("/opds/catalog/all/characters/batman").accept(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("<feed")))
        .andExpect(content().string(containsString("batman")))
        .andExpect(content().string(containsString("Amazing Spider-Man #1")))
        .andExpect(content().string(containsString(COVER_URL)))
        .andExpect(content().string(containsString(ACQUISITION_URL)));

    verify(this.publicationCatalogService)
        .findByTagValue(ComicTagType.CHARACTER, "batman", PageRequest.of(0, 20));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsTagPublicationsAsOPDS2() throws Exception {
    when(this.publicationCatalogService.findByTagValue(
            ComicTagType.CHARACTER, "batman", PageRequest.of(0, 20)))
        .thenReturn(new PageImpl<>(List.of(this.publication), PageRequest.of(0, 20), 1));

    this.mockMvc
        .perform(get("/opds/catalog/all/characters/batman").accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"title\":\"batman\"")))
        .andExpect(content().string(containsString("\"title\":\"Amazing Spider-Man #1\"")))
        .andExpect(content().string(containsString(ACQUISITION_URL)));

    verify(this.publicationCatalogService)
        .findByTagValue(ComicTagType.CHARACTER, "batman", PageRequest.of(0, 20));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadComicsTagPublicationsAsOPDS1() throws Exception {
    when(this.publicationCatalogService.findUnreadByTagValue(
            "reader@example.com", ComicTagType.CHARACTER, "batman", PageRequest.of(0, 20)))
        .thenReturn(new PageImpl<>(List.of(this.publication), PageRequest.of(0, 20), 1));

    this.mockMvc
        .perform(
            get("/opds/catalog/unread/characters/batman").accept(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("<feed")))
        .andExpect(content().string(containsString("batman")))
        .andExpect(content().string(containsString("Amazing Spider-Man #1")))
        .andExpect(content().string(containsString(COVER_URL)))
        .andExpect(content().string(containsString(ACQUISITION_URL)));

    verify(this.publicationCatalogService)
        .findUnreadByTagValue(
            "reader@example.com", ComicTagType.CHARACTER, "batman", PageRequest.of(0, 20));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadComicsTagPublicationsAsOPDS2() throws Exception {
    when(this.publicationCatalogService.findUnreadByTagValue(
            "reader@example.com", ComicTagType.CHARACTER, "batman", PageRequest.of(0, 20)))
        .thenReturn(new PageImpl<>(List.of(this.publication), PageRequest.of(0, 20), 1));

    this.mockMvc
        .perform(
            get("/opds/catalog/unread/characters/batman").accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"title\":\"batman\"")))
        .andExpect(content().string(containsString("\"title\":\"Amazing Spider-Man #1\"")))
        .andExpect(content().string(containsString(ACQUISITION_URL)));

    verify(this.publicationCatalogService)
        .findUnreadByTagValue(
            "reader@example.com", ComicTagType.CHARACTER, "batman", PageRequest.of(0, 20));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithAnonymousUser
  void getUnreadComicsTagPublicationsAsOPDS1WithoutAuthentication() throws Exception {
    this.mockMvc
        .perform(
            get("/opds/catalog/unread/characters/batman").accept(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isUnauthorized());

    verifyNoInteractions(this.publicationCatalogService);
    verifyNoInteractions(this.publicationAcquisitionService);
  }

  @Test
  @WithAnonymousUser
  void getUnreadComicsTagPublicationsAsOPDS2WithoutAuthentication() throws Exception {
    this.mockMvc
        .perform(
            get("/opds/catalog/unread/characters/batman").accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isUnauthorized());

    verifyNoInteractions(this.publicationCatalogService);
    verifyNoInteractions(this.publicationAcquisitionService);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsSeriesPublicationsAsOPDS1() throws Exception {
    when(this.publicationCatalogService.findSeriesByName("amazing-spider-man"))
        .thenReturn(Optional.of(this.series));
    when(this.publicationCatalogService.findBySeries(this.series, PageRequest.of(0, 20)))
        .thenReturn(new PageImpl<>(List.of(this.publication), PageRequest.of(0, 20), 1));

    this.mockMvc
        .perform(
            get("/opds/catalog/all/series/amazing-spider-man")
                .accept(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("Amazing Spider-Man #1")))
        .andExpect(content().string(containsString(COVER_URL)))
        .andExpect(content().string(containsString(ACQUISITION_URL)));

    verify(this.publicationCatalogService).findSeriesByName("amazing-spider-man");
    verify(this.publicationCatalogService).findBySeries(this.series, PageRequest.of(0, 20));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getAllComicsSeriesPublicationsAsOPDS2() throws Exception {
    when(this.publicationCatalogService.findSeriesByName("amazing-spider-man"))
        .thenReturn(Optional.of(this.series));
    when(this.publicationCatalogService.findBySeries(this.series, PageRequest.of(0, 20)))
        .thenReturn(new PageImpl<>(List.of(this.publication), PageRequest.of(0, 20), 1));

    this.mockMvc
        .perform(
            get("/opds/catalog/all/series/amazing-spider-man")
                .accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"title\":\"Amazing Spider-Man #1\"")))
        .andExpect(content().string(containsString(ACQUISITION_URL)));

    verify(this.publicationCatalogService).findSeriesByName("amazing-spider-man");
    verify(this.publicationCatalogService).findBySeries(this.series, PageRequest.of(0, 20));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadComicsSeriesPublicationsAsOPDS1() throws Exception {
    when(this.publicationCatalogService.findUnreadSeriesByName(
            "reader@example.com", "amazing-spider-man"))
        .thenReturn(Optional.of(this.series));
    when(this.publicationCatalogService.findUnreadBySeries(
            "reader@example.com", this.series, PageRequest.of(0, 20)))
        .thenReturn(new PageImpl<>(List.of(this.publication), PageRequest.of(0, 20), 1));

    this.mockMvc
        .perform(
            get("/opds/catalog/unread/series/amazing-spider-man")
                .accept(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("Amazing Spider-Man #1")))
        .andExpect(content().string(containsString(ACQUISITION_URL)));

    verify(this.publicationCatalogService)
        .findUnreadSeriesByName("reader@example.com", "amazing-spider-man");
    verify(this.publicationCatalogService)
        .findUnreadBySeries("reader@example.com", this.series, PageRequest.of(0, 20));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void getUnreadComicsSeriesPublicationsAsOPDS2() throws Exception {
    when(this.publicationCatalogService.findUnreadSeriesByName(
            "reader@example.com", "amazing-spider-man"))
        .thenReturn(Optional.of(this.series));
    when(this.publicationCatalogService.findUnreadBySeries(
            "reader@example.com", this.series, PageRequest.of(0, 20)))
        .thenReturn(new PageImpl<>(List.of(this.publication), PageRequest.of(0, 20), 1));

    this.mockMvc
        .perform(
            get("/opds/catalog/unread/series/amazing-spider-man")
                .accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"title\":\"Amazing Spider-Man #1\"")))
        .andExpect(content().string(containsString(ACQUISITION_URL)));

    verify(this.publicationCatalogService)
        .findUnreadSeriesByName("reader@example.com", "amazing-spider-man");
    verify(this.publicationCatalogService)
        .findUnreadBySeries("reader@example.com", this.series, PageRequest.of(0, 20));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithAnonymousUser
  void getUnreadComicsSeriesPublicationsAsOPDS1WithoutAuthentication() throws Exception {
    this.mockMvc
        .perform(
            get("/opds/catalog/unread/series/amazing-spider-man")
                .accept(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isUnauthorized());

    verifyNoInteractions(this.publicationCatalogService);
    verifyNoInteractions(this.publicationAcquisitionService);
  }

  @Test
  @WithAnonymousUser
  void getUnreadComicsSeriesPublicationsAsOPDS2WithoutAuthentication() throws Exception {
    this.mockMvc
        .perform(
            get("/opds/catalog/unread/series/amazing-spider-man")
                .accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isUnauthorized());

    verifyNoInteractions(this.publicationCatalogService);
    verifyNoInteractions(this.publicationAcquisitionService);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getSeriesPublicationsAsOPDS1OmitsPublicationWithoutAcquisition() throws Exception {
    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.empty());

    this.mockMvc
        .perform(
            get("/opds/catalog/publishers/marvel/series/amazing-spider-man")
                .accept(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentType(MediaType.parseMediaType(OPDS1PublicationFeed.MEDIA_TYPE)))
        .andExpect(content().string(not(containsString("Amazing Spider-Man #1"))));

    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getSeriesPublicationsAsOPDS1OmitsPublicationWithMissingArchive() throws Exception {
    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.of(createMissingArchiveAcquisition()));

    this.mockMvc
        .perform(
            get("/opds/catalog/publishers/marvel/series/amazing-spider-man")
                .accept(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentType(MediaType.parseMediaType(OPDS1PublicationFeed.MEDIA_TYPE)))
        .andExpect(content().string(not(containsString("Amazing Spider-Man #1"))));

    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getSeriesPublicationsAsOPDS2() throws Exception {
    this.mockMvc
        .perform(
            get("/opds/catalog/publishers/marvel/series/amazing-spider-man")
                .accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"metadata\"")))
        .andExpect(content().string(containsString("\"title\":\"Amazing Spider-Man #1\"")))
        .andExpect(content().string(containsString("\"name\":\"Amazing Spider-Man\"")))
        .andExpect(content().string(containsString(ACQUISITION_URL)))
        .andExpect(content().string(containsString(COVER_URL)))
        .andExpect(content().string(containsString(COVER_RELATION)));

    verify(this.publicationCatalogService).findPublisherByName("marvel");
    verify(this.publicationCatalogService).findSeriesByName(this.publisher, "amazing-spider-man");
    verify(this.publicationCatalogService)
        .findByPublisherAndSeries(this.publisher, this.series, PageRequest.of(0, 20));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getSeriesPublicationsAsOPDS2OmitsPublicationWithoutAcquisition() throws Exception {
    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.empty());

    this.mockMvc
        .perform(
            get("/opds/catalog/publishers/marvel/series/amazing-spider-man")
                .accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"numberOfItems\":1")))
        .andExpect(content().string(containsString("\"publications\":[]")))
        .andExpect(content().string(not(containsString("Amazing Spider-Man #1"))));

    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getSeriesPublicationsAsOPDS2OmitsPublicationWithMissingArchive() throws Exception {
    final PublicationAcquisition missingArchive = createMissingArchiveAcquisition();
    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.of(missingArchive));

    this.mockMvc
        .perform(
            get("/opds/catalog/publishers/marvel/series/amazing-spider-man")
                .accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"numberOfItems\":1")))
        .andExpect(content().string(containsString("\"publications\":[]")));

    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getPublicationAsOPDS1() throws Exception {
    when(this.publicationCatalogService.findById(PUBLICATION_ID))
        .thenReturn(Optional.of(this.publication));

    final MvcResult result =
        this.mockMvc
            .perform(
                get("/opds/catalog/publications/{publicationId}", PUBLICATION_ID)
                    .accept(OPDS1PublicationEntry.MEDIA_TYPE))
            .andExpect(status().isOk())
            .andExpect(
                content().contentType(MediaType.parseMediaType(OPDS1PublicationEntry.MEDIA_TYPE)))
            .andReturn();

    final Document document = parseXml(result.getResponse().getContentAsString());

    assertEquals(
        "entry",
        document.getDocumentElement().getLocalName(),
        "Expected the standalone publication document root to be Atom entry");
    assertEquals(
        ATOM_NAMESPACE,
        document.getDocumentElement().getNamespaceURI(),
        "Expected the standalone publication document root to use the Atom namespace");

    assertXmlElementPresent(document, ATOM_NAMESPACE, "id");
    assertXmlElementText(document, ATOM_NAMESPACE, "title", "Amazing Spider-Man #1");
    assertXmlElementPresent(document, ATOM_NAMESPACE, "updated");

    assertXmlLinkAttributes(document, COVER_RELATION, COVER_URL, null, null, null);

    assertXmlLinkAttributes(
        document,
        "http://opds-spec.org/acquisition",
        ACQUISITION_URL,
        ARCHIVE_MEDIA_TYPE,
        ARCHIVE_FILENAME,
        String.valueOf(ARCHIVE_LENGTH));

    verify(this.publicationCatalogService).findById(PUBLICATION_ID);
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getPublicationAsOPDS2() throws Exception {
    when(this.publicationCatalogService.findById(PUBLICATION_ID))
        .thenReturn(Optional.of(this.publication));

    this.mockMvc
        .perform(
            get("/opds/catalog/publications/{publicationId}", PUBLICATION_ID)
                .accept(OPDS2Publication.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2Publication.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"title\":\"Amazing Spider-Man #1\"")))
        .andExpect(content().string(containsString(PUBLICATION_URL)))
        .andExpect(content().string(containsString(ACQUISITION_URL)))
        .andExpect(content().string(containsString(COVER_URL)))
        .andExpect(content().string(containsString(COVER_RELATION)));

    verify(this.publicationCatalogService).findById(PUBLICATION_ID);
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getPublicationWhenNotFoundReturnsNotFound() throws Exception {
    when(this.publicationCatalogService.findById(PUBLICATION_ID)).thenReturn(Optional.empty());

    this.mockMvc
        .perform(
            get("/opds/catalog/publications/{publicationId}", PUBLICATION_ID)
                .accept(OPDS2Publication.MEDIA_TYPE))
        .andExpect(status().isNotFound());

    verify(this.publicationCatalogService).findById(PUBLICATION_ID);
    verify(this.publicationAcquisitionService, never()).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getPublicationAsOPDS2WithoutAcquisitionReturnsNotFound() throws Exception {
    when(this.publicationCatalogService.findById(PUBLICATION_ID))
        .thenReturn(Optional.of(this.publication));
    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.empty());

    this.mockMvc
        .perform(
            get("/opds/catalog/publications/{publicationId}", PUBLICATION_ID)
                .accept(OPDS2Publication.MEDIA_TYPE))
        .andExpect(status().isNotFound());

    verify(this.publicationCatalogService).findById(PUBLICATION_ID);
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getPublicationAsOPDS2WithMissingArchiveReturnsNotFound() throws Exception {
    when(this.publicationCatalogService.findById(PUBLICATION_ID))
        .thenReturn(Optional.of(this.publication));
    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.of(createMissingArchiveAcquisition()));

    this.mockMvc
        .perform(
            get("/opds/catalog/publications/{publicationId}", PUBLICATION_ID)
                .accept(OPDS2Publication.MEDIA_TYPE))
        .andExpect(status().isNotFound());

    verify(this.publicationCatalogService).findById(PUBLICATION_ID);
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getPublicationWithUnsupportedAcceptHeaderReturnsNotAcceptable() throws Exception {
    this.mockMvc
        .perform(
            get("/opds/catalog/publications/{publicationId}", PUBLICATION_ID)
                .accept(MediaType.APPLICATION_PDF))
        .andExpect(status().isNotAcceptable());
  }

  @Test
  @WithMockUser(roles = "READER")
  void getSearchDescription() throws Exception {
    this.mockMvc
        .perform(get("/opds/catalog/search.xml").accept(OpenSearchDescription.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OpenSearchDescription.MEDIA_TYPE))
        .andExpect(content().string(containsString("<OpenSearchDescription")))
        .andExpect(content().string(containsString("ShortName")))
        .andExpect(content().string(containsString("Search the ComiXed comic book catalog")))
        .andExpect(content().string(containsString(OPDS1PublicationFeed.MEDIA_TYPE)))
        .andExpect(content().string(not(containsString(OPDS2PublicationFeed.MEDIA_TYPE))));
  }

  @Test
  @WithMockUser(roles = "READER")
  void searchAsOPDS1() throws Exception {
    when(this.publicationCatalogService.search("spider-man", PageRequest.of(0, 20)))
        .thenReturn(new PageImpl<>(List.of(this.publication), PageRequest.of(0, 20), 1));

    this.mockMvc
        .perform(
            get("/opds/catalog/search")
                .param("q", "spider-man")
                .accept(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("<feed")))
        .andExpect(content().string(containsString("Search results: spider-man")))
        .andExpect(content().string(containsString("Amazing Spider-Man #1")))
        .andExpect(result -> {
          final Document document = parseXml(result.getResponse().getContentAsString());
          final NodeList links =
              document.getElementsByTagNameNS("http://www.w3.org/2005/Atom", "link");

          final boolean hasSearchLink =
              IntStream.range(0, links.getLength())
                  .mapToObj(index -> (Element) links.item(index))
                  .anyMatch(link ->
                      "search".equals(link.getAttribute("rel"))
                          && "/opds/catalog/search.xml".equals(link.getAttribute("href"))
                          && "application/opensearchdescription+xml"
                              .equals(link.getAttribute("type")));

          assertTrue(hasSearchLink, "Expected OPDS 1.2 search discovery link");
        });

    verify(this.publicationCatalogService).search("spider-man", PageRequest.of(0, 20));
    verify(this.publicationCatalogService, never())
        .searchUnread(anyString(), anyString(), any(Pageable.class));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(roles = "READER")
  void searchAsOPDS1OmitsPublicationWithoutAcquisition() throws Exception {
    when(this.publicationCatalogService.search("spider-man", PageRequest.of(0, 20)))
        .thenReturn(new PageImpl<>(List.of(this.publication), PageRequest.of(0, 20), 1));
    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.empty());

    this.mockMvc
        .perform(
            get("/opds/catalog/search")
                .param("q", "spider-man")
                .accept(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(content().string(not(containsString("Amazing Spider-Man #1"))));

    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(roles = "READER")
  void searchAsOPDS1OmitsPublicationWithMissingArchive() throws Exception {
    when(this.publicationCatalogService.search("spider-man", PageRequest.of(0, 20)))
        .thenReturn(new PageImpl<>(List.of(this.publication), PageRequest.of(0, 20), 1));
    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.of(createMissingArchiveAcquisition()));

    this.mockMvc
        .perform(
            get("/opds/catalog/search")
                .param("q", "spider-man")
                .accept(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(content().string(not(containsString("Amazing Spider-Man #1"))));

    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(roles = "READER")
  void searchAsOPDS2() throws Exception {
    when(this.publicationCatalogService.search("spider-man", PageRequest.of(0, 20)))
        .thenReturn(new PageImpl<>(List.of(this.publication), PageRequest.of(0, 20), 1));

    this.mockMvc
        .perform(
            get("/opds/catalog/search")
                .param("query", "spider-man")
                .accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"title\":\"Search results: spider-man\"")))
        .andExpect(content().string(containsString("\"title\":\"Amazing Spider-Man #1\"")))
        .andExpect(content().string(containsString(ACQUISITION_URL)));

    verify(this.publicationCatalogService).search("spider-man", PageRequest.of(0, 20));
    verify(this.publicationCatalogService, never())
        .searchUnread(anyString(), anyString(), any(Pageable.class));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(roles = "READER")
  void searchAsOPDS2OmitsPublicationWithoutAcquisition() throws Exception {
    when(this.publicationCatalogService.search("spider-man", PageRequest.of(0, 20)))
        .thenReturn(new PageImpl<>(List.of(this.publication), PageRequest.of(0, 20), 1));
    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.empty());

    this.mockMvc
        .perform(
            get("/opds/catalog/search")
                .param("query", "spider-man")
                .accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"numberOfItems\":1")))
        .andExpect(content().string(containsString("\"publications\":[]")));

    verify(this.publicationCatalogService).search("spider-man", PageRequest.of(0, 20));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(roles = "READER")
  void searchAsOPDS2OmitsPublicationWithMissingArchive() throws Exception {
    when(this.publicationCatalogService.search("spider-man", PageRequest.of(0, 20)))
        .thenReturn(new PageImpl<>(List.of(this.publication), PageRequest.of(0, 20), 1));
    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.of(createMissingArchiveAcquisition()));

    this.mockMvc
        .perform(
            get("/opds/catalog/search")
                .param("query", "spider-man")
                .accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"numberOfItems\":1")))
        .andExpect(content().string(containsString("\"publications\":[]")));

    verify(this.publicationCatalogService).search("spider-man", PageRequest.of(0, 20));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void searchUnreadAsOPDS1() throws Exception {
    when(this.publicationCatalogService.searchUnread(
            "reader@example.com", "spider-man", PageRequest.of(0, 20)))
        .thenReturn(new PageImpl<>(List.of(this.publication), PageRequest.of(0, 20), 1));

    this.mockMvc
        .perform(
            get("/opds/catalog/search")
                .param("q", "spider-man")
                .param("unread", "true")
                .accept(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("Amazing Spider-Man #1")));

    verify(this.publicationCatalogService)
        .searchUnread("reader@example.com", "spider-man", PageRequest.of(0, 20));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void searchUnreadAsOPDS1PreservesSearchParametersInPaginationLinks() throws Exception {
    when(this.publicationCatalogService.searchUnread(
            "reader@example.com", "spider-man", PageRequest.of(1, 5)))
        .thenReturn(new PageImpl<>(List.of(this.publication), PageRequest.of(1, 5), 15));

    this.mockMvc
        .perform(
            get("/opds/catalog/search?q=spider-man&unread=true&page=1&size=5")
                .accept(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS1PublicationFeed.MEDIA_TYPE))
        .andExpect(result -> {
          final Document document = parseXml(result.getResponse().getContentAsString());
          final NodeList links = document.getElementsByTagNameNS(ATOM_NAMESPACE, "link");

          final Map<String, String> hrefs = new HashMap<>();
          IntStream.range(0, links.getLength())
              .mapToObj(index -> (Element) links.item(index))
              .forEach(link -> hrefs.put(link.getAttribute("rel"), link.getAttribute("href")));

          assertEquals(
              "/opds/catalog/search?q=spider-man&unread=true&page=1&size=5", hrefs.get("self"));
          assertEquals(
              "/opds/catalog/search?q=spider-man&unread=true&page=0&size=5", hrefs.get("first"));
          assertEquals(
              "/opds/catalog/search?q=spider-man&unread=true&page=0&size=5", hrefs.get("previous"));
          assertEquals(
              "/opds/catalog/search?q=spider-man&unread=true&page=2&size=5", hrefs.get("next"));
          assertEquals(
              "/opds/catalog/search?q=spider-man&unread=true&page=2&size=5", hrefs.get("last"));
        });

    verify(this.publicationCatalogService)
        .searchUnread("reader@example.com", "spider-man", PageRequest.of(1, 5));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(username = "reader@example.com", roles = "READER")
  void searchUnreadAsOPDS2() throws Exception {
    when(this.publicationCatalogService.searchUnread(
            "reader@example.com", "spider-man", PageRequest.of(0, 20)))
        .thenReturn(new PageImpl<>(List.of(this.publication), PageRequest.of(0, 20), 1));

    this.mockMvc
        .perform(
            get("/opds/catalog/search")
                .param("query", "spider-man")
                .param("unread", "true")
                .accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(content().string(containsString("\"title\":\"Amazing Spider-Man #1\"")));

    verify(this.publicationCatalogService)
        .searchUnread("reader@example.com", "spider-man", PageRequest.of(0, 20));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(roles = "READER")
  void searchWithoutQueryReturnsBadRequest() throws Exception {
    this.mockMvc
        .perform(get("/opds/catalog/search").accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isBadRequest());
  }

  @Test
  @WithMockUser(roles = "READER")
  void searchWithBlankQueryReturnsBadRequest() throws Exception {
    this.mockMvc
        .perform(
            get("/opds/catalog/search").param("query", " ").accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isBadRequest());
  }

  @Test
  @WithMockUser(roles = "READER")
  void searchWithNegativePageReturnsBadRequest() throws Exception {
    this.mockMvc
        .perform(
            get("/opds/catalog/search")
                .param("query", "spider-man")
                .param("page", "-1")
                .accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isBadRequest());
  }

  @Test
  @WithMockUser(roles = "READER")
  void searchWithZeroSizeReturnsBadRequest() throws Exception {
    this.mockMvc
        .perform(
            get("/opds/catalog/search")
                .param("query", "spider-man")
                .param("size", "0")
                .accept(OPDS2PublicationFeed.MEDIA_TYPE))
        .andExpect(status().isBadRequest());
  }

  @Test
  @WithMockUser(roles = "READER")
  void searchWithCustomPaginationUsesRequestedPageAndSize() throws Exception {
    final Pageable pageable = PageRequest.of(2, 5);

    when(this.publicationCatalogService.search("spider-man", pageable))
        .thenReturn(new PageImpl<>(List.of(), pageable, 0));

    this.mockMvc
        .perform(
            get("/opds/catalog/search")
                .param("query", "spider-man")
                .param("page", "2")
                .param("size", "5")
                .accept(OPDS2NavigationFeed.MEDIA_TYPE))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(OPDS2NavigationFeed.MEDIA_TYPE));

    verify(this.publicationCatalogService).search("spider-man", pageable);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getPublicationAsOPDS1WithoutAcquisitionReturnsNotFound() throws Exception {
    when(this.publicationCatalogService.findById(PUBLICATION_ID))
        .thenReturn(Optional.of(this.publication));
    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.empty());

    this.mockMvc
        .perform(
            get("/opds/catalog/publications/{publicationId}", PUBLICATION_ID)
                .accept(OPDS1PublicationEntry.MEDIA_TYPE))
        .andExpect(status().isNotFound());

    verify(this.publicationCatalogService).findById(PUBLICATION_ID);
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  @WithMockUser(roles = "READER")
  void getPublicationAsOPDS1WithMissingArchiveReturnsNotFound() throws Exception {
    when(this.publicationCatalogService.findById(PUBLICATION_ID))
        .thenReturn(Optional.of(this.publication));
    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.of(createMissingArchiveAcquisition()));

    this.mockMvc
        .perform(
            get("/opds/catalog/publications/{publicationId}", PUBLICATION_ID)
                .accept(OPDS1PublicationEntry.MEDIA_TYPE))
        .andExpect(status().isNotFound());

    verify(this.publicationCatalogService).findById(PUBLICATION_ID);
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  private PublicationAcquisition createMissingArchiveAcquisition() {
    final File missingFile = this.tempDir.resolve("missing-archive.cbz").toFile();

    return new PublicationAcquisition(
        PUBLICATION_ID, missingFile, "missing-archive.cbz", ARCHIVE_MEDIA_TYPE, ARCHIVE_LENGTH);
  }

  private Document parseXml(final String xml) throws Exception {
    final DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    factory.setNamespaceAware(true);
    factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
    factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
    factory.setXIncludeAware(false);
    factory.setExpandEntityReferences(false);

    return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
  }

  private void assertXmlElementPresent(
      final Document document, final String namespace, final String localName) {
    final NodeList elements = document.getElementsByTagNameNS(namespace, localName);

    assertEquals(
        1,
        elements.getLength(),
        "Expected exactly one {" + namespace + "}" + localName + " element");

    assertFalse(
        elements.item(0).getTextContent().isBlank(),
        "Expected {" + namespace + "}" + localName + " to contain text");
  }

  private void assertXmlElementText(
      final String xml, final String namespace, final String localName, final String expectedText)
      throws Exception {
    final Document document = parseXml(xml);
    final NodeList elements = document.getElementsByTagNameNS(namespace, localName);

    assertEquals(
        1,
        elements.getLength(),
        "Expected exactly one {" + namespace + "}" + localName + " element");
    assertEquals(expectedText, elements.item(0).getTextContent());
  }

  private void assertXmlElementText(
      final Document document,
      final String namespace,
      final String localName,
      final String expectedText) {
    final NodeList elements = document.getElementsByTagNameNS(namespace, localName);

    assertEquals(
        1,
        elements.getLength(),
        "Expected exactly one {" + namespace + "}" + localName + " element");
    assertEquals(expectedText, elements.item(0).getTextContent());
  }

  private void assertXmlLinkAttributes(
      final Document document,
      final String relation,
      final String expectedHref,
      final String expectedType,
      final String expectedTitle,
      final String expectedLength) {
    final NodeList links = document.getElementsByTagNameNS(ATOM_NAMESPACE, "link");

    int matchingLinks = 0;

    for (int i = 0; i < links.getLength(); i++) {
      final Element link = (Element) links.item(i);

      if (relation.equals(link.getAttribute("rel"))) {
        matchingLinks++;

        assertEquals(expectedHref, link.getAttribute("href"));

        if (expectedType != null) {
          assertEquals(expectedType, link.getAttribute("type"));
        }
        if (expectedTitle != null) {
          assertEquals(expectedTitle, link.getAttribute("title"));
        }
        if (expectedLength != null) {
          assertEquals(expectedLength, link.getAttribute("length"));
        }
      }
    }

    assertEquals(1, matchingLinks, "Expected exactly one link with relation: " + relation);
  }

  private CatalogNavigation characterNavigation(final String scope) {
    final String title = "all".equals(scope) ? "All Comics Characters" : "Unread Comics Characters";
    final String href = "/opds/catalog/" + scope + "/characters/batman";

    return new CatalogNavigation(
        scope + "-characters",
        title,
        List.of(
            new CatalogNavigationEntry(
                "batman",
                "Batman",
                null,
                List.of(
                    new CatalogNavigationLink(
                        "children",
                        href,
                        OPDS2NavigationFeed.MEDIA_TYPE,
                        "Batman",
                        CatalogNavigationLink.TargetType.NAVIGATION)))));
  }
}
