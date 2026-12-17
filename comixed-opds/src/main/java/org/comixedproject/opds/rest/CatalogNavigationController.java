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

import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.time.Instant;
import java.util.*;
import lombok.extern.log4j.Log4j2;
import org.comixedproject.model.comicbooks.ComicTagType;
import org.comixedproject.model.comicbooks.PublisherSummary;
import org.comixedproject.model.comicbooks.SeriesSummary;
import org.comixedproject.opds.model.*;
import org.comixedproject.opds.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * <code>CatalogNavigationController</code> provides the OPDS catalog navigation endpoints.
 *
 * @author Darryl L. Pierce
 */
@RestController
@Log4j2
@RequestMapping("/opds/catalog")
public class CatalogNavigationController {
  private static final String ROOT_HREF = "/opds/catalog";
  public static final String SEARCH_TEMPLATE =
      "/opds/catalog/search?q={searchTerms}&size={count?}&page={startPage?}"
          + "&unread={comixed:unread?}";

  @Autowired private CatalogNavigationService catalogNavigationService;
  @Autowired private PublicationCatalogService publicationCatalogService;
  @Autowired private PublicationAcquisitionService publicationAcquisitionService;
  @Autowired private OPDS1NavigationFeedMapper opds1NavigationFeedMapper;
  @Autowired private OPDS2NavigationFeedMapper opds2NavigationFeedMapper;
  @Autowired private OPDS1PublicationFeedMapper opds1PublicationFeedMapper;
  @Autowired private OPDS2PublicationFeedMapper opds2PublicationFeedMapper;

  @GetMapping(produces = OPDS1Feed.MEDIA_TYPE)
  public OPDS1Feed getRootCatalogAsOPDS1(HttpServletRequest request) {
    log.info("Returning OPDS 1.2 root catalog");

    return this.opds1NavigationFeedMapper.map(
        this.catalogNavigationService.findRoot(),
        request.getRequestURI(),
        ROOT_HREF,
        Instant.now());
  }

  @GetMapping(produces = OPDS2NavigationFeed.MEDIA_TYPE)
  public OPDS2NavigationFeed getRootCatalogAsOPDS2(HttpServletRequest request) {
    log.info("Returning OPDS 2.0 root catalog");

    return this.opds2NavigationFeedMapper.map(
        this.catalogNavigationService.findRoot(), request.getRequestURI());
  }

  @GetMapping(path = "/all", produces = OPDS1Feed.MEDIA_TYPE)
  public OPDS1Feed getAllComicsCategoriesAsOPDS1(HttpServletRequest request) {
    log.info("Returning OPDS 1.2 categories for all comics");

    return this.opds1NavigationFeedMapper.map(
        this.catalogNavigationService.findCategories("all"),
        request.getRequestURI(),
        ROOT_HREF,
        Instant.now());
  }

  @GetMapping(path = "/all", produces = OPDS2NavigationFeed.MEDIA_TYPE)
  public OPDS2NavigationFeed getAllComicsCategoriesAsOPDS2(HttpServletRequest request) {
    log.info("Returning OPDS 2.0 categories for all comics");

    return this.opds2NavigationFeedMapper.map(
        this.catalogNavigationService.findCategories("all"), request.getRequestURI());
  }

  @GetMapping(path = "/unread", produces = OPDS1Feed.MEDIA_TYPE)
  public OPDS1Feed getUnreadComicsCategoriesAsOPDS1(HttpServletRequest request) {
    log.info("Returning OPDS 1.2 categories for unread comics");

    return this.opds1NavigationFeedMapper.map(
        this.catalogNavigationService.findCategories("unread"),
        request.getRequestURI(),
        ROOT_HREF,
        Instant.now());
  }

  @GetMapping(path = "/unread", produces = OPDS2NavigationFeed.MEDIA_TYPE)
  public OPDS2NavigationFeed getUnreadComicsCategoriesAsOPDS2(HttpServletRequest request) {
    log.info("Returning OPDS 2.0 categories for unread comics");

    return this.opds2NavigationFeedMapper.map(
        this.catalogNavigationService.findCategories("unread"), request.getRequestURI());
  }

  @GetMapping(path = "/all/series", produces = OPDS1Feed.MEDIA_TYPE)
  public OPDS1Feed getAllComicsSeriesAsOPDS1(HttpServletRequest request) {
    log.info("Returning OPDS 1.2 global series for all comics");

    return this.opds1NavigationFeedMapper.map(
        this.catalogNavigationService.findSeries("all", null),
        request.getRequestURI(),
        ROOT_HREF,
        Instant.now());
  }

