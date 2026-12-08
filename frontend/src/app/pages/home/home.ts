import { Component, OnInit, inject, signal } from '@angular/core';
import { forkJoin } from 'rxjs';

import { Category } from '../../shared/interfaces/category';
import { Company } from '../../shared/interfaces/company';
import { LookupService } from '../../shared/services/lookup.service';

@Component({
  selector: 'app-home',
  templateUrl: './home.html',
  styleUrl: './home.css',
})
export class Home implements OnInit {
  private readonly lookupService = inject(LookupService);

  readonly categories = signal<Category[]>([]);
  readonly companies = signal<Company[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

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
        this.error.set('The backend is not reachable. Is it running on port 8080?');
        this.loading.set(false);
      },
    });
  }
}
