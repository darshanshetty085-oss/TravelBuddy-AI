import { useCallback, useEffect, useState } from 'react';
import SiteHeader from './SiteHeader';
import SiteFooter from './SiteFooter';
import { apiFetch } from '../lib/api';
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
        return null;
    }
}

const MyBookings: React.FC = () => {
    const [auth] = useState<StoredAuth | null>(() => readAuth());
    const [hotelBookings, setHotelBookings] = useState<HotelBooking[]>([]);
    const [ticketBookings, setTicketBookings] = useState<TicketBooking[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [notice, setNotice] = useState<string | null>(null);

    const loadBookings = useCallback(async () => {
        if (!auth) {
            setLoading(false);
            return;
        }
        try {
            const res = await apiFetch(`/api/my-bookings?userId=${auth.user.userId}`);
            if (!res.ok) throw new Error(`HTTP ${res.status}`);
            const data: { hotelBookings?: HotelBooking[]; ticketBookings?: TicketBooking[] } = await res.json();
            setHotelBookings(data.hotelBookings ?? []);
            setTicketBookings(data.ticketBookings ?? []);
            setError(null);
        } catch {
            setError('Could not load your bookings. Something went wrong, please retry.');
        } finally {
            setLoading(false);
        }
    }, [auth]);

    useEffect(() => {
        void loadBookings();
    }, [loadBookings]);

    const cancelBooking = async (type: 'hotel' | 'ticket', bookingId: number) => {
        setError(null);
        setNotice(null);
        try {
            const res = await apiFetch(`/api/bookings/cancel/${type}/${bookingId}`, { method: 'POST' });
            if (!res.ok) throw new Error(`HTTP ${res.status}`);
            setNotice('Booking cancelled. The room or ticket slot is available again.');
            await loadBookings();
        } catch {
            setError('Could not cancel the booking. Something went wrong, please retry.');
        }
    };

    const upcomingHotel = hotelBookings.filter(b => b.status !== 'cancelled').length;
    const upcomingTicket = ticketBookings.filter(b => b.status !== 'cancelled').length;

    return (
        <div className="subpage">
            <SiteHeader active="bookings" />
            <main className="sub-wrap narrow">
                <h1 className="sub-title">My Bookings</h1>
                <p className="sub-subtitle">See your hotel stays and attraction tickets. You can cancel a confirmed booking at any time.</p>

                {notice && <div className="sub-notice">{notice}</div>}
                {error && <div className="sub-error">{error}</div>}

                {!auth ? (
                    <div className="sub-form-card">
                        <h2 className="sub-card-title" style={{ marginBottom: '0.6rem' }}>Please log in to see your bookings</h2>
                        <p className="sub-desc" style={{ marginBottom: '1rem' }}>
                            Your bookings are linked to your traveler account. Use the demo account if you just want a quick look.
                        </p>
                        <div className="sub-actions">
                            <a href="/login.html" className="sub-btn"><i className="fas fa-right-to-bracket"></i> Log in</a>
                            <a href="/login" className="sub-btn sub-btn-ghost">Create an account</a>
                        </div>
                    </div>
                ) : loading ? (
                    <div className="sub-empty">Loading your bookings...</div>
                ) : (
                    <>
                        <div className="sub-account" style={{ marginBottom: '1.4rem' }}>
                            <div className="sub-avatar">{auth.user.name.trim().split(/\s+/).map(p => p[0]).slice(0, 2).join('').toUpperCase() || 'TB'}</div>
                            <div style={{ flex: 1, minWidth: 180 }}>
                                <div className="sub-card-title">{auth.user.name}</div>
                                <div className="sub-muted">{auth.user.email}</div>
                            </div>
                            <div className="sub-muted">{upcomingHotel} hotel, {upcomingTicket} ticket booking(s) active</div>
                        </div>

                        <h2 className="sub-section-title">
                            <i className="fas fa-hotel me-2"></i>Hotel Bookings ({hotelBookings.length})
                        </h2>
                        {hotelBookings.length === 0 ? (
                            <div className="sub-empty">No hotel bookings yet. <a href="/explore?tab=hotels" style={{ color: '#a5b4fc' }}>Find a hotel</a>.</div>
                        ) : (
                            <div className="sub-grid" style={{ gridTemplateColumns: '1fr', marginBottom: '1rem' }}>
                                {hotelBookings.map(b => (
                                    <article key={b.booking_id} className="sub-card sub-booking">
                                        <div>
                                            <div className="sub-card-title" style={{ fontSize: '0.95rem' }}>{b.hotel_name ?? 'Hotel'}{b.city ? ` • ${b.city}` : ''}</div>
                                            <div className="sub-muted">
                                                Check-in {b.check_in} → Check-out {b.check_out} • {b.rooms} room(s), {b.guests} guest(s) • ₹{Number(b.total_price).toLocaleString()}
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
                            <i className="fas fa-ticket-alt me-2"></i>Ticket Bookings ({ticketBookings.length})
                        </h2>
                        {ticketBookings.length === 0 ? (
                            <div className="sub-empty">No ticket bookings yet. <a href="/explore?tab=tickets" style={{ color: '#a5b4fc' }}>Reserve a ticket</a>.</div>
                        ) : (
                            <div className="sub-grid" style={{ gridTemplateColumns: '1fr' }}>
                                {ticketBookings.map(b => (
                                    <article key={b.booking_id} className="sub-card sub-booking">
                                        <div>
                                            <div className="sub-card-title" style={{ fontSize: '0.95rem' }}>{b.attraction_name ?? 'Attraction'}{b.city ? ` • ${b.city}` : ''}</div>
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
                )}
            </main>
            <SiteFooter />
        </div>
    );
};

export default MyBookings;
