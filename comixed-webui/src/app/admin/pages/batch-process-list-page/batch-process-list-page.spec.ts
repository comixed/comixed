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

import { ComponentFixture, TestBed } from '@angular/core/testing';
import { BatchProcessListPage } from './batch-process-list-page';
import { LoggerLevel, provideLogger } from '@angular-ru/cdk/logger';
import { MockStore, provideMockStore } from '@ngrx/store/testing';
import {
  BATCH_PROCESS_LIST_FEATURE_KEY,
  batchProcessListAdapter,
  initialBatchProcessListState
} from '@app/batch/reducers/batch-process-list.reducer';
import { provideTranslateService } from '@ngx-translate/core';
import {
  BATCH_PROCESS_1,
  BATCH_PROCESS_2,
  BATCH_PROCESSING_STATUS_1,
  BATCH_PROCESSING_STATUS_2
} from '@app/batch/batch-fixtures';
import { provideRouter } from '@angular/router';
import { beforeEach, Mock } from 'vitest';
import { BatchProcessListActions } from '@app/batch/actions/batch-process-list.actions';
import {
  Confirmation,
  ConfirmationService,
  SortEvent
} from '@openng/optimus-ui/api';
import {
  BATCH_PROCESSING_STATUS_FEATURE_KEY,
  batchProcessingStatusAdapter,
  initialBatchProcessingStatusState
} from '@app/batch/reducers/batch-processing-status.reducer';
import { By } from '@angular/platform-browser';

describe('BatchProcessListPage', () => {
  const TEST_BATCH_PROCESS_LIST = [BATCH_PROCESS_1, BATCH_PROCESS_2];
  const TEST_BATCH_PROCESSING_STATUS_LIST = [
    BATCH_PROCESSING_STATUS_1,
    BATCH_PROCESSING_STATUS_2
  ];
  const initialState = {
    [BATCH_PROCESS_LIST_FEATURE_KEY]: batchProcessListAdapter.setAll(
      TEST_BATCH_PROCESS_LIST,
      { ...initialBatchProcessListState }
    ),
    [BATCH_PROCESSING_STATUS_FEATURE_KEY]: batchProcessingStatusAdapter.setAll(
      TEST_BATCH_PROCESSING_STATUS_LIST,
      initialBatchProcessingStatusState
    )
  };

  let component: BatchProcessListPage;
  let fixture: ComponentFixture<BatchProcessListPage>;
  let store: MockStore;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [BatchProcessListPage],
      providers: [
        provideRouter([{ path: '*', redirectTo: '' }]),
        provideLogger({ minLevel: LoggerLevel.OFF }),
        provideTranslateService(),
        provideMockStore({ initialState }),
        ConfirmationService
      ]
    }).compileComponents();

    store = TestBed.inject(MockStore);
    fixture = TestBed.createComponent(BatchProcessListPage);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  describe('changing the language', () => {
    let setTitleSpy: Mock;

    beforeEach(() => {
      setTitleSpy = vi.spyOn(component.titleService, 'setTitle');
      component.translateService.use('fr');
    });

    it('should update the page title', () => {
      expect(setTitleSpy).toHaveBeenCalled();
    });
  });

  describe('deleting completed processes', () => {
    let confirmSpy: Mock;
    let dispatchSpy: Mock;

    beforeEach(() => {
      dispatchSpy = vi.spyOn(store, 'dispatch');
      confirmSpy = vi
        .spyOn(component.confirmationService, 'confirm')
        .mockImplementation((confirm: Confirmation) => {
          confirm.accept?.();
          return component.confirmationService;
        });
      store.setState({
        ...initialState,
        [BATCH_PROCESS_LIST_FEATURE_KEY]: batchProcessListAdapter.setAll(
          TEST_BATCH_PROCESS_LIST,
          initialBatchProcessListState
        )
      });
      const button: HTMLButtonElement = fixture.nativeElement.querySelector(
        '#delete-completed-processes-button button'
      );
      button.click();
    });

    it('should confirm with the user', () => {
      expect(confirmSpy).toHaveBeenCalled();
    });

    it('should dispatch an action', () => {
      expect(dispatchSpy).toHaveBeenCalledWith(
        BatchProcessListActions.deleteCompleted()
      );
    });
  });

  describe('selecting processes', () => {
    beforeEach(() => {
      store.setState({
        ...initialState,
        [BATCH_PROCESS_LIST_FEATURE_KEY]: batchProcessListAdapter.setAll(
          TEST_BATCH_PROCESS_LIST,
          initialBatchProcessListState
        )
      });
      const checkbox: HTMLInputElement = fixture.nativeElement.querySelector(
        `#process-select-checkbox-${TEST_BATCH_PROCESS_LIST[0].jobId} input[type="checkbox"]`
      );
      expect(checkbox).not.toBeNull();
      checkbox.click();
      fixture.detectChanges();
    });

    it('should enable the delete selected processes button', () => {
      const button: HTMLButtonElement = fixture.nativeElement.querySelector(
        '#delete-selected-processes-button button'
      );
      expect(button.disabled).toBeFalsy();
    });

    describe('deselecting a process', () => {
      beforeEach(() => {
        const checkbox: HTMLInputElement = fixture.nativeElement.querySelector(
          `#process-select-checkbox-${TEST_BATCH_PROCESS_LIST[0].jobId} input[type="checkbox"]`
        );
        expect(checkbox).not.toBeNull();
        checkbox.click();
        fixture.detectChanges();
      });

      it('should disabled the delete selected processes button', () => {
        const button: HTMLButtonElement = fixture.nativeElement.querySelector(
          '#delete-selected-processes-button button'
        );
        expect(button.disabled).toBeTruthy();
      });
    });

    describe('deleting the selected processes', () => {
      let confirmSpy: Mock;
      let dispatchSpy: Mock;

      beforeEach(() => {
        dispatchSpy = vi.spyOn(store, 'dispatch');
        confirmSpy = vi
          .spyOn(component.confirmationService, 'confirm')
          .mockImplementation((confirm: Confirmation) => {
            confirm.accept?.();
            return component.confirmationService;
          });
        const button: HTMLButtonElement = fixture.nativeElement.querySelector(
          '#delete-selected-processes-button button'
        );
        button.click();
      });

      it('should confirm with the user', () => {
        expect(confirmSpy).toHaveBeenCalled();
      });

      it('should dispatch an action', () => {
        expect(dispatchSpy).toHaveBeenCalledWith(
          BatchProcessListActions.deleteSelected({
            jobIds: [TEST_BATCH_PROCESS_LIST[0].jobId]
          })
        );
      });
    });
  });

  it('should process sort events', () => {
    const event: SortEvent = {
      field: 'jobId',
      order: 1
    };

    const onSortSpy = vi.spyOn(component, 'onSort');

    fixture.detectChanges();

    const table = fixture.debugElement.query(By.css('p-table'));
    table.triggerEventHandler('onSort', event);

    expect(onSortSpy).toHaveBeenCalledOnce();
    expect(onSortSpy).toHaveBeenCalledWith(event);
  });
});
