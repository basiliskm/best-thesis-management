import { Component, ElementRef, computed, inject, signal, viewChild, viewChildren } from '@angular/core';

import { TranslatePipe } from '../../core/i18n/i18n.pipes';
import { I18nService, Lang } from '../../core/i18n/i18n.service';

export interface LanguageOption {
  code: Lang;
  name: string;
  short: string;
  flag: string;
}

export const LANGUAGES: LanguageOption[] = [
  { code: 'el', name: 'Ελληνικά', short: 'ΕΛ', flag: 'flags/gr.svg' },
  { code: 'en', name: 'English', short: 'EN', flag: 'flags/gb.svg' },
];

@Component({
  selector: 'app-language-menu',
  imports: [TranslatePipe],
  templateUrl: './language-menu.html',
  styleUrl: './language-menu.css',
  host: {
    '(document:click)': 'onDocumentClick($event)',
    '(keydown.escape)': 'close(true)',
    '(focusout)': 'onFocusOut($event)',
  },
})
export class LanguageMenu {
  protected readonly i18n = inject(I18nService);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);

  protected readonly languages = LANGUAGES;
  protected readonly open = signal(false);
  protected readonly current = computed(
    () => LANGUAGES.find((language) => language.code === this.i18n.lang()) ?? LANGUAGES[0],
  );

  private readonly button = viewChild.required<ElementRef<HTMLButtonElement>>('button');
  private readonly items = viewChildren<ElementRef<HTMLButtonElement>>('item');

  toggle(): void {
    if (this.open()) {
      this.close(false);
    } else {
      this.show(this.currentIndex());
    }
  }

  choose(language: LanguageOption): void {
    this.i18n.setLang(language.code);
    this.close(true);
  }

  close(focusButton: boolean): void {
    if (!this.open()) {
      return;
    }
    this.open.set(false);
    if (focusButton) {
      this.button().nativeElement.focus();
    }
  }

  onButtonKey(event: KeyboardEvent): void {
    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault();
      this.show(event.key === 'ArrowDown' ? 0 : LANGUAGES.length - 1);
    }
  }

  onItemKey(event: KeyboardEvent, index: number): void {
    const last = LANGUAGES.length - 1;
    const next: Record<string, number> = {
      ArrowDown: index === last ? 0 : index + 1,
      ArrowUp: index === 0 ? last : index - 1,
      Home: 0,
      End: last,
    };
    if (event.key in next) {
      event.preventDefault();
      this.focusItem(next[event.key]);
    }
  }

  onDocumentClick(event: MouseEvent): void {
    if (this.open() && !this.host.nativeElement.contains(event.target as Node)) {
      this.close(false);
    }
  }

  onFocusOut(event: FocusEvent): void {
    const next = event.relatedTarget as Node | null;
    if (next && !this.host.nativeElement.contains(next)) {
      this.close(false);
    }
  }

  private show(focusIndex: number): void {
    this.open.set(true);
    setTimeout(() => this.focusItem(focusIndex));
  }

  private focusItem(index: number): void {
    this.items()[index]?.nativeElement.focus();
  }

  private currentIndex(): number {
    return Math.max(0, LANGUAGES.indexOf(this.current()));
  }
}