  @GetMapping(path = "/all/{category}", produces = OPDS1Feed.MEDIA_TYPE)
  public OPDS1Feed getAllComicsTagValuesAsOPDS1(
      @PathVariable String category, HttpServletRequest request) {
    log.info("Returning OPDS 1.2 {} for all comics", category);

    return this.opds1NavigationFeedMapper.map(
        this.catalogNavigationService.findTagValues("all", category, null, findTagType(category)),
        request.getRequestURI(),
        ROOT_HREF,
        Instant.now());
  }

  @GetMapping(path = "/all/{category}", produces = OPDS2NavigationFeed.MEDIA_TYPE)
  public OPDS2NavigationFeed getAllComicsTagValuesAsOPDS2(
      @PathVariable String category, HttpServletRequest request) {
    log.info("Returning OPDS 2.0 {} for all comics", category);

    return this.opds2NavigationFeedMapper.map(
        this.catalogNavigationService.findTagValues("all", category, null, findTagType(category)),
        request.getRequestURI());
  }

  @GetMapping(path = "/unread/{category}", produces = OPDS1Feed.MEDIA_TYPE)
  public OPDS1Feed getUnreadComicsTagValuesAsOPDS1(
      @PathVariable String category, Principal principal, HttpServletRequest request) {
    log.info("Returning OPDS 1.2 {} for unread comics", category);

    if (principal == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
    }

    return this.opds1NavigationFeedMapper.map(
        this.catalogNavigationService.findTagValues(
            "unread", category, principal.getName(), findTagType(category)),
        request.getRequestURI(),
        ROOT_HREF,
        Instant.now());
  }

  @GetMapping(path = "/unread/{category}", produces = OPDS2NavigationFeed.MEDIA_TYPE)
  public OPDS2NavigationFeed getUnreadComicsTagValuesAsOPDS2(
      @PathVariable String category, Principal principal, HttpServletRequest request) {
    log.info("Returning OPDS 2.0 {} for unread comics", category);

    if (principal == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
    }

    return this.opds2NavigationFeedMapper.map(
        this.catalogNavigationService.findTagValues(
            "unread", category, principal.getName(), findTagType(category)),
        request.getRequestURI());
  }

  @GetMapping(path = "/all/{category}/{value}", produces = OPDS1PublicationFeed.MEDIA_TYPE)
  public OPDS1PublicationFeed getAllComicsTagPublicationsAsOPDS1(
      @PathVariable String category,
      @PathVariable String value,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      HttpServletRequest request) {
    log.info("Returning OPDS 1.2 publications for all comics, {}: {}", category, value);

    final Page<Publication> publications = findTagPublications(category, value, page, size);
    final Map<UUID, PublicationAcquisition> acquisitions = findAvailableAcquisitions(publications);
    final Page<Publication> availablePublications =
        filterAvailablePublications(publications, acquisitions);

    return this.opds1PublicationFeedMapper.map(
        availablePublications,
        value,
        getRequestHref(request),
        ROOT_HREF,
        Instant.now(),
        acquisitions);
  }

  @GetMapping(path = "/all/{category}/{value}", produces = OPDS2PublicationFeed.MEDIA_TYPE)
  public OPDS2PublicationFeed getAllComicsTagPublicationsAsOPDS2(
      @PathVariable String category,
      @PathVariable String value,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      HttpServletRequest request) {
    log.info("Returning OPDS 2.0 publications for all comics, {}: {}", category, value);

    final Page<Publication> publications = findTagPublications(category, value, page, size);
    final Map<UUID, PublicationAcquisition> acquisitions = findAvailableAcquisitions(publications);
    final Page<Publication> availablePublications =
        filterAvailablePublications(publications, acquisitions);

    return this.opds2PublicationFeedMapper.map(
        availablePublications, value, getRequestHref(request), ROOT_HREF, acquisitions);
  }

  @GetMapping(path = "/unread/{category}/{value}", produces = OPDS1PublicationFeed.MEDIA_TYPE)
  public OPDS1PublicationFeed getUnreadComicsTagPublicationsAsOPDS1(
      @PathVariable String category,
      @PathVariable String value,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      Principal principal,
      HttpServletRequest request) {
    log.info("Returning OPDS 1.2 publications for unread comics, {}: {}", category, value);

    if (principal == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
    }

    final Page<Publication> publications =
        findUnreadTagPublications(principal.getName(), category, value, page, size);
    final Map<UUID, PublicationAcquisition> acquisitions = findAvailableAcquisitions(publications);
    final Page<Publication> availablePublications =
        filterAvailablePublications(publications, acquisitions);

    return this.opds1PublicationFeedMapper.map(
        availablePublications,
        value,
        getRequestHref(request),
        ROOT_HREF,
        Instant.now(),
        acquisitions);
  }

