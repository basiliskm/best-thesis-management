import { Component, computed, input, output } from '@angular/core';

import { TranslatePipe } from '../../../core/i18n/i18n.pipes';
import { GREECE_OUTLINE } from '../../../shared/greece-map';
import { Place, REMOTE } from '../places';

interface Point extends Place {
  x: number;
  y: number;
  flip: boolean;
}

const LABEL_WIDTH = 75;
const LABEL_HEIGHT = 16;

interface Star {
  x: number;
  y: number;
  r: number;
  opacity: number;
}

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

function constellation(points: Point[]): [Point, Point][] {
  if (points.length < 2) {
    return [];
  }
  const joined = [points[0]];
  const rest = points.slice(1);
  const lines: [Point, Point][] = [];
  while (rest.length) {
    let best: [number, Point, number] = [Infinity, joined[0], 0];
    rest.forEach((point, index) => {
      for (const other of joined) {
        const distance = (point.x - other.x) ** 2 + (point.y - other.y) ** 2;
        if (distance < best[0]) {
          best = [distance, other, index];
        }
      }
    });
    const [point] = rest.splice(best[2], 1);
    lines.push([best[1], point]);
    joined.push(point);
  }
  return lines;
}

@Component({
  selector: 'app-career-map',
  imports: [TranslatePipe],
  templateUrl: './career-map.html',
  styleUrl: './career-map.css',
})
export class CareerMap {
  readonly places = input<Place[]>([]);
  readonly selected = input('');
  readonly picked = output<string>();

  protected readonly remote = REMOTE;
  protected readonly stars = starfield(48, 4417);
  protected readonly greece = GREECE_OUTLINE;
  protected readonly points = computed<Point[]>(() => {
    const placed = this.places().filter(
      (place): place is Place & { x: number; y: number } => typeof place.x === 'number' && typeof place.y === 'number',
    );
    return placed.map((place) => ({
      ...place,
      flip:
        place.x > 400 - LABEL_WIDTH ||
        placed.some(
          (other) =>
            other !== place &&
            other.x > place.x &&
            other.x - place.x < LABEL_WIDTH &&
            Math.abs(other.y - place.y) < LABEL_HEIGHT,
        ),
    }));
  });
  protected readonly lines = computed(() => constellation(this.points().filter((point) => point.id !== REMOTE)));
}
