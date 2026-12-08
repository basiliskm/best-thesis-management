import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { App } from './app';
import { I18nService } from './core/i18n/i18n.service';

describe('App', () => {
  beforeEach(() => {
    localStorage.clear();
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), provideHttpClient()],
    });
  });

  function render(): HTMLElement {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('shows the HireFlow brand in the navbar', () => {
    expect(render().querySelector('.navbar-brand')?.textContent).toContain('HireFlow');
  });

  it('offers login to a visitor and switches language from the navbar', () => {
    TestBed.inject(I18nService).setLang('en');
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    const page = fixture.nativeElement as HTMLElement;
    expect(page.querySelector('nav')?.textContent).toContain('Log in');

    page.querySelector<HTMLButtonElement>('.lang-toggle')?.click();
    fixture.detectChanges();
    const greek = Array.from(page.querySelectorAll<HTMLButtonElement>('.lang-list button')).find(
      (button) => button.textContent?.trim() === 'Ελληνικά',
    );
    greek?.click();
    fixture.detectChanges();
    expect(page.querySelector('nav')?.textContent).toContain('Σύνδεση');
  });
});
