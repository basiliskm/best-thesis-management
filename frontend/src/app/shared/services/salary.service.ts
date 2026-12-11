import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, of } from 'rxjs';

import { environment } from '../../../environments/environment';
import {
  SalaryCalculation,
  SalaryCalculationRequest,
  SalaryNet,
  SalaryRateYear,
  SalaryRateYearRequest,
  SalaryYearSummary,
} from '../interfaces/salary';

@Injectable({ providedIn: 'root' })
export class SalaryService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}/salary`;

  getRates(): Observable<SalaryRateYear> {
    return this.http.get<SalaryRateYear>(`${this.apiUrl}/rates`);
  }

  calculate(request: SalaryCalculationRequest): Observable<SalaryCalculation> {
    const params = new HttpParams({ fromObject: { ...request } });
    return this.http.get<SalaryCalculation>(`${this.apiUrl}/calculate`, { params });
  }

  // Το «≈ καθαρά» των αγγελιών: μία κλήση για όλους τους μισθούς της σελίδας.
  estimateNet(grossAnnual: (number | null | undefined)[]): Observable<SalaryNet[]> {
    const gross = [...new Set(grossAnnual.filter((value): value is number => value != null && value > 0))];
    if (!gross.length) {
      return of([]);
    }
    const params = new HttpParams({ fromObject: { gross: gross.map(String) } });
    return this.http.get<SalaryNet[]>(`${this.apiUrl}/net`, { params });
  }

  // ο admin

  getYears(): Observable<SalaryYearSummary[]> {
    return this.http.get<SalaryYearSummary[]>(`${this.apiUrl}/years`);
  }

  getYear(taxYear: number): Observable<SalaryRateYear> {
    return this.http.get<SalaryRateYear>(`${this.apiUrl}/years/${taxYear}`);
  }

  createYear(year: SalaryRateYearRequest): Observable<SalaryRateYear> {
    return this.http.post<SalaryRateYear>(`${this.apiUrl}/years`, year);
  }

  updateYear(year: SalaryRateYearRequest): Observable<SalaryRateYear> {
    return this.http.put<SalaryRateYear>(`${this.apiUrl}/years/${year.taxYear}`, year);
  }

  setActive(taxYear: number, active: boolean): Observable<SalaryRateYear> {
    const url = `${this.apiUrl}/years/${taxYear}/active`;
    return active ? this.http.put<SalaryRateYear>(url, null) : this.http.delete<SalaryRateYear>(url);
  }
}
