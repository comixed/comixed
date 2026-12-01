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

export const CREATE_METADATA_SOURCE_URL = `${API_ROOT_URL}/metadata/sources`;
export const LOAD_METADATA_SOURCE_LIST_URL = `${API_ROOT_URL}/metadata/sources`;
export const UPDATE_METADATA_SOURCE_URL = `${API_ROOT_URL}/metadata/sources/\${metadataSourceId}`;

export const LOAD_SCRAPING_VOLUMES_URL = `${API_ROOT_URL}/metadata/sources/\${metadataSourceId}/volumes`;
export const LOAD_SCRAPING_ISSUE_URL = `${API_ROOT_URL}/metadata/sources/\${metadataSourceId}/volumes/\${volumeId}/issues/\${issueNumber}`;

export const SCRAPE_SINGLE_COMIC_URL = `${API_ROOT_URL}/metadata/sources/\${metadataSourceId}/comics/single/\${comicId}`;
export const START_MULTI_COMIC_SCRAPING_URL = `${API_ROOT_URL}/metadata/scraping/selected`;
export const LOAD_MULTI_COMIC_SCRAPING_ENTRIES_URL = `${API_ROOT_URL}/metadata/scraping/load`;
export const REMOVE_MULTI_COMIC_ENTRY_URL = `${API_ROOT_URL}/metadata/scraping/\${comicId}?pageSize=\${size}&sortBy=\${sortBy}&sortDirection=\${sortDirection}`;
export const SCRAPE_MULTI_COMIC_ENTRY_URL = `${API_ROOT_URL}/metadata/sources/\${metadataSourceId}/comics/multi/\${comicId}`;

export const SCRAPE_FILENAME_URL = `${API_ROOT_URL}/files/metadata`;

export const LOAD_FILENAME_SCRAPING_RULES_URL = `${API_ROOT_URL}/admin/scraping/rules`;
export const SAVE_FILENAME_SCRAPING_RULES_URL = `${API_ROOT_URL}/admin/scraping/rules`;
export const DOWNLOAD_FILENAME_SCRAPING_RULES_FILE_URL = `${API_ROOT_URL}/admin/scraping/rules/file`;
export const UPLOAD_FILENAME_SCRAPING_RULES_URL = `${API_ROOT_URL}/admin/scraping/rules/file`;