  @GetMapping(path = "/unread/{category}/{value}", produces = OPDS2PublicationFeed.MEDIA_TYPE)
  public OPDS2PublicationFeed getUnreadComicsTagPublicationsAsOPDS2(
      @PathVariable String category,
      @PathVariable String value,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      Principal principal,
      HttpServletRequest request) {
    log.info("Returning OPDS 2.0 publications for unread comics, {}: {}", category, value);

    if (principal == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
    }

    final Page<Publication> publications =
        findUnreadTagPublications(principal.getName(), category, value, page, size);
    final Map<UUID, PublicationAcquisition> acquisitions = findAvailableAcquisitions(publications);
    final Page<Publication> availablePublications =
        filterAvailablePublications(publications, acquisitions);

    return this.opds2PublicationFeedMapper.map(
        availablePublications, value, getRequestHref(request), ROOT_HREF, acquisitions);
  }

  @GetMapping(path = "/all/series", produces = OPDS2NavigationFeed.MEDIA_TYPE)
  public OPDS2NavigationFeed getAllComicsSeriesAsOPDS2(HttpServletRequest request) {
    log.info("Returning OPDS 2.0 global series for all comics");

    return this.opds2NavigationFeedMapper.map(
        this.catalogNavigationService.findSeries("all", null), request.getRequestURI());
  }

  @GetMapping(path = "/unread/series", produces = OPDS1Feed.MEDIA_TYPE)
  public OPDS1Feed getUnreadComicsSeriesAsOPDS1(Principal principal, HttpServletRequest request) {
    log.info("Returning OPDS 1.2 global series for unread comics");

    if (principal == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
    }

    return this.opds1NavigationFeedMapper.map(
        this.catalogNavigationService.findSeries("unread", principal.getName()),
        request.getRequestURI(),
        ROOT_HREF,
        Instant.now());
  }

  @GetMapping(path = "/unread/series", produces = OPDS2NavigationFeed.MEDIA_TYPE)
  public OPDS2NavigationFeed getUnreadComicsSeriesAsOPDS2(
      Principal principal, HttpServletRequest request) {
    log.info("Returning OPDS 2.0 global series for unread comics");

    if (principal == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
    }

    return this.opds2NavigationFeedMapper.map(
        this.catalogNavigationService.findSeries("unread", principal.getName()),
        request.getRequestURI());
  }

  @GetMapping(path = "/all/publishers", produces = OPDS1Feed.MEDIA_TYPE)
  public OPDS1Feed getAllComicsPublishersAsOPDS1(HttpServletRequest request) {
    log.info("Returning OPDS 1.2 publishers for all comics");

    return this.opds1NavigationFeedMapper.map(
        this.catalogNavigationService.findPublishers("all", null),
        request.getRequestURI(),
        ROOT_HREF,
        Instant.now());
  }

  @GetMapping(path = "/all/publishers", produces = OPDS2NavigationFeed.MEDIA_TYPE)
  public OPDS2NavigationFeed getAllComicsPublishersAsOPDS2(HttpServletRequest request) {
    log.info("Returning OPDS 2.0 publishers for all comics");

    return this.opds2NavigationFeedMapper.map(
        this.catalogNavigationService.findPublishers("all", null), request.getRequestURI());
  }

  @GetMapping(path = "/unread/publishers", produces = OPDS1Feed.MEDIA_TYPE)
  public OPDS1Feed getUnreadComicsPublishersAsOPDS1(
      Principal principal, HttpServletRequest request) {
    log.info("Returning OPDS 1.2 publishers for unread comics");

    if (principal == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
    }

    return this.opds1NavigationFeedMapper.map(
        this.catalogNavigationService.findPublishers("unread", principal.getName()),
        request.getRequestURI(),
        ROOT_HREF,
        Instant.now());
  }

  @GetMapping(path = "/unread/publishers", produces = OPDS2NavigationFeed.MEDIA_TYPE)
  public OPDS2NavigationFeed getUnreadComicsPublishersAsOPDS2(
      Principal principal, HttpServletRequest request) {
    log.info("Returning OPDS 2.0 publishers for unread comics");

    if (principal == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
    }

    return this.opds2NavigationFeedMapper.map(
        this.catalogNavigationService.findPublishers("unread", principal.getName()),
        request.getRequestURI());
  }

  @GetMapping(path = "/publishers", produces = OPDS1Feed.MEDIA_TYPE)
  public OPDS1Feed getPublishersAsOPDS1(HttpServletRequest request) {
    log.info("Returning OPDS 1.2 publisher navigation");

    return this.opds1NavigationFeedMapper.map(
        this.catalogNavigationService.findPublishers(),
        request.getRequestURI(),
        ROOT_HREF,
        Instant.now());
  }

