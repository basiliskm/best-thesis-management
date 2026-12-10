import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { I18nService } from '../../../core/i18n/i18n.service';
import { Company } from '../../../shared/interfaces/company';
import { CompanyOrbit } from './company-orbit';

const COMPANIES: Company[] = [
  { id: 1, name: 'Acme', description: 'Software house', website: 'https://www.acme.example/careers', cityIds: [], logo: null },
  { id: 2, name: 'Globex', description: null, website: null, cityIds: [], logo: null },
];

describe('CompanyOrbit', () => {
  function render(companies: Company[]) {
    localStorage.clear();
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({ imports: [CompanyOrbit], providers: [provideRouter([])] });
    TestBed.inject(I18nService).setLang('en');
    const fixture = TestBed.createComponent(CompanyOrbit);
    fixture.componentRef.setInput('companies', companies);
    fixture.detectChanges();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  const spotlightName = (page: HTMLElement) => page.querySelector('.spotlight-name')?.textContent?.trim();

  it('puts the first company in focus, with its website and a link to its jobs', () => {
    const { page } = render(COMPANIES);

    expect(spotlightName(page)).toBe('Acme');
    expect(page.querySelector('.spotlight-link')?.textContent).toContain('acme.example');
    expect(page.querySelector('.spotlight-jobs a[href="/jobs?q=Acme"]')).toBeTruthy();
    expect(page.querySelector('.spotlight-jobs a[href="/companies/1"]')?.textContent).toContain('Company page');
    expect(page.querySelectorAll('.tile')).toHaveLength(2);
  });

  it('brings a clicked planet into focus', () => {
    const { fixture, page } = render(COMPANIES);
    const globex = page.querySelectorAll<HTMLButtonElement>('.tile')[1];

    globex.click();
    fixture.detectChanges();

    expect(spotlightName(page)).toBe('Globex');
    expect(globex.getAttribute('aria-pressed')).toBe('true');
    expect(page.querySelector('.spotlight-link')).toBeNull();
  });

  it('waits a moment before a hover changes the focus', () => {
    vi.useFakeTimers();
    try {
      const { fixture, page } = render(COMPANIES);
      const globex = page.querySelectorAll<HTMLButtonElement>('.tile')[1];

      globex.dispatchEvent(new MouseEvent('mouseenter'));
      globex.dispatchEvent(new MouseEvent('mouseleave'));
      vi.advanceTimersByTime(500);
      fixture.detectChanges();
      expect(spotlightName(page)).toBe('Acme');

      globex.dispatchEvent(new MouseEvent('mouseenter'));
      vi.advanceTimersByTime(500);
      fixture.detectChanges();
      expect(spotlightName(page)).toBe('Globex');
    } finally {
      vi.useRealTimers();
    }
  });

  it('says so when there are no companies', () => {
    const { page } = render([]);

    expect(page.textContent).toContain('No companies yet.');
    expect(page.querySelector('.spotlight')).toBeNull();
  });
});
