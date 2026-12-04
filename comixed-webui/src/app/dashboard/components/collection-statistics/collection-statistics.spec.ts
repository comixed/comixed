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
import { provideTranslateService } from '@ngx-translate/core';
import { CollectionStatistics } from '@app/dashboard/components/collection-statistics/collection-statistics';
import { LoggerLevel, provideLogger } from '@angular-ru/cdk/logger';
import { provideRouter, Router } from '@angular/router';
import { beforeEach, Mock } from 'vitest';
import { RemoteLibrarySegment } from '@app/library/models/net/remote-library-segment';
import { By } from '@angular/platform-browser';

describe('CollectionStatistics', () => {
  const TEST_REMOTE_LIBRARY_SEGMENT: RemoteLibrarySegment[] = [
    { name: 'First piece of data', count: 17 },
    { name: 'Second piece of data', count: 29 }
  ];
  const TEST_TITLE = 'The Segment Title';
  const TEST_URL = 'http://localhost';

  let component: CollectionStatistics;
  let fixture: ComponentFixture<CollectionStatistics>;
  let router: Router;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CollectionStatistics],
      providers: [
        provideRouter([{ path: '*', redirectTo: '' }]),
        provideLogger({ minLevel: LoggerLevel.OFF }),
        provideTranslateService({ fallbackLang: 'en' })
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(CollectionStatistics);
    component = fixture.componentInstance;
    component.title = TEST_TITLE;
    component.url = TEST_URL;
    component.data = TEST_REMOTE_LIBRARY_SEGMENT;
    router = TestBed.inject(Router);
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  describe('when the user clicks the all statistics button', () => {
    let emitSpy: Mock;

    beforeEach(() => {
      emitSpy = vi.spyOn(component.zoom, 'emit');
      const button: HTMLButtonElement = fixture.nativeElement.querySelector(
        '#show-all-statistics-button button'
      );
      button.click();
    });

    it('should emit an event', () => {
      expect(emitSpy).toHaveBeenCalled();
    });
  });

  describe('clicking on an entry', () => {
    it('should navigate when a detail URL is provided', () => {
      const event = { element: { index: 1 } };
      component.detailUrl = 'some url';
      fixture.detectChanges();
      const navigateSpy = vi.spyOn(router, 'navigateByUrl');
      const chart = fixture.debugElement.query(By.css('p-chart'));
      chart.triggerEventHandler('onDataSelect', event);
      fixture.detectChanges();
      expect(navigateSpy).toHaveBeenCalled();
    });

    it('should ignore things when no detail URL is provided', () => {
      const event = { element: { index: 1 } };
      component.detailUrl = '';
      fixture.detectChanges();
      const navigateSpy = vi.spyOn(router, 'navigateByUrl');
      const chart = fixture.debugElement.query(By.css('p-chart'));
      chart.triggerEventHandler('onDataSelect', event);
      fixture.detectChanges();
      expect(navigateSpy).not.toHaveBeenCalled();
    });
  });
});
