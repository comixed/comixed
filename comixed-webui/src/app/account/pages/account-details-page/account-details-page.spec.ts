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
import { AccountDetailsPage } from './account-details-page';
import { LoggerLevel, provideLogger } from '@angular-ru/cdk/logger';
import { MockStore, provideMockStore } from '@ngrx/store/testing';
import { provideRouter } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import {
  initialUserState,
  USER_FEATURE_KEY
} from '@app/account/reducers/user.reducer';
import { ConfirmationService } from '@openng/optimus-ui/api';
import { USER_READER } from '@app/account/account-fixtures';
import { UserPreference } from '@app/account/models/user-preference';
import { beforeEach, Mock } from 'vitest';
import { UserActions } from '@app/account/actions/user.actions';

describe('AccountDetailsPage', () => {
  const TEST_PREFERENCE: UserPreference = {
    name: 'preference.name',
    value: 'preference.value'
  };
  const TEST_USER = {
    ...USER_READER,
    preferences: [TEST_PREFERENCE]
  };
  const initialState = {
    [USER_FEATURE_KEY]: { ...initialUserState, user: TEST_USER }
  };

  let component: AccountDetailsPage;
  let fixture: ComponentFixture<AccountDetailsPage>;
  let store: MockStore;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AccountDetailsPage],
      providers: [
        provideRouter([
          {
            path: '*',
            redirectTo: ''
          }
        ]),
        provideLogger({ minLevel: LoggerLevel.OFF }),
        provideTranslateService(),
        provideMockStore({ initialState }),
        ConfirmationService
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(AccountDetailsPage);
    component = fixture.componentInstance;
    store = TestBed.inject(MockStore);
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

  describe('deleting a preference', () => {
    let confirmSpy: Mock;
    let dispatchSpy: Mock;

    beforeEach(() => {
      confirmSpy = vi
        .spyOn(component.confirmationService, 'confirm')
        .mockImplementation(confirm => {
          confirm.accept?.();
          return component.confirmationService;
        });
      dispatchSpy = vi.spyOn(store, 'dispatch');
      fixture.detectChanges();
      const buttonId = `delete-preference-${TEST_PREFERENCE.name}`;
      const button: HTMLButtonElement = fixture.nativeElement.querySelector(
        `#${CSS.escape(buttonId)} button`
      );
      expect(button).not.toBeNull();
      button.click();
      fixture.detectChanges();
    });

    it('should confirm with the user', () => {
      expect(confirmSpy).toHaveBeenCalled();
    });

    it('should dispatch an action to delete the preference', () => {
      expect(dispatchSpy).toHaveBeenCalledWith(
        UserActions.savePreference({ name: TEST_PREFERENCE.name, value: null })
      );
    });
  });
});
