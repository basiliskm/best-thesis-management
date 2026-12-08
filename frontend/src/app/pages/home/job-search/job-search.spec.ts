import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { I18nService } from '../../../core/i18n/i18n.service';
import { Category } from '../../../shared/interfaces/category';
import { JobSearch } from './job-search';

describe('JobSearch', () => {
  function render(categories: Category[] = [{ id: 7, name: 'Backend' }]) {
    localStorage.clear();
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      imports: [JobSearch],
      providers: [provideRouter([]), provideHttpClient()],
    });
    TestBed.inject(I18nService).setLang('en');
    const fixture = TestBed.createComponent(JobSearch);
    fixture.componentRef.setInput('categories', categories);
    fixture.detectChanges();
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    return { fixture, page: fixture.nativeElement as HTMLElement, navigate };
  }

  function chip(page: HTMLElement, text: string): HTMLButtonElement {
    return [...page.querySelectorAll<HTMLButtonElement>('.chip')].find((b) => b.textContent?.includes(text))!;
  }

  it('opens the job list with the text and the city', () => {
    const { fixture, page, navigate } = render();
    fixture.componentInstance.form.setValue({ q: '  java ', where: 'thessaloniki' });

    page.querySelector('form')!.dispatchEvent(new Event('submit'));

    expect(navigate).toHaveBeenCalledWith(['/jobs'], {
      queryParams: { q: 'java', categoryId: null, location: 'Thessaloniki', workMode: null },
    });
  });

  it('puts the categories picked on the cards into the one search, together with the text and the city', () => {
    const { fixture, page, navigate } = render([
      { id: 7, name: 'Backend' },
      { id: 9, name: 'Frontend' },
      { id: 4, name: 'Mobile' },
    ]);
    fixture.componentInstance.form.setValue({ q: 'java', where: 'thessaloniki' });
    const cards = page.querySelectorAll<HTMLButtonElement>('.cat');

    cards[2].click();
    cards[0].click();
    fixture.detectChanges();
    expect([...page.querySelectorAll('.search .token')].map((token) => token.textContent?.trim())).toEqual([
      'Mobile',
      'Backend',
    ]);

    page.querySelector('form')!.dispatchEvent(new Event('submit'));

    expect(navigate).toHaveBeenCalledWith(['/jobs'], {
      queryParams: { q: 'java', categoryId: [4, 7], location: 'Thessaloniki', workMode: null },
    });
  });

  it('takes a category out of the search from its tag, and its card follows', () => {
    const { fixture, page } = render();
    const card = page.querySelector<HTMLButtonElement>('.cat')!;
    card.click();
    fixture.detectChanges();

    const token = page.querySelector<HTMLButtonElement>('.token')!;
    expect(token.getAttribute('aria-label')).toBe('Remove Backend from the search');
    token.click();
    fixture.detectChanges();

    expect(page.querySelector('.token')).toBeNull();
    expect(card.getAttribute('aria-pressed')).toBe('false');
  });

  it('sends remote as a work mode, not as a city', () => {
    const { fixture, page, navigate } = render();
    chip(page, 'Remote').click();
    fixture.detectChanges();

    page.querySelector('form')!.dispatchEvent(new Event('submit'));

    expect(navigate).toHaveBeenCalledWith(['/jobs'], {
      queryParams: { q: null, categoryId: null, location: null, workMode: 'REMOTE' },
    });
  });

  it('keeps the chips, the select and the button label in step, and a second press clears the city', () => {
    const { fixture, page } = render();
    const athens = chip(page, 'Athens');

    athens.click();
    fixture.detectChanges();
    expect(athens.getAttribute('aria-pressed')).toBe('true');
    expect(fixture.componentInstance.form.controls.where.value).toBe('athens');
    expect(page.querySelector('button[type="submit"]')?.textContent).toContain('Jobs in Athens');

    athens.click();
    fixture.detectChanges();
    expect(athens.getAttribute('aria-pressed')).toBe('false');
    expect(page.querySelector('button[type="submit"]')?.textContent).toContain('Search jobs');
  });

  it('lets a star on the career map choose the city', () => {
    const { fixture, page } = render();
    const patras = [...page.querySelectorAll<HTMLButtonElement>('app-career-map .point')].find((b) =>
      b.textContent?.includes('Patras'),
    )!;

    patras.click();
    fixture.detectChanges();

    expect(fixture.componentInstance.form.controls.where.value).toBe('patras');
    expect(patras.getAttribute('aria-pressed')).toBe('true');
    expect(chip(page, 'Patras').getAttribute('aria-pressed')).toBe('true');
  });
});