  @GetMapping(path = "/publishers", produces = OPDS2NavigationFeed.MEDIA_TYPE)
  public OPDS2NavigationFeed getPublishersAsOPDS2(HttpServletRequest request) {
    log.info("Returning OPDS 2.0 publisher navigation");

    return this.opds2NavigationFeedMapper.map(
        this.catalogNavigationService.findPublishers(), request.getRequestURI());
  }

  @GetMapping(path = "/all/publishers/{publisher}/series", produces = OPDS1Feed.MEDIA_TYPE)
  public OPDS1Feed getAllComicsPublisherSeriesAsOPDS1(
      @PathVariable String publisher, HttpServletRequest request) {
    log.info("Returning OPDS 1.2 series for all comics, publisher: {}", publisher);

    final PublisherSummary publisherSummary = findPublisher(publisher);

    return this.opds1NavigationFeedMapper.map(
        this.catalogNavigationService.findSeriesByPublisher("all", null, publisherSummary),
        request.getRequestURI(),
        ROOT_HREF,
        Instant.now());
  }

  @GetMapping(
      path = "/all/publishers/{publisher}/series",
      produces = OPDS2NavigationFeed.MEDIA_TYPE)
  public OPDS2NavigationFeed getAllComicsPublisherSeriesAsOPDS2(
      @PathVariable String publisher, HttpServletRequest request) {
    log.info("Returning OPDS 2.0 series for all comics, publisher: {}", publisher);

    final PublisherSummary publisherSummary = findPublisher(publisher);

    return this.opds2NavigationFeedMapper.map(
        this.catalogNavigationService.findSeriesByPublisher("all", null, publisherSummary),
        request.getRequestURI());
  }

  @GetMapping(path = "/unread/publishers/{publisher}/series", produces = OPDS1Feed.MEDIA_TYPE)
  public OPDS1Feed getUnreadComicsPublisherSeriesAsOPDS1(
      @PathVariable String publisher, Principal principal, HttpServletRequest request) {
    log.info("Returning OPDS 1.2 series for unread comics, publisher: {}", publisher);

    if (principal == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
    }

    final PublisherSummary publisherSummary = findPublisher(publisher);

    return this.opds1NavigationFeedMapper.map(
        this.catalogNavigationService.findSeriesByPublisher(
            "unread", principal.getName(), publisherSummary),
        request.getRequestURI(),
        ROOT_HREF,
        Instant.now());
  }

  @GetMapping(
      path = "/unread/publishers/{publisher}/series",
      produces = OPDS2NavigationFeed.MEDIA_TYPE)
  public OPDS2NavigationFeed getUnreadComicsPublisherSeriesAsOPDS2(
      @PathVariable String publisher, Principal principal, HttpServletRequest request) {
    log.info("Returning OPDS 2.0 series for unread comics, publisher: {}", publisher);

    if (principal == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
    }

    final PublisherSummary publisherSummary = findPublisher(publisher);

    return this.opds2NavigationFeedMapper.map(
        this.catalogNavigationService.findSeriesByPublisher(
            "unread", principal.getName(), publisherSummary),
        request.getRequestURI());
  }

  @GetMapping(path = "/publishers/{publisher}/series", produces = OPDS1Feed.MEDIA_TYPE)
  public OPDS1Feed getPublisherSeriesAsOPDS1(
      @PathVariable String publisher, HttpServletRequest request) {
    log.info("Returning OPDS 1.2 series navigation for publisher: {}", publisher);

    final PublisherSummary publisherSummary = findPublisher(publisher);

    return this.opds1NavigationFeedMapper.map(
        this.catalogNavigationService.findSeriesByPublisher(publisherSummary),
        request.getRequestURI(),
        ROOT_HREF,
        Instant.now());
  }

  @GetMapping(path = "/publishers/{publisher}/series", produces = OPDS2NavigationFeed.MEDIA_TYPE)
  public OPDS2NavigationFeed getPublisherSeriesAsOPDS2(
      @PathVariable String publisher, HttpServletRequest request) {
    log.info("Returning OPDS 2.0 series navigation for publisher: {}", publisher);

    final PublisherSummary publisherSummary = findPublisher(publisher);

    return this.opds2NavigationFeedMapper.map(
        this.catalogNavigationService.findSeriesByPublisher(publisherSummary),
        request.getRequestURI());
  }

