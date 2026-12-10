import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import { CompanyProfile, CompanyUpdate } from '../interfaces/company';

@Injectable({ providedIn: 'root' })
export class CompanyService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}/companies`;

  getProfile(id: number): Observable<CompanyProfile> {
    return this.http.get<CompanyProfile>(`${this.apiUrl}/${id}`);
  }

  update(id: number, company: CompanyUpdate): Observable<CompanyProfile> {
    return this.http.put<CompanyProfile>(`${this.apiUrl}/${id}`, company);
  }
}
