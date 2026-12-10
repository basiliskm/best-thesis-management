import { TestBed } from '@angular/core/testing';

import { I18nService } from '../../../core/i18n/i18n.service';
import { CATEGORY_ICONS } from '../../../shared/category-icons';
import { CategoryPicker } from './category-picker';

describe('CategoryPicker', () => {
  function render(lang: 'en' | 'el' = 'en') {
    localStorage.clear();
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({ imports: [CategoryPicker] });
    TestBed.inject(I18nService).setLang(lang);
    const fixture = TestBed.createComponent(CategoryPicker);
    fixture.componentRef.setInput('categories', [
      { id: 1, ucode: 'CAT_BACKEND', name: 'Backend', nameEl: null, icon: 'server' },
      { id: 2, ucode: 'CAT_FRONTEND', name: 'Frontend', nameEl: null, icon: 'browser' },
      { id: 3, ucode: 'CAT_MOBILE', name: 'Mobile', nameEl: 'Εφαρμογές κινητών', icon: 'phone' },
    ]);
    fixture.detectChanges();
    const page = fixture.nativeElement as HTMLElement;
    const card = (name: string) =>
      [...page.querySelectorAll<HTMLButtonElement>('.cat')].find((b) => b.textContent?.includes(name))!;
    return { fixture, page, card };
  }

  it('lets you pick several categories, and a second press takes one back', () => {
    const { fixture, card } = render();

    card('Mobile').click();
    card('Backend').click();
    card('Frontend').click();
    card('Mobile').click();
    fixture.detectChanges();

    expect(fixture.componentInstance.selected()).toEqual([1, 2]);
    expect(card('Backend').getAttribute('aria-pressed')).toBe('true');
    expect(card('Mobile').getAttribute('aria-pressed')).toBe('false');
  });

  it('tells a screen reader what is picked', () => {
    const { fixture, page, card } = render();

    card('Frontend').click();
    card('Backend').click();
    fixture.detectChanges();

    expect(page.querySelector('[aria-live]')?.textContent?.trim()).toBe('2 categories: Backend · Frontend');
  });

  it('draws the icon the admin picked, and the star when there is none', () => {
    const { fixture, card } = render();
    const iconOf = (name: string) => card(name).querySelector('.cat-icon path')?.getAttribute('d');

    fixture.componentRef.setInput('categories', [
      { id: 1, ucode: 'CAT_BACKEND', name: 'Back-end', nameEl: null, icon: 'gamepad' },
      { id: 2, ucode: 'CAT_ROBOTICS', name: 'Robotics', nameEl: null, icon: null },
    ]);
    fixture.detectChanges();

    expect(iconOf('Back-end')).toBe(CATEGORY_ICONS.gamepad);
    expect(iconOf('Robotics')).toBe(CATEGORY_ICONS.star);
  });

  it('names a category in the language of the screen, in English when it has no Greek name', () => {
    const { page } = render('el');
    const names = [...page.querySelectorAll('.cat-name')].map((name) => name.textContent?.trim());

    expect(names).toEqual(['Backend', 'Frontend', 'Εφαρμογές κινητών']);
  });
});
