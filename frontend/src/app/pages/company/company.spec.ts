import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';

import { AuthService } from '../../core/auth/auth.service';
import { I18nService } from '../../core/i18n/i18n.service';
import { CompanyProfile } from '../../shared/interfaces/company';
import { CompanyService } from '../../shared/services/company.service';
import { CompanyPage } from './company';

const ATHENS = { id: 31, ucode: 'CITY_ATHENS', description: 'Athens', descriptionEl: 'Αθήνα', icon: null, mapX: 1, mapY: 1, groupId: null };
const PROFILE: CompanyProfile = {
  id: 7,
  name: 'Orbit Labs',
  description: 'Developer tools',
  mission: 'Tools for developers',
  website: 'https://www.orbit.example',
  email: 'hello@orbit.example',
  phone: null,
  address: null,
  vatNumber: '094014201',
  city: ATHENS,
  size: { id: 41, ucode: 'SIZE_11_50', description: '11-50 employees', descriptionEl: '11-50 εργαζόμενοι', icon: null, mapX: null, mapY: null, groupId: null },
  sectors: [{ id: 51, ucode: 'SEC_SOFTWARE', description: 'Software & SaaS', descriptionEl: 'Λογισμικό & SaaS', icon: null, mapX: null, mapY: null, groupId: null }],
  offices: [{ ...ATHENS, id: 32, ucode: 'CITY_PATRAS', description: 'Patras', descriptionEl: 'Πάτρα' }],
  approval: 'APPROVED',
  technologies: [],
  editable: false,
  logo: null,
  openJobs: [{ uuid: 'j-1', title: 'Go Developer', location: 'Athens', workMode: 'REMOTE', employmentType: 'FULL_TIME' }],
};

describe('CompanyPage', () => {
  function render(profile: CompanyProfile | HttpErrorResponse, lang: 'el' | 'en' = 'en') {
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      imports: [CompanyPage],
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: { loggedIn: () => true } },
        {
          provide: CompanyService,
          useValue: { getProfile: () => (profile instanceof HttpErrorResponse ? throwError(() => profile) : of(profile)) },
        },
      ],
    });
    TestBed.inject(I18nService).setLang(lang);
    const fixture = TestBed.createComponent(CompanyPage);
    fixture.componentRef.setInput('id', '7');
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('shows the profile in the screen language, with the open jobs and no edit button for visitors', () => {
    const page = render(PROFILE, 'el');

    expect(page.querySelector('h1')?.textContent).toContain('Orbit Labs');
    expect(page.textContent).toContain('Tools for developers');
    expect(page.textContent).toContain('11-50 εργαζόμενοι');
    expect(page.textContent).toContain('Λογισμικό & SaaS');
    expect(page.textContent).toContain('Πάτρα');
    expect(page.querySelector('a[href="/jobs/j-1"]')?.textContent).toContain('Go Developer');
    expect(page.querySelector('a[href="/companies/7/edit"]')).toBeNull();
  });

  it('offers editing to the employers of a pending company', () => {
    const page = render({ ...PROFILE, approval: 'PENDING', editable: true, openJobs: [] });

    expect(page.querySelector('a[href="/companies/7/edit"]')).toBeTruthy();
    expect(page.textContent).toContain('Waiting for approval');
    expect(page.textContent).toContain('No open jobs right now.');
  });

  it('says so when the company does not exist', () => {
    const page = render(new HttpErrorResponse({ status: 404, error: { code: 'CompanyNotFound' } }));

    expect(page.querySelector('.alert-warning')?.textContent).toContain('This company does not exist.');
  });
});
