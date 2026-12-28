/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2017, The ComiXed Project.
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

package org.comixedproject.rest.comicbooks;

import static org.comixedproject.rest.comicbooks.ComicSelectionController.LIBRARY_SELECTIONS;

import com.fasterxml.jackson.annotation.JsonView;
import jakarta.servlet.http.HttpSession;
import java.security.Principal;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.comixedproject.model.comicbooks.Comic;
import org.comixedproject.model.comicbooks.ComicDataSet;
import org.comixedproject.model.comicbooks.ComicTagType;
import org.comixedproject.model.lists.ReadingList;
import org.comixedproject.model.net.DownloadDocument;
import org.comixedproject.model.net.comicbooks.SavePageOrderRequest;
import org.comixedproject.model.net.comicbooks.UpdateComicRequest;
import org.comixedproject.model.net.library.LoadComicForListRequest;
import org.comixedproject.model.net.library.LoadComicsByFilterRequest;
import org.comixedproject.model.net.library.LoadComicsByReadStateRequest;
import org.comixedproject.model.net.library.LoadComicsByTagTypeAndValueRequest;
import org.comixedproject.model.net.library.LoadComicsResponse;
import org.comixedproject.model.net.library.LoadSelectedComicsRequest;
import org.comixedproject.model.user.ComiXedUser;
import org.comixedproject.service.comicbooks.ComicDataService;
import org.comixedproject.service.comicbooks.ComicException;
import org.comixedproject.service.comicbooks.ComicSelectionException;
import org.comixedproject.service.comicbooks.ComicSelectionService;
import org.comixedproject.service.comicbooks.ComicService;
import org.comixedproject.service.comicpages.ComicPageException;
import org.comixedproject.service.comicpages.PageCacheService;
import org.comixedproject.service.lists.ReadingListException;
import org.comixedproject.service.lists.ReadingListService;
import org.comixedproject.service.user.ComiXedUserException;
import org.comixedproject.service.user.UserService;
import org.comixedproject.state.comicbooks.ComicStateAdaptor;
import org.comixedproject.state.comicbooks.ComicStateListener;
import org.comixedproject.views.View;
import org.comixedproject.views.View.ComicView;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * <code>ComicController</code> provides REST endpoints for working with comics.
 *
 * @author Darryl L. Pierce
 */
@RestController
@Log4j2
public class ComicController implements InitializingBean, ComicStateListener {
  /** Image used when no page is found. */
  public static final String MISSING_COMIC_COVER_FILENAME = "/images/missing-comic.png";

  @Autowired private ComicDataService comicDataService;
  @Autowired private ComicSelectionService comicSelectionService;
  @Autowired private PageCacheService pageCacheService;
  @Autowired private ComicService comicService;
  @Autowired private UserService userService;
  @Autowired private ReadingListService readingListService;
  @Autowired private ComicStateAdaptor comicStateAdaptor;

  Map<LoadComicsByFilterRequest, LoadComicsResponse> filterCache = new ConcurrentHashMap<>();
  Map<TagTypeAndValue, LoadComicsResponse> tagAndValueCache = new ConcurrentHashMap<>();

  @Override
  public void afterPropertiesSet() {
    log.trace("Registering for comic state change updates");
    this.comicStateAdaptor.addListener(this);
  }

  @Override
  public void onComicStateChanged(final @NonNull Comic comic) {
    log.debug("Clearing comic caches");
    this.filterCache.clear();
    this.tagAndValueCache.clear();
  }

  /**
   * Retrieves a single comic for a user. The comic is populated with user-specific meta-data.
   *
   * @param comicId the comic id
   * @return the comic data
   * @throws ComicException if the id is invalid
   */
  @GetMapping(value = "/api/comics/{comicId}", produces = MediaType.APPLICATION_JSON_VALUE)
  @JsonView(ComicView.class)
  public ComicDataSet getComic(@PathVariable("comicId") long comicId) throws ComicException {
    log.info("Getting comic: id={}", comicId);
    return this.comicDataService.getComic(comicId);
  }

