import { useCallback, useEffect, useState, type FormEvent } from 'react';
import SiteHeader from './SiteHeader';
import SiteFooter from './SiteFooter';
import { apiFetch } from '../lib/api';
import { FRIENDLY_ERROR } from '../lib/itinerary';
import './SubPages.css';

interface AuthUser {
    userId: number;
    name: string;
    email: string;
}

interface StoredAuth {
    token: string;
    user: AuthUser;
}

interface HotelBooking {
    booking_id: number;
    hotel_name?: string;
    city?: string;
    check_in: string;
    check_out: string;
    guests: number;
    rooms: number;
    total_price: number;
    status: string;
}

interface TicketBooking {
    booking_id: number;
    attraction_name?: string;
    city?: string;
    visit_date: string;
    quantity: number;
    total_price: number;
    status: string;
}

function readAuth(): StoredAuth | null {
    try {
        const raw = localStorage.getItem('tb_auth');
        if (!raw) return null;
        const parsed = JSON.parse(raw) as Partial<StoredAuth> | null;
        if (!parsed || typeof parsed.token !== 'string' || !parsed.user || typeof parsed.user.userId !== 'number') {
            return null;
        }
        return { token: parsed.token, user: parsed.user };
    } catch {
        // Ignore corrupted storage and treat the visitor as logged out
        return null;
    }
}

