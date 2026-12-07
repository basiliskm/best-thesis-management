import { Component, OnInit, inject, signal } from '@angular/core';

import { Department } from '../../shared/interfaces/department';
import { LookupService } from '../../shared/services/lookup.service';

@Component({
  selector: 'app-home',
  templateUrl: './home.html',
  styleUrl: './home.css',
})
export class Home implements OnInit {
  private readonly lookupService = inject(LookupService);

  readonly departments = signal<Department[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.lookupService.getDepartments().subscribe({
      next: (departments) => {
        this.departments.set(departments);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('The backend is not reachable. Is it running on port 8080?');
        this.loading.set(false);
      },
    });
  }
}