  /**
   * Downloads a single comic book, identified by record id.
   *
   * @param comicId the record id
   * @return the comic book
   * @throws ComicException if an error occurs
   */
  @GetMapping(value = "/api/comics/{comicId}/download")
  public DownloadDocument downloadComic(@PathVariable("comicId") long comicId)
      throws ComicException {
    log.info("Download comic book: id={}", comicId);
    return this.comicDataService.getComicContent(comicId);
  }

  /**
   * Retrieves the cover page content for a comic.
   *
   * @param comicId the comic id
   * @return the page content
   * @throws ComicPageException if an error occurs
   */
  @GetMapping(value = "/api/comics/{comicId}/cover/content")
  public ResponseEntity<byte[]> getCoverImage(@PathVariable("comicId") final long comicId)
      throws ComicPageException {
    log.info("Getting comic cover content: id={}", comicId);
    return this.pageCacheService.getCoverPageContent(comicId, MISSING_COMIC_COVER_FILENAME);
  }

  /**
   * Updates the order of pages in a comic.
   *
   * @param comicId the comic id
   * @param request the request body
   * @throws ComicException if an error occurs
   */
  @PostMapping(
      value = "/api/comics/{comicId}/pages/order",
      consumes = MediaType.APPLICATION_JSON_VALUE)
  @PreAuthorize("hasRole('ADMIN')")
  public void savePageOrder(
      @PathVariable("comicId") final long comicId, @RequestBody final SavePageOrderRequest request)
      throws ComicException {
    log.info("Updating page order: comic id={}", comicId);
    this.comicDataService.savePageOrder(comicId, request.getEntries());
  }

  /**
   * Updates a comic with all incoming data.
   *
   * @param comicId the comic id
   * @param request the request body
   * @return the updated comic
   * @throws ComicException if the id is invalid
   */
  @PutMapping(
      value = "/api/comics/{comicId}",
      produces = MediaType.APPLICATION_JSON_VALUE,
      consumes = MediaType.APPLICATION_JSON_VALUE)
  @JsonView(ComicView.class)
  public ComicDataSet updateComic(
      @PathVariable("comicId") long comicId, @RequestBody UpdateComicRequest request)
      throws ComicException {
    log.info("Updating comic: id={}", comicId, request);

    return this.comicDataService.updateComic(
        comicId,
        request.getComicType(),
        request.getPublisher(),
        request.getSeries(),
        request.getVolume(),
        request.getIssueNumber(),
        request.getImprint(),
        request.getSortName(),
        request.getTitle(),
        request.getCoverDate(),
        request.getStoreDate());
  }

  /**
   * Marks a comic for deletion.
   *
   * @param comicId the comic id
   * @throws ComicException if the id is invalid
   */
  @DeleteMapping(value = "/api/comics/{comicId}", produces = MediaType.APPLICATION_JSON_VALUE)
  @JsonView({ComicView.class})
  public void deleteComic(@PathVariable("comicId") long comicId) throws ComicException {
    log.info("Deleting comic book: id={}", comicId);
    this.comicDataService.deleteComic(comicId);
  }

  /**
   * Unmarks a comic for deletion.
   *
   * @param comicId the comic id
   * @throws ComicException if the id is invalid
   */
  @PutMapping(value = "/api/comics/{comicId}/undelete", produces = MediaType.APPLICATION_JSON_VALUE)
  @JsonView({ComicView.class})
  public void undeleteComic(@PathVariable("comicId") long comicId) throws ComicException {
    log.info("Undeleting comic book: id={}", comicId);
    this.comicDataService.undeleteComic(comicId);
  }

