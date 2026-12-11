import { parseDate, showDate } from './date-input';

describe('date input', () => {
  it('reads day / month / year, with / . or -', () => {
    expect(parseDate('01/05/1990')).toBe('1990-05-01');
    expect(parseDate('1/5/1990')).toBe('1990-05-01');
    expect(parseDate(' 31.12.2026 ')).toBe('2026-12-31');
    expect(parseDate('29-02-2024')).toBe('2024-02-29');
  });

  it('refuses what is not a real date', () => {
    for (const text of ['', '1990-05-01', '05/1990', '31/04/2026', '29/02/2025', '00/01/2026', '12/13/2026']) {
      expect(parseDate(text)).toBeNull();
    }
  });

  it('shows a stored date as day / month / year', () => {
    expect(showDate('1990-05-01')).toBe('01/05/1990');
    expect(showDate('2026-12-11T10:00:00Z')).toBe('11/12/2026');
    expect(showDate(null)).toBe('');
  });
});
