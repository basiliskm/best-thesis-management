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

  uploadLogo(id: number, file: File): Observable<CompanyProfile> {
    const body = new FormData();
    body.append('file', file);
    return this.http.put<CompanyProfile>(`${this.apiUrl}/${id}/logo`, body);
  }

  removeLogo(id: number): Observable<CompanyProfile> {
    return this.http.delete<CompanyProfile>(`${this.apiUrl}/${id}/logo`);
  }

  update(id: number, company: CompanyUpdate): Observable<CompanyProfile> {
    return this.http.put<CompanyProfile>(`${this.apiUrl}/${id}`, company);
  }
}