  /**
   * Deletes the selected comic books.
   *
   * @param session the session
   * @param principal the principal
   * @throws ComicException if an error occurs
   */
  @DeleteMapping(value = "/api/comics/mark/deleted/selected")
  public void deleteSelectedComics(final HttpSession session, final Principal principal)
      throws ComicException {
    try {
      final String email = principal.getName();
      final Set<Long> ids =
          this.comicSelectionService.decodeSelections(session.getAttribute(LIBRARY_SELECTIONS));
      log.info("Deleting multiple comics: email={} ids={}", email, ids.toArray());
      this.comicDataService.deleteComicsById(new HashSet<>(ids));
      this.comicSelectionService.clearSelectedComics(email, ids);
      session.setAttribute(LIBRARY_SELECTIONS, this.comicSelectionService.encodeSelections(ids));
    } catch (ComicSelectionException error) {
      throw new ComicException("Failed to delete selected comic books", error);
    }
  }

  /**
   * Undeletes the selected comic books.
   *
   * @param session the http session
   * @param principal the user principal
   * @throws ComicException if an error occurs
   */
  @PutMapping(
      value = "/api/comics/mark/deleted/selected",
      consumes = MediaType.APPLICATION_JSON_VALUE)
  public void undeleteSelectedComics(final HttpSession session, final Principal principal)
      throws ComicException {
    try {
      final String email = principal.getName();
      final Set<Long> ids =
          this.comicSelectionService.decodeSelections(session.getAttribute(LIBRARY_SELECTIONS));

      log.info("Undeleting multiple comic: email={} ids={}", email, ids.toArray());
      this.comicDataService.undeleteComicsById(new HashSet<>(ids));
      this.comicSelectionService.clearSelectedComics(email, ids);
      session.setAttribute(LIBRARY_SELECTIONS, this.comicSelectionService.encodeSelections(ids));
    } catch (ComicSelectionException error) {
      throw new ComicException("Failed to delete selected comic books", error);
    }
  }

  /**
   * Loads one page's worth of comics.
   *
   * @param request the request body
   * @return the response body
   */
  @PostMapping(
      value = "/api/comics/filtered",
      produces = MediaType.APPLICATION_JSON_VALUE,
      consumes = MediaType.APPLICATION_JSON_VALUE)
  @PreAuthorize("hasRole('READER')")
  @JsonView(View.ComicView.class)
  public LoadComicsResponse loadComicsByFilter(
      @RequestBody final LoadComicsByFilterRequest request) {
    log.info("Loading comics: {}", request);
    if (this.filterCache.containsKey(request)) {
      log.info("Cache hit for request");
      return this.filterCache.get(request);
    }

    final List<Comic> comics =
        this.comicService.loadComicsByFilter(
            request.getCoverYear(),
            request.getCoverMonth(),
            request.getArchiveType(),
            request.getComicType(),
            request.getComicState(),
            request.getUnscrapedState(),
            request.getMissing(),
            request.getSearchText(),
            request.getPublisher(),
            request.getSeries(),
            request.getVolume(),
            request.getPageCount(),
            request.getIndex(),
            request.getSize(),
            request.getSortBy(),
            request.getSortDirection());

    final List<Integer> coverYears =
        this.comicService.getCoverYearsForFilter(
            request.getArchiveType(),
            request.getComicType(),
            request.getComicState(),
            request.getUnscrapedState(),
            request.getMissing(),
            request.getSearchText(),
            request.getPublisher(),
            request.getSeries(),
            request.getVolume(),
            request.getPageCount());

    final List<Integer> coverMonths =
        this.comicService.getCoverMonthsForFilter(
            request.getArchiveType(),
            request.getComicType(),
            request.getComicState(),
            request.getUnscrapedState(),
            request.getMissing(),
            request.getSearchText(),
            request.getPublisher(),
            request.getSeries(),
            request.getVolume(),
            request.getPageCount());

    final long filterCount =
        this.comicService.getComicCountForFilter(
            request.getCoverYear(),
            request.getCoverMonth(),
            request.getArchiveType(),
            request.getComicType(),
            request.getComicState(),
            request.getUnscrapedState(),
            request.getMissing(),
            request.getSearchText(),
            request.getPublisher(),
            request.getSeries(),
            request.getVolume(),
            request.getPageCount());

    final long totalCount = this.comicService.getComicCount();
    final LoadComicsResponse response =
        new LoadComicsResponse(comics, coverYears, coverMonths, totalCount, filterCount);
    this.filterCache.put(request, response);
    return response;
  }

