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

import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Card } from '@openng/optimus-ui/card';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { LoggerService } from '@angular-ru/cdk/logger';
import { TableLazyLoadEvent, TableModule } from '@openng/optimus-ui/table';
import { Breadcrumb } from '@openng/optimus-ui/breadcrumb';
import { MenuItem } from '@openng/optimus-ui/api';
import { TitleService } from '@app/layout/services/title-service';
import { Store } from '@ngrx/store';
import {
  selectComicList,
  selectComicListBusy,
  selectComicListCoverMonthList,
  selectComicListCoverYearList,
  selectComicListFilterCount
} from '@app/library/selectors/comic-list.selectors';
import { AlertService } from '@app/services/alert-service';
import { QueryParameterService } from '@app/layout/services/query-parameter.service';
import { ComicListActions } from '@app/library/actions/comic-list.actions';
import {
  QUERY_PARAM_PAGE_INDEX,
  QUERY_PARAM_PAGE_SIZE,
  QUERY_PARAM_READ_ONLY,
  QUERY_PARAM_SEARCH_TEXT,
  QUERY_PARAM_SORT_DIRECTION,
  QUERY_PARAM_SORT_FIELD
} from '@app/library/library-constants';
import { ComicTable } from '@app/library/components/comic-table/comic-table';
import { ToggleButton } from '@openng/optimus-ui/togglebutton';
import { FormsModule } from '@angular/forms';
import { Tooltip } from '@openng/optimus-ui/tooltip';
import { SelectedComicListActions } from '@app/library/actions/selected-comic-list.actions';
import { ComicState } from '@app/library/models/comic-state';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  ComicTagType,
  comicTagTypeFromString
} from '@app/library/models/comic-tag-type';
import { IconField } from '@openng/optimus-ui/iconfield';
import { InputIcon } from '@openng/optimus-ui/inputicon';
import { InputText } from '@openng/optimus-ui/inputtext';

@Component({
  imports: [
    Card,
    TableModule,
    Breadcrumb,
    ComicTable,
    ToggleButton,
    FormsModule,
    TranslatePipe,
    Tooltip,
    IconField,
    InputIcon,
    InputText
  ],
  selector: 'app-comic-list-page',
  styleUrl: './comic-list-page.scss',
  templateUrl: './comic-list-page.html'
})
export class ComicListPage {
  readonly logger = inject(LoggerService);
  readonly queryParameterService = inject(QueryParameterService);
  readonly activatedRoute = inject(ActivatedRoute);
  readonly alertService = inject(AlertService);
  readonly translateService = inject(TranslateService);
  readonly titleService = inject(TitleService);
  readonly store = inject(Store);
  readonly comicListBusy = this.store.selectSignal(selectComicListBusy);
  readonly comicListEntries = this.store.selectSignal(selectComicList);
  readonly comicListFilterCount = this.store.selectSignal(
    selectComicListFilterCount
  );
  readonly coverMonthList = this.store.selectSignal(
    selectComicListCoverMonthList
  );
  readonly coverYearList = this.store.selectSignal(
    selectComicListCoverYearList
  );
  readonly comicListFirst = signal(0);
  readonly comicListRows = signal(10);
  readonly comicSortField = signal('');
  readonly comicSortDirection = signal('');
  readonly comicSearchText = signal('');
  readonly readFlag = signal(true);
  readonly trail = signal<MenuItem[]>([]);
  readonly home: MenuItem = { icon: 'pi pi-home', routerLink: ['/'] };
  readonly selectedComics = signal(false);
  readonly readComics = signal(true);
  readonly changedComics = signal(false);
  readonly unscrapedComics = signal(false);
  readonly duplicateComics = signal(false);
  readonly taggedComics = signal(false);
  readonly deletedComics = signal(false);
  readonly tagType = signal<ComicTagType | null>(null);
  readonly tagValue = signal('');

