import { HttpParams, provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap, provideRouter } from '@angular/router';
import { of } from 'rxjs';

import { I18nService } from '../../core/i18n/i18n.service';
import { LookupService } from '../../shared/services/lookup.service';
import { JobList } from './job-list';

const tech = (id: number, ucode: string, description: string, groupId: number | null) => ({
  id, ucode, description, descriptionEl: null, icon: null, mapX: null, mapY: null, groupId,
});
const LISTS: Record<string, ReturnType<typeof tech>[]> = {
  TECH_GROUP: [tech(90, 'TG_LANGUAGE', 'Languages', null)],
  TECHNOLOGY: [tech(91, 'TECH_JAVA', 'Java', 90), tech(92, 'TECH_KOTLIN', 'Kotlin', 90)],
};

describe('JobList', () => {
  function render(query: Record<string, string | string[]>) {
    localStorage.clear();
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      imports: [JobList],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: ActivatedRoute, useValue: { queryParamMap: of(convertToParamMap(query)) } },
        {
          provide: LookupService,
          useValue: {
            getCategories: () =>
              of([
                { id: 1, ucode: 'CAT_BACKEND', name: 'Backend', nameEl: null, icon: 'server' },
                { id: 4, ucode: 'CAT_MOBILE', name: 'Mobile', nameEl: null, icon: 'phone' },
                { id: 6, ucode: 'CAT_QA_TESTING', name: 'QA & Testing', nameEl: null, icon: 'check' },
              ]),
            getCodeList: (code: string) => of(LISTS[code] ?? []),
          },
        },
      ],
    });
    TestBed.inject(I18nService).setLang('en');
    const fixture = TestBed.createComponent(JobList);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    const page = fixture.nativeElement as HTMLElement;
    const chip = (name: string) =>
      [...page.querySelectorAll<HTMLButtonElement>('.cat-chip')].find((b) => b.textContent?.includes(name))!;
    return { fixture, page, http, chip };
  }

  it('arrives with the categories picked on the home page already chosen, and searches all of them', () => {
    const { fixture, http, chip } = render({ categoryId: ['1', '4'], location: 'Athens' });

    const request = http.expectOne((r) => r.url.endsWith('/jobs'));
    expect(request.request.params.getAll('categoryId')).toEqual(['1', '4']);
    expect(request.request.params.get('location')).toBe('Athens');
    request.flush({ content: [], page: 0, size: 12, totalElements: 0, totalPages: 0 });
    fixture.detectChanges();

    expect(chip('Backend').getAttribute('aria-pressed')).toBe('true');
    expect(chip('Mobile').getAttribute('aria-pressed')).toBe('true');
    expect(chip('QA & Testing').getAttribute('aria-pressed')).toBe('false');
  });

  it('puts the categories you change into the URL when you search', () => {
    const { fixture, page, http, chip } = render({ categoryId: '1' });
    http.expectOne((r) => r.url.endsWith('/jobs')).flush({ content: [], page: 0, size: 12, totalElements: 0, totalPages: 0 });
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);

    chip('Backend').click();
    chip('QA & Testing').click();
    chip('Mobile').click();
    fixture.detectChanges();
    page.querySelector('form')!.dispatchEvent(new Event('submit'));

    expect(navigate).toHaveBeenCalledWith(
      [],
      expect.objectContaining({ queryParams: expect.objectContaining({ categoryId: [6, 4] }) }),
    );
  });

  it('searches by the technologies in the URL, and a removed one leaves the URL', () => {
    const { fixture, page, http } = render({ technologyId: ['91', '92'] });
    const request = http.expectOne((r) => r.url.endsWith('/jobs'));
    expect(request.request.params.getAll('technologyId')).toEqual(['91', '92']);
    request.flush({ content: [], page: 0, size: 12, totalElements: 0, totalPages: 0 });
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);

    const java = [...page.querySelectorAll<HTMLButtonElement>('.cat-chip')].find((b) => b.textContent?.trim() === 'Java')!;
    java.click();
    fixture.detectChanges();
    page.querySelector('form')!.dispatchEvent(new Event('submit'));

    expect(navigate).toHaveBeenCalledWith(
      [],
      expect.objectContaining({ queryParams: expect.objectContaining({ technologyId: [92] }) }),
    );
  });

  it('ignores category ids in the URL that are not numbers', () => {
    const { http } = render({ categoryId: ['abc', '4', '-2'] });

    const params: HttpParams = http.expectOne((r) => r.url.endsWith('/jobs')).request.params;
    expect(params.getAll('categoryId')).toEqual(['4']);
  });
});
