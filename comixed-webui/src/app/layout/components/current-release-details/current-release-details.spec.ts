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
import { CurrentReleaseDetails } from './current-release-details';
import { MockStore, provideMockStore } from '@ngrx/store/testing';
import {
  initialReleaseDetailState,
  RELEASE_DETAIL_FEATURE_KEY
} from '@app/layout/reducers/release-detail.reducer';
import { LoggerLevel, provideLogger } from '@angular-ru/cdk/logger';
import { beforeEach } from 'vitest';
import { CURRENT_RELEASE } from '@app/layout/layout-fixtures';
import { provideTranslateService } from '@ngx-translate/core';

describe('CurrentReleaseDetails', () => {
  const TEST_CURRENT_RELEASE = CURRENT_RELEASE;
  const initialState = {
    [RELEASE_DETAIL_FEATURE_KEY]: initialReleaseDetailState
  };

  let component: CurrentReleaseDetails;
  let fixture: ComponentFixture<CurrentReleaseDetails>;
  let store: MockStore;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CurrentReleaseDetails],
      providers: [
        provideLogger({ minLevel: LoggerLevel.OFF }),
        provideTranslateService(),
        provideMockStore({ initialState })
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(CurrentReleaseDetails);
    component = fixture.componentInstance;
    store = TestBed.inject(MockStore);
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should show the loading spinner', () => {
    expect(
      fixture.nativeElement.querySelector('#loading-spinner')
    ).not.toBeNull();
  });

  describe('when release data is loaded', () => {
    beforeEach(() => {
      store.setState({
        ...initialState,
        [RELEASE_DETAIL_FEATURE_KEY]: {
          ...initialReleaseDetailState,
          current: TEST_CURRENT_RELEASE
        }
      });
      fixture.detectChanges();
    });

    it('should not show the loading spinner', () => {
      expect(
        fixture.nativeElement.querySelector('#loading-spinner')
      ).toBeNull();
    });

    it('should show the release details', () => {
      expect(
        fixture.nativeElement.querySelector('#details-container')
      ).not.toBeNull();
    });
  });
});