const Login: React.FC = () => {
    const [auth, setAuth] = useState<StoredAuth | null>(() => readAuth());
    const [mode, setMode] = useState<'login' | 'register'>('login');
    const [name, setName] = useState('');
    const [email, setEmail] = useState('');
    const [password, setPassword] = useState('');
    const [busy, setBusy] = useState(false);
    const [demoBusy, setDemoBusy] = useState(false);
    const [showForgot, setShowForgot] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [message, setMessage] = useState<string | null>(null);
    const [hotelBookings, setHotelBookings] = useState<HotelBooking[]>([]);
    const [ticketBookings, setTicketBookings] = useState<TicketBooking[]>([]);

    const loadAccount = useCallback(async (stored: StoredAuth) => {
        try {
            const [meRes, bRes] = await Promise.all([
                apiFetch('/api/auth/me', { headers: { Authorization: `Bearer ${stored.token}` } }),
                apiFetch(`/api/my-bookings?userId=${stored.user.userId}`),
            ]);
            if (meRes.status === 401) {
                localStorage.removeItem('tb_auth');
                setAuth(null);
                setError('Your session expired. Please log in again.');
                return;
            }
            if (bRes.ok) {
                const data: { hotelBookings?: HotelBooking[]; ticketBookings?: TicketBooking[] } = await bRes.json();
                setHotelBookings(data.hotelBookings ?? []);
                setTicketBookings(data.ticketBookings ?? []);
            }
        } catch {
            // Keep whatever account data is already shown when the network is unavailable
        }
    }, []);

    useEffect(() => {
        const stored = readAuth();
        if (stored) {
            void loadAccount(stored);
        }
    }, [loadAccount]);

    const handleSubmit = async (e: FormEvent) => {
        e.preventDefault();
        setError(null);
        setMessage(null);
        if (!email.trim() || !password.trim() || (mode === 'register' && !name.trim())) {
            setError('Please fill in all fields.');
            return;
        }
        setBusy(true);
        try {
            const url = mode === 'register' ? '/api/auth/register' : '/api/auth/login';
            const payload = mode === 'register'
                ? { name: name.trim(), email: email.trim(), password }
                : { email: email.trim(), password };
            const res = await apiFetch(url, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(payload),
            });
            const data: { token?: string; user?: AuthUser; error?: string } = await res.json();
            if (!res.ok || !data.token || !data.user) {
                setError(data.error ?? 'Authentication failed. Please try again.');
                return;
            }
            const stored: StoredAuth = { token: data.token, user: data.user };
            localStorage.setItem('tb_auth', JSON.stringify(stored));
            setAuth(stored);
            setPassword('');
            setMessage(`Welcome, ${data.user.name}! You are now signed in.`);
            await loadAccount(stored);
        } catch {
            setError(FRIENDLY_ERROR);
        } finally {
            setBusy(false);
        }
    };

    const handleDemoLogin = async () => {
        setError(null);
        setMessage(null);
        setDemoBusy(true);
        try {
            const res = await apiFetch('/api/auth/login', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ email: 'demo@travelbuddy.local', password: 'demo1234' }),
            });
            const data: { token?: string; user?: AuthUser; error?: string } = await res.json();
            if (!res.ok || !data.token || !data.user) {
                setError('Demo login is not ready yet. Please try again.');
                return;
            }
            const stored: StoredAuth = { token: data.token, user: data.user };
            localStorage.setItem('tb_auth', JSON.stringify(stored));
            setAuth(stored);
            setMessage(`Welcome, ${data.user.name}! You are now signed in as the demo traveler.`);
            await loadAccount(stored);
        } catch {
            setError(FRIENDLY_ERROR);
        } finally {
            setDemoBusy(false);
        }
    };

    const handleLogout = () => {
        localStorage.removeItem('tb_auth');
        setAuth(null);
        setHotelBookings([]);
        setTicketBookings([]);
        setMessage(null);
        setError(null);
    };

    const cancelBooking = async (type: 'hotel' | 'ticket', bookingId: number) => {
        setError(null);
        try {
            const res = await apiFetch(`/api/bookings/cancel/${type}/${bookingId}`, { method: 'POST' });
            if (!res.ok) {
                setError('Could not cancel the booking.');
                return;
            }
            if (auth) await loadAccount(auth);
        } catch {
            setError('Could not cancel the booking.');
        }
    };

    const initials = auth ? auth.user.name.trim().split(/\s+/).map(p => p[0]).slice(0, 2).join('').toUpperCase() : '';

    return (
        <div className="subpage">
            <SiteHeader active="account" />

            <main className="sub-wrap narrow">
                {message && <div className="sub-notice">{message}</div>}

                {auth ? (
                    <>
                        <div className="sub-form-card">
                            <div className="sub-account">
                                <div className="sub-avatar">{initials || 'TB'}</div>
                                <div style={{ flex: 1, minWidth: 200 }}>
                                    <h1 className="sub-card-title" style={{ fontSize: '1.25rem' }}>{auth.user.name}</h1>
                                    <div className="sub-muted">{auth.user.email}</div>
                                    <div className="sub-muted">Traveler ID #{auth.user.userId} • Signed in with JWT</div>
                                </div>
                                <a href="/bookings" className="sub-btn sub-btn-ghost">
                                    <i className="fas fa-suitcase-rolling"></i> My Bookings
                                </a>
                                <button type="button" className="sub-btn sub-btn-ghost" onClick={handleLogout}>
                                    <i className="fas fa-right-from-bracket"></i> Log out
                                </button>
                            </div>
                        </div>

                        <h2 className="sub-section-title">
                            <i className="fas fa-suitcase-rolling me-2"></i>My Hotel Bookings ({hotelBookings.length})
                        </h2>
                        {hotelBookings.length === 0 ? (
                            <div className="sub-empty">No hotel bookings yet. <a href="/explore?tab=hotels" style={{ color: '#a5b4fc' }}>Find a hotel</a>.</div>
                        ) : (
                            <div className="sub-grid" style={{ gridTemplateColumns: '1fr', marginBottom: '1rem' }}>
                                {hotelBookings.map(b => (
                                    <article key={b.booking_id} className="sub-card sub-booking">
                                        <div>
                                            <div className="sub-card-title" style={{ fontSize: '0.95rem' }}>{b.hotel_name ?? 'Hotel'} {b.city ? `• ${b.city}` : ''}</div>
                                            <div className="sub-muted">
                                                {b.check_in} → {b.check_out} • {b.rooms} room(s), {b.guests} guest(s) • ₹{Number(b.total_price).toLocaleString()}
                                            </div>
                                        </div>
                                        <div style={{ display: 'flex', alignItems: 'center', gap: '0.6rem' }}>
                                            <span className={`sub-status ${b.status === 'cancelled' ? 'cancelled' : ''}`}>{b.status}</span>
                                            {b.status !== 'cancelled' && (
                                                <button type="button" className="sub-btn sub-btn-ghost" onClick={() => void cancelBooking('hotel', b.booking_id)}>
                                                    Cancel
                                                </button>
                                            )}
                                        </div>
                                    </article>
                                ))}
                            </div>
                        )}

                        <h2 className="sub-section-title">
                            <i className="fas fa-ticket-alt me-2"></i>My Ticket Bookings ({ticketBookings.length})
                        </h2>
                        {ticketBookings.length === 0 ? (
                            <div className="sub-empty">No ticket bookings yet. <a href="/explore?tab=tickets" style={{ color: '#a5b4fc' }}>Reserve a ticket</a>.</div>
                        ) : (
                            <div className="sub-grid" style={{ gridTemplateColumns: '1fr' }}>
                                {ticketBookings.map(b => (
                                    <article key={b.booking_id} className="sub-card sub-booking">
                                        <div>
                                            <div className="sub-card-title" style={{ fontSize: '0.95rem' }}>{b.attraction_name ?? 'Attraction'} {b.city ? `• ${b.city}` : ''}</div>
                                            <div className="sub-muted">
                                                Visit date {b.visit_date} • {b.quantity} ticket(s) • ₹{Number(b.total_price).toLocaleString()}
                                            </div>
                                        </div>
                                        <div style={{ display: 'flex', alignItems: 'center', gap: '0.6rem' }}>
                                            <span className={`sub-status ${b.status === 'cancelled' ? 'cancelled' : ''}`}>{b.status}</span>
                                            {b.status !== 'cancelled' && (
                                                <button type="button" className="sub-btn sub-btn-ghost" onClick={() => void cancelBooking('ticket', b.booking_id)}>
                                                    Cancel
                                                </button>
                                            )}
                                        </div>
                                    </article>
                                ))}
                            </div>
                        )}
                    </>
                ) : (
                    <>
                        <h1 className="sub-title">{mode === 'login' ? 'Welcome back' : 'Create your traveler account'}</h1>
                        <p className="sub-subtitle">
                            Sign in to see your hotel and ticket bookings. Passwords are hashed with BCrypt and sessions use JWT tokens.
                        </p>

                        {error && <div className="sub-error">{error}</div>}

                        <div className="sub-form-card">
                            <div className="sub-tabs" style={{ marginBottom: '1.2rem' }}>
                                <button type="button" className={`sub-tab ${mode === 'login' ? 'active' : ''}`} onClick={() => { setMode('login'); setError(null); }}>
                                    Log in
                                </button>
                                <button type="button" className={`sub-tab ${mode === 'register' ? 'active' : ''}`} onClick={() => { setMode('register'); setError(null); }}>
                                    Register
                                </button>
                            </div>

                            <form onSubmit={(e) => void handleSubmit(e)}>
                                {mode === 'register' && (
                                    <div className="sub-field">
                                        <label htmlFor="login-name">Full name</label>
                                        <input id="login-name" type="text" placeholder="Asha Sharma" value={name} onChange={(e) => setName(e.target.value)} autoComplete="name" />
                                    </div>
                                )}
                                <div className="sub-field">
                                    <label htmlFor="login-email">Email</label>
                                    <input id="login-email" type="email" placeholder="you@example.com" value={email} onChange={(e) => setEmail(e.target.value)} autoComplete="email" />
                                </div>
                                <div className="sub-field">
                                    <label htmlFor="login-password">Password</label>
                                    <input id="login-password" type="password" placeholder="At least 6 characters" value={password} onChange={(e) => setPassword(e.target.value)} autoComplete={mode === 'login' ? 'current-password' : 'new-password'} />
                                </div>
                                <div className="sub-row-between">
                                    <span className="sub-muted">Demo traveler: demo@travelbuddy.local / demo1234</span>
                                    <button type="button" className="sub-link-btn" onClick={() => setShowForgot(prev => !prev)}>
                                        Forgot password?
                                    </button>
                                </div>
                                {showForgot && (
                                    <div className="sub-note">
                                        Password reset by email is not available in this demo. Create a new account or use the demo traveler login below.
                                    </div>
                                )}
                                <button type="submit" className="sub-btn" disabled={busy} style={{ width: '100%', padding: '0.7rem' }}>
                                    {busy ? 'Please wait...' : mode === 'login' ? 'Log in' : 'Create account'}
                                </button>
                                {mode === 'login' && (
                                    <button type="button" className="sub-btn sub-btn-ghost demo-btn" disabled={demoBusy} onClick={() => void handleDemoLogin()}>
                                        <i className="fas fa-wand-magic-sparkles"></i>
                                        {demoBusy ? 'Signing in...' : 'Try Demo Login'}
                                    </button>
                                )}
                            </form>
                        </div>
                    </>
                )}
            </main>
            <SiteFooter />
        </div>
    );
};

export default Login;