  @GetMapping(
      path = "/publishers/{publisher}/series/{series}",
      produces = OPDS1PublicationFeed.MEDIA_TYPE)
  public OPDS1PublicationFeed getSeriesPublicationsAsOPDS1(
      @PathVariable String publisher,
      @PathVariable String series,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      HttpServletRequest request) {
    log.info("Returning OPDS 1.2 publications for publisher: {}, series: {}", publisher, series);

    final PublisherSummary publisherSummary = findPublisher(publisher);
    final SeriesSummary seriesSummary = findSeries(publisherSummary, series);
    final Page<Publication> publications =
        findPublications(publisherSummary, seriesSummary, page, size);
    final Map<UUID, PublicationAcquisition> acquisitions = findAvailableAcquisitions(publications);
    final Page<Publication> availablePublications =
        filterAvailablePublications(publications, acquisitions);

    return this.opds1PublicationFeedMapper.map(
        availablePublications,
        seriesSummary.displayName(),
        getRequestHref(request),
        ROOT_HREF,
        Instant.now(),
        acquisitions);
  }

  @GetMapping(
      path = "/publishers/{publisher}/series/{series}",
      produces = OPDS2PublicationFeed.MEDIA_TYPE)
  public OPDS2PublicationFeed getSeriesPublicationsAsOPDS2(
      @PathVariable String publisher,
      @PathVariable String series,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      HttpServletRequest request) {
    log.info("Returning OPDS 2.0 publications for publisher: {}, series: {}", publisher, series);

    final PublisherSummary publisherSummary = findPublisher(publisher);
    final SeriesSummary seriesSummary = findSeries(publisherSummary, series);
    final Page<Publication> publications =
        findPublications(publisherSummary, seriesSummary, page, size);
    final Map<UUID, PublicationAcquisition> acquisitions = findAvailableAcquisitions(publications);
    final Page<Publication> availablePublications =
        filterAvailablePublications(publications, acquisitions);

    return this.opds2PublicationFeedMapper.map(
        availablePublications,
        seriesSummary.displayName(),
        getRequestHref(request),
        ROOT_HREF,
        acquisitions);
  }

  @GetMapping(
      path = "/all/publishers/{publisher}/series/{series}",
      produces = OPDS1PublicationFeed.MEDIA_TYPE)
  public OPDS1PublicationFeed getAllComicsSeriesPublicationsByPublisherAsOPDS1(
      @PathVariable String publisher,
      @PathVariable String series,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      HttpServletRequest request) {
    log.info(
        "Returning OPDS 1.2 publications for all comics, publisher: {}, series: {}",
        publisher,
        series);

    final PublisherSummary publisherSummary = findPublisher(publisher);
    final SeriesSummary seriesSummary = findSeries(publisherSummary, series);
    final Page<Publication> publications =
        findPublications(publisherSummary, seriesSummary, page, size);
    final Map<UUID, PublicationAcquisition> acquisitions = findAvailableAcquisitions(publications);
    final Page<Publication> availablePublications =
        filterAvailablePublications(publications, acquisitions);

    return this.opds1PublicationFeedMapper.map(
        availablePublications,
        seriesSummary.displayName(),
        getRequestHref(request),
        ROOT_HREF,
        Instant.now(),
        acquisitions);
  }

  @GetMapping(
      path = "/all/publishers/{publisher}/series/{series}",
      produces = OPDS2PublicationFeed.MEDIA_TYPE)
  public OPDS2PublicationFeed getAllComicsSeriesPublicationsByPublisherAsOPDS2(
      @PathVariable String publisher,
      @PathVariable String series,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      HttpServletRequest request) {
    log.info(
        "Returning OPDS 2.0 publications for all comics, publisher: {}, series: {}",
        publisher,
        series);

    final PublisherSummary publisherSummary = findPublisher(publisher);
    final SeriesSummary seriesSummary = findSeries(publisherSummary, series);
    final Page<Publication> publications =
        findPublications(publisherSummary, seriesSummary, page, size);
    final Map<UUID, PublicationAcquisition> acquisitions = findAvailableAcquisitions(publications);
    final Page<Publication> availablePublications =
        filterAvailablePublications(publications, acquisitions);

    return this.opds2PublicationFeedMapper.map(
        availablePublications,
        seriesSummary.displayName(),
        getRequestHref(request),
        ROOT_HREF,
        acquisitions);
  }

  @GetMapping(
      path = "/unread/publishers/{publisher}/series/{series}",
      produces = OPDS1PublicationFeed.MEDIA_TYPE)
  public OPDS1PublicationFeed getUnreadSeriesPublicationsByPublisherAsOPDS1(
      @PathVariable String publisher,
      @PathVariable String series,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      Principal principal,
      HttpServletRequest request) {
    log.info(
        "Returning unread OPDS 1.2 publications for publisher: {}, series: {}", publisher, series);

    if (principal == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }

    final PublisherSummary publisherSummary = findPublisher(publisher);
    final SeriesSummary seriesSummary = findSeries(publisherSummary, series);
    final Page<Publication> publications =
        findUnreadPublications(principal.getName(), publisherSummary, seriesSummary, page, size);
    final Map<UUID, PublicationAcquisition> acquisitions = findAvailableAcquisitions(publications);
    final Page<Publication> availablePublications =
        filterAvailablePublications(publications, acquisitions);

    return this.opds1PublicationFeedMapper.map(
        availablePublications,
        seriesSummary.displayName(),
        getRequestHref(request),
        ROOT_HREF,
        Instant.now(),
        acquisitions);
  }

