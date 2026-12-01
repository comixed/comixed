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
  RELEASE_DETAIL_FEATURE_KEY,
  ReleaseDetailState
} from '../reducers/release-detail.reducer';
import { beforeEach } from 'vitest';
import {
  selectReleaseDetailBusy,
  selectReleaseDetailCurrent
} from '@app/layout/selectors/release-detail.selectors';
import { CURRENT_RELEASE } from '@app/layout/layout-fixtures';

describe('ReleaseDetail Selectors', () => {
  const TEST_CURRENT_RELEASE = CURRENT_RELEASE;

  let state: ReleaseDetailState;

  beforeEach(() => {
    state = { ...initialReleaseDetailState, current: TEST_CURRENT_RELEASE };
  });

  describe('the busy flag', () => {
    it('should return true when busy', () => {
      expect(
        selectReleaseDetailBusy({
          [RELEASE_DETAIL_FEATURE_KEY]: { ...state, busy: true }
        })
      ).toBeTruthy();
    });

    it('should return false when not busy', () => {
      expect(
        selectReleaseDetailBusy({
          [RELEASE_DETAIL_FEATURE_KEY]: { ...state, busy: false }
        })
      ).toBeFalsy();
    });
  });

  it('should return the current details', () => {
    expect(
      selectReleaseDetailCurrent({
        [RELEASE_DETAIL_FEATURE_KEY]: state
      })
    ).toStrictEqual(TEST_CURRENT_RELEASE);
  });
});
