// Ίδιο σχήμα με το CategoryReadOnlyDTO του backend.
export interface Category {
  id: number;
  ucode: string;
  name: string;
  nameEl: string | null;
  icon: string | null;
}
