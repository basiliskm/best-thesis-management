import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';

import { I18nService } from '../../core/i18n/i18n.service';
import { LookupService } from '../../shared/services/lookup.service';
import { Home } from './home';

describe('Home', () => {
  function render(lookup: Partial<LookupService>) {
    return renderFixture(lookup).nativeElement as HTMLElement;
  }

  function renderFixture(lookup: Partial<LookupService>) {
    localStorage.clear();
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      imports: [Home],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        { provide: LookupService, useValue: { getCodeList: () => of([]), ...lookup } },
      ],
    });
    TestBed.inject(I18nService).setLang('en');
    const fixture = TestBed.createComponent(Home);
    fixture.detectChanges();
    return fixture;
  }

  it('a city on the map keeps only the companies with an office there, and links each to its page', () => {
    const fixture = renderFixture({
      getCategories: () => of([]),
      getCodeList: () =>
        of([
          { id: 31, ucode: 'CITY_ATHENS', description: 'Athens', descriptionEl: null, icon: null, mapX: 60, mapY: 60, groupId: null },
          { id: 32, ucode: 'CITY_PATRAS', description: 'Patras', descriptionEl: null, icon: null, mapX: 20, mapY: 80, groupId: null },
        ]),
      getCompanies: () =>
        of([
          { id: 1, name: 'Acme', description: null, website: null, cityIds: [31], logo: null },
          { id: 2, name: 'Globex', description: null, website: null, cityIds: [31, 32], logo: null },
        ]),
    });
    const page = fixture.nativeElement as HTMLElement;
    const tiles = () => Array.from(page.querySelectorAll('.tile-name')).map((tile) => tile.textContent?.trim());
    const chip = (label: string) =>
      Array.from(page.querySelectorAll<HTMLButtonElement>('button.chip')).find((b) => b.textContent?.includes(label))!;

    expect(tiles()).toEqual(['Acme', 'Globex']);
    expect(page.querySelector('a[href="/companies/1"]')).toBeTruthy();

    chip('Patras').click();
    fixture.detectChanges();
    expect(tiles()).toEqual(['Globex']);

    chip('Patras').click();
    fixture.detectChanges();
    expect(tiles()).toEqual(['Acme', 'Globex']);
  });

  it('lists the categories and companies from the backend', () => {
    const page = render({
      getCategories: () => of([{ id: 1, ucode: 'CAT_BACKEND', name: 'Backend', nameEl: null, icon: 'server' }]),
      getCompanies: () =>
        of([{ id: 1, name: 'Acme', description: null, website: 'https://acme.example', cityIds: [], logo: null }]),
    });

    expect(page.textContent).toContain('Backend');
    expect(page.textContent).toContain('Acme');
    expect(page.querySelector('a[href="https://acme.example"]')).toBeTruthy();
  });

  it('invites a visitor to sign up', () => {
    const page = render({ getCategories: () => of([]), getCompanies: () => of([]) });

    expect(page.querySelector('a[href="/register"]')?.textContent).toContain('Create a candidate account');
  });

  it('shows a warning when the backend is down', () => {
    const page = render({
      getCategories: () => throwError(() => new Error('down')),
      getCompanies: () => of([]),
    });

    expect(page.querySelector('.alert-warning')?.textContent).toContain('port 8080');
  });
});
