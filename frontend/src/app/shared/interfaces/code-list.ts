export interface CodeListValue {
  id: number;
  ucode: string;
  description: string;
  descriptionEl: string | null;
  icon: string | null;
  mapX: number | null;
  mapY: number | null;
}

export type CodeListCode = 'EMPLOYMENT_STATUS' | 'JOB_CATEGORY' | 'CITY' | 'COMPANY_SIZE' | 'SECTOR';

export const LISTS_WITH_ICON: readonly string[] = ['JOB_CATEGORY'];
export const LISTS_ON_THE_MAP: readonly string[] = ['CITY'];

export interface CodeList {
  code: string;
  description: string;
  editable: boolean;
  values: number;
}

export interface CodeListValueAdmin extends CodeListValue {
  displayOrder: number;
  active: boolean;
  uses: number;
}

export interface CodeListValueRequest {
  description: string;
  descriptionEl: string | null;
  icon: string | null;
  mapX: number | null;
  mapY: number | null;
}
