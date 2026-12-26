/**
 * Helpers for the saved login session (localStorage key `tb_auth`).
 * The login page (public/login.html) writes this object after a valid login.
 */
export interface StoredAuthUser {
    userId: number;
    name: string;
    email: string;
    role?: string;
}

export interface StoredAuth {
    token: string;
    user: StoredAuthUser;
}

export function readStoredAuth(): StoredAuth | null {
    try {
        const raw = localStorage.getItem('tb_auth');
        if (!raw) return null;
        const parsed = JSON.parse(raw) as Partial<StoredAuth> | null;
        if (!parsed || typeof parsed.token !== 'string' || !parsed.token || !parsed.user || typeof parsed.user.userId !== 'number') {
            return null;
        }
        return { token: parsed.token, user: parsed.user };
    } catch {
        return null;
    }
}

export function clearStoredAuth(): void {
    localStorage.removeItem('tb_auth');
}

/** Login page URL that returns to `next` after a successful login. */
export function loginUrl(next = '/chat'): string {
    return `/login.html?next=${encodeURIComponent(next)}`;
}
