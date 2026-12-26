import { useCallback, useEffect, useState } from 'react';
import SiteHeader from './SiteHeader';
import SiteFooter from './SiteFooter';
import { apiFetch } from '../lib/api';
import { FRIENDLY_ERROR } from '../lib/itinerary';
import './SubPages.css';

interface AttractionItem {
    attr_id: number;
    name: string;
    location: string;
    description: string;
    category: string;
    timings: string;
    entry_fee: number;
    rating: number;
    image_url?: string | null;
}

interface HotelItem {
    hotel_id: number;
    name: string;
    location: string;
    city: string;
    description: string;
    price_per_night: number;
    rating: number;
    amenities: string;
    available_rooms: number;
    image_url?: string | null;
}

interface TicketItem {
    ticket_id: number;
    attraction_name: string;
    location: string;
    city: string;
    description: string;
    ticket_price: number;
    opening_time: string;
    closing_time: string;
    available_slots: number;
    category?: string;
}

type Tab = 'attractions' | 'hotels' | 'tickets';
type SortKey = 'rating' | 'price-asc' | 'price-desc' | 'name';

interface Notice {
    text: string;
    error?: boolean;
    link?: { href: string; label: string };
}

function isoDay(offset: number): string {
    const d = new Date();
    d.setDate(d.getDate() + offset);
    return d.toISOString().slice(0, 10);
}

function storedUserId(): number | null {
    try {
        const raw = localStorage.getItem('tb_auth');
        if (!raw) return null;
        const parsed = JSON.parse(raw) as { user?: { userId?: number } };
        return parsed.user?.userId ?? null;
    } catch {
        // Ignore corrupted storage
        return null;
    }
}

const STATE_SUFFIXES = new Set([
    'uttar pradesh', 'kerala', 'rajasthan', 'himachal pradesh', 'jammu & kashmir',
    'karnataka', 'uttarakhand', 'tamil nadu', 'west bengal', 'maharashtra', 'punjab', 'gujarat', 'madhya pradesh',
]);

// Locations look like "Apollo Bandar, Colaba, Mumbai" or "Agra, Uttar Pradesh".
// Use the city part for the filter so neighbourhoods and states do not show up as cities.
const cityOfAttraction = (a: AttractionItem) => {
    const parts = (a.location || '').split(',').map(part => part.trim()).filter(Boolean);
    if (parts.length === 0) return '';
    const last = parts[parts.length - 1];
    if (parts.length === 2 && STATE_SUFFIXES.has(last.toLowerCase())) return parts[0];
    return last;
};

const SORT_LABELS: Record<SortKey, string> = {
    rating: 'Top rated',
    'price-asc': 'Price: low to high',
    'price-desc': 'Price: high to low',
    name: 'Name: A to Z',
};

