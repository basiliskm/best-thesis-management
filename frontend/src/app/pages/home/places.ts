import { CodeListValue } from '../../shared/interfaces/code-list';

export interface Place {
  id: string;
  label: string;
  x: number | null;
  y: number | null;
}

export const REMOTE = 'remote';

const REMOTE_POSITION = { x: 32, y: 225 };

export function placesOf(cities: CodeListValue[], name: (city: CodeListValue) => string, remote: string): Place[] {
  return [
    ...cities.map((city) => ({ id: String(city.id), label: name(city), x: city.mapX, y: city.mapY })),
    { id: REMOTE, label: remote, ...REMOTE_POSITION },
  ];
}