  constructor() {
    this.activatedRoute.data.pipe(takeUntilDestroyed()).subscribe({
      next: data => {
        this.logger.debug('Activated route data updated:', data);
        this.selectedComics.set(data['selectedComics'] === true);
        this.readComics.set(data['readComics'] === true);
        this.unscrapedComics.set(data['unscrapedComics'] === true);
        this.changedComics.set(data['changedComics'] === true);
        this.duplicateComics.set(data['duplicateComics'] === true);
        this.taggedComics.set(data['taggedComics'] === true);
        this.deletedComics.set(data['deletedComics'] === true);
      }
    });
    this.activatedRoute.paramMap.pipe(takeUntilDestroyed()).subscribe({
      next: params => {
        if (params.has('tagType')) {
          this.tagType.set(comicTagTypeFromString(params.get('tagType') || ''));
          this.tagValue.set(params.get('tagValue') || '');
        }
      }
    });
    this.activatedRoute.queryParams.pipe(takeUntilDestroyed()).subscribe({
      next: params => {
        const page = +params[QUERY_PARAM_PAGE_INDEX] || 0;
        const size = +params[QUERY_PARAM_PAGE_SIZE] || 10;
        if (params[QUERY_PARAM_READ_ONLY]) {
          this.readFlag.set(params[QUERY_PARAM_READ_ONLY] === `${true}`);
        }
        this.comicListFirst.set(page * size);
        this.comicListRows.set(size);
        this.comicSortField.set(params[QUERY_PARAM_SORT_FIELD] || '');
        this.comicSortDirection.set(params[QUERY_PARAM_SORT_DIRECTION] || '');
        this.comicSearchText.set(params[QUERY_PARAM_SEARCH_TEXT] || '');
        if (this.readComics()) {
          this.store.dispatch(
            ComicListActions.loadByReadState({
              unreadOnly: this.readFlag() === false,
              index: page,
              size: size,
              sortBy: this.comicSortField(),
              sortDirection: this.comicSortDirection()
            })
          );
        } else if (this.taggedComics()) {
          this.store.dispatch(
            ComicListActions.loadByTagTypeAndValue({
              tagType: this.tagType()!,
              tagValue: this.tagValue(),
              index: page,
              size: size,
              sortBy: this.comicSortField(),
              sortDirection: this.comicSortDirection()
            })
          );
        } else {
          this.store.dispatch(
            ComicListActions.loadByFilters({
              index: page,
              size: size,
              coverYear: null,
              coverMonth: null,
              archiveType: null,
              comicType: null,
              comicState: this.targetComicState,
              selected: this.selectedComics(),
              missing: false,
              unscrapedState: this.unscrapedComics(),
              searchText: this.comicSearchText(),
              publisher: null,
              series: null,
              volume: null,
              pageCount: null,
              sortBy: this.comicSortField(),
              sortDirection: this.comicSortDirection()
            })
          );
        }
      }
    });
    this.translateService.onLangChange.pipe(takeUntilDestroyed()).subscribe({
      next: () => this.doLoadTranslations()
    });
    this.doLoadTranslations();
  }

  get targetComicState(): ComicState | null {
    if (this.changedComics()) {
      return ComicState.CHANGED;
    } else if (this.deletedComics()) {
      return ComicState.DELETED;
    }
    return null;
  }

  onToggleUnreadOnly() {
    const readFlag = !this.readFlag();
    this.logger.debug('Toggling read flag:', readFlag);
    this.queryParameterService.updateQueryParam([
      { name: QUERY_PARAM_READ_ONLY, value: `${readFlag}` }
    ]);
  }

  getPageType(): string {
    if (this.selectedComics()) {
      return 'SELECTED';
    }
    if (this.readComics()) {
      return 'READ';
    }
    if (this.taggedComics()) {
      return 'TAGGED';
    }
    if (this.changedComics()) {
      return 'CHANGED';
    }
    if (this.unscrapedComics()) {
      return 'UNSCRAPED';
    }
    if (this.duplicateComics()) {
      return 'DUPLICATE';
    }
    if (this.deletedComics()) {
      return 'DELETED';
    }
    return '';
  }

  onLoad(event: TableLazyLoadEvent): void {
    this.queryParameterService.updateQueryParam([
      {
        name: QUERY_PARAM_PAGE_INDEX,
        value: `${event.first! / event.rows!}`
      },
      { name: QUERY_PARAM_PAGE_SIZE, value: `${event.rows!}` },
      {
        name: QUERY_PARAM_SORT_FIELD,
        value: !Array.isArray(event.sortField)
          ? (event.sortField as string)
          : null
      },
      {
        name: QUERY_PARAM_SORT_DIRECTION,
        value:
          event.sortOrder === -1 ? 'desc' : event.sortOrder === 1 ? 'asc' : null
      }
    ]);
  }

  onSelectAll(selected: boolean): void {
    if (this.readComics()) {
      this.logger.debug(
        `Setting selected state for read comics: read=${this.readFlag} selected=${selected}`
      );
      this.store.dispatch(
        SelectedComicListActions.selectByReadState({
          readState: this.readFlag(),
          selected
        })
      );
    } else {
      this.logger.debug('Setting selected by filter');
      this.store.dispatch(
        SelectedComicListActions.selectByFilter({
          coverMonth: null,
          coverYear: null,
          archiveType: null,
          comicType: null,
          comicState: this.targetComicState,
          unscrapedState: this.unscrapedComics(),
          searchText: this.comicSearchText(),
          selected
        })
      );
    }
  }

  onSearchText(searchText: string): void {
    this.queryParameterService.updateQueryParam([
      {
        name: QUERY_PARAM_SEARCH_TEXT,
        value: searchText.length > 0 ? searchText : null
      }
    ]);
  }

  private doLoadTranslations() {
    const pageTitle = this.taggedComics()
      ? this.translateService.instant('comic-list-page.page-title-with-tag', {
          tagType: this.tagType(),
          tagValue: this.tagValue()
        })
      : this.translateService.instant('comic-list-page.page-title', {
          pageType: this.getPageType()
        });
    this.titleService.setTitle(pageTitle);
    this.trail.set(
      this.taggedComics()
        ? [
            {
              label: this.translateService.instant(
                `comic-list-page.trail.${this.tagType()}`
              )
            },
            { label: this.tagValue() }
          ]
        : [{ label: pageTitle }]
    );
  }
}
