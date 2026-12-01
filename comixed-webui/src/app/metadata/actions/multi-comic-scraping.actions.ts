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

import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { Comic } from '@app/library/models/comic';
import { MetadataSource } from '@app/metadata/models/metadata-source';

export const MultiComicScrapingActions = createActionGroup({
  source: 'Multi-Comic Scraping',
  events: {
    StartScraping: props<{ size: number }>(),
    StartScrapingSuccess: props<{
      entries: Comic[];
      index: number;
      size: number;
      total: number;
    }>(),
    StartScrapingFailure: emptyProps(),
    LoadComics: props<{
      index: number;
      size: number;
      sortBy: string;
      sortDirection: string;
    }>(),
    LoadComicsSuccess: props<{
      entries: Comic[];
      index: number;
      size: number;
      total: number;
    }>(),
    LoadComicsFailure: emptyProps(),
    SetCurrentComic: props<{ entry: Comic | null }>(),
    RemoveComic: props<{
      entry: Comic;
      sortBy: string;
      sortDirection: string;
    }>(),
    RemoveComicSuccess: props<{
      entries: Comic[];
      index: number;
      size: number;
      total: number;
    }>(),
    RemoveComicFailure: emptyProps(),
    ScrapeComic: props<{
      metadataSource: MetadataSource;
      issueId: string;
      comic: Comic;
      skipCache: boolean;
      index: number;
      size: number;
    }>(),
    ScrapeComicSuccess: props<{
      entries: Comic[];
      index: number;
      size: number;
      total: number;
    }>(),
    ScrapeComicFailure: emptyProps()
  }
});
