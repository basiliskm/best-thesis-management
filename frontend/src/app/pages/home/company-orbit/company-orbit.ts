import { Component, ElementRef, OnDestroy, computed, input, signal, viewChild } from '@angular/core';
import { RouterLink } from '@angular/router';

import { TranslatePipe } from '../../../core/i18n/i18n.pipes';
import { Company } from '../../../shared/interfaces/company';
import { CompanyPlanet, hostOf } from '../company-planet/company-planet';

const PLANET_COLORS = ['#2c3cb4', '#be185d', '#0f766e', '#c2410c', '#7c3aed', '#047857', '#0e7490', '#a21caf'];

const HOVER_DELAY_MS = 220;

function media(query: string): boolean {
  return typeof window.matchMedia === 'function' && window.matchMedia(query).matches;
}

@Component({
  selector: 'app-company-orbit',
  imports: [RouterLink, TranslatePipe, CompanyPlanet],
  templateUrl: './company-orbit.html',
  styleUrl: './company-orbit.css',
})
export class CompanyOrbit implements OnDestroy {
  readonly companies = input<Company[]>([]);
  readonly placeLabel = input('');

  private readonly colors = computed(
    () => new Map(this.companies().map((company, index) => [company.id, PLANET_COLORS[index % PLANET_COLORS.length]])),
  );

  private readonly chosenId = signal<number | null>(null);
  private readonly spotlight = viewChild<ElementRef<HTMLElement>>('spotlight');
  private hoverTimer: ReturnType<typeof setTimeout> | undefined;

  readonly focused = computed(() => {
    const companies = this.companies();
    return companies.find((company) => company.id === this.chosenId()) ?? companies[0] ?? null;
  });

  protected readonly host = hostOf;

  show(company: Company): void {
    this.cancelHover();
    this.chosenId.set(company.id);
  }

  hover(company: Company): void {
    this.cancelHover();
    this.hoverTimer = setTimeout(() => this.chosenId.set(company.id), HOVER_DELAY_MS);
  }

  cancelHover(): void {
    clearTimeout(this.hoverTimer);
  }

  choose(company: Company): void {
    this.show(company);
    const element = this.spotlight()?.nativeElement;
    if (element && media('(max-width: 991.98px)')) {
      const smooth = !media('(prefers-reduced-motion: reduce)');
      element.scrollIntoView({ behavior: smooth ? 'smooth' : 'auto', block: 'nearest' });
    }
  }

  color(company: Company): string {
    return this.colors().get(company.id) ?? PLANET_COLORS[0];
  }

  ngOnDestroy(): void {
    this.cancelHover();
  }
}