  /**
   * Loads one page's worth of comics that have been selected.
   *
   * @param session the http session
   * @param request the request body
   * @return the response body
   * @throws ComicSelectionException if an error occurs
   */
  @PostMapping(
      value = "/api/comics/selected",
      produces = MediaType.APPLICATION_JSON_VALUE,
      consumes = MediaType.APPLICATION_JSON_VALUE)
  @PreAuthorize("hasRole('READER')")
  @JsonView(View.ComicView.class)
  public LoadComicsResponse loadComicsBySelectedState(
      final HttpSession session, @RequestBody final LoadSelectedComicsRequest request)
      throws ComicSelectionException {
    log.info("Loading selected comics: {}", request);
    final Set<Long> selectedIds =
        this.comicSelectionService.decodeSelections(session.getAttribute(LIBRARY_SELECTIONS));

    final List<Comic> comics =
        this.comicService.loadComicsById(
            request.getSize(),
            request.getIndex(),
            request.getSortBy(),
            request.getSortDirection(),
            selectedIds);

    return new LoadComicsResponse(
        comics,
        Collections.emptyList(),
        Collections.emptyList(),
        selectedIds.size(),
        selectedIds.size());
  }

  /**
   * Loads comics for a tag type and value.
   *
   * @param request the request body
   * @param tagType the tag type
   * @param tagValue the tag value
   * @return the response body
   */
  @PostMapping(
      value = "/api/comics/collections/{tagType}/{tagValue}",
      produces = MediaType.APPLICATION_JSON_VALUE,
      consumes = MediaType.APPLICATION_JSON_VALUE)
  @PreAuthorize("hasRole('READER')")
  @JsonView(View.ComicView.class)
  public LoadComicsResponse loadComicsByTagTypeAndValue(
      @RequestBody final LoadComicsByTagTypeAndValueRequest request,
      @PathVariable("tagType") final ComicTagType tagType,
      @PathVariable("tagValue") final String tagValue) {
    log.info("Loading comics for collection: {}", request);
    final TagTypeAndValue key =
        new TagTypeAndValue(
            tagType,
            tagValue,
            request.getSize(),
            request.getIndex(),
            request.getSortBy(),
            request.getSortDirection());

    if (this.tagAndValueCache.containsKey(key)) {
      log.info("Cache hit for tag: {}={}", tagType, tagValue);
      return this.tagAndValueCache.get(key);
    }

    final List<Comic> comics =
        this.comicService.loadComicsByTagTypeAndValue(
            request.getSize(),
            request.getIndex(),
            tagType,
            tagValue,
            request.getSortBy(),
            request.getSortDirection());
    final long filteredComics =
        this.comicService.getComicCountForTagTypeAndValue(tagType, tagValue);

    final LoadComicsResponse result =
        new LoadComicsResponse(
            comics,
            Collections.emptyList(),
            Collections.emptyList(),
            filteredComics,
            filteredComics);

    this.tagAndValueCache.put(key, result);
    return result;
  }

  /**
   * Loads unread comics for the requesting user.
   *
   * @param principal the user principal
   * @param request the request body
   * @return the comic list
   * @throws ComiXedUserException if the user cannot be found
   */
  @PostMapping(
      value = "/api/comics/unread",
      produces = MediaType.APPLICATION_JSON_VALUE,
      consumes = MediaType.APPLICATION_JSON_VALUE)
  @PreAuthorize("hasRole('READER')")
  @JsonView(View.ComicView.class)
  public LoadComicsResponse loadUnreadComics(
      final Principal principal, @RequestBody final LoadComicsByReadStateRequest request)
      throws ComiXedUserException {
    final String email = principal.getName();
    log.info("Load unread comics: {}", request);

    final ComiXedUser user = this.userService.findByEmail(email);
    final List<Comic> comics =
        this.comicService.loadUnreadComics(
            email,
            request.getSize(),
            request.getIndex(),
            request.getSortBy(),
            request.getSortDirection());

    final long comicCount = this.comicService.getComicCount();
    final long filteredCount = comicCount - user.getReadComics().size();

    return new LoadComicsResponse(
        comics, Collections.emptyList(), Collections.emptyList(), filteredCount, filteredCount);
  }