  @GetMapping(
      path = "/unread/publishers/{publisher}/series/{series}",
      produces = OPDS2PublicationFeed.MEDIA_TYPE)
  public OPDS2PublicationFeed getUnreadSeriesPublicationsByPublisherAsOPDS2(
      @PathVariable String publisher,
      @PathVariable String series,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      Principal principal,
      HttpServletRequest request) {
    log.info(
        "Returning unread OPDS 2.0 publications for publisher: {}, series: {}", publisher, series);

    if (principal == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }

    final PublisherSummary publisherSummary = findPublisher(publisher);
    final SeriesSummary seriesSummary = findSeries(publisherSummary, series);
    final Page<Publication> publications =
        findUnreadPublications(principal.getName(), publisherSummary, seriesSummary, page, size);
    final Map<UUID, PublicationAcquisition> acquisitions = findAvailableAcquisitions(publications);
    final Page<Publication> availablePublications =
        filterAvailablePublications(publications, acquisitions);

    return this.opds2PublicationFeedMapper.map(
        availablePublications,
        seriesSummary.displayName(),
        getRequestHref(request),
        ROOT_HREF,
        acquisitions);
  }

  @GetMapping(path = "/search", produces = OPDS1PublicationFeed.MEDIA_TYPE)
  public OPDS1PublicationFeed searchAsOPDS1(
      @RequestParam("q") String searchTerm,
      @RequestParam(defaultValue = "false") boolean unread,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      Principal principal,
      HttpServletRequest request) {
    log.info("Searching OPDS 1.2 publications: {}, unread: {}", searchTerm, unread);

    final Page<Publication> publications =
        findSearchResults(searchTerm, unread, page, size, principal);
    final Map<UUID, PublicationAcquisition> acquisitions = findAvailableAcquisitions(publications);
    final Page<Publication> availablePublications =
        filterAvailablePublications(publications, acquisitions);

    return this.opds1PublicationFeedMapper.map(
        availablePublications,
        "Search results: " + searchTerm,
        getRequestHref(request),
        ROOT_HREF,
        Instant.now(),
        acquisitions);
  }

  @GetMapping(path = "/all/series/{series}", produces = OPDS1PublicationFeed.MEDIA_TYPE)
  public OPDS1PublicationFeed getAllComicsSeriesPublicationsAsOPDS1(
      @PathVariable String series,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      HttpServletRequest request) {
    log.info("Returning OPDS 1.2 publications for all comics, series: {}", series);

    final SeriesSummary seriesSummary = findGlobalSeries(series);
    final Page<Publication> publications = findGlobalPublications(seriesSummary, page, size);
    final Map<UUID, PublicationAcquisition> acquisitions = findAvailableAcquisitions(publications);
    final Page<Publication> availablePublications =
        filterAvailablePublications(publications, acquisitions);

    return this.opds1PublicationFeedMapper.map(
        availablePublications,
        seriesSummary.displayName(),
        getRequestHref(request),
        ROOT_HREF,
        Instant.now(),
        acquisitions);
  }

  @GetMapping(path = "/all/series/{series}", produces = OPDS2PublicationFeed.MEDIA_TYPE)
  public OPDS2PublicationFeed getAllComicsSeriesPublicationsAsOPDS2(
      @PathVariable String series,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      HttpServletRequest request) {
    log.info("Returning OPDS 2.0 publications for all comics, series: {}", series);

    final SeriesSummary seriesSummary = findGlobalSeries(series);
    final Page<Publication> publications = findGlobalPublications(seriesSummary, page, size);
    final Map<UUID, PublicationAcquisition> acquisitions = findAvailableAcquisitions(publications);
    final Page<Publication> availablePublications =
        filterAvailablePublications(publications, acquisitions);

    return this.opds2PublicationFeedMapper.map(
        availablePublications,
        seriesSummary.displayName(),
        getRequestHref(request),
        ROOT_HREF,
        acquisitions);
  }

