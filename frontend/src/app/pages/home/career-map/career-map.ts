import { Component, input, output } from '@angular/core';

import { TranslatePipe } from '../../../core/i18n/i18n.pipes';
import { PlaceId } from '../places';

interface Point {
  id: PlaceId;
  x: number;
  y: number;
}

interface Star {
  x: number;
  y: number;
  r: number;
  opacity: number;
}

const POINTS: readonly Point[] = [
  { id: 'thessaloniki', x: 233, y: 76 },
  { id: 'patras', x: 150, y: 252 },
  { id: 'athens', x: 272, y: 272 },
  { id: 'remote', x: 48, y: 187 },
];

function starfield(count: number, seed: number): Star[] {
  let state = seed;
  const next = () => {
    state = (state * 1103515245 + 12345) % 2147483648;
    return state / 2147483648;
  };
  return Array.from({ length: count }, () => ({
    x: Math.round(6 + next() * 388),
    y: Math.round(6 + next() * 328),
    r: Math.round((0.5 + next() * 1.1) * 10) / 10,
    opacity: Math.round((0.25 + next() * 0.65) * 100) / 100,
  }));
}

@Component({
  selector: 'app-career-map',
  imports: [TranslatePipe],
  templateUrl: './career-map.html',
  styleUrl: './career-map.css',
})
export class CareerMap {
  readonly selected = input<PlaceId | ''>('');
  readonly picked = output<PlaceId>();

  protected readonly points = POINTS;
  protected readonly stars = starfield(48, 4417);
  protected readonly lines = POINTS.filter((p) => p.id !== 'remote')
    .map((p) => `${p.x},${p.y}`)
    .concat(`${POINTS[0].x},${POINTS[0].y}`)
    .join(' ');
}
