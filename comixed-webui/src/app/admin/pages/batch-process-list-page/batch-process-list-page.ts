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

import { Component, computed, inject, signal } from '@angular/core';
import { Store } from '@ngrx/store';
import { LoggerService } from '@angular-ru/cdk/logger';
import {
  selectBatchProcessListBusy,
  selectBatchProcessListEntries
} from '@app/batch/selectors/batch-process-list.selectors';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { TableModule } from '@openng/optimus-ui/table';
import { Card } from '@openng/optimus-ui/card';
import { Breadcrumb } from '@openng/optimus-ui/breadcrumb';
import {
  ConfirmationService,
  MenuItem,
  SortEvent
} from '@openng/optimus-ui/api';
import { TitleService } from '@app/layout/services/title-service';
import { Button } from '@openng/optimus-ui/button';
import { Tooltip } from '@openng/optimus-ui/tooltip';
import { BatchProcessListActions } from '@app/batch/actions/batch-process-list.actions';
import { BatchProcessStatusRecord } from '@app/admin/models/batch-process-status-record';
import { selectBatchProcessStatusEntries } from '@app/batch/selectors/batch-processing-status.selectors';
import { ProgressBar } from '@openng/optimus-ui/progressbar';
import { BatchProcessingStatus } from '@app/batch/models/batch-processing-status';
import {
  QUERY_PARAM_SORT_DIRECTION,
  QUERY_PARAM_SORT_FIELD
} from '@app/library/library-constants';
import { QueryParameterService } from '@app/layout/services/query-parameter.service';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { sortDirectionFrom } from '@app/library/library-functions';
import { Checkbox } from '@openng/optimus-ui/checkbox';
import { FormsModule } from '@angular/forms';
import { BatchProcess } from '@app/batch/models/batch-process';

@Component({
  imports: [
    TranslatePipe,
    DatePipe,
    TableModule,
    Card,
    Breadcrumb,
    Button,
    Tooltip,
    ProgressBar,
    DecimalPipe,
    Checkbox,
    FormsModule
  ],
  selector: 'app-batch-list-page',
  styleUrl: './batch-process-list-page.scss',
  templateUrl: './batch-process-list-page.html'
})
export class BatchProcessListPage {
  readonly logger = inject(LoggerService);
  readonly translateService = inject(TranslateService);
  readonly titleService = inject(TitleService);
  readonly confirmationService = inject(ConfirmationService);
  readonly queryParameterService = inject(QueryParameterService);
  readonly home: MenuItem = { icon: 'pi pi-home', routerLink: ['/'] };
  readonly trail = signal<MenuItem[]>([]);
  readonly store = inject(Store);
  readonly batchProcessListBusy = this.store.selectSignal(
    selectBatchProcessListBusy
  );
  readonly batchProcessListEntries = this.store.selectSignal(
    selectBatchProcessListEntries
  );
  readonly batchProcessingStatusEntries = this.store.selectSignal(
    selectBatchProcessStatusEntries
  );
  readonly selectedBatchProcessingEntries = signal<number[]>([]);
  readonly batchProcessStatusRowEntries = computed<BatchProcessStatusRecord[]>(
    () =>
      this.batchProcessListEntries().map(entry => {
        return {
          process: entry,
          selected: this.selectedBatchProcessingEntries().includes(entry.jobId),
          status:
            this.batchProcessingStatusEntries().find(
              status => status.jobId === entry.jobId
            ) || null
        } as BatchProcessStatusRecord;
      })
  );
  readonly batchProcessListRows = signal(10);
  readonly batchProcessListSortField = signal('');
  readonly batchProcessListSortDirection = signal('');

  constructor() {
    this.queryParameterService.activatedRoute.queryParams
      .pipe(takeUntilDestroyed())
      .subscribe({
        next: params => {
          this.batchProcessListSortField.set(
            params[QUERY_PARAM_SORT_FIELD] || ''
          );
          this.batchProcessListSortDirection.set(
            params[QUERY_PARAM_SORT_DIRECTION] || ''
          );
        }
      });
    this.translateService.onLangChange.subscribe({
      next: () => this.doLoadTranslations()
    });
    this.doLoadTranslations();
  }

  get nothingSelected(): boolean {
    return !this.batchProcessStatusRowEntries().some(entry => entry.selected);
  }

  get sortOrder(): number {
    return sortDirectionFrom(this.batchProcessListSortDirection());
  }

  onSelectProcess(process: BatchProcess, selected: boolean) {
    this.logger.debug('Toggling batch selected state:', process, selected);
    const current = this.selectedBatchProcessingEntries().filter(
      entry => entry !== process.jobId
    );
    this.selectedBatchProcessingEntries.set(
      selected ? [...current, process.jobId] : current
    );
  }

  progressFor(status: BatchProcessingStatus): number {
    const numerator = status?.processed || 0;
    const denominator = status?.total || 1;
    return (numerator / denominator) * 100.0;
  }

  onSort(event: SortEvent): void {
    this.queryParameterService.updateQueryParam([
      {
        name: QUERY_PARAM_SORT_FIELD,
        value: !Array.isArray(event.field) ? (event.field as string) : null
      },
      {
        name: QUERY_PARAM_SORT_DIRECTION,
        value: event.order === -1 ? 'desc' : event.order === 1 ? 'asc' : null
      }
    ]);
  }

  onDeleteCompletedProcesses(): void {
    this.confirmationService.confirm({
      message: this.translateService.instant(
        'batch-process-list-page.delete-completed-processes.confirmation-message'
      ),
      header: this.translateService.instant(
        'batch-process-list-page.delete-completed-processes.confirmation-title'
      ),
      rejectButtonProps: {
        label: this.translateService.instant('app.button.cancel'),
        severity: 'danger'
      },
      acceptButtonProps: {
        label: this.translateService.instant('app.button.confirm'),
        severity: 'primary'
      },
      accept: () => {
        this.logger.debug('Deleting completed batch processes');
        this.store.dispatch(BatchProcessListActions.deleteCompleted());
      }
    });
  }

  onDeleteSelectedProcesses(): void {
    this.confirmationService.confirm({
      message: this.translateService.instant(
        'batch-process-list-page.delete-selected-processes.confirmation-message'
      ),
      header: this.translateService.instant(
        'batch-process-list-page.delete-selected-processes.confirmation-title'
      ),
      rejectButtonProps: {
        label: this.translateService.instant('app.button.cancel'),
        severity: 'danger'
      },
      acceptButtonProps: {
        label: this.translateService.instant('app.button.confirm'),
        severity: 'primary'
      },
      accept: () => {
        this.logger.debug('Deleting selected batch processes');
        const jobIds = this.batchProcessStatusRowEntries()
          .filter(entry => entry.selected)
          .map(entry => entry.process.jobId);
        this.store.dispatch(BatchProcessListActions.deleteSelected({ jobIds }));
      }
    });
  }

  private doLoadTranslations() {
    this.titleService.setTitle(
      this.translateService.instant('batch-process-list-page.page-title')
    );
    this.trail.set([
      {
        label: this.translateService.instant(
          'batch-process-list-page.page-title'
        )
      }
    ]);
  }
}
