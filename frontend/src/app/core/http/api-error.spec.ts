import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';

import { I18nService } from '../i18n/i18n.service';
import { apiErrorMessage } from './api-error';

describe('apiErrorMessage', () => {
  let i18n: I18nService;

  beforeEach(() => {
    localStorage.clear();
    TestBed.resetTestingModule();
    i18n = TestBed.inject(I18nService);
  });

  const error = (status: number, body: unknown) => new HttpErrorResponse({ status, error: body });

  it('translates the code of the backend into the language of the user', () => {
    const duplicate = error(409, { code: 'ApplicationAlreadyExists', description: 'You have already applied for this job' });

    i18n.setLang('el');
    expect(apiErrorMessage(duplicate, i18n)).toBe('Έχεις ήδη κάνει αίτηση σε αυτή τη θέση.');
    i18n.setLang('en');
    expect(apiErrorMessage(duplicate, i18n)).toBe('You have already applied for this job.');
  });

  it('falls back to the description of the backend for a code without a translation', () => {
    i18n.setLang('el');

    expect(apiErrorMessage(error(409, { code: 'SomethingNew', description: 'Details' }), i18n)).toBe('Details');
  });

  it('explains a network failure and an unknown error', () => {
    i18n.setLang('en');

    expect(apiErrorMessage(error(0, null), i18n)).toContain('not reachable');
    expect(apiErrorMessage(error(502, 'Bad gateway'), i18n)).toContain('502');
    expect(apiErrorMessage(new Error('boom'), i18n)).toBe('Something went wrong.');
  });
});
