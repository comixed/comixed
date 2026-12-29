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

import {
  Component,
  EventEmitter,
  inject,
  Input,
  OnInit,
  Output,
  signal
} from '@angular/core';
import { LoggerService } from '@angular-ru/cdk/logger';
import { Store } from '@ngrx/store';
import {
  selectSingleComicScrapingBusy,
  selectSingleComicScrapingEntries
} from '@app/metadata/selectors/single-comic-scraping.selectors';
import { Comic, NO_COMIC } from '@app/library/models/comic';
import { Button } from '@openng/optimus-ui/button';
import { SingleComicScrapingActions } from '@app/metadata/actions/single-comic-scraping.actions';
import {
  selectMetadataSourceListEntries,
  selectMetadataSourceListSelected
} from '@app/metadata/selectors/metadata-source-list.selectors';
import { MetadataSourceListActions } from '@app/metadata/actions/metadata-source-list.actions';
import {
  FormBuilder,
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  Validators
} from '@angular/forms';
import { Card } from '@openng/optimus-ui/card';
import { InputText } from '@openng/optimus-ui/inputtext';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { IftaLabel } from '@openng/optimus-ui/iftalabel';
import { ScrapingVolumeTable } from '@app/library/components/scraping-volume-table/scraping-volume-table';
import { Select } from '@openng/optimus-ui/select';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MetadataSource } from '@app/metadata/models/metadata-source';
import { ConfirmationService } from '@openng/optimus-ui/api';
import { Checkbox } from '@openng/optimus-ui/checkbox';
import { ScrapeFilenameActions } from '@app/metadata/actions/scrape-filename.actions';
import {
  selectScrapeFilenameBusy,
  selectScrapeFilenameData
} from '@app/metadata/selectors/scrape-filename.selectors';
import { ScrapingIssueSelectedEvent } from '@app/library/models/ux/scraping-issue-selected-event';
import { ComicMetadataSource } from '@app/library/models/comic-metadata-source';
import { InputGroup } from '@openng/optimus-ui/inputgroup';
import { InputGroupAddon } from '@openng/optimus-ui/inputgroupaddon';
import { Tooltip } from '@openng/optimus-ui/tooltip';
import {
  MATCH_PUBLISHER_PREFERENCE,
  MAXIMUM_SCRAPING_RESULTS_PREFERENCE,
  SKIP_CACHE_PREFERENCE
} from '@app/account/account-constants';
import { getUserPreference } from '@app/account/account-functions';
import { UserState } from '@app/account/reducers/user.reducer';
import { selectUserState } from '@app/account/selectors/user.selectors';
import { Message } from '@openng/optimus-ui/message';

@Component({
  imports: [
    Button,
    Card,
    InputText,
    ReactiveFormsModule,
    TranslatePipe,
    IftaLabel,
    ScrapingVolumeTable,
    Select,
    Checkbox,
    InputGroup,
    InputGroupAddon,
    Tooltip,
    Message
  ],
  selector: 'app-comic-metadata-detail',
  styleUrl: './comic-metadata-detail.scss',
  templateUrl: './comic-metadata-detail.html'
})
export class ComicMetadataDetail implements OnInit {
  readonly logger = inject(LoggerService);
  readonly store = inject(Store);
  readonly confirmationService = inject(ConfirmationService);
  readonly translateService = inject(TranslateService);
  readonly multiScrapingMode = signal(false);
  readonly metadataSource = this.store.selectSignal(
    selectMetadataSourceListSelected
  );
  readonly metadataSourceList = this.store.selectSignal(
    selectMetadataSourceListEntries
  );
  readonly scrapingVolumeEntries = this.store.selectSignal(
    selectSingleComicScrapingEntries
  );
  readonly scrapingVolumeBusy = this.store.selectSignal(
    selectSingleComicScrapingBusy
  );
  readonly scrapingFilenameBusy = this.store.selectSignal(
    selectScrapeFilenameBusy
  );
  readonly comicDetail = signal(NO_COMIC);
  readonly formBuilder = inject(FormBuilder);

  readonly maximumRecordOptions: { label: string; value: number }[] = [
    { label: 'comic-metadata-detail.option.all-records', value: 0 },
    { label: 'comic-metadata-detail.option.100-records', value: 100 },
    { label: 'comic-metadata-detail.option.500-records', value: 500 },
    { label: 'comic-metadata-detail.option.1000-records', value: 1000 }
  ];

  scrapingForm: FormGroup;

  @Output() issueSelected = new EventEmitter<ScrapingIssueSelectedEvent>();
  @Input() sortBy = '';
  @Input() sortDirection = '';

