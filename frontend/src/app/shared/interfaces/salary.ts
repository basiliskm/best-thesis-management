export interface SalaryTaxBracket {
  maxAge: number | null;
  children: number;
  upTo: number | null;
  ratePct: number;
}

export interface SalaryTaxReduction {
  children: number;
  amount: number;
  phaseOutFrom: number | null;
  phaseOutPer1000: number | null;
}

export interface SalaryRateYearRequest {
  taxYear: number;
  employeePct: number;
  employerPct: number;
  contributionCeiling: number;
  sourceUrl: string | null;
  checkedOn: string | null;
  brackets: SalaryTaxBracket[];
  reductions: SalaryTaxReduction[];
}

export interface SalaryRateYear extends SalaryRateYearRequest {
  active: boolean;
}

export interface SalaryYearSummary {
  taxYear: number;
  active: boolean;
  checkedOn: string | null;
}

export type SalaryBasis = 'GROSS' | 'NET';
export type SalaryPeriod = 'MONTHLY' | 'ANNUAL';

export interface SalaryCalculationRequest {
  amount: number;
  basis: SalaryBasis;
  period: SalaryPeriod;
  payments: number;
  children: number;
  age: number;
}

export interface SalaryBracketUse {
  from: number;
  upTo: number | null;
  ratePct: number;
  taxed: number;
  tax: number;
}

export interface SalaryCalculation {
  taxYear: number;
  sourceUrl: string | null;
  checkedOn: string | null;
  employeePct: number;
  employerPct: number;
  payments: number;
  grossAnnual: number;
  grossPerPayment: number;
  employeeContributions: number;
  taxableIncome: number;
  brackets: SalaryBracketUse[];
  taxBeforeReduction: number;
  taxReduction: number;
  incomeTax: number;
  netAnnual: number;
  netPerPayment: number;
  employerContributions: number;
  employerCost: number;
}

export interface SalaryNet {
  grossAnnual: number;
  netAnnual: number;
  netPerPayment: number;
}
