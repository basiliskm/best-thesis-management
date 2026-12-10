export const CATEGORY_ICONS = {
  server: 'M4 4h16v6H4ZM4 14h16v6H4ZM8 7h.01M8 17h.01',
  browser: 'M3 4h18v16H3ZM3 9h18M10 12.5 8 14.5l2 2M14 12.5l2 2-2 2',
  layers: 'm12 3 9 5-9 5-9-5ZM3 12.5l9 5 9-5M3 16.5l9 5 9-5',
  phone: 'M7 2.5h10v19H7ZM11 18h2',
  chart: 'M5 20v-6M10 20V9M15 20v-9M20 20V4',
  cloud: 'M7 18a4.5 4.5 0 0 1-.5-9 6 6 0 0 1 11.5 1.5A3.75 3.75 0 0 1 17.5 18Z',
  check: 'M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18ZM8 12l3 3 5-6',
  pen: 'M4 20h4L18.5 9.5l-4-4L4 16ZM13 7l4 4',
  shield: 'M12 3 5 6v5c0 4.5 3 8 7 10 4-2 7-5.5 7-10V6ZM9.5 12.5h5v4h-5ZM10.5 12.5V11a1.5 1.5 0 0 1 3 0v1.5',
  clipboard: 'M4 3.5h16v17H4ZM8 8h8M8 12h8M8 16h5',
  headset: 'M4 15v-3a8 8 0 0 1 16 0v3M3 15h4v5H3ZM17 15h4v5h-4Z',
  code: 'm8 7-5 5 5 5M16 7l5 5-5 5M14 4l-4 16',
  terminal: 'M3 4h18v16H3ZM7 9l3 3-3 3M12 15h5',
  database: 'M4 6c0-1.7 3.6-3 8-3s8 1.3 8 3-3.6 3-8 3-8-1.3-8-3ZM4 6v12c0 1.7 3.6 3 8 3s8-1.3 8-3V6M4 12c0 1.7 3.6 3 8 3s8-1.3 8-3',
  robot: 'M5 8h14v11H5ZM12 4v4M9 13h.01M15 13h.01M9.5 16.5h5M2.5 12v3M21.5 12v3',
  chip: 'M7 7h10v10H7ZM10 10h4v4h-4ZM9 3v4M15 3v4M9 17v4M15 17v4M3 9h4M3 15h4M17 9h4M17 15h4',
  gamepad: 'M6 8h12a4 4 0 0 1 4 4v1a3 3 0 0 1-5.2 2L15 13H9l-1.8 2A3 3 0 0 1 2 13v-1a4 4 0 0 1 4-4ZM7 10.5v3M5.5 12h3M16 11h.01M18 13h.01',
  blocks: 'M3 3h7v7H3ZM14 14h7v7h-7ZM10 6.5h4v7.5',
  globe: 'M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18ZM3 12h18M12 3c2.5 2.5 3.5 5.5 3.5 9s-1 6.5-3.5 9c-2.5-2.5-3.5-5.5-3.5-9s1-6.5 3.5-9Z',
  gear: 'M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6ZM12 2v3M12 19v3M2 12h3M19 12h3M4.9 4.9 7 7M17 17l2.1 2.1M4.9 19.1 7 17M17 7l2.1-2.1',
  branch: 'M6 3v12M6 21a2.5 2.5 0 1 0 0-5 2.5 2.5 0 0 0 0 5ZM18 9a2.5 2.5 0 1 0 0-5 2.5 2.5 0 0 0 0 5ZM18 9c0 5-6 4-12 8',
  star: 'm12 3 2.6 5.4 5.9.8-4.3 4.1 1 5.9L12 16.4 6.8 19.2l1-5.9L3.5 9.2l5.9-.8Z',
} as const;

export type CategoryIconKey = keyof typeof CATEGORY_ICONS;

export const CATEGORY_ICON_KEYS = Object.keys(CATEGORY_ICONS) as CategoryIconKey[];

export function categoryIcon(key: string | null | undefined): string {
  return (key && (CATEGORY_ICONS as Record<string, string>)[key]) || CATEGORY_ICONS.star;
}
