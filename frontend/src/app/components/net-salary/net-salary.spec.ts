import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { I18nService } from '../../core/i18n/i18n.service';
import { NetSalary } from './net-salary';

describe('NetSalary', () => {
  function render(min: number | null, max: number | null) {
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({ imports: [NetSalary], providers: [provideRouter([])] });
    TestBed.inject(I18nService).setLang('en');
    const fixture = TestBed.createComponent(NetSalary);
    fixture.componentRef.setInput('min', min);
    fixture.componentRef.setInput('max', max);
    fixture.componentRef.setInput('nets', [
      { grossAnnual: 20000, netAnnual: 15631.28, netPerPayment: 1116.52 },
      { grossAnnual: 40000, netAnnual: 27894.29, netPerPayment: 1992.45 },
    ]);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('shows the net range and links to the calculator with the gross salary', () => {
    const link = render(20000, 40000).querySelector('a')!;

    expect(link.textContent).toContain('≈ €1,117 – €1,992 net per month');
    expect(link.getAttribute('href')).toBe('/salary?amount=20000&basis=GROSS&period=ANNUAL');
  });

  it('shows one amount, and nothing without an estimate', () => {
    expect(render(null, 40000).textContent).toContain('≈ €1,992 net per month');
    expect(render(55000, null).querySelector('a')).toBeNull();
  });
});
