import { Component, OnInit, inject, signal } from '@angular/core';
import { forkJoin } from 'rxjs';

import { TranslatePipe } from '../../core/i18n/i18n.pipes';
import { Category } from '../../shared/interfaces/category';
import { Company } from '../../shared/interfaces/company';
import { LookupService } from '../../shared/services/lookup.service';
import { CompanyOrbit } from './company-orbit/company-orbit';
import { JobSearch } from './job-search/job-search';

@Component({
  selector: 'app-home',
  imports: [TranslatePipe, JobSearch, CompanyOrbit],
  templateUrl: './home.html',
})
export class Home implements OnInit {
  private readonly lookupService = inject(LookupService);

  readonly categories = signal<Category[]>([]);
  readonly companies = signal<Company[]>([]);
  readonly loading = signal(true);
  readonly backendDown = signal(false);

  ngOnInit(): void {
    forkJoin({
      categories: this.lookupService.getCategories(),
      companies: this.lookupService.getCompanies(),
    }).subscribe({
      next: ({ categories, companies }) => {
        this.categories.set(categories);
        this.companies.set(companies);
        this.loading.set(false);
      },
      error: () => {
        this.backendDown.set(true);
        this.loading.set(false);
      },
    });
  }
}