const Explore: React.FC = () => {
    const [tab, setTabState] = useState<Tab>(() => {
        const t = new URLSearchParams(window.location.search).get('tab');
        return t === 'hotels' || t === 'tickets' ? t : 'attractions';
    });
    const [query, setQuery] = useState(() => new URLSearchParams(window.location.search).get('q') ?? '');
    const [category, setCategory] = useState('all');
    const [city, setCity] = useState('all');
    const [sort, setSort] = useState<SortKey>(() => {
        const t = new URLSearchParams(window.location.search).get('tab');
        return t === 'tickets' ? 'price-asc' : 'rating';
    });
    const [attractions, setAttractions] = useState<AttractionItem[]>([]);
    const [hotels, setHotels] = useState<HotelItem[]>([]);
    const [tickets, setTickets] = useState<TicketItem[]>([]);
    const [notice, setNotice] = useState<Notice | null>(null);
    const [loading, setLoading] = useState(true);

    // Shared hotel booking form
    const [checkIn, setCheckIn] = useState(() => isoDay(1));
    const [checkOut, setCheckOut] = useState(() => isoDay(2));
    const [guests, setGuests] = useState(2);
    const [rooms, setRooms] = useState(1);

    const loadAll = useCallback(async () => {
        try {
            const [aRes, hRes, tRes] = await Promise.all([
                apiFetch('/api/attractions'),
                apiFetch('/api/hotels'),
                apiFetch('/api/tickets'),
            ]);
            if (aRes.ok) setAttractions(await aRes.json());
            if (hRes.ok) setHotels(await hRes.json());
            if (tRes.ok) setTickets(await tRes.json());
            if (!aRes.ok || !hRes.ok || !tRes.ok) {
                setNotice({ text: FRIENDLY_ERROR, error: true });
            }
        } catch {
            setNotice({ text: FRIENDLY_ERROR, error: true });
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        void loadAll();
    }, [loadAll]);

    const flash = (text: string, error = false, link?: Notice['link'], autoHide = true) => {
        setNotice({ text, error, link });
        if (autoHide) {
            window.setTimeout(() => setNotice(null), 5000);
        }
    };

    const setTab = (next: Tab) => {
        setTabState(next);
        setCity('all');
        setSort(next === 'tickets' ? 'price-asc' : 'rating');
    };

    const askLogin = () => {
        flash(
            'Please log in to book. Use the demo traveler account if you do not have one yet.',
            true,
            { href: '/login.html?next=/explore', label: 'Log in' },
            false
        );
    };

    const askAi = (text: string) => {
        sessionStorage.setItem('exploreQuery', text);
        sessionStorage.setItem('autoSendQuery', 'true');
        window.history.pushState({}, '', '/chat');
    };

    const payNow = (h: HotelItem) => {
        window.history.pushState({}, '', `/payment?amount=${Math.round(h.price_per_night)}&label=${encodeURIComponent(h.name)}`);
    };

    const hotelNights = Math.max(
        0,
        Math.round((new Date(checkOut).getTime() - new Date(checkIn).getTime()) / 86400000)
    );
    const datesValid = hotelNights > 0;

    const bookHotel = async (h: HotelItem) => {
        const userId = storedUserId();
        if (userId === null) {
            askLogin();
            return;
        }
        if (!datesValid) {
            flash('Check-out date must be after check-in date.', true);
            return;
        }
        if (h.available_rooms < rooms) {
            flash(`Only ${h.available_rooms} room(s) are left at ${h.name}.`, true);
            return;
        }
        const total = h.price_per_night * hotelNights * rooms;
        try {
            const res = await apiFetch('/api/bookings/hotel', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    userId,
                    hotelId: h.hotel_id,
                    checkIn,
                    checkOut,
                    guests,
                    rooms,
                    paymentMethod: 'UPI',
                }),
            });
            const data: { success?: boolean; totalPrice?: number; error?: string } = await res.json();
            if (res.ok && data.success) {
                flash(
                    `Booking confirmed at ${h.name}: ${hotelNights} night(s), ${rooms} room(s), ₹${(data.totalPrice ?? total).toLocaleString()}.`,
                    false,
                    { href: '/bookings', label: 'View My Bookings' }
                );
                await loadAll();
            } else {
                flash(data.error ?? FRIENDLY_ERROR, true);
            }
        } catch {
            flash(FRIENDLY_ERROR, true);
        }
    };

    const reserveTicket = async (t: TicketItem) => {
        const userId = storedUserId();
        if (userId === null) {
            askLogin();
            return;
        }
        try {
            const res = await apiFetch('/api/bookings/ticket', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    userId,
                    ticketId: t.ticket_id,
                    visitDate: new Date().toISOString().slice(0, 10),
                    quantity: 1,
                    paymentMethod: 'UPI',
                }),
            });
            const data: { success?: boolean; totalPrice?: number; error?: string } = await res.json();
            if (res.ok && data.success) {
                flash(
                    `Ticket reserved for ${t.attraction_name} (₹${(data.totalPrice ?? 0).toLocaleString()}).`,
                    false,
                    { href: '/bookings', label: 'View My Bookings' }
                );
                await loadAll();
            } else {
                flash(data.error ?? FRIENDLY_ERROR, true);
            }
        } catch {
            flash(FRIENDLY_ERROR, true);
        }
    };

    const q = query.trim().toLowerCase();
    const match = (haystack: string) => !q || haystack.toLowerCase().includes(q);

    const categories = ['all', ...Array.from(new Set(attractions.map(a => a.category))).sort()];

    const attractionCities = ['all', ...Array.from(new Set(attractions.map(cityOfAttraction).filter(Boolean))).sort()];
    const hotelCities = ['all', ...Array.from(new Set(hotels.map(h => (h.city || '').trim()).filter(Boolean))).sort()];
    const ticketCities = ['all', ...Array.from(new Set(tickets.map(t => (t.city || '').trim()).filter(Boolean))).sort()];
    const cityOptions = tab === 'attractions' ? attractionCities : tab === 'hotels' ? hotelCities : ticketCities;

    const sortOptions: SortKey[] = tab === 'attractions'
        ? ['rating', 'name']
        : tab === 'hotels'
            ? ['rating', 'price-asc', 'price-desc', 'name']
            : ['price-asc', 'price-desc', 'name'];

    const sortBy = <T,>(
        items: T[],
        rating: (item: T) => number,
        price: (item: T) => number,
        name: (item: T) => string
    ): T[] => {
        const copy = [...items];
        switch (sort) {
            case 'rating':
                return copy.sort((a, b) => rating(b) - rating(a) || name(a).localeCompare(name(b)));
            case 'price-asc':
                return copy.sort((a, b) => price(a) - price(b));
            case 'price-desc':
                return copy.sort((a, b) => price(b) - price(a));
            default:
                return copy.sort((a, b) => name(a).localeCompare(name(b)));
        }
    };

    const filteredAttractions = sortBy(
        attractions.filter(
            a => (category === 'all' || a.category === category)
                && (city === 'all' || cityOfAttraction(a) === city)
                && match(`${a.name} ${a.location} ${a.category} ${a.description}`)
        ),
        a => a.rating,
        a => a.entry_fee,
        a => a.name
    );

    const filteredHotels = sortBy(
        hotels.filter(
            h => (city === 'all' || (h.city || '').trim() === city)
                && match(`${h.name} ${h.city} ${h.location} ${h.amenities ?? ''}`)
        ),
        h => h.rating,
        h => h.price_per_night,
        h => h.name
    );

    const filteredTickets = sortBy(
        tickets.filter(
            t => (city === 'all' || (t.city || '').trim() === city)
                && match(`${t.attraction_name} ${t.city} ${t.location} ${t.category ?? ''}`)
        ),
        () => 0,
        t => t.ticket_price,
        t => t.attraction_name
    );

    return (
        <div className="subpage">
            <SiteHeader active="explore" />

            <main className="sub-wrap">
                <h1 className="sub-title">Explore India</h1>
                <p className="sub-subtitle">
                    Browse curated attractions, hotels and tickets. Ask the AI guide for details or reserve in a few clicks.
                </p>
                <p className="sub-note">
                    <i className="fas fa-circle-info me-2"></i>
                    Demo project — bookings and payments are simulated. No real reservation is made and no money is charged.
                </p>

                {notice && (
                    <div className={notice.error ? 'sub-error' : 'sub-notice'}>
                        {notice.text}
                        {notice.link && <a href={notice.link.href}>{notice.link.label}</a>}
                    </div>
                )}

                <div className="sub-toolbar">
                    <div className="sub-tabs">
                        <button type="button" className={`sub-tab ${tab === 'attractions' ? 'active' : ''}`} onClick={() => setTab('attractions')}>
                            Places ({attractions.length})
                        </button>
                        <button type="button" className={`sub-tab ${tab === 'hotels' ? 'active' : ''}`} onClick={() => setTab('hotels')}>
                            Hotels ({hotels.length})
                        </button>
                        <button type="button" className={`sub-tab ${tab === 'tickets' ? 'active' : ''}`} onClick={() => setTab('tickets')}>
                            Tickets ({tickets.length})
                        </button>
                    </div>
                    <div className="sub-search">
                        <i className="fas fa-search"></i>
                        <input
                            type="text"
                            placeholder="Search by name, city or category..."
                            value={query}
                            onChange={(e) => setQuery(e.target.value)}
                        />
                    </div>
                </div>

                {tab === 'attractions' && (
                    <div className="sub-chips">
                        {categories.map(c => (
                            <button
                                key={c}
                                type="button"
                                className={`sub-chip ${category === c ? 'active' : ''}`}
                                onClick={() => setCategory(c)}
                            >
                                {c}
                            </button>
                        ))}
                    </div>
                )}

                <div className="sub-filter-row">
                    <label htmlFor="filter-city">City</label>
                    <select id="filter-city" className="sub-select" value={city} onChange={(e) => setCity(e.target.value)}>
                        {cityOptions.map(c => (
                            <option key={c} value={c}>{c === 'all' ? 'All cities' : c}</option>
                        ))}
                    </select>
                    <label htmlFor="filter-sort">Sort by</label>
                    <select id="filter-sort" className="sub-select" value={sort} onChange={(e) => setSort(e.target.value as SortKey)}>
                        {sortOptions.map(s => (
                            <option key={s} value={s}>{SORT_LABELS[s]}</option>
                        ))}
                    </select>
                </div>

                {loading && <div className="sub-empty">Loading travel catalog...</div>}

                {!loading && tab === 'attractions' && (
                    filteredAttractions.length === 0
                        ? <div className="sub-empty">No places match your search. Try another city or category.</div>
                        : (
                            <div className="sub-grid">
                                {filteredAttractions.map(a => (
                                    <article key={a.attr_id} className="sub-card">
                                        {a.image_url && (
                                            <img
                                                className="sub-card-img"
                                                src={a.image_url}
                                                alt={a.name}
                                                loading="lazy"
                                                onError={(e) => { e.currentTarget.style.display = 'none'; }}
                                            />
                                        )}
                                        <div className="sub-card-top">
                                            <h2 className="sub-card-title">{a.name}</h2>
                                            <span className="sub-badge">{a.category}</span>
                                        </div>
                                        <div className="sub-muted"><i className="fas fa-map-marker-alt me-1"></i>{a.location}</div>
                                        <div className="sub-muted">
                                            ⭐ {a.rating} • {a.timings} • {a.category === 'hotel' ? 'Room rates in Hotels tab' : a.category === 'restaurant' || a.category === 'itinerary' ? 'No ticket needed' : a.entry_fee > 0 ? `₹${a.entry_fee} entry` : 'Free entry'}
                                        </div>
                                        <p className="sub-desc">{a.description}</p>
                                        <div className="sub-actions">
                                            <button type="button" className="sub-btn" onClick={() => askAi(`Tell me about ${a.name}`)}>
                                                <i className="fas fa-robot"></i> Ask AI
                                            </button>
                                            <a
                                                className="sub-btn sub-btn-ghost"
                                                href={`https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(a.name + ' ' + a.location)}`}
                                                target="_blank"
                                                rel="noreferrer"
                                            >
                                                Map ↗
                                            </a>
                                        </div>
                                    </article>
                                ))}
                            </div>
                        )
                )}

                {!loading && tab === 'hotels' && (
                    <>
                        <div className="booking-bar">
                            <div className="sub-field">
                                <label htmlFor="hotel-check-in">Check-in</label>
                                <input id="hotel-check-in" type="date" value={checkIn} onChange={(e) => setCheckIn(e.target.value)} />
                            </div>
                            <div className="sub-field">
                                <label htmlFor="hotel-check-out">Check-out</label>
                                <input id="hotel-check-out" type="date" value={checkOut} onChange={(e) => setCheckOut(e.target.value)} />
                            </div>
                            <div className="sub-field">
                                <label htmlFor="hotel-guests">Guests</label>
                                <input
                                    id="hotel-guests"
                                    type="number"
                                    min={1}
                                    max={10}
                                    value={guests}
                                    onChange={(e) => setGuests(Math.min(10, Math.max(1, Number(e.target.value) || 1)))}
                                />
                            </div>
                            <div className="sub-field">
                                <label htmlFor="hotel-rooms">Rooms</label>
                                <input
                                    id="hotel-rooms"
                                    type="number"
                                    min={1}
                                    max={5}
                                    value={rooms}
                                    onChange={(e) => setRooms(Math.min(5, Math.max(1, Number(e.target.value) || 1)))}
                                />
                            </div>
                            <div className="booking-summary">
                                <span>
                                    {datesValid
                                        ? `${hotelNights} night${hotelNights === 1 ? '' : 's'} • ${guests} guest(s) • ${rooms} room(s)`
                                        : 'Check-out date must be after check-in date.'}
                                </span>
                                <span>Each hotel card shows the total for these dates. Bookings and UPI payments are simulated for this demo.</span>
                            </div>
                        </div>

                        {filteredHotels.length === 0
                            ? <div className="sub-empty">No hotels match your search.</div>
                            : (
                                <div className="sub-grid">
                                    {filteredHotels.map(h => {
                                        const total = h.price_per_night * hotelNights * rooms;
                                        return (
                                            <article key={h.hotel_id} className="sub-card">
                                                {h.image_url && (
                                                    <img
                                                        className="sub-card-img"
                                                        src={h.image_url}
                                                        alt={h.name}
                                                        loading="lazy"
                                                        onError={(e) => { e.currentTarget.style.display = 'none'; }}
                                                    />
                                                )}
                                                <div className="sub-card-top">
                                                    <h2 className="sub-card-title">{h.name}</h2>
                                                    <span className="sub-badge price">₹{h.price_per_night.toLocaleString()}/night</span>
                                                </div>
                                                <div className="sub-muted"><i className="fas fa-map-marker-alt me-1"></i>{h.location}, {h.city}</div>
                                                <div className="sub-muted">⭐ {h.rating} • {h.available_rooms} rooms left</div>
                                                <p className="sub-desc">{h.amenities}</p>
                                                <div className="sub-actions">
                                                    <button
                                                        type="button"
                                                        className="sub-btn"
                                                        disabled={!datesValid || h.available_rooms < rooms}
                                                        onClick={() => void bookHotel(h)}
                                                    >
                                                        <i className="fas fa-bed"></i> Book Now — ₹{total.toLocaleString()}
                                                    </button>
                                                    <button type="button" className="sub-btn sub-btn-ghost" onClick={() => payNow(h)}>
                                                        <i className="fas fa-qrcode"></i> Pay via UPI (demo)
                                                    </button>
                                                </div>
                                                <p className="demo-hint">Demo project — bookings and payments are simulated.</p>
                                            </article>
                                        );
                                    })}
                                </div>
                            )
                        }
                    </>
                )}

                {!loading && tab === 'tickets' && (
                    filteredTickets.length === 0
                        ? <div className="sub-empty">No tickets match your search.</div>
                        : (
                            <div className="sub-grid">
                                {filteredTickets.map(t => (
                                    <article key={t.ticket_id} className="sub-card">
                                        <div className="sub-card-top">
                                            <h2 className="sub-card-title">{t.attraction_name}</h2>
                                            <span className="sub-badge price">₹{t.ticket_price}</span>
                                        </div>
                                        <div className="sub-muted"><i className="fas fa-map-marker-alt me-1"></i>{t.location}, {t.city}</div>
                                        <div className="sub-muted">{t.opening_time} – {t.closing_time} • {t.available_slots} slots left</div>
                                        <p className="sub-desc">{t.description}</p>
                                        <div className="sub-actions">
                                            <button
                                                type="button"
                                                className="sub-btn"
                                                disabled={t.available_slots < 1}
                                                onClick={() => void reserveTicket(t)}
                                            >
                                                <i className="fas fa-ticket-alt"></i> Reserve Ticket
                                            </button>
                                        </div>
                                        <p className="demo-hint">Demo project — bookings and payments are simulated.</p>
                                    </article>
                                ))}
                            </div>
                        )
                )}
            </main>

            <SiteFooter />
        </div>
    );
};

export default Explore;
