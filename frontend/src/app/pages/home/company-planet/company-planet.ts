import { Component, computed, input, linkedSignal } from '@angular/core';

import { Company } from '../../../shared/interfaces/company';

const LOGO_SERVICE = 'https://www.google.com/s2/favicons?sz=128&domain=';
const MIN_LOGO_PX = 32;

export function hostOf(website: string): string {
  try {
    return new URL(website).hostname.replace(/^www\./, '');
  } catch {
    return website;
  }
}

function tiltOf(name: string): string {
  let hash = 0;
  for (const char of name) {
    hash = (hash * 31 + char.charCodeAt(0)) >>> 0;
  }
  return `${(hash % 41) - 20}deg`;
}

@Component({
  selector: 'app-company-planet',
  templateUrl: './company-planet.html',
  styleUrl: './company-planet.css',
  host: {
    'aria-hidden': 'true',
    '[class.xl]': "size() === 'xl'",
    '[style.--planet]': 'color()',
    '[style.--tilt]': 'tilt()',
  },
})
export class CompanyPlanet {
  readonly company = input.required<Company>();
  readonly color = input.required<string>();
  readonly size = input<'md' | 'xl'>('md');

  protected readonly tilt = computed(() => tiltOf(this.company().name));
  protected readonly initial = computed(() => this.company().name.trim().charAt(0).toLocaleUpperCase());
  protected readonly logoUrl = computed(() => {
    const website = this.company().website;
    return website ? LOGO_SERVICE + encodeURIComponent(hostOf(website)) : null;
  });

  readonly hasLogo = linkedSignal({ source: this.company, computation: () => false });

  logoLoaded(image: HTMLImageElement): void {
    this.hasLogo.set(image.naturalWidth >= MIN_LOGO_PX);
  }
}
