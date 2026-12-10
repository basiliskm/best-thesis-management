import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';

import { I18nService } from '../../../core/i18n/i18n.service';
import { Approvals } from '../../../shared/interfaces/approval';
import { AdminService } from '../../../shared/services/admin.service';
import { ApprovalsPanel } from './approvals';

const PENDING: Approvals = {
  companies: [
    {
      id: 7,
      name: 'Orbit Labs',
      vatNumber: '094014201',
      city: 'Athens',
      cityEl: 'Αθήνα',
      website: 'https://orbit.example',
      created: '2026-12-10T10:00:00Z',
      requestedBy: { uuid: 'u-1', fullName: 'Eleni Markou' },
    },
  ],
  members: [
    { user: { uuid: 'u-2', fullName: 'Nikos Pappas' }, email: 'nikos@example.com', companyId: 3, companyName: 'Skroutz', created: '2026-12-10T11:00:00Z' },
  ],
};

describe('ApprovalsPanel', () => {
  function render(lang: 'el' | 'en' = 'en') {
    TestBed.resetTestingModule();
    let current = PENDING;
    const admin = {
      getApprovals: vi.fn(() => of(current)),
      decideCompany: vi.fn(() => {
        current = { ...current, companies: [] };
        return of(undefined);
      }),
      decideMember: vi.fn(() => of(undefined)),
    };
    TestBed.configureTestingModule({ imports: [ApprovalsPanel], providers: [{ provide: AdminService, useValue: admin }] });
    TestBed.inject(I18nService).setLang(lang);
    const fixture = TestBed.createComponent(ApprovalsPanel);
    const counts: number[] = [];
    fixture.componentInstance.pendingCount.subscribe((count) => counts.push(count));
    fixture.detectChanges();
    return { fixture, element: fixture.nativeElement as HTMLElement, admin, counts };
  }

  it('lists the new companies and the join requests, with the city in the screen language', () => {
    const { element } = render('el');
    const rows = Array.from(element.querySelectorAll('tbody tr')).map((row) => row.textContent?.replace(/\s+/g, ' '));

    expect(rows[0]).toContain('Orbit Labs');
    expect(rows[0]).toContain('094014201');
    expect(rows[0]).toContain('Αθήνα');
    expect(rows[0]).toContain('Eleni Markou');
    expect(rows[1]).toContain('Nikos Pappas');
    expect(rows[1]).toContain('Skroutz');
  });

  it('approves a company, says so, reloads and reports the new count', () => {
    const { fixture, element, admin, counts } = render();
    const approve = element.querySelector<HTMLButtonElement>('button[aria-label="Approve: Orbit Labs"]')!;

    approve.click();
    fixture.detectChanges();

    expect(admin.decideCompany).toHaveBeenCalledWith(7, true);
    expect(element.querySelector('[role="status"]')?.textContent).toContain('Orbit Labs was approved.');
    expect(element.textContent).toContain('No new company is waiting.');
    expect(counts.at(-1)).toBe(1);
  });

  it('rejects a join request by the employer uuid', () => {
    const { fixture, element, admin } = render();
    element.querySelector<HTMLButtonElement>('button[aria-label="Reject: Nikos Pappas"]')!.click();
    fixture.detectChanges();

    expect(admin.decideMember).toHaveBeenCalledWith('u-2', false);
  });
});
