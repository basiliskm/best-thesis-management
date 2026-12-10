import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';

import { I18nService } from '../../core/i18n/i18n.service';
import { LookupService } from '../../shared/services/lookup.service';
import { Home } from './home';

describe('Home', () => {
  function render(lookup: Partial<LookupService>) {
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
    return fixture.nativeElement as HTMLElement;
  }

  it('lists the categories and companies from the backend', () => {
    const page = render({
      getCategories: () => of([{ id: 1, ucode: 'CAT_BACKEND', name: 'Backend', nameEl: null, icon: 'server' }]),
      getCompanies: () =>
        of([{ id: 1, name: 'Acme', description: null, website: 'https://acme.example' }]),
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
