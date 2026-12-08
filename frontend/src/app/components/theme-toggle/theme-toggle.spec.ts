import { TestBed } from '@angular/core/testing';

import { I18nService } from '../../core/i18n/i18n.service';
import { THEME_STORAGE_KEY, ThemeService } from '../../core/theme/theme.service';
import { ThemeToggle } from './theme-toggle';

describe('ThemeToggle', () => {
  function render() {
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({ imports: [ThemeToggle] });
    TestBed.inject(I18nService).setLang('en');
    const fixture = TestBed.createComponent(ThemeToggle);
    fixture.detectChanges();
    const button = (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('button')!;
    return { fixture, button, theme: TestBed.inject(ThemeService) };
  }

  beforeEach(() => localStorage.clear());

  it('shows the sun in light mode and offers dark mode', () => {
    localStorage.setItem(THEME_STORAGE_KEY, 'light');

    const { button } = render();

    expect(button.classList.contains('is-dark')).toBe(false);
    expect(button.getAttribute('aria-label')).toBe('Switch to dark mode');
  });

  it('turns into the moon and switches to dark mode when pressed, and back again', () => {
    localStorage.setItem(THEME_STORAGE_KEY, 'light');
    const { fixture, button, theme } = render();

    button.click();
    fixture.detectChanges();

    expect(theme.theme()).toBe('dark');
    expect(document.documentElement.getAttribute('data-bs-theme')).toBe('dark');
    expect(button.classList.contains('is-dark')).toBe(true);
    expect(button.getAttribute('aria-label')).toBe('Switch to light mode');

    button.click();
    fixture.detectChanges();

    expect(theme.theme()).toBe('light');
    expect(button.classList.contains('is-dark')).toBe(false);
  });
});
