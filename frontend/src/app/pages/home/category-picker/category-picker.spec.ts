import { TestBed } from '@angular/core/testing';

import { I18nService } from '../../../core/i18n/i18n.service';
import { CategoryPicker } from './category-picker';

describe('CategoryPicker', () => {
  function render() {
    localStorage.clear();
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({ imports: [CategoryPicker] });
    TestBed.inject(I18nService).setLang('en');
    const fixture = TestBed.createComponent(CategoryPicker);
    fixture.componentRef.setInput('categories', [
      { id: 1, name: 'Backend' },
      { id: 2, name: 'Frontend' },
      { id: 3, name: 'Mobile' },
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
});
