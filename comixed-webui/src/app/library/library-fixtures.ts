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

import { RemoteLibrary } from '@app/library/models/net/remote-library';
import { Comic } from '@app/library/models/comic';
import { ComicState } from '@app/library/models/comic-state';
import { ComicFile } from '@app/library/models/comic-file';
import { ComicPage } from '@app/library/models/comic-page';
import { PageType } from '@app/library/models/page-type';
import { ComicTag } from '@app/library/models/comic-tag';
import { ComicTagType } from '@app/library/models/comic-tag-type';
import { ComicMetadataSource } from '@app/library/models/comic-metadata-source';
import { ArchiveType } from '@app/library/models/archive-type';
import { ComicType } from '@app/library/models/comic-type';
import { Publisher } from '@app/library/models/publisher';
import { Series } from '@app/library/models/series';
import { Issue } from '@app/library/models/issue';
import { CollectionEntry } from '@app/library/models/collection-entry';

import { METADATA_SOURCE_1 } from '@app/metadata/metadata-fixtures';

export const REMOTE_LIBRARY: RemoteLibrary = {
  totalComics: 71765,
  unscrapedComics: 15,
  deletedComics: 3,
  duplicateComics: 52,
  publishers: [{ name: 'The Publisher', count: 52 }],
  series: [{ name: 'The Series', count: 4 }],
  characters: [{ name: 'The Character', count: 12 }],
  teams: [{ name: 'The Team', count: 4 }],
  locations: [{ name: 'The Location', count: 20 }],
  stories: [{ name: 'The Story', count: 22 }],
  states: [
    { name: ComicState.ADDED.toString(), count: 17 },
    { name: ComicState.CHANGED.toString(), count: 65 }
  ],
  archiveTypes: [{ name: 'CBZ', count: 5 }],
  byPublisherAndYear: [{ publisher: 'The Publisher', year: 2026, count: 44 }]
};

export const COMIC_FILE_1: ComicFile = {
  id: 1,
  filename: '/Users/comixed/Documents/comics/existing-comic-file.cbz',
  baseFilename: 'existing-comic-file',
  size: 65535,
  selected: false
};

export const COMIC_1: Comic = {
  comicId: 1000,
  filename: '/Library/The Series V2026 #17.cbz',
  baseFilename: 'The Series V2026 #17.cbz',
  missing: false,
  archiveType: ArchiveType.CBZ,
  comicState: ComicState.STABLE,
  comicType: ComicType.ISSUE,
  publisher: 'The Publisher',
  imprint: 'The Imprint',
  series: 'The Series',
  volume: '2026',
  issueNumber: '17',
  sortableIssueNumber: '0000000017',
  sortName: 'The Sort Name 2',
  title: 'The Comic Title',
  nextIssueId: 1001,
  previousIssueId: 1002,
  description: 'This is the first issue in our test library',
  notes: 'This is the notes for the first issue in our test library',
  pageCount: 28,
  storeDate: new Date().getTime(),
  coverDate: new Date().getTime(),
  monthPublished: 10,
  yearPublished: 2026,
  addedDate: new Date().getTime(),
  referenceId: '1001001',
  unscraped: false,
  lastModifiedDate: new Date().getTime()
};

export const COMIC_2: Comic = {
  comicId: 1001,
  filename: '/Library/The Other Series V2026 #71.cbz',
  baseFilename: 'The Other Series V2026 #71.cbz',
  missing: false,
  archiveType: ArchiveType.CBR,
  comicState: ComicState.CHANGED,
  comicType: ComicType.MANGA,
  publisher: 'The Publisher',
  imprint: 'The Imprint',
  series: 'The Series',
  volume: '2026',
  issueNumber: '71',
  sortableIssueNumber: '0000000071',
  sortName: 'The Sort Name 1',
  title: 'The Comic Title',
  nextIssueId: 1002,
  previousIssueId: 1003,
  description: 'This is the second issue in our test library',
  notes: 'This is the notes for the second issue in our test library',
  pageCount: 22,
  storeDate: new Date().getTime(),
  coverDate: new Date().getTime(),
  monthPublished: 10,
  yearPublished: 2026,
  addedDate: new Date().getTime(),
  referenceId: '1001010',
  unscraped: false,
  lastModifiedDate: new Date().getTime()
};

export const COMIC_PAGE_1: ComicPage = {
  comicPageId: 2000,
  filename: 'page1.png',
  index: 0,
  pageNumber: 0,
  pageType: PageType.FRONT_COVER,
  hash: 'thepagehash1',
  width: 640,
  height: 480,
  blocked: false,
  deleted: false
};

export const COMIC_PAGE_2: ComicPage = {
  comicPageId: 2001,
  filename: 'page2.png',
  index: 1,
  pageNumber: 1,
  pageType: PageType.LETTERS,
  hash: 'thepagehash2',
  width: 640,
  height: 480,
  blocked: false,
  deleted: false
};

export const COMIC_TAG_1: ComicTag = {
  type: ComicTagType.CHARACTER,
  value: 'The Hero'
};

export const COMIC_TAG_2: ComicTag = {
  type: ComicTagType.TEAM,
  value: 'The Team'
};

export const COMIC_TAG_3: ComicTag = {
  type: ComicTagType.CHARACTER,
  value: 'The Villain'
};

export const COMIC_TAG_4: ComicTag = {
  type: ComicTagType.LOCATION,
  value: 'The Location'
};

export const COMIC_TAG_5: ComicTag = {
  type: ComicTagType.STORY,
  value: 'The Story'
};

export const METADATA_1: ComicMetadataSource = {
  metadataSource: METADATA_SOURCE_1,
  referenceId: '71765',
  lastScrapedDate: new Date().getTime()
};

export const PUBLISHER_1: Publisher = {
  name: 'The First Publisher',
  seriesCount: 5,
  issueCount: 86
};

export const PUBLISHER_2: Publisher = {
  name: 'The Second Publisher',
  seriesCount: 12,
  issueCount: 55
};

export const SERIES_1: Series = {
  name: 'The Series Name',
  publisher: 'The Series Publisher',
  volume: '2026',
  inLibrary: 717,
  totalIssues: 920
};

export const SERIES_2: Series = {
  name: 'The Other Series Name',
  publisher: 'The Series Publisher',
  volume: '2026',
  inLibrary: 129,
  totalIssues: 320
};

export const ISSUE_1: Issue = {
  issueId: 417,
  publisher: 'The Issue Publisher',
  series: 'The Series',
  volume: '2026',
  issueNumber: '714',
  title: 'Some cool story or another...',
  storeDate: new Date().getTime(),
  coverDate: new Date().getTime(),
  found: true,
  comicId: null
};

export const ISSUE_2: Issue = {
  issueId: 418,
  publisher: 'The Issue Publisher',
  series: 'The Other Series',
  volume: '2026',
  issueNumber: '924',
  title: 'Some other cool story or another...',
  storeDate: new Date().getTime(),
  coverDate: new Date().getTime(),
  found: true,
  comicId: 1000
};

export const COLLECTION_ENTRY_1: CollectionEntry = {
  tagType: ComicTagType.STORY,
  tagValue: 'The First Story Name',
  comicCount: 129
};

export const COLLECTION_ENTRY_2: CollectionEntry = {
  tagType: ComicTagType.STORY,
  tagValue: 'The Second Story Name',
  comicCount: 219
};

export const COLLECTION_ENTRY_3: CollectionEntry = {
  tagType: ComicTagType.STORY,
  tagValue: 'The Third Story Name',
  comicCount: 291
};
