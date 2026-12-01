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

import { TestBed } from '@angular/core/testing';
import { provideMockActions } from '@ngrx/effects/testing';
import { firstValueFrom, Observable, of, throwError } from 'rxjs';
import { ReleaseDetailEffects } from './release-detail.effects';
import { LoggerLevel, provideLogger } from '@angular-ru/cdk/logger';
import { MessageService } from '@openng/optimus-ui/api';
import { AlertService } from '@app/services/alert-service';
import { provideTranslateService } from '@ngx-translate/core';
import { ReleaseService } from '@app/layout/services/release-service';
import { CURRENT_RELEASE } from '@app/layout/layout-fixtures';
import { ReleaseDetailActions } from '@app/layout/actions/release-detail.actions';
import { expect, vi } from 'vitest';
import { HttpErrorResponse } from '@angular/common/http';

describe('ReleaseDetailEffects', () => {
  const TEST_CURRENT_RELEASE = CURRENT_RELEASE;

  let actions$: Observable<unknown>;
  let effects: ReleaseDetailEffects;
  let releaseService: ReleaseService;
  let alertService: AlertService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        ReleaseDetailEffects,
        provideLogger({ minLevel: LoggerLevel.OFF }),
        provideTranslateService(),
        provideMockActions(() => actions$),
        MessageService,
        AlertService
      ]
    });

    effects = TestBed.inject(ReleaseDetailEffects);
    releaseService = TestBed.inject(ReleaseService);
    alertService = TestBed.inject(AlertService);
  });

  it('should be created', () => {
    expect(effects).toBeTruthy();
  });

  describe('loading the current release details', () => {
    it('should fire an action on success', async () => {
      const serviceResponse = TEST_CURRENT_RELEASE;
      const action = ReleaseDetailActions.loadServerDetails();
      const outcome = ReleaseDetailActions.loadServerDetailsSuccess({
        current: TEST_CURRENT_RELEASE
      });

      const loadSpy = vi
        .spyOn(releaseService, 'loadCurrentReleaseDetails')
        .mockReturnValue(of(serviceResponse));

      actions$ = of(action);
      await expect(
        firstValueFrom(effects.loadCurrentReleaseDetails$)
      ).resolves.toEqual(outcome);
      expect(loadSpy).toHaveBeenCalled();
    });

    it('should fire an action on service failure', async () => {
      const serviceResponse = new HttpErrorResponse({});
      const action = ReleaseDetailActions.loadServerDetails();
      const outcome = ReleaseDetailActions.loadServerDetailsFailure();

      const loadSpy = vi
        .spyOn(releaseService, 'loadCurrentReleaseDetails')
        .mockReturnValue(throwError(() => serviceResponse));
      const errorSpy = vi.spyOn(alertService, 'error');

      actions$ = of(action);
      await expect(
        firstValueFrom(effects.loadCurrentReleaseDetails$)
      ).resolves.toEqual(outcome);
      expect(loadSpy).toHaveBeenCalled();
      expect(errorSpy).toHaveBeenCalled();
    });

    it('should fire an action on general failure', async () => {
      const action = ReleaseDetailActions.loadServerDetails();
      const outcome = ReleaseDetailActions.loadServerDetailsFailure();

      const loadSpy = vi
        .spyOn(releaseService, 'loadCurrentReleaseDetails')
        .mockThrow(new Error('Expected'));
      const errorSpy = vi.spyOn(alertService, 'error');

      actions$ = of(action);
      await expect(
        firstValueFrom(effects.loadCurrentReleaseDetails$)
      ).resolves.toEqual(outcome);
      expect(loadSpy).toHaveBeenCalled();
      expect(errorSpy).toHaveBeenCalled();
    });
  });
});