  constructor() {
    this.logger.trace('Creating scraping form');
    this.scrapingForm = this.formBuilder.group({
      metadataSource: new FormControl<MetadataSource | null>(null, {
        validators: [Validators.required]
      }),
      referenceId: new FormControl<string | null>(null),
      publisher: new FormControl(''),
      series: new FormControl('', {
        nonNullable: true,
        validators: [Validators.required]
      }),
      volume: new FormControl(''),
      issueNumber: new FormControl('', {
        nonNullable: true,
        validators: [Validators.required]
      }),
      matchPublisher: new FormControl(false),
      maximumRecords: new FormControl(0, {
        nonNullable: true,
        validators: [Validators.required]
      }),
      skipCache: new FormControl(false)
    });
    this.logger.debug('Subscribing to user updates');
    this.store
      .select<UserState>(selectUserState)
      .pipe(takeUntilDestroyed())
      .subscribe({
        next: state => {
          if (state.user !== null) {
            this.scrapingForm.controls['maximumRecords'].setValue(
              parseInt(
                getUserPreference(
                  state.user,
                  MAXIMUM_SCRAPING_RESULTS_PREFERENCE,
                  '0'
                ),
                10
              )
            );
            this.scrapingForm.controls['matchPublisher'].setValue(
              getUserPreference(
                state.user,
                MATCH_PUBLISHER_PREFERENCE,
                `${false}`
              ) === `${true}`
            );
            this.scrapingForm.controls['skipCache'].setValue(
              getUserPreference(
                state.user,
                SKIP_CACHE_PREFERENCE,
                `${false}`
              ) === `${true}`
            );
          }
        }
      });
    this.logger.trace('Subscribing to metadata source selected updates');
    this.store
      .select(selectMetadataSourceListSelected)
      .pipe(takeUntilDestroyed())
      .subscribe({
        next: source => {
          this.logger.debug('Selected metadata source changed:', source);
          this.scrapingForm.controls['metadataSource'].setValue(
            source?.metadataSourceId || null
          );
        }
      });
    this.logger.trace('Subscribing to filename scraping data updates');
    this.store
      .select(selectScrapeFilenameData)
      .pipe(takeUntilDestroyed())
      .subscribe({
        next: data => {
          if (data.series?.length > 0) {
            this.scrapingForm.controls['series'].setValue(data.series);
            this.scrapingForm.markAsDirty();
          }
          if (data.volume?.length > 0) {
            this.scrapingForm.controls['volume'].setValue(data.volume);
            this.scrapingForm.markAsDirty();
          }
          if (data.issueNumber?.length > 0) {
            this.scrapingForm.controls['issueNumber'].setValue(
              data.issueNumber
            );
            this.scrapingForm.markAsDirty();
          }
        }
      });
    this.logger.trace('Subscribing to preferred metadata source');
    this.store
      .select(selectMetadataSourceListEntries)
      .pipe(takeUntilDestroyed())
      .subscribe({
        next: entries => {
          const preferred = entries.find(entry => entry.preferred);
          if (preferred !== undefined) {
            this.scrapingForm.controls['metadataSource'].setValue(
              preferred.metadataSourceId
            );
          }
        }
      });
  }

  @Input() set comic(comic: Comic) {
    this.comicDetail.set(comic);
    this.doLoadForm();
  }

  @Input() set metadata(metadata: ComicMetadataSource | null) {
    if (metadata !== null) {
      this.scrapingForm.controls['metadataSource'].setValue(
        metadata?.metadataSource?.metadataSourceId
      );
      this.scrapingForm.controls['referenceId'].setValue(metadata?.referenceId);
    }
  }

  get issueNumber(): string {
    return this.scrapingForm.controls['issueNumber'].value;
  }

  get matchPublisher(): boolean {
    return this.scrapingForm.controls['matchPublisher'].value;
  }

  get maximumRecords(): number {
    return this.scrapingForm.controls['maximumRecords'].value;
  }

  get skipCache(): boolean {
    return this.scrapingForm.controls['skipCache'].value;
  }

  set skipCache(skipCache: boolean) {
    this.scrapingForm.controls['skipCache'].setValue(skipCache);
  }

  @Input() set multiMode(mode: boolean) {
    this.multiScrapingMode.set(mode);
  }

  isInvalid(controlName: string): boolean {
    const control = this.scrapingForm.get(controlName);
    return !!(control && control.invalid && (control.dirty || control.touched));
  }

  onScrapeByReferenceId(referenceId: string) {
    this.logger.info('Initiating scraping a comic by reference id');
    this.store.dispatch(
      SingleComicScrapingActions.scrapeComic({
        metadataSource: this.metadataSource()!,
        issueId: referenceId,
        comic: this.comicDetail(),
        skipCache: this.skipCache,
        sortBy: this.sortBy,
        sortDirection: this.sortDirection
      })
    );
  }

  ngOnInit(): void {
    this.logger.trace('Loading metadata source list');
    this.store.dispatch(MetadataSourceListActions.load());
  }

  protected onScrapeFilename(): void {
    this.logger.debug('Scraping filename:', this.comicDetail().filename);
    this.store.dispatch(
      ScrapeFilenameActions.scrapeComic({ comic: this.comicDetail() })
    );
  }

  protected onResetForm(): void {
    this.logger.trace('Resetting form');
    this.doLoadForm();
  }

  protected onLoadVolumes(): void {
    const metadataSourceId = this.scrapingForm.controls['metadataSource'].value;
    const metadataSource = this.metadataSourceList().find(
      entry => entry.metadataSourceId === metadataSourceId
    );
    if (metadataSource === undefined) {
      this.logger.error('No metadata source selected!');
      return;
    }
    const publisher = this.scrapingForm.controls['publisher'].value || '';
    const series = this.scrapingForm.controls['series'].value;
    const volume = this.scrapingForm.controls['volume'].value || '';
    const matchPublisher = this.matchPublisher;
    const maximumRecords = this.maximumRecords;
    const skipCache = this.skipCache;
    this.logger.debug('Loading scraping volumes');
    this.store.dispatch(
      SingleComicScrapingActions.loadVolumes({
        metadataSource,
        publisher,
        series,
        volume,
        matchPublisher,
        maximumRecords,
        skipCache
      })
    );
  }

  private doLoadForm() {
    this.logger.debug('Reloading form:', this.comicDetail());
    this.scrapingForm.controls['publisher'].setValue(
      this.comicDetail().publisher
    );
    this.scrapingForm.controls['series'].setValue(this.comicDetail().series);
    this.scrapingForm.controls['volume'].setValue(this.comicDetail().volume);
    this.scrapingForm.controls['issueNumber'].setValue(
      this.comicDetail().issueNumber
    );
  }
}
