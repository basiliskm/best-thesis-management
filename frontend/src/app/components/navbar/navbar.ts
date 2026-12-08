import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';

import { AuthService } from '../../core/auth/auth.service';
import { TranslatePipe } from '../../core/i18n/i18n.pipes';
import { I18nService, Lang } from '../../core/i18n/i18n.service';

@Component({
  selector: 'app-navbar',
  imports: [RouterLink, RouterLinkActive, TranslatePipe],
  templateUrl: './navbar.html',
  styleUrl: './navbar.css',
})
export class Navbar {
  protected readonly auth = inject(AuthService);
  protected readonly i18n = inject(I18nService);
  private readonly router = inject(Router);

  protected readonly languages: { code: Lang; label: string }[] = [
    { code: 'el', label: 'ΕΛ' },
    { code: 'en', label: 'EN' },
  ];

  logout(): void {
    this.auth.logout();
    void this.router.navigate(['/']);
  }
}
