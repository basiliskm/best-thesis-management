const ICONS: Readonly<Record<string, string>> = {
  Backend: 'M4 4h16v6H4ZM4 14h16v6H4ZM8 7h.01M8 17h.01',
  Frontend: 'M3 4h18v16H3ZM3 9h18M10 12.5 8 14.5l2 2M14 12.5l2 2-2 2',
  'Full Stack': 'm12 3 9 5-9 5-9-5ZM3 12.5l9 5 9-5M3 16.5l9 5 9-5',
  Mobile: 'M7 2.5h10v19H7ZM11 18h2',
  'Data & AI': 'M5 20v-6M10 20V9M15 20v-9M20 20V4',
  'DevOps & Cloud': 'M7 18a4.5 4.5 0 0 1-.5-9 6 6 0 0 1 11.5 1.5A3.75 3.75 0 0 1 17.5 18Z',
  'QA & Testing': 'M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18ZM8 12l3 3 5-6',
  'UI/UX Design': 'M4 20h4L18.5 9.5l-4-4L4 16ZM13 7l4 4',
  Cybersecurity: 'M12 3 5 6v5c0 4.5 3 8 7 10 4-2 7-5.5 7-10V6ZM9.5 12.5h5v4h-5ZM10.5 12.5V11a1.5 1.5 0 0 1 3 0v1.5',
  'Project Management': 'M4 3.5h16v17H4ZM8 8h8M8 12h8M8 16h5',
  'IT Support': 'M4 15v-3a8 8 0 0 1 16 0v3M3 15h4v5H3ZM17 15h4v5h-4Z',
};

const STAR = 'm12 3 2.6 5.4 5.9.8-4.3 4.1 1 5.9L12 16.4 6.8 19.2l1-5.9L3.5 9.2l5.9-.8Z';

export function categoryIcon(name: string): string {
  return ICONS[name] ?? STAR;
}
