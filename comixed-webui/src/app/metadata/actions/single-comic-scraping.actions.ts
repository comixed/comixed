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
import { MetadataSource } from '@app/metadata/models/metadata-source';
import { ScrapingVolume } from '@app/metadata/models/scraping-volume';
import { ScrapingIssue } from '@app/metadata/models/scraping-issue';
import { Comic } from '@app/library/models/comic';

export const SingleComicScrapingActions = createActionGroup({
  source: 'Single Comic Scraping',
  events: {
    ResetVolumes: emptyProps(),
    LoadVolumes: props<{
      metadataSource: MetadataSource;
      publisher: string;
      series: string;
      volume: string;
      maximumRecords: number;
      skipCache: boolean;
      matchPublisher: boolean;
    }>(),
    LoadVolumesSuccess: props<{ volumes: ScrapingVolume[] }>(),
    LoadVolumesFailure: emptyProps(),
    LoadIssue: props<{
      metadataSource: MetadataSource;
      volumeId: string;
      issueNumber: string;
      skipCache: boolean;
    }>(),
    LoadIssueSuccess: props<{ issue: ScrapingIssue | null }>(),
    LoadIssueFailure: emptyProps(),
    ScrapeComic: props<{
      metadataSource: MetadataSource;
      issueId: string;
      comic: Comic;
      skipCache: boolean;
      sortBy: string;
      sortDirection: string;
    }>(),
    ScrapeComicSuccess: emptyProps(),
    ScrapeComicFailure: emptyProps()
  }
});
