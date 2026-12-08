import { ComponentFixture, TestBed } from '@angular/core/testing';

import { I18nService } from '../../core/i18n/i18n.service';
import { LanguageMenu } from './language-menu';

describe('LanguageMenu', () => {
  let fixture: ComponentFixture<LanguageMenu>;
  let host: HTMLElement;
  let i18n: I18nService;

  beforeEach(() => {
    localStorage.clear();
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({ imports: [LanguageMenu] });
    i18n = TestBed.inject(I18nService);
    i18n.setLang('en');
    fixture = TestBed.createComponent(LanguageMenu);
    document.body.appendChild(fixture.nativeElement);
    fixture.detectChanges();
    host = fixture.nativeElement as HTMLElement;
  });

  afterEach(() => fixture.nativeElement.remove());

  const toggle = () => host.querySelector<HTMLButtonElement>('.lang-toggle')!;
  const list = () => host.querySelector('.lang-list');
  const items = () => Array.from(host.querySelectorAll<HTMLButtonElement>('.lang-list button'));

  function click(element: HTMLElement): void {
    element.click();
    fixture.detectChanges();
  }

  it('shows the flag and code of the current language, closed', () => {
    expect(toggle().textContent).toContain('EN');
    expect(toggle().querySelector('img')?.getAttribute('src')).toBe('flags/gb.svg');
    expect(toggle().getAttribute('aria-expanded')).toBe('false');
    expect(list()).toBeNull();
  });

  it('opens a list of every language with its flag, the current one checked', () => {
    click(toggle());

    expect(toggle().getAttribute('aria-expanded')).toBe('true');
    expect(items().map((item) => item.textContent?.trim())).toEqual(['Ελληνικά', 'English']);
    expect(items().map((item) => item.querySelector('img')?.getAttribute('src'))).toEqual([
      'flags/gr.svg',
      'flags/gb.svg',
    ]);
    expect(items().map((item) => item.getAttribute('aria-checked'))).toEqual(['false', 'true']);
  });

  it('switches language on a choice and closes', () => {
    click(toggle());
    click(items()[0]);

    expect(i18n.lang()).toBe('el');
    expect(list()).toBeNull();
    expect(toggle().textContent).toContain('ΕΛ');
    expect(toggle().querySelector('img')?.getAttribute('src')).toBe('flags/gr.svg');
    expect(document.activeElement).toBe(toggle());
  });

  it('closes with Escape without changing the language', () => {
    click(toggle());

    host.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
    fixture.detectChanges();

    expect(list()).toBeNull();
    expect(i18n.lang()).toBe('en');
  });

  it('closes on a click anywhere else on the page', () => {
    click(toggle());

    document.body.click();
    fixture.detectChanges();

    expect(list()).toBeNull();
  });

  it('closes when the button is pressed again', () => {
    click(toggle());
    click(toggle());

    expect(list()).toBeNull();
  });
});