  @GetMapping(path = "/unread/series/{series}", produces = OPDS1PublicationFeed.MEDIA_TYPE)
  public OPDS1PublicationFeed getUnreadComicsSeriesPublicationsAsOPDS1(
      @PathVariable String series,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      Principal principal,
      HttpServletRequest request) {
    log.info("Returning OPDS 1.2 publications for unread comics, series: {}", series);

    if (principal == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
    }

    final SeriesSummary seriesSummary = findUnreadGlobalSeries(principal.getName(), series);
    final Page<Publication> publications =
        findUnreadGlobalPublications(principal.getName(), seriesSummary, page, size);
    final Map<UUID, PublicationAcquisition> acquisitions = findAvailableAcquisitions(publications);
    final Page<Publication> availablePublications =
        filterAvailablePublications(publications, acquisitions);

    return this.opds1PublicationFeedMapper.map(
        availablePublications,
        seriesSummary.displayName(),
        getRequestHref(request),
        ROOT_HREF,
        Instant.now(),
        acquisitions);
  }

  @GetMapping(path = "/unread/series/{series}", produces = OPDS2PublicationFeed.MEDIA_TYPE)
  public OPDS2PublicationFeed getUnreadComicsSeriesPublicationsAsOPDS2(
      @PathVariable String series,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      Principal principal,
      HttpServletRequest request) {
    log.info("Returning OPDS 2.0 publications for unread comics, series: {}", series);

    if (principal == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
    }

    final SeriesSummary seriesSummary = findUnreadGlobalSeries(principal.getName(), series);
    final Page<Publication> publications =
        findUnreadGlobalPublications(principal.getName(), seriesSummary, page, size);
    final Map<UUID, PublicationAcquisition> acquisitions = findAvailableAcquisitions(publications);
    final Page<Publication> availablePublications =
        filterAvailablePublications(publications, acquisitions);

    return this.opds2PublicationFeedMapper.map(
        availablePublications,
        seriesSummary.displayName(),
        getRequestHref(request),
        ROOT_HREF,
        acquisitions);
  }

  private SeriesSummary findGlobalSeries(String normalizedName) {
    return this.publicationCatalogService
        .findSeriesByName(normalizedName)
        .orElseThrow(() ->
            new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Series not found: " + normalizedName));
  }

  private SeriesSummary findUnreadGlobalSeries(String email, String normalizedName) {
    return this.publicationCatalogService
        .findUnreadSeriesByName(email, normalizedName)
        .orElseThrow(() ->
            new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Series not found: " + normalizedName));
  }

  private Page<Publication> findGlobalPublications(SeriesSummary series, int page, int size) {
    if (page < 0 || size < 1) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Page must be non-negative and size must be positive");
    }

    return this.publicationCatalogService.findBySeries(series, PageRequest.of(page, size));
  }

  private Page<Publication> findUnreadGlobalPublications(
      String email, SeriesSummary series, int page, int size) {
    if (page < 0 || size < 1) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Page must be non-negative and size must be positive");
    }

    return this.publicationCatalogService.findUnreadBySeries(
        email, series, PageRequest.of(page, size));
  }

  private Page<Publication> findTagPublications(String category, String value, int page, int size) {
    if (page < 0 || size < 1) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Page must be non-negative and size must be positive");
    }

