export function fakeToken(secondsFromNow: number): string {
  const encode = (value: object) =>
    btoa(JSON.stringify(value)).replace(/=+$/, '').replace(/\+/g, '-').replace(/\//g, '_');
  const exp = Math.floor(Date.now() / 1000) + secondsFromNow;
  // Ίδια claims με το JwtService του backend: sub = uuid, userId, roles.
  const payload = { sub: 'u-1', userId: 1, roles: ['ROLE_CANDIDATE'], iss: 'galaxis', exp };
  return `${encode({ alg: 'HS256', typ: 'JWT' })}.${encode(payload)}.signature`;
}
