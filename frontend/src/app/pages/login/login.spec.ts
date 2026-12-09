import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap, provideRouter } from '@angular/router';
import { Observable, of, throwError } from 'rxjs';

import { AuthService } from '../../core/auth/auth.service';
import { I18nService } from '../../core/i18n/i18n.service';
import { Login } from './login';

describe('Login', () => {
  function render(login: () => Observable<unknown>, query: Record<string, string> = {}) {
    localStorage.clear();
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      imports: [Login],
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: { login } },
        { provide: ActivatedRoute, useValue: { snapshot: { queryParamMap: convertToParamMap(query) } } },
      ],
    });
    const i18n = TestBed.inject(I18nService);
    i18n.setLang('en');
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    const fixture = TestBed.createComponent(Login);
    fixture.detectChanges();
    const page = fixture.nativeElement as HTMLElement;

    const submit = (username: string, password: string) => {
      fixture.componentInstance.form.setValue({ username, password });
      page.querySelector('form')!.dispatchEvent(new Event('submit'));
      fixture.detectChanges();
    };
    return { fixture, page, i18n, navigate, submit };
  }

  it('does not call the server with an empty form', () => {
    const login = vi.fn(() => of({}));
    const { page, submit } = render(login);

    submit('', '');

    expect(login).not.toHaveBeenCalled();
    expect(page.querySelectorAll('.invalid-feedback').length).toBe(2);
  });

  it('shows the error of the server in the language of the user', () => {
    const wrong = new HttpErrorResponse({ status: 401, error: { code: 'INVALID_CREDENTIALS', description: 'Bad' } });
    const { fixture, page, i18n, submit } = render(() => throwError(() => wrong));

    submit('maria', 'wrong');
    expect(page.querySelector('.alert-danger')?.textContent).toContain(
      'Wrong username or password, or the account is temporarily locked.',
    );

    i18n.setLang('el');
    fixture.detectChanges();
    expect(page.querySelector('.alert-danger')?.textContent).toContain('Λάθος όνομα χρήστη ή κωδικός');
  });

  it('sends a username or an email as typed, without the spaces around it', () => {
    const login = vi.fn(() => of({}));
    const { submit } = render(login);

    submit('  maria  ', 'secret');
    submit('Maria@Example.com', 'secret');

    expect(login).toHaveBeenNthCalledWith(1, 'maria', 'secret');
    expect(login).toHaveBeenNthCalledWith(2, 'Maria@Example.com', 'secret');
  });

  it('returns to the page the user came from, but never to another site', () => {
    const first = render(() => of({}), { returnUrl: '/applications/mine' });
    first.submit('maria@example.com', 'secret');
    expect(first.navigate).toHaveBeenCalledWith('/applications/mine');

    const second = render(() => of({}), { returnUrl: '//evil.example' });
    second.submit('maria@example.com', 'secret');
    expect(second.navigate).toHaveBeenCalledWith('/jobs');
  });
});
