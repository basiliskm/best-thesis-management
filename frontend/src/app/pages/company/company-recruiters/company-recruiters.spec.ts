import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';

import { AuthService } from '../../../core/auth/auth.service';
import { I18nService } from '../../../core/i18n/i18n.service';
import { CompanyRecruiter } from '../../../shared/interfaces/company';
import { CompanyService } from '../../../shared/services/company.service';
import { CompanyRecruiters } from './company-recruiters';

const ELENI: CompanyRecruiter = {
  uuid: 'u-1', firstname: 'Eleni', lastname: 'Markou', email: 'eleni@orbit.example',
  registered: '2026-12-10T09:00:00Z', hr: true, active: true,
};
const PETROS: CompanyRecruiter = { ...ELENI, uuid: 'u-2', firstname: 'Petros', lastname: 'Nikou', email: 'petros@orbit.example', hr: false };

describe('CompanyRecruiters', () => {
  function render(manage: boolean) {
    TestBed.resetTestingModule();
    const service = {
      getRecruiters: vi.fn(() => of([ELENI, PETROS])),
      createRecruiter: vi.fn(() => of({ ...PETROS, uuid: 'u-3', email: 'nikos@orbit.example', firstname: 'Nikos' })),
      setHr: vi.fn((_id: number, uuid: string, hr: boolean) => of({ ...(uuid === 'u-1' ? ELENI : PETROS), hr })),
    };
    const auth = { user: () => ({ uuid: 'u-1' }), refreshUser: vi.fn() };
    TestBed.configureTestingModule({
      imports: [CompanyRecruiters],
      providers: [
        { provide: CompanyService, useValue: service },
        { provide: AuthService, useValue: auth },
      ],
    });
    TestBed.inject(I18nService).setLang('en');
    const fixture = TestBed.createComponent(CompanyRecruiters);
    fixture.componentRef.setInput('companyId', 7);
    fixture.componentRef.setInput('manage', manage);
    fixture.detectChanges();
    const element = fixture.nativeElement as HTMLElement;
    return { fixture, page: fixture.componentInstance, service, auth, element };
  }

  it('shows name, email, date and the Head of HR, without actions for a plain recruiter', () => {
    const { element, service } = render(false);

    expect(service.getRecruiters).toHaveBeenCalledWith(7);
    const rows = element.querySelectorAll('.recruiter');
    expect(rows.length).toBe(2);
    expect(rows[0].textContent).toContain('Eleni Markou');
    expect(rows[0].textContent).toContain('Head of HR');
    expect(rows[0].querySelector('a[href="mailto:eleni@orbit.example"]')).toBeTruthy();
    expect(rows[1].textContent).toContain('joined on 10/12/2026');
    expect(element.querySelectorAll('button').length).toBe(0);
  });

  it('lets the Head of HR create a recruiter with an initial password', () => {
    const { fixture, page, service, element } = render(true);

    page.formOpen.set(true);
    page.create();
    expect(service.createRecruiter).not.toHaveBeenCalled();

    page.form.setValue({ firstname: 'Nikos', lastname: 'Nikou', username: 'nikos', email: 'nikos@orbit.example', password: 'Secret#123' });
    page.create();
    fixture.detectChanges();

    expect(service.createRecruiter).toHaveBeenCalledWith(7, expect.objectContaining({ username: 'nikos', email: 'nikos@orbit.example' }));
    expect(element.querySelectorAll('.recruiter').length).toBe(3);
    expect(element.querySelector('.alert-success')?.textContent).toContain('nikos@orbit.example');
    expect(page.formOpen()).toBe(false);
  });

  it('gives the Head of HR right and refreshes the user when it changes their own', () => {
    const { page, service, auth } = render(true);

    page.setHr(PETROS, true);
    expect(service.setHr).toHaveBeenCalledWith(7, 'u-2', true);
    expect(page.recruiters()[1].hr).toBe(true);
    expect(auth.refreshUser).not.toHaveBeenCalled();

    page.setHr(ELENI, false);
    expect(auth.refreshUser).toHaveBeenCalled();
  });

  it('explains why the last Head of HR stays', () => {
    const { fixture, page, service, element } = render(true);
    service.setHr.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 400, error: { code: 'HeadOfHrInvalidArgument', description: '' } })),
    );

    page.setHr(ELENI, false);
    fixture.detectChanges();

    expect(element.querySelector('.alert-danger')?.textContent).toContain('at least one active Head of HR');
    expect(page.recruiters()[0].hr).toBe(true);
  });
});
