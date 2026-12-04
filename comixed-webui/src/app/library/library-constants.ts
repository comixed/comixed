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

import { API_ROOT_URL } from '@app/app-constants';

// URLS
export const LOAD_COMIC_FILES_FROM_SESSION_URL = `${API_ROOT_URL}/files/session`;
export const LOAD_COMIC_FILES_URL = `${API_ROOT_URL}/files/contents`;
export const TOGGLE_COMIC_FILE_SELECTIONS_URL = `${API_ROOT_URL}/files/import/selections`;
export const SEND_COMIC_FILES_URL = `${API_ROOT_URL}/files/import`;

export const LOAD_LIBRARY_STATE_URL = `${API_ROOT_URL}/library/state`;
export const LOAD_SELECTED_COMICS_URL = `${API_ROOT_URL}/comics/selected`;
export const LOAD_COMICS_BY_FILTER_URL = `${API_ROOT_URL}/comics/filtered`;
export const LOAD_UNREAD_COMICS_URL = `${API_ROOT_URL}/comics/unread`;
export const LOAD_READ_COMICS_URL = `${API_ROOT_URL}/comics/read`;
export const LOAD_COMICS_BY_TAG_TYPE_AND_VALUE_URL = `${API_ROOT_URL}/comics/collections/\${tagType}/\${tagValue}`;

export const LOAD_COMIC_URL = `${API_ROOT_URL}/comics/\${comicId}`;
export const GET_COMIC_COVER_URL = `${API_ROOT_URL}/comics/\${id}/cover/content`;
export const MISSING_COMIC_IMAGE_URL = '/images/library/missing-comic-file.png';
export const UPDATE_COMIC_URL = `${API_ROOT_URL}/comics/\${id}`;
export const GET_PAGE_CONTENT_URL = `${API_ROOT_URL}/pages/\${pageId}/content`;

export const LOAD_PUBLISHER_LIST_URL = `${API_ROOT_URL}/collections/publishers`;
export const LOAD_PUBLISHER_SERIES_LIST_URL = `${API_ROOT_URL}/collections/publishers/\${publisherName}`;
export const LOAD_SERIES_LIST_URL = `${API_ROOT_URL}/collections/series`;
export const LOAD_SERIES_DETAIL_URL = `${API_ROOT_URL}/collections/series/detail`;
export const LOAD_COLLECTION_ENTRIES_URL = `${API_ROOT_URL}/collections/\${tagType}`;

export const LOAD_SELECTED_COMIC_ID_LIST_URL = `${API_ROOT_URL}/comics/selections`;
export const SELECT_SINGLE_COMIC_URL = `${API_ROOT_URL}/comics/selections/\${comicId}`;
export const DESELECT_SINGLE_COMIC_URL = `${API_ROOT_URL}/comics/selections/\${comicId}`;
export const SET_SELECTED_BY_READ_STATE_URL = `${API_ROOT_URL}/comics/selections/unread`;
export const SET_SELECTED_BY_FILTER_URL = `${API_ROOT_URL}/comics/selections/multiple`;
export const CLEAR_COMIC_SELECTIONS_URL = `${API_ROOT_URL}/comics/selections/clear`;

export const RECREATE_COMIC_FILE_URL = `${API_ROOT_URL}/library/conversion/\${comicId}`;
export const RECREATE_SELECTED_COMIC_FILES_URL = `${API_ROOT_URL}/library/conversion/selected`;

export const BATCH_SCRAPE_SELECTED_COMICS_URL = `${API_ROOT_URL}/metadata/scraping/selected/batch`;

export const ORGANIZE_SELECTED_COMICS_URL = `${API_ROOT_URL}/library/organize`;
export const ORGANIZE_ALL_COMICS_URL = `${API_ROOT_URL}/library/organize/all`;

export const MARK_SINGLE_COMIC_FOR_REMOVAL_URL = `${API_ROOT_URL}/comics/\${comicId}`;
export const UNMARK_SINGLE_COMIC_FOR_REMOVAL_URL = `${API_ROOT_URL}/comics/\${comicId}/undelete`;
export const MARK_SELECTED_COMICS_FOR_REMOVAL_URL = `${API_ROOT_URL}/comics/mark/deleted/selected`;
export const UNMARK_SELECTED_COMICS_FOR_REMOVAL_URL = `${API_ROOT_URL}/comics/mark/deleted/selected`;

export const RESCAN_SINGLE_COMIC_URL = `${API_ROOT_URL}/library/rescan/\${comicId}`;
export const RESCAN_SELECTED_COMICS_URL = `${API_ROOT_URL}/library/rescan/selected`;

// query parameters
export const QUERY_PARAM_COMIC_DETAIL_TAB = 'comic-detail-tab';
export const QUERY_PARAM_SEARCH_TEXT = 'search-text';
export const QUERY_PARAM_PAGE_INDEX = 'index';
export const QUERY_PARAM_PAGE_SIZE = 'size';
export const QUERY_PARAM_READ_ONLY = 'read-flag';
export const QUERY_PARAM_SORT_FIELD = 'sort-by';
export const QUERY_PARAM_SORT_DIRECTION = 'sort-dir';

// messaging
export const REMOTE_LIBRARY_STATE_TOPIC = '/topic/remote-library.update';
export const COMIC_UPDATE_TOPIC = `/topic/comic-book.\${comicId}.update`;
export const COMIC_LIST_UPDATE_TOPIC = '/topic/comic-list.update';
