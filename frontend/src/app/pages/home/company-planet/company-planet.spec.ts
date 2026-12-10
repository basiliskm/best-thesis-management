import { TestBed } from '@angular/core/testing';

import { Company } from '../../../shared/interfaces/company';
import { CompanyPlanet } from './company-planet';

describe('CompanyPlanet', () => {
  function render(company: Company) {
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({ imports: [CompanyPlanet] });
    const fixture = TestBed.createComponent(CompanyPlanet);
    fixture.componentRef.setInput('company', company);
    fixture.componentRef.setInput('color', '#2c3cb4');
    fixture.detectChanges();
    return { fixture, planet: fixture.nativeElement as HTMLElement };
  }

  function loadLogo(planet: HTMLElement, width: number) {
    const image = planet.querySelector('img')!;
    Object.defineProperty(image, 'naturalWidth', { value: width });
    image.dispatchEvent(new Event('load'));
  }

  const acme: Company = { id: 1, name: 'acme', description: null, website: 'https://www.acme.example/careers', cityIds: [], logo: null };

  it('asks for the logo of the website and shows the initial until it arrives', () => {
    const { planet } = render(acme);

    expect(planet.querySelector('img')?.getAttribute('src')).toBe(
      'https://www.google.com/s2/favicons?sz=128&domain=acme.example',
    );
    expect(planet.querySelector('.initial')?.textContent).toBe('A');
    expect(planet.querySelector('.disk--logo')).toBeNull();
  });

  it('prefers the logo the company uploaded, whatever its size', () => {
    const { fixture, planet } = render({ ...acme, logo: 'a1b2c3d4-0000-4000-8000-000000000001.png' });

    expect(planet.querySelector('img')?.getAttribute('src')).toBe(
      'http://localhost:8080/api/images/a1b2c3d4-0000-4000-8000-000000000001.png',
    );
    loadLogo(planet, 16);
    fixture.detectChanges();
    expect(planet.querySelector('.disk--logo')).toBeTruthy();
  });

  it('shows the logo once a large enough one has loaded', () => {
    const { fixture, planet } = render(acme);

    loadLogo(planet, 128);
    fixture.detectChanges();

    expect(planet.querySelector('.disk--logo')).toBeTruthy();
  });

  it('keeps the initial when the service only has its small default icon, or nothing', () => {
    const { fixture, planet } = render(acme);

    loadLogo(planet, 16);
    fixture.detectChanges();
    expect(planet.querySelector('.disk--logo')).toBeNull();

    planet.querySelector('img')!.dispatchEvent(new Event('error'));
    fixture.detectChanges();
    expect(planet.querySelector('.disk--logo')).toBeNull();
  });

  it('asks for nothing when the company has no website', () => {
    const { planet } = render({ ...acme, website: null });

    expect(planet.querySelector('img')).toBeNull();
    expect(planet.getAttribute('aria-hidden')).toBe('true');
  });
});