  /**
   * Loads read comics for the requesting user.
   *
   * @param principal the user principal
   * @param request the request body
   * @return the comic list
   * @throws ComiXedUserException if the user cannot be found
   */
  @PostMapping(
      value = "/api/comics/read",
      produces = MediaType.APPLICATION_JSON_VALUE,
      consumes = MediaType.APPLICATION_JSON_VALUE)
  @PreAuthorize("hasRole('READER')")
  @JsonView(View.ComicView.class)
  public LoadComicsResponse loadReadComics(
      final Principal principal, @RequestBody final LoadComicsByReadStateRequest request)
      throws ComiXedUserException {
    final String email = principal.getName();
    log.info("Loading read comics: {}", request);

    final ComiXedUser user = this.userService.findByEmail(email);
    final Set<Long> readComicIds = user.getReadComics();
    final List<Comic> comics =
        this.comicService.loadComicsById(
            request.getSize(),
            request.getIndex(),
            request.getSortBy(),
            request.getSortDirection(),
            readComicIds);

    final long filteredCount = readComicIds.size();

    return new LoadComicsResponse(
        comics, Collections.emptyList(), Collections.emptyList(), filteredCount, filteredCount);
  }

  /**
   * Loads comics for a reading list.
   *
   * @param principal the user principal
   * @param request the request body
   * @param readingListId the reading list id
   * @return the entries
   * @throws ReadingListException if an error occurs
   */
  @PostMapping(
      value = "/api/comics/lists/{readingListId}",
      produces = MediaType.APPLICATION_JSON_VALUE,
      consumes = MediaType.APPLICATION_JSON_VALUE)
  @PreAuthorize("hasRole('READER')")
  @JsonView(View.ComicView.class)
  public LoadComicsResponse loadComicsForList(
      final Principal principal,
      @RequestBody final LoadComicForListRequest request,
      @PathVariable("readingListId") final long readingListId)
      throws ReadingListException {
    final String email = principal.getName();
    log.info("Loading comics for a list: id={} {}", readingListId, request);

    final ReadingList readingList =
        this.readingListService.loadReadingListForUser(email, readingListId);
    final Set<Long> comicIds = new HashSet<>(readingList.getEntryIds());
    final List<Comic> comics =
        this.comicService.loadComicsById(
            request.getSize(),
            request.getIndex(),
            request.getSortBy(),
            request.getSortDirection(),
            comicIds);

    final long filterCount = readingList.getEntryIds().size();

    return new LoadComicsResponse(
        comics, Collections.emptyList(), Collections.emptyList(), filterCount, filterCount);
  }

  @AllArgsConstructor
  static class TagTypeAndValue {
    @Getter private ComicTagType tagType;
    @Getter private String value;
    @Getter private int size;
    @Getter private int index;
    @Getter private String sortBy;
    @Getter private String sortDirection;

    @Override
    public boolean equals(final Object o) {
      if (o == null || getClass() != o.getClass()) return false;
      final TagTypeAndValue that = (TagTypeAndValue) o;
      return getSize() == that.getSize()
          && getIndex() == that.getIndex()
          && getTagType() == that.getTagType()
          && Objects.equals(getValue(), that.getValue())
          && Objects.equals(getSortBy(), that.getSortBy())
          && Objects.equals(getSortDirection(), that.getSortDirection());
    }

    @Override
    public int hashCode() {
      return Objects.hash(
          getTagType(), getValue(), getSize(), getIndex(), getSortBy(), getSortDirection());
    }
  }
}
