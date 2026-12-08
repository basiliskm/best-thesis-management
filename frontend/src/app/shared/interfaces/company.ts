// Ίδιο σχήμα με το CompanyReadOnlyDTO του backend.
export interface Company {
  id: number;
  name: string;
  description: string | null;
  website: string | null;
}
