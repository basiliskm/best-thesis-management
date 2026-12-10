import { environment } from '../../environments/environment';

export const IMAGE_TYPES = ['image/png', 'image/jpeg', 'image/webp'];
export const MAX_IMAGE_BYTES = 2 * 1024 * 1024;

// Το backend δίνει μόνο το όνομα του αρχείου (avatar, logo).
export function imageUrl(name: string | null | undefined): string | null {
  return name ? `${environment.apiUrl}/images/${name}` : null;
}
