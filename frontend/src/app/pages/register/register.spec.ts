import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';

import { AuthService } from '../../core/auth/auth.service';
import { I18nService } from '../../core/i18n/i18n.service';
import { CodeListValue } from '../../shared/interfaces/code-list';
import { LookupService } from '../../shared/services/lookup.service';
import { Register } from './register';

const STATUSES: CodeListValue[] = [
  { id: 11, ucode: 'EMP_FULL_TIME', description: 'Full-time' },
  { id: 12, ucode: 'EMP_STUDENT', description: 'Student' },
];
const CATEGORIES: CodeListValue[] = [
  { id: 21, ucode: 'CAT_BACKEND', description: 'Backend' },
  { id: 22, ucode: 'CAT_GAMES', description: 'Ανάπτυξη Παιχνιδιών' },
];

const VALID = {
  username: 'maria_p',
  firstname: 'Maria',
  lastname: 'P',
  email: 'maria@example.com',
  password: 'Str0ng!pass',
  employmentStatusId: 11,
  jobCategoryId: 22,
};

describe('Register', () => {
  function render(register = vi.fn(() => of({}))) {
    localStorage.clear();
    TestBed.resetTestingModule();
    const getCodeList = vi.fn((code: string) => of(code === 'EMPLOYMENT_STATUS' ? STATUSES : CATEGORIES));
    const login = vi.fn(() => of({}));
    TestBed.configureTestingModule({
      imports: [Register],
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: { register, login } },
        { provide: LookupService, useValue: { getCodeList } },
      ],
    });
    const i18n = TestBed.inject(I18nService);
    i18n.setLang('en');
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    const fixture = TestBed.createComponent(Register);
    fixture.detectChanges();
    const element = fixture.nativeElement as HTMLElement;
    const options = (id: string) =>
      Array.from(element.querySelectorAll<HTMLOptionElement>(`#${id} option`)).map((o) => o.textContent?.trim());
    return { fixture, page: fixture.componentInstance, element, i18n, navigate, register, login, getCodeList, options };
  }

  it('fills both dropdowns from the code lists, translated where a translation exists', () => {
    const { fixture, i18n, getCodeList, options } = render();

    expect(getCodeList).toHaveBeenCalledWith('EMPLOYMENT_STATUS');
    expect(getCodeList).toHaveBeenCalledWith('JOB_CATEGORY');
    expect(options('employmentStatus')).toEqual(['Choose…', 'Full-time', 'Student']);
    expect(options('jobCategory')).toEqual(['Choose…', 'Backend', 'Ανάπτυξη Παιχνιδιών']);

    i18n.setLang('el');
    fixture.detectChanges();
    expect(options('employmentStatus')).toEqual(['Επίλεξε…', 'Πλήρης απασχόληση', 'Φοιτητής / φοιτήτρια']);
  });

  it('does not call the server until every field is valid', () => {
    const { page, register } = render();

    page.submit();
    page.form.setValue({ ...VALID, username: 'maria@example' });
    page.submit();
    page.form.setValue({ ...VALID, jobCategoryId: null as unknown as number });
    page.submit();

    expect(register).not.toHaveBeenCalled();
    expect(page.invalid('jobCategoryId')).toBe(true);
  });

  it('registers with the ids of the chosen values and then logs in with the username', () => {
    const { page, register, login, navigate } = render();

    page.form.setValue(VALID);
    page.submit();

    expect(register).toHaveBeenCalledWith(expect.objectContaining({ username: 'maria_p', employmentStatusId: 11, jobCategoryId: 22 }));
    expect(login).toHaveBeenCalledWith('maria_p', 'Str0ng!pass');
    expect(navigate).toHaveBeenCalledWith(['/jobs']);
  });

  it('marks the field the server refused', () => {
    const taken = new HttpErrorResponse({
      status: 409,
      error: { code: 'UsernameAlreadyExists', description: 'Username maria_p already exists' },
    });
    const { page, element, fixture } = render(vi.fn(() => throwError(() => taken)));

    page.form.setValue(VALID);
    page.submit();
    fixture.detectChanges();

    expect(element.querySelector('.alert-danger')?.textContent).toContain('This username is already taken.');
    expect(page.form.controls.username.hasError('server')).toBe(true);
    expect(page.form.controls.email.valid).toBe(true);
  });
});