    return this.publicationCatalogService.findByTagValue(
        findTagType(category), value, PageRequest.of(page, size));
  }

  private Page<Publication> findUnreadTagPublications(
      String email, String category, String value, int page, int size) {
    if (page < 0 || size < 1) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Page must be non-negative and size must be positive");
    }

    return this.publicationCatalogService.findUnreadByTagValue(
        email, findTagType(category), value, PageRequest.of(page, size));
  }

  @GetMapping(path = "/publications/{publicationId}", produces = OPDS1PublicationEntry.MEDIA_TYPE)
  public OPDS1PublicationEntry getPublicationAsOPDS1(@PathVariable UUID publicationId) {
    log.info("Returning OPDS 1.2 publication: {}", publicationId);

    final Publication publication = findPublication(publicationId);
    final PublicationAcquisition acquisition =
        findAvailableAcquisition(publicationId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Publication archive not found: " + publicationId));

    return this.opds1PublicationFeedMapper.map(publication, Instant.now(), acquisition);
  }

  @GetMapping(path = "/publications/{publicationId}", produces = OPDS2Publication.MEDIA_TYPE)
  public OPDS2Publication getPublicationAsOPDS2(@PathVariable UUID publicationId) {
    log.info("Returning OPDS 2.0 publication: {}", publicationId);

    final Publication publication = findPublication(publicationId);
    final PublicationAcquisition acquisition =
        findAvailableAcquisition(publicationId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Publication archive not found: " + publicationId));

    return this.opds2PublicationFeedMapper.map(publication, acquisition);
  }

  @GetMapping(path = "/search.xml", produces = OpenSearchDescription.MEDIA_TYPE)
  public OpenSearchDescription getSearchDescription() {
    log.info("Returning OpenSearch description");

    return new OpenSearchDescription(
        "ComiXed",
        "Search the ComiXed comic book catalog",
        List.of(new OpenSearchUrl(OPDS1PublicationFeed.MEDIA_TYPE, SEARCH_TEMPLATE)),
        List.of(new OpenSearchQuery("example", "batman")));
  }

  @GetMapping(path = "/search", produces = OPDS2PublicationFeed.MEDIA_TYPE)
  public OPDS2PublicationFeed searchAsOPDS2(
      @RequestParam("query") String searchTerm,
      @RequestParam(defaultValue = "false") boolean unread,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      Principal principal,
      HttpServletRequest request) {
    log.info("Searching OPDS 2.0 publications: {}, unread: {}", searchTerm, unread);

    final Page<Publication> publications =
        findSearchResults(searchTerm, unread, page, size, principal);
    final Map<UUID, PublicationAcquisition> acquisitions = findAvailableAcquisitions(publications);
    final Page<Publication> availablePublications =
        filterAvailablePublications(publications, acquisitions);

    return this.opds2PublicationFeedMapper.map(
        availablePublications,
        "Search results: " + searchTerm,
        getRequestHref(request),
        ROOT_HREF,
        acquisitions);
  }

  private PublisherSummary findPublisher(String normalizedName) {
    return this.publicationCatalogService
        .findPublisherByName(normalizedName)
        .orElseThrow(() ->
            new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Publisher not found: " + normalizedName));
  }

  private SeriesSummary findSeries(PublisherSummary publisher, String normalizedName) {
    return this.publicationCatalogService
        .findSeriesByName(publisher, normalizedName)
        .orElseThrow(() ->
            new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Series not found: " + normalizedName));
  }

  private Page<Publication> findPublications(
      PublisherSummary publisher, SeriesSummary series, int page, int size) {
    if (page < 0 || size < 1) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Page must be non-negative and size must be positive");
    }

    return this.publicationCatalogService.findByPublisherAndSeries(
        publisher, series, PageRequest.of(page, size));
  }

  private Publication findPublication(UUID publicationId) {
    return this.publicationCatalogService
        .findById(publicationId)
        .orElseThrow(() ->
            new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Publication not found: " + publicationId));
  }

  private Page<Publication> findSearchResults(
      String searchTerm, boolean unread, int page, int size, Principal principal) {
    if (page < 0 || size < 1) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Page must be non-negative and size must be positive");
    }

    if (searchTerm == null || searchTerm.isBlank()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search term cannot be empty");
    }

    final PageRequest pageable = PageRequest.of(page, size);

    if (unread) {
      if (principal == null) {
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
      }

      return this.publicationCatalogService.searchUnread(principal.getName(), searchTerm, pageable);
    }

    return this.publicationCatalogService.search(searchTerm, pageable);
  }

  private Map<UUID, PublicationAcquisition> findAvailableAcquisitions(
      Page<Publication> publications) {
    final Map<UUID, PublicationAcquisition> result = new HashMap<>();

    for (Publication publication : publications.getContent()) {
      findAvailableAcquisition(publication.id())
          .ifPresent(acquisition -> result.put(publication.id(), acquisition));
    }

    return result;
  }

  private Optional<PublicationAcquisition> findAvailableAcquisition(UUID publicationId) {
    return this.publicationAcquisitionService
        .findByPublicationId(publicationId)
        .filter(acquisition -> acquisition.file().isFile() && acquisition.file().canRead());
  }

  private Page<Publication> filterAvailablePublications(
      Page<Publication> publications, Map<UUID, PublicationAcquisition> acquisitions) {
    final List<Publication> available =
        publications.getContent().stream()
            .filter(publication -> acquisitions.containsKey(publication.id()))
            .toList();

    return new PageImpl<>(available, publications.getPageable(), publications.getTotalElements());
  }

  private String getRequestHref(HttpServletRequest request) {
    final String queryString = request.getQueryString();

    return queryString == null
        ? request.getRequestURI()
        : request.getRequestURI() + "?" + queryString;
  }

  private ComicTagType findTagType(String category) {
    return switch (category) {
      case "characters" -> ComicTagType.CHARACTER;
      case "teams" -> ComicTagType.TEAM;
      case "locations" -> ComicTagType.LOCATION;
      case "stories" -> ComicTagType.STORY;
      default ->
          throw new ResponseStatusException(
              HttpStatus.BAD_REQUEST, "Unsupported catalog category: " + category);
    };
  }

  private Page<Publication> findUnreadPublications(
      String email, PublisherSummary publisher, SeriesSummary series, int page, int size) {
    if (page < 0 || size < 1) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Page must be non-negative and size must be positive");
    }

    return this.publicationCatalogService.findUnreadByPublisherAndSeries(
        email, publisher, series, PageRequest.of(page, size));
  }
}
