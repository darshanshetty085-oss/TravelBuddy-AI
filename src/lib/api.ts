/**
 * Single place that knows where the API lives.
 *
 * By default the app calls relative paths such as /api/chat, so it works
 * on any host (localhost, a tunnel or a deployed server) with no change.
 * Set VITE_API_BASE at build time only when the API runs on a different origin.
 */
export const API_BASE = String(import.meta.env.VITE_API_BASE ?? '').replace(/\/+$/, '');

export function apiUrl(path: string): string {
    return `${API_BASE}${path}`;
}

export function apiFetch(path: string, init?: RequestInit): Promise<Response> {
    return fetch(apiUrl(path), init);
}
