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
  initialReleaseDetailState,
  releaseDetailReducer,
  ReleaseDetailState
} from './release-detail.reducer';
import { beforeEach } from 'vitest';
import { Action } from '@ngrx/store';
import { ReleaseDetailActions } from '@app/layout/actions/release-detail.actions';
import { CURRENT_RELEASE } from '@app/layout/layout-fixtures';

describe('ReleaseDetail Reducer', () => {
  const TEST_CURRENT_RELEASE = CURRENT_RELEASE;

  let state: ReleaseDetailState;

  beforeEach(() => {
    state = { ...initialReleaseDetailState };
  });

  describe('the initial state', () => {
    beforeEach(() => {
      state = releaseDetailReducer({ ...state }, {} as Action<string>);
    });

    it('should should not set the busy flag', () => {
      expect(state.busy).toBeFalsy();
    });

    it('should not have current release details', () => {
      expect(state.current).toBeNull();
    });
  });

  describe('loading the current details', () => {
    beforeEach(() => {
      state = releaseDetailReducer(
        { ...state, busy: false },
        ReleaseDetailActions.loadServerDetails()
      );
    });

    it('should set the busy flag', () => {
      expect(state.busy).toBeTruthy();
    });

    describe('success', () => {
      beforeEach(() => {
        state = releaseDetailReducer(
          {
            ...state,
            busy: true,
            current: null
          },
          ReleaseDetailActions.loadServerDetailsSuccess({
            current: TEST_CURRENT_RELEASE
          })
        );
      });

      it('should should clear the busy flag', () => {
        expect(state.busy).toBeFalsy();
      });

      it('should set the current release details', () => {
        expect(state.current).toStrictEqual(TEST_CURRENT_RELEASE);
      });
    });

    describe('failure', () => {
      beforeEach(() => {
        state = releaseDetailReducer(
          {
            ...state,
            busy: true
          },
          ReleaseDetailActions.loadServerDetailsFailure()
        );
      });

      it('should should clear the busy flag', () => {
        expect(state.busy).toBeFalsy();
      });
    });
  });
});
