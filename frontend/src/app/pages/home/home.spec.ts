import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';

import { Home } from './home';
import { LookupService } from '../../shared/services/lookup.service';

describe('Home', () => {
  function render(lookup: Partial<LookupService>) {
    TestBed.configureTestingModule({
      imports: [Home],
      providers: [{ provide: LookupService, useValue: lookup }],
    });
    const fixture = TestBed.createComponent(Home);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('lists the categories and companies from the backend', () => {
    const page = render({
      getCategories: () => of([{ id: 1, name: 'Backend' }]),
      getCompanies: () =>
        of([{ id: 1, name: 'Acme', description: null, website: 'https://acme.example' }]),
    });

    expect(page.textContent).toContain('Backend');
    expect(page.textContent).toContain('Acme');
    expect(page.querySelector('a[href="https://acme.example"]')).toBeTruthy();
  });

  it('shows a warning when the backend is down', () => {
    const page = render({
      getCategories: () => throwError(() => new Error('down')),
      getCompanies: () => of([]),
    });

    expect(page.querySelector('.alert-warning')).toBeTruthy();
  });
});
