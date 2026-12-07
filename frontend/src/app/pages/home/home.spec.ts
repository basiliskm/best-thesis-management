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

  it('lists the departments from the backend', () => {
    const page = render({
      getDepartments: () =>
        of([{ id: 1, name: 'Informatics', universityId: 1, universityName: 'AUEB' }]),
    });

    expect(page.textContent).toContain('Informatics');
    expect(page.textContent).toContain('AUEB');
  });

  it('shows a warning when the backend is down', () => {
    const page = render({ getDepartments: () => throwError(() => new Error('down')) });

    expect(page.querySelector('.alert-warning')).toBeTruthy();
  });
});
