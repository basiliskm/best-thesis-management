import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';

import { AuthService } from '../../core/auth/auth.service';
import { I18nService } from '../../core/i18n/i18n.service';
import { CodeListValue } from '../../shared/interfaces/code-list';
import { CompanyProfile } from '../../shared/interfaces/company';
import { CompanyService } from '../../shared/services/company.service';
import { LookupService } from '../../shared/services/lookup.service';
import { CompanyFormPage } from './company-form';

const value = (id: number, ucode: string, description: string): CodeListValue => ({
  id, ucode, description, descriptionEl: null, icon: null, mapX: null, mapY: null, groupId: null,
});
const CITIES = [value(31, 'CITY_ATHENS', 'Athens'), value(32, 'CITY_PATRAS', 'Patras')];
const SIZES = [value(41, 'SIZE_11_50', '11-50 employees')];
const SECTORS = [value(51, 'SEC_SOFTWARE', 'Software'), value(52, 'SEC_GAMING', 'Gaming')];
const OLD_SECTOR = value(59, 'SEC_OLD', 'Old sector');

const PROFILE: CompanyProfile = {
  id: 7, name: 'Orbit Labs', description: null, mission: null, website: null, email: null, phone: null, address: null,
  vatNumber: '094014201', city: CITIES[0], size: null, sectors: [OLD_SECTOR], offices: [],
  editable: true, manageRecruiters: true, openJobs: [], logo: null, technologies: [],
};

describe('CompanyFormPage', () => {
  function render(
    options: {
      admin?: boolean;
      profile?: typeof PROFILE;
      update?: () => ReturnType<CompanyService['update']>;
      uploadLogo?: () => ReturnType<CompanyService['uploadLogo']>;
    } = {},
  ) {
    TestBed.resetTestingModule();
    const update = vi.fn(options.update ?? (() => of(PROFILE)));
    TestBed.configureTestingModule({
      imports: [CompanyFormPage],
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: { hasRole: (role: string) => role === 'ADMIN' && !!options.admin } },
        {
          provide: CompanyService,
          useValue: {
            getProfile: () => of(options.profile ?? PROFILE),
            update,
            uploadLogo: vi.fn(options.uploadLogo ?? (() => of({ ...PROFILE, logo: 'new.png' }))),
            removeLogo: vi.fn(() => of({ ...PROFILE, logo: null })),
          },
        },
        {
          provide: LookupService,
          useValue: { getCodeList: (code: string) => of(code === 'CITY' ? CITIES : code === 'SECTOR' ? SECTORS : SIZES) },
        },
      ],
    });
    TestBed.inject(I18nService).setLang('en');
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    const fixture = TestBed.createComponent(CompanyFormPage);
    fixture.componentRef.setInput('id', '7');
    fixture.detectChanges();
    return { fixture, page: fixture.componentInstance, element: fixture.nativeElement as HTMLElement, update, navigate };
  }

  it('keeps an inactive sector the company already has, and locks the tax number for employers', () => {
    const { page, element } = render();

    expect(page.sectorOptions().map((option) => option.label)).toEqual(['Software', 'Gaming', 'Old sector']);
    expect(page.form.controls.vatNumber.disabled).toBe(true);
    expect(element.querySelector('#vatNumber')?.getAttribute('title')).toContain('Only an administrator');
  });

  it('uploads a logo at once and shows it, and turns a refused image into a message', () => {
    const { fixture, page, element } = render();
    const image = new File([new Uint8Array([0x89, 0x50])], 'logo.png', { type: 'image/png' });

    page.uploadLogo(image);
    fixture.detectChanges();
    expect(page.company()?.logo).toBe('new.png');
    expect(element.querySelector('app-image-upload img')?.getAttribute('src')).toContain('/images/new.png');

    page.removeLogo();
    fixture.detectChanges();
    expect(element.querySelector('app-image-upload img')).toBeNull();

    const refused = render({
      uploadLogo: () =>
        throwError(() => new HttpErrorResponse({ status: 400, error: { code: 'LogoInvalidArgument', description: 'x' } })),
    });
    refused.page.uploadLogo(image);
    refused.fixture.detectChanges();
    expect(refused.element.querySelector('app-image-upload [role="alert"]')?.textContent).toContain('PNG, JPG or WebP');
  });

  it('sends someone who cannot edit the company to its page, without the form', () => {
    const { element, navigate } = render({ profile: { ...PROFILE, editable: false } });

    expect(navigate).toHaveBeenCalledWith(['/companies', 7], { replaceUrl: true });
    expect(element.querySelector('form')).toBeNull();
  });

  it('lets the admin change the tax number', () => {
    const { page } = render({ admin: true });
    expect(page.form.controls.vatNumber.enabled).toBe(true);
  });

  it('saves the profile with empty texts as null and returns to the company page', () => {
    const { page, update, navigate } = render();
    page.form.patchValue({ mission: '  Tools  ', sizeId: 41, sectorIds: [51, 59], officeCityIds: [32], phone: '' });
    page.save();

    expect(update).toHaveBeenCalledWith(7, expect.objectContaining({
      name: 'Orbit Labs', vatNumber: '094014201', mission: 'Tools', phone: null, sizeId: 41, sectorIds: [51, 59],
      officeCityIds: [32], cityId: 31,
    }));
    expect(navigate).toHaveBeenCalledWith(['/companies', 7]);
  });

  it('shows the server error and marks the field', () => {
    const { fixture, page, element } = render({
      update: () => throwError(() => new HttpErrorResponse({ status: 409, error: { code: 'CompanyAlreadyExists' } })),
    });
    page.form.controls.website.setValue('ftp://x');
    page.save();
    expect(page.form.controls.website.invalid).toBe(true);

    page.form.controls.website.setValue('');
    page.save();
    fixture.detectChanges();
    expect(element.querySelector('.alert-danger')?.textContent).toContain('already exists');
  });
});
