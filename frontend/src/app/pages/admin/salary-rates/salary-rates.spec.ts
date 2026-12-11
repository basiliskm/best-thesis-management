import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';

import { I18nService } from '../../../core/i18n/i18n.service';
import { SalaryRateYear } from '../../../shared/interfaces/salary';
import { SalaryService } from '../../../shared/services/salary.service';
import { SalaryRates } from './salary-rates';

const DRAFT: SalaryRateYear = {
  taxYear: 2026, employeePct: 13.37, employerPct: 21.79, contributionCeiling: 7761.94,
  sourceUrl: null, checkedOn: null, active: false,
  brackets: [
    { maxAge: null, children: 0, upTo: 10000, ratePct: 9 },
    { maxAge: null, children: 0, upTo: null, ratePct: 20 },
    { maxAge: 25, children: 0, upTo: null, ratePct: 0 },
  ],
  reductions: [{ children: 0, amount: 777, phaseOutFrom: 12000, phaseOutPer1000: 20 }],
};

describe('SalaryRates', () => {
  function render() {
    TestBed.resetTestingModule();
    const service = {
      getYears: vi.fn(() => of([{ taxYear: 2026, active: false, checkedOn: null }])),
      getYear: vi.fn(() => of(DRAFT)),
      updateYear: vi.fn((year: SalaryRateYear) => of({ ...DRAFT, ...year })),
      createYear: vi.fn((year: SalaryRateYear) => of({ ...year, active: false })),
      setActive: vi.fn(() => of({ ...DRAFT, active: true })),
    };
    TestBed.configureTestingModule({ imports: [SalaryRates], providers: [{ provide: SalaryService, useValue: service }] });
    TestBed.inject(I18nService).setLang('en');
    const fixture = TestBed.createComponent(SalaryRates);
    fixture.detectChanges();
    return { fixture, page: fixture.componentInstance, service, element: fixture.nativeElement as HTMLElement };
  }

  it('opens the year as a draft, with one row per bracket and a line between scales', () => {
    const { element, service } = render();

    expect(service.getYear).toHaveBeenCalledWith(2026);
    expect(element.querySelector('.alert-warning')?.textContent).toContain('Inactive');
    const rows = element.querySelectorAll('.rates-table tbody tr');
    expect(rows.length).toBe(4);
    expect(rows[2].classList).toContain('scale-start');
    expect(rows[1].classList).not.toContain('scale-start');
  });

  it('saves the whole year and creates the next one from it', () => {
    const { fixture, page, service } = render();

    page.form.controls.sourceUrl.setValue('https://www.aade.gr');
    page.form.controls.checkedOn.setValue('2026-12-11');
    page.removeBracket(2);
    page.save();
    expect(service.updateYear).toHaveBeenCalledWith(expect.objectContaining({
      taxYear: 2026, sourceUrl: 'https://www.aade.gr', checkedOn: '2026-12-11',
      brackets: DRAFT.brackets.slice(0, 2),
    }));

    page.newYear();
    fixture.detectChanges();
    expect(page.creating()).toBe(true);
    expect(page.form.controls.taxYear.value).toBe(2027);
    expect(page.form.controls.checkedOn.value).toBeNull();
    page.save();
    expect(service.createYear).toHaveBeenCalledWith(expect.objectContaining({ taxYear: 2027 }));
  });

  it('activates the year', () => {
    const { page, service } = render();

    page.setActive(true);
    expect(service.setActive).toHaveBeenCalledWith(2026, true);
    expect(page.notice()?.key).toBe('salaryAdmin.activated');
  });
});
