import { useState, useEffect, useRef, useCallback, Fragment, type ReactNode } from 'react';
import { apiFetch } from '../lib/api';
import { readStoredAuth, clearStoredAuth, loginUrl } from '../lib/auth';
import { FRIENDLY_ERROR, exportItineraryPdf, createShareLink, copyText } from '../lib/itinerary';
import './Chatbot.css';

interface PlaceCard {
    title: string;
    subtitle: string;
    badge: string;
    details: string;
    rating: number | null;
    price: number | null;
}

interface Message {
    id: string;
    role: 'user' | 'bot';
    content: string;
    timestamp: string;
    source?: string;
    suggestions?: string[];
    cards?: PlaceCard[];
}

interface AttractionItem {
    attr_id: number;
    name: string;
    location: string;
    category: string;
    timings: string;
    entry_fee: number;
    rating: number;
}

interface HotelItem {
    hotel_id: number;
    name: string;
    location: string;
    city: string;
    price_per_night: number;
    rating: number;
    available_rooms: number;
}

interface TicketItem {
    ticket_id: number;
    attraction_name: string;
    location: string;
    city: string;
    ticket_price: number;
    opening_time: string;
    closing_time: string;
    available_slots: number;
}

interface SavedItem {
    id: string;
    title: string;
    content: string;
    savedAt: string;
}

interface SpeechRecognitionEventLike {
    results: ArrayLike<ArrayLike<{ transcript: string }>>;
}

interface SpeechRecognitionLike {
    lang: string;
    interimResults: boolean;
    onresult: ((event: SpeechRecognitionEventLike) => void) | null;
    onend: (() => void) | null;
    onerror: (() => void) | null;
    start: () => void;
    stop: () => void;
}

const STARTER_PROMPTS = [
    { icon: 'fa-umbrella-beach', label: '3-day Goa itinerary', query: '3-day Goa itinerary' },
    { icon: 'fa-landmark', label: 'Golden Triangle Tour', query: 'Tell me about Golden Triangle Tour Delhi Agra Jaipur' },
    { icon: 'fa-mountain', label: 'Leh-Ladakh adventure', query: 'Tell me about Himalayan Adventure Manali Leh Ladakh' },
    { icon: 'fa-utensils', label: 'Best Indian food', query: 'What are the best food destinations in India?' },
    { icon: 'fa-passport', label: 'e-Visa & UPI tips', query: 'India e-Visa and UPI payment tips for tourists' },
    { icon: 'fa-hotel', label: 'Top Mumbai hotels', query: 'Find hotels in Mumbai' },
];

const QUICK_DESTINATIONS = [
    'Goa', 'Jaipur', 'Udaipur', 'Agra', 'Kerala Backwaters',
    'Manali', 'Varanasi', 'Hampi', 'Rishikesh', 'Kashmir', 'Andaman', 'Meghalaya'
];

const FX_RATES: Record<string, { symbol: string; perInr: number }> = {
    USD: { symbol: '$', perInr: 0.0119 },
    EUR: { symbol: '€', perInr: 0.0110 },
    GBP: { symbol: '£', perInr: 0.0094 },
    AED: { symbol: 'AED ', perInr: 0.0437 },
};

function renderInline(text: string): ReactNode[] {
    const parts = text.split(/(\*\*[^*]+\*\*|\*[^*]+\*|`[^`]+`)/g);
    return parts.map((part, idx) => {
        if (part.startsWith('**') && part.endsWith('**')) {
            return <strong key={idx}>{part.slice(2, -2)}</strong>;
        }
        if (part.startsWith('*') && part.endsWith('*') && part.length > 2) {
            return <em key={idx}>{part.slice(1, -1)}</em>;
        }
        if (part.startsWith('`') && part.endsWith('`')) {
            return <code key={idx} style={{ padding: '0.1rem 0.35rem', borderRadius: 5, background: 'rgba(99,102,241,0.18)', fontSize: '0.85em' }}>{part.slice(1, -1)}</code>;
        }
        return <Fragment key={idx}>{part}</Fragment>;
    });
}

function FormattedMessage({ content }: { content: string }) {
    const lines = content.split('\n');
    const blocks: ReactNode[] = [];
    let listItems: string[] = [];

    const flushList = (keyPrefix: string) => {
        if (listItems.length === 0) return;
        blocks.push(
            <ul className="tb-md-ul" key={`${keyPrefix}-ul`}>
                {listItems.map((item, idx) => (
                    <li key={idx}>{renderInline(item)}</li>
                ))}
            </ul>
        );
        listItems = [];
    };

    lines.forEach((rawLine, idx) => {
        const line = rawLine.trim();
        if (!line) {
            flushList(`empty-${idx}`);
            return;
        }
        if (line.startsWith('### ') || line.startsWith('#### ')) {
            flushList(`h-${idx}`);
            const heading = line.replace(/^#{3,4}\s+/, '');
            blocks.push(<div className="tb-md-h3" key={`h-${idx}`}>{renderInline(heading)}</div>);
            return;
        }
        if (/^([•*-]|\d+\.)\s+/.test(line)) {
            listItems.push(line.replace(/^([•*-]|\d+\.)\s+/, ''));
            return;
        }
        flushList(`p-${idx}`);
        blocks.push(<p className="tb-md-p" key={`p-${idx}`}>{renderInline(line)}</p>);
    });
    flushList('end');

    return <>{blocks}</>;
}

const makeTimestamp = () =>
    `${new Date().toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit', timeZone: 'Asia/Kolkata' })} IST`;

const isoDay = (offset: number): string => {
    const d = new Date();
    d.setDate(d.getDate() + offset);
    return d.toISOString().slice(0, 10);
};

const storedUserId = (): number | null => {
    try {
        const raw = localStorage.getItem('tb_auth');
        if (!raw) return null;
        const parsed = JSON.parse(raw) as { user?: { userId?: number } };
        return parsed.user?.userId ?? null;
    } catch {
        // Ignore corrupted storage
        return null;
    }
};

const INITIAL_BOT_MESSAGE: Message = {
    id: 'welcome-1',
    role: 'bot',
    content: "Namaste! I'm **TravelBuddy AI**, your smart Indian travel companion.\n\nAsk me about **30+ destinations** across India, day-by-day itineraries, best seasons, budget breakdowns, street food, **hotels & attraction tickets**, or tourist essentials like **e-Visa, UPI, SIM cards & trains**.",
    timestamp: makeTimestamp(),
    source: 'travel_catalog',
    suggestions: ['Tell me about Goa', 'Golden Triangle Tour', 'Best time to visit India', 'Visa & UPI tips'],
};

const Chatbot: React.FC = () => {
    const [authReady, setAuthReady] = useState(false);
    const [messages, setMessages] = useState<Message[]>([INITIAL_BOT_MESSAGE]);
    const [input, setInput] = useState('');
    const [loading, setLoading] = useState(false);
    const [activeTopic, setActiveTopic] = useState<string | null>(null);
    const [theme, setTheme] = useState<'dark' | 'light'>('dark');
    const [copiedId, setCopiedId] = useState<string | null>(null);
    const [listening, setListening] = useState(false);
    const [online, setOnline] = useState<'checking' | 'online' | 'offline'>('checking');

    // Responsive drawers
    const [showSidebarMobile, setShowSidebarMobile] = useState(false);
    const [showToolkit, setShowToolkit] = useState(true);
    const [toolkitTab, setToolkitTab] = useState<'explore' | 'budget' | 'saved'>('explore');

    // Explore & Book data
    const [exploreType, setExploreType] = useState<'attractions' | 'hotels' | 'tickets'>('attractions');
    const [exploreFilter, setExploreFilter] = useState('');
    const [attractions, setAttractions] = useState<AttractionItem[]>([]);
    const [hotels, setHotels] = useState<HotelItem[]>([]);
    const [tickets, setTickets] = useState<TicketItem[]>([]);
    const [bookingStatus, setBookingStatus] = useState<string | null>(null);
    const [hotelCheckIn, setHotelCheckIn] = useState(() => isoDay(1));
    const [hotelCheckOut, setHotelCheckOut] = useState(() => isoDay(2));
    const [hotelGuests, setHotelGuests] = useState(2);
    const [hotelRooms, setHotelRooms] = useState(1);
    const [shareLinks, setShareLinks] = useState<Record<string, string>>({});

    // Budget & Currency calculator
    const [days, setDays] = useState(5);
    const [travelers, setTravelers] = useState(2);
    const [tier, setTier] = useState<'budget' | 'mid' | 'luxury'>('mid');
    const [inrAmount, setInrAmount] = useState(5000);
    const [currency, setCurrency] = useState<'USD' | 'EUR' | 'GBP' | 'AED'>('USD');

    // Saved bookmarks
    const [savedItems, setSavedItems] = useState<SavedItem[]>(() => {
        try {
            const raw = localStorage.getItem('tb_saved_items');
            return raw ? (JSON.parse(raw) as SavedItem[]) : [];
        } catch {
            return [];
        }
    });

    const messagesEndRef = useRef<HTMLDivElement>(null);
    const recognitionRef = useRef<SpeechRecognitionLike | null>(null);

    // The AI chat needs a valid login. Visitors without one go to the login page first.
    useEffect(() => {
        const stored = readStoredAuth();
        if (!stored) {
            window.location.replace(loginUrl('/chat'));
            return;
        }
        let active = true;
        const verify = async () => {
            try {
                const res = await apiFetch('/api/auth/me', {
                    headers: { Authorization: `Bearer ${stored.token}` },
                });
                if (res.status === 401 || res.status === 403) {
                    clearStoredAuth();
                    window.location.replace(loginUrl('/chat'));
                    return;
                }
            } catch {
                // Network is down: keep the local session so the chat still opens.
            }
            if (active) setAuthReady(true);
        };
        void verify();
        return () => { active = false; };
    }, []);

    useEffect(() => {
        messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
    }, [messages, loading]);

    useEffect(() => {
        if (window.innerWidth <= 1120) {
            setShowToolkit(false);
        }
    }, []);

    useEffect(() => {
        let active = true;
        const checkHealth = async () => {
            try {
                const res = await apiFetch('/api/health');
                if (active) setOnline(res.ok ? 'online' : 'offline');
            } catch {
                if (active) setOnline('offline');
            }
        };
        void checkHealth();
        const timer = window.setInterval(() => { void checkHealth(); }, 30000);
        return () => {
            active = false;
            window.clearInterval(timer);
        };
    }, []);

    useEffect(() => {
        const loadExploreData = async () => {
            try {
                const [aRes, hRes, tRes] = await Promise.all([
                    apiFetch('/api/attractions'),
                    apiFetch('/api/hotels'),
                    apiFetch('/api/tickets'),
                ]);
                if (aRes.ok) setAttractions(await aRes.json());
                if (hRes.ok) setHotels(await hRes.json());
                if (tRes.ok) setTickets(await tRes.json());
            } catch {
                // Toolkit works offline gracefully
            }
        };
        void loadExploreData();
    }, []);

    const handleSend = useCallback(async (overrideInput?: string) => {
        const text = (overrideInput ?? input).trim();
        if (!text || loading) return;

        const userMsg: Message = {
            id: `u-${Date.now()}`,
            role: 'user',
            content: text,
            timestamp: makeTimestamp(),
        };
        setMessages(prev => [...prev, userMsg]);
        setInput('');
        setLoading(true);
        setShowSidebarMobile(false);

        try {
            const response = await apiFetch('/api/chat', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ message: text, activeTopic }),
            });
            if (!response.ok) {
                throw new Error(`HTTP ${response.status}`);
            }
            const data: {
                response?: string;
                topic?: string | null;
                source?: string;
                suggestions?: string[];
                cards?: PlaceCard[];
            } = await response.json();

            if (data.topic) {
                setActiveTopic(data.topic);
            }

            const botMsg: Message = {
                id: `b-${Date.now()}`,
                role: 'bot',
                content: data.response || "I'm not sure about that. Try asking about a specific Indian destination, food, hotel, or travel tip!",
                timestamp: makeTimestamp(),
                source: data.source,
                suggestions: data.suggestions,
                cards: data.cards,
            };
            setMessages(prev => [...prev, botMsg]);
        } catch (error) {
            console.error('Chat API Error:', error);
            setMessages(prev => [
                ...prev,
                {
                    id: `err-${Date.now()}`,
                    role: 'bot',
                    content: FRIENDLY_ERROR,
                    timestamp: makeTimestamp(),
                    source: 'error',
                },
            ]);
        } finally {
            setLoading(false);
        }
    }, [input, loading, activeTopic]);

    useEffect(() => {
        if (!authReady) return;
        const query = sessionStorage.getItem('exploreQuery');
        const autoSend = sessionStorage.getItem('autoSendQuery');
        if (query) {
            sessionStorage.removeItem('exploreQuery');
            sessionStorage.removeItem('autoSendQuery');
            if (autoSend === 'true') {
                void handleSend(query);
            } else {
                setInput(query);
            }
        }
    }, [handleSend, authReady]);

    const handleCopy = async (id: string, text: string) => {
        try {
            await navigator.clipboard.writeText(text);
            setCopiedId(id);
            setTimeout(() => setCopiedId(null), 1800);
        } catch {
            // Clipboard blocked
        }
    };

    const handleSaveReply = (msg: Message) => {
        const firstLine = msg.content.split('\n')[0].replace(/^#+\s*/, '').replace(/\*\*/g, '').slice(0, 60);
        const item: SavedItem = {
            id: msg.id,
            title: firstLine || 'Saved Travel Tip',
            content: msg.content,
            savedAt: makeTimestamp(),
        };
        setSavedItems(prev => {
            if (prev.some(p => p.id === item.id)) return prev;
            const updated = [item, ...prev].slice(0, 20);
            localStorage.setItem('tb_saved_items', JSON.stringify(updated));
            return updated;
        });
        setToolkitTab('saved');
        setShowToolkit(true);
    };

    const handleDeleteSaved = (id: string) => {
        setSavedItems(prev => {
            const updated = prev.filter(p => p.id !== id);
            localStorage.setItem('tb_saved_items', JSON.stringify(updated));
            return updated;
        });
    };

    const handleExportChat = () => {
        const botMessages = messages.filter(m => m.role === 'bot' && m.source !== 'error');
        const md = botMessages.length > 0
            ? botMessages.map(m => m.content).join('\n\n---\n\n')
            : messages.map(m => `## ${m.role === 'user' ? 'You' : 'TravelBuddy AI'} (${m.timestamp})\n\n${m.content}`).join('\n\n---\n\n');
        const title = activeTopic ? `${activeTopic} itinerary` : 'TravelBuddy AI itinerary';
        const ok = exportItineraryPdf(title, md);
        if (!ok) {
            setBookingStatus('Please allow pop-ups in your browser to open the PDF view.');
            window.setTimeout(() => setBookingStatus(null), 4000);
        }
    };

    const handlePdfSaved = (item: SavedItem) => {
        const ok = exportItineraryPdf(item.title, item.content);
        if (!ok) {
            setBookingStatus('Please allow pop-ups in your browser to open the PDF view.');
            window.setTimeout(() => setBookingStatus(null), 4000);
        }
    };

    const handleShareSaved = async (item: SavedItem) => {
        try {
            const url = await createShareLink(item.title, item.content);
            setShareLinks(prev => ({ ...prev, [item.id]: url }));
            const copied = await copyText(url);
            setBookingStatus(copied ? 'Share link copied to clipboard.' : 'Share link is ready under the saved guide.');
        } catch {
            setBookingStatus(FRIENDLY_ERROR);
        }
        window.setTimeout(() => setBookingStatus(null), 4500);
    };

    const handleClearChat = async () => {
        setMessages([{ ...INITIAL_BOT_MESSAGE, timestamp: makeTimestamp() }]);
        setActiveTopic(null);
        try {
            await apiFetch('/api/chat/clear', { method: 'POST' });
        } catch {
            // Local reset already complete
        }
    };

    const handleVoiceInput = () => {
        const win = window as unknown as {
            SpeechRecognition?: new () => SpeechRecognitionLike;
            webkitSpeechRecognition?: new () => SpeechRecognitionLike;
        };
        const SpeechCtor = win.SpeechRecognition || win.webkitSpeechRecognition;
        if (!SpeechCtor) {
            setBookingStatus('Voice input is not supported in this browser — type your question below!');
            setTimeout(() => setBookingStatus(null), 3500);
            return;
        }
        if (listening && recognitionRef.current) {
            recognitionRef.current.stop();
            setListening(false);
            return;
        }
        const rec = new SpeechCtor();
        rec.lang = 'en-IN';
        rec.interimResults = false;
        rec.onresult = (event) => {
            const transcript = event.results[0]?.[0]?.transcript;
            if (transcript) {
                setInput(prev => (prev ? `${prev} ${transcript}` : transcript));
            }
        };
        rec.onend = () => setListening(false);
        rec.onerror = () => setListening(false);
        recognitionRef.current = rec;
        setListening(true);
        rec.start();
    };

    const hotelNights = Math.max(
        0,
        Math.round((new Date(hotelCheckOut).getTime() - new Date(hotelCheckIn).getTime()) / 86400000)
    );

    const showStatus = (text: string, ms = 4500) => {
        setBookingStatus(text);
        window.setTimeout(() => setBookingStatus(null), ms);
    };

    const handleQuickBookHotel = async (hotel: HotelItem) => {
        const userId = storedUserId();
        if (userId === null) {
            showStatus('Please log in to book. Open Account → Login, then come back.');
            return;
        }
        if (hotelNights < 1) {
            showStatus('Check-out date must be after check-in date.');
            return;
        }
        try {
            const res = await apiFetch('/api/bookings/hotel', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    userId,
                    hotelId: hotel.hotel_id,
                    checkIn: hotelCheckIn,
                    checkOut: hotelCheckOut,
                    guests: hotelGuests,
                    rooms: hotelRooms,
                    paymentMethod: 'UPI',
                }),
            });
            const data: { success?: boolean; totalPrice?: number; error?: string } = await res.json();
            if (res.ok && data.success) {
                showStatus(`Booked ${hotelNights} night${hotelNights === 1 ? '' : 's'} at ${hotel.name} (₹${(data.totalPrice ?? 0).toLocaleString()}). Open My Bookings to manage it.`);
                const hRes = await apiFetch('/api/hotels');
                if (hRes.ok) setHotels(await hRes.json());
            } else {
                showStatus(data.error || FRIENDLY_ERROR);
            }
        } catch {
            showStatus(FRIENDLY_ERROR);
        }
    };

    const handleQuickBookTicket = async (ticket: TicketItem) => {
        const userId = storedUserId();
        if (userId === null) {
            showStatus('Please log in to book. Open Account → Login, then come back.');
            return;
        }
        try {
            const visitDate = new Date().toISOString().slice(0, 10);
            const res = await apiFetch('/api/bookings/ticket', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    userId,
                    ticketId: ticket.ticket_id,
                    visitDate,
                    quantity: 1,
                    paymentMethod: 'UPI',
                }),
            });
            const data: { success?: boolean; totalPrice?: number; error?: string } = await res.json();
            if (res.ok && data.success) {
                showStatus(`Reserved ticket for ${ticket.attraction_name} (₹${(data.totalPrice ?? 0).toLocaleString()}). Open My Bookings to manage it.`);
                const tRes = await apiFetch('/api/tickets');
                if (tRes.ok) setTickets(await tRes.json());
            } else {
                showStatus(data.error || FRIENDLY_ERROR);
            }
        } catch {
            showStatus(FRIENDLY_ERROR);
        }
    };

    const perPersonDaily = tier === 'budget' ? 2000 : tier === 'mid' ? 5000 : 12500;
    const totalEstimateInr = days * travelers * perPersonDaily;
    const fx = FX_RATES[currency];
    const convertedAmount = (inrAmount * fx.perInr).toFixed(2);

    const filterLower = exploreFilter.trim().toLowerCase();
    const filteredAttractions = attractions.filter(a =>
        !filterLower || a.name.toLowerCase().includes(filterLower) || a.location.toLowerCase().includes(filterLower) || a.category.toLowerCase().includes(filterLower)
    );
    const filteredHotels = hotels.filter(h =>
        !filterLower || h.name.toLowerCase().includes(filterLower) || h.city.toLowerCase().includes(filterLower) || h.location.toLowerCase().includes(filterLower)
    );
    const filteredTickets = tickets.filter(t =>
        !filterLower || t.attraction_name.toLowerCase().includes(filterLower) || t.city.toLowerCase().includes(filterLower)
    );

    const lastBotIdx = messages.map(m => m.role).lastIndexOf('bot');

    if (!authReady) {
        return (
            <div className="tb-chat-shell" style={{ display: 'grid', placeItems: 'center', minHeight: '100vh' }}>
                <div style={{ color: '#cbd5e1', fontWeight: 600 }}>
                    <i className="fas fa-spinner fa-spin me-2"></i>Checking your session...
                </div>
            </div>
        );
    }

    return (
        <div className={`tb-chat-shell ${theme === 'light' ? 'light' : ''}`}>
            {/* Left Sidebar */}
            <aside className={`tb-sidebar ${showSidebarMobile ? '' : 'hidden-drawer'}`}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <a href="/" className="tb-brand">
                        <div className="tb-brand-icon"><i className="fas fa-compass"></i></div>
                        <span>TravelBuddy AI</span>
                    </a>
                    <button
                        type="button"
                        className="tb-icon-btn tb-mobile-only"
                        onClick={() => setShowSidebarMobile(false)}
                        aria-label="Close sidebar"
                    >
                        <i className="fas fa-times"></i>
                    </button>
                </div>

                <nav className="tb-nav">
                    <a href="/" className="tb-nav-link"><i className="fas fa-home"></i> Home</a>
                    <a href="/explore" className="tb-nav-link"><i className="fas fa-map-marked-alt"></i> Explore</a>
                    <a href="/community" className="tb-nav-link"><i className="fas fa-users"></i> Community</a>
                    <a href="/bookings" className="tb-nav-link"><i className="fas fa-suitcase-rolling"></i> My Bookings</a>
                    <a href="/navigator" className="tb-nav-link"><i className="fas fa-vr-cardboard"></i> AR Navigator (Demo)</a>
                    <button type="button" className="tb-nav-link active"><i className="fas fa-comments"></i> AI Travel Studio</button>
                </nav>

                <div>
                    <div className="tb-sidebar-section-title">Popular Guides</div>
                </div>
                <div className="tb-quick-dests">
                    {QUICK_DESTINATIONS.map(dest => (
                        <button
                            key={dest}
                            type="button"
                            className="tb-quick-dest-btn"
                            onClick={() => void handleSend(`Tell me about ${dest}`)}
                        >
                            <span>{dest}</span>
                            <i className="fas fa-chevron-right" style={{ fontSize: '0.7rem', opacity: 0.6 }}></i>
                        </button>
                    ))}
                </div>

                <button
                    type="button"
                    className="tb-theme-btn"
                    onClick={() => setTheme(prev => (prev === 'dark' ? 'light' : 'dark'))}
                >
                    <i className={`fas fa-${theme === 'dark' ? 'sun' : 'moon'}`}></i>
                    <span>{theme === 'dark' ? 'Switch to Light' : 'Switch to Dark'}</span>
                </button>
            </aside>

            {/* Center Chat Studio */}
            <main className="tb-main">
                <header className="tb-header">
                    <div className="tb-header-left">
                        <button
                            type="button"
                            className="tb-icon-btn tb-mobile-only"
                            onClick={() => setShowSidebarMobile(true)}
                            aria-label="Open menu"
                        >
                            <i className="fas fa-bars"></i>
                        </button>
                        <h1 className="tb-header-title">AI Travel Companion</h1>
                        <span className={`tb-online-pill ${online}`}>
                            <span className="tb-online-dot"></span>
                            {online === 'checking' ? 'Checking...' : online === 'online' ? 'Online' : 'Offline'}
                        </span>
                        {activeTopic && (
                            <span className="tb-topic-pill">
                                <i className="fas fa-map-pin"></i> {activeTopic}
                            </span>
                        )}
                    </div>

                    <div className="tb-header-actions">
                        <button type="button" className="tb-icon-btn" onClick={handleExportChat} title="Save itinerary as PDF">
                            <i className="fas fa-file-pdf"></i>
                            <span className="d-none d-sm-inline">PDF</span>
                        </button>
                        <button type="button" className="tb-icon-btn" onClick={() => void handleClearChat()} title="Clear conversation">
                            <i className="fas fa-rotate-left"></i>
                            <span className="d-none d-sm-inline">Clear</span>
                        </button>
                        <button
                            type="button"
                            className={`tb-icon-btn ${showToolkit ? 'active' : ''}`}
                            onClick={() => setShowToolkit(prev => !prev)}
                            title="Toggle Travel Toolkit"
                        >
                            <i className="fas fa-suitcase-rolling"></i>
                            <span className="d-none d-sm-inline">Toolkit</span>
                        </button>
                    </div>
                </header>

                {bookingStatus && (
                    <div style={{ padding: '0.55rem 1.25rem', background: 'rgba(16,185,129,0.16)', color: '#10b981', fontSize: '0.85rem', fontWeight: 600, borderBottom: '1px solid var(--tb-border)' }}>
                        <i className="fas fa-check-circle me-2"></i>{bookingStatus}
                    </div>
                )}

                <div className="tb-messages">
                    {messages.length <= 1 && (
                        <div className="tb-starter-banner">
                            <div style={{ fontWeight: 700, fontSize: '0.96rem' }}>
                                <i className="fas fa-sparkles me-2" style={{ color: '#06b6d4' }}></i>
                                Try asking anything about Indian travel
                            </div>
                            <div style={{ fontSize: '0.82rem', color: 'var(--tb-muted)', marginTop: '0.2rem' }}>
                                Pick a starter card below or ask follow-up questions like &ldquo;budget?&rdquo;, &ldquo;best time?&rdquo;, or &ldquo;local food?&rdquo;.
                            </div>
                            <div className="tb-starter-grid">
                                {STARTER_PROMPTS.map(p => (
                                    <button
                                        key={p.label}
                                        type="button"
                                        className="tb-starter-card"
                                        onClick={() => void handleSend(p.query)}
                                    >
                                        <i className={`fas ${p.icon}`} style={{ color: '#6366f1' }}></i>
                                        <span>{p.label}</span>
                                    </button>
                                ))}
                            </div>
                        </div>
                    )}

                    {messages.map((m, idx) => (
                        <div key={m.id} className={`tb-msg-row ${m.role}`}>
                            <div className={`tb-avatar ${m.role}`}>
                                {m.role === 'bot' ? <i className="fas fa-robot"></i> : 'You'}
                            </div>
                            <div className="tb-bubble-col">
                                <div className="tb-bubble">
                                    {m.role === 'bot' ? (
                                        <FormattedMessage content={m.content} />
                                    ) : (
                                        <span>{m.content}</span>
                                    )}
                                </div>

                                {m.cards && m.cards.length > 0 && (
                                    <div className="tb-cards-row">
                                        {m.cards.map((c, ci) => (
                                            <div key={ci} className="tb-place-card">
                                                <div className="tb-place-card-top">
                                                    <strong style={{ fontSize: '0.88rem' }}>{c.title}</strong>
                                                    <span className="tb-place-badge">{c.badge}</span>
                                                </div>
                                                <div style={{ fontSize: '0.78rem', color: 'var(--tb-muted)' }}>{c.subtitle}</div>
                                                <div style={{ fontSize: '0.77rem' }}>
                                                    {c.rating != null && <span className="me-2">⭐ {c.rating}</span>}
                                                    {c.price != null && c.price > 0 && <span>₹{c.price.toLocaleString()}</span>}
                                                </div>
                                                <div style={{ fontSize: '0.75rem', color: 'var(--tb-muted)' }}>{c.details}</div>
                                                <div className="tb-place-card-actions">
                                                    <button
                                                        type="button"
                                                        className="tb-mini-btn"
                                                        onClick={() => void handleSend(`Tell me about ${c.title}`)}
                                                    >
                                                        Ask details
                                                    </button>
                                                    <a
                                                        className="tb-mini-btn"
                                                        href={`https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(c.title + ' ' + c.subtitle)}`}
                                                        target="_blank"
                                                        rel="noreferrer"
                                                    >
                                                        Map ↗
                                                    </a>
                                                </div>
                                            </div>
                                        ))}
                                    </div>
                                )}

                                <div className="tb-msg-meta">
                                    <span>{m.timestamp}</span>
                                    {m.role === 'bot' && (
                                        <>
                                            <button
                                                type="button"
                                                className="tb-msg-action"
                                                onClick={() => void handleCopy(m.id, m.content)}
                                            >
                                                <i className={`fas fa-${copiedId === m.id ? 'check' : 'copy'} me-1`}></i>
                                                {copiedId === m.id ? 'Copied' : 'Copy'}
                                            </button>
                                            <button
                                                type="button"
                                                className="tb-msg-action"
                                                onClick={() => handleSaveReply(m)}
                                            >
                                                <i className="fas fa-bookmark me-1"></i>Save
                                            </button>
                                        </>
                                    )}
                                </div>

                                {idx === lastBotIdx && m.suggestions && m.suggestions.length > 0 && !loading && (
                                    <div className="tb-suggestions">
                                        {m.suggestions.map(s => (
                                            <button
                                                key={s}
                                                type="button"
                                                className="tb-chip"
                                                onClick={() => void handleSend(s)}
                                            >
                                                {s}
                                            </button>
                                        ))}
                                    </div>
                                )}
                            </div>
                        </div>
                    ))}

                    {loading && (
                        <div className="tb-msg-row bot">
                            <div className="tb-avatar bot"><i className="fas fa-robot"></i></div>
                            <div className="tb-bubble-col">
                                <div className="tb-bubble">
                                    <div className="tb-typing"><span></span><span></span><span></span></div>
                                </div>
                            </div>
                        </div>
                    )}
                    <div ref={messagesEndRef} />
                </div>

                <div className="tb-composer">
                    <div className="tb-composer-box">
                        <input
                            type="text"
                            className="tb-composer-input"
                            placeholder={activeTopic ? `Ask about ${activeTopic} (budget, food, best time) or any place in India...` : 'Ask about any destination, itinerary, budget, food, hotels, or visa...'}
                            value={input}
                            onChange={(e) => setInput(e.target.value)}
                            onKeyDown={(e) => {
                                if (e.key === 'Enter' && !e.shiftKey) {
                                    e.preventDefault();
                                    void handleSend();
                                }
                            }}
                        />
                        <button
                            type="button"
                            className={`tb-mic-btn ${listening ? 'listening' : ''}`}
                            onClick={handleVoiceInput}
                            title="Voice input"
                            aria-label="Voice input"
                        >
                            <i className={`fas fa-${listening ? 'microphone-slash' : 'microphone'}`}></i>
                        </button>
                        <button
                            type="button"
                            className="tb-send-btn"
                            onClick={() => void handleSend()}
                            disabled={loading || !input.trim()}
                            aria-label="Send message"
                        >
                            <i className="fas fa-paper-plane"></i>
                        </button>
                    </div>
                </div>
            </main>

            {/* Right Interactive Travel Toolkit */}
            {showToolkit && (
                <aside className="tb-toolkit">
                    <div className="tb-toolkit-tabs">
                        <button
                            type="button"
                            className="tb-toolkit-close"
                            onClick={() => setShowToolkit(false)}
                            aria-label="Close toolkit"
                        >
                            <i className="fas fa-times"></i>
                        </button>
                        <button
                            type="button"
                            className={`tb-tab-btn ${toolkitTab === 'explore' ? 'active' : ''}`}
                            onClick={() => setToolkitTab('explore')}
                        >
                            Explore & Book
                        </button>
                        <button
                            type="button"
                            className={`tb-tab-btn ${toolkitTab === 'budget' ? 'active' : ''}`}
                            onClick={() => setToolkitTab('budget')}
                        >
                            Budget & FX
                        </button>
                        <button
                            type="button"
                            className={`tb-tab-btn ${toolkitTab === 'saved' ? 'active' : ''}`}
                            onClick={() => setToolkitTab('saved')}
                        >
                            Saved & SOS
                        </button>
                    </div>

                    <div className="tb-toolkit-body">
                        {toolkitTab === 'explore' && (
                            <>
                                <input
                                    type="text"
                                    className="tb-input-sm"
                                    placeholder="Filter city, place, or category..."
                                    value={exploreFilter}
                                    onChange={(e) => setExploreFilter(e.target.value)}
                                />
                                <p className="tb-demo-note">Demo project — bookings and payments are simulated.</p>
                                <div className="tb-filter-row">
                                    <button type="button" className={`tb-chip ${exploreType === 'attractions' ? 'active' : ''}`} onClick={() => setExploreType('attractions')}>Places</button>
                                    <button type="button" className={`tb-chip ${exploreType === 'hotels' ? 'active' : ''}`} onClick={() => setExploreType('hotels')}>Hotels</button>
                                    <button type="button" className={`tb-chip ${exploreType === 'tickets' ? 'active' : ''}`} onClick={() => setExploreType('tickets')}>Tickets</button>
                                </div>

                                {exploreType === 'attractions' && filteredAttractions.slice(0, 8).map(a => (
                                    <div key={a.attr_id} className="tb-panel-card">
                                        <div className="tb-place-card-top">
                                            <strong style={{ fontSize: '0.88rem' }}>{a.name}</strong>
                                            <span className="tb-place-badge">{a.category}</span>
                                        </div>
                                        <div style={{ fontSize: '0.78rem', color: 'var(--tb-muted)' }}>{a.location}</div>
                                        <div style={{ fontSize: '0.78rem' }}>⭐ {a.rating} • {a.timings} • {a.entry_fee > 0 ? `₹${a.entry_fee}` : 'Free'}</div>
                                        <div className="tb-place-card-actions">
                                            <button type="button" className="tb-primary-sm" onClick={() => void handleSend(`Tell me about ${a.name}`)}>
                                                Ask AI
                                            </button>
                                            <a className="tb-mini-btn" href={`https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(a.name + ' ' + a.location)}`} target="_blank" rel="noreferrer">
                                                Map ↗
                                            </a>
                                        </div>
                                    </div>
                                ))}

                                {exploreType === 'hotels' && (
                                    <div className="tb-panel-card">
                                        <div className="tb-booking-grid">
                                            <label>Check-in
                                                <input type="date" value={hotelCheckIn} onChange={(e) => setHotelCheckIn(e.target.value)} />
                                            </label>
                                            <label>Check-out
                                                <input type="date" value={hotelCheckOut} onChange={(e) => setHotelCheckOut(e.target.value)} />
                                            </label>
                                            <label>Guests
                                                <input type="number" min={1} max={10} value={hotelGuests} onChange={(e) => setHotelGuests(Math.min(10, Math.max(1, Number(e.target.value) || 1)))} />
                                            </label>
                                            <label>Rooms
                                                <input type="number" min={1} max={5} value={hotelRooms} onChange={(e) => setHotelRooms(Math.min(5, Math.max(1, Number(e.target.value) || 1)))} />
                                            </label>
                                        </div>
                                        <div style={{ fontSize: '0.74rem', color: 'var(--tb-muted)' }}>
                                            {hotelNights > 0
                                                ? `${hotelNights} night${hotelNights === 1 ? '' : 's'} • ${hotelGuests} guest(s) • ${hotelRooms} room(s)`
                                                : 'Check-out date must be after check-in date.'}
                                        </div>
                                    </div>
                                )}

                                {exploreType === 'hotels' && filteredHotels.slice(0, 8).map(h => (
                                    <div key={h.hotel_id} className="tb-panel-card">
                                        <div className="tb-place-card-top">
                                            <strong style={{ fontSize: '0.88rem' }}>{h.name}</strong>
                                            <span className="tb-place-badge">₹{h.price_per_night.toLocaleString()}</span>
                                        </div>
                                        <div style={{ fontSize: '0.78rem', color: 'var(--tb-muted)' }}>{h.location}, {h.city}</div>
                                        <div style={{ fontSize: '0.78rem' }}>⭐ {h.rating} • {h.available_rooms} rooms left</div>
                                        <div className="tb-place-card-actions">
                                            <button
                                                type="button"
                                                className="tb-primary-sm"
                                                disabled={hotelNights < 1 || h.available_rooms < hotelRooms}
                                                onClick={() => void handleQuickBookHotel(h)}
                                            >
                                                Book ₹{(h.price_per_night * hotelNights * hotelRooms).toLocaleString()}
                                            </button>
                                            <button type="button" className="tb-mini-btn" onClick={() => void handleSend(`Tell me about ${h.name}`)}>
                                                Details
                                            </button>
                                        </div>
                                    </div>
                                ))}

                                {exploreType === 'tickets' && filteredTickets.slice(0, 8).map(t => (
                                    <div key={t.ticket_id} className="tb-panel-card">
                                        <div className="tb-place-card-top">
                                            <strong style={{ fontSize: '0.88rem' }}>{t.attraction_name}</strong>
                                            <span className="tb-place-badge">₹{t.ticket_price}</span>
                                        </div>
                                        <div style={{ fontSize: '0.78rem', color: 'var(--tb-muted)' }}>{t.location}, {t.city}</div>
                                        <div style={{ fontSize: '0.78rem' }}>{t.opening_time} – {t.closing_time} • {t.available_slots} slots</div>
                                        <div className="tb-place-card-actions">
                                            <button type="button" className="tb-primary-sm" onClick={() => void handleQuickBookTicket(t)}>
                                                Reserve Ticket
                                            </button>
                                        </div>
                                    </div>
                                ))}
                            </>
                        )}

                        {toolkitTab === 'budget' && (
                            <>
                                <div className="tb-panel-card">
                                    <strong style={{ fontSize: '0.92rem' }}><i className="fas fa-calculator me-2"></i>India Trip Cost Estimator</strong>
                                    <label style={{ fontSize: '0.78rem', color: 'var(--tb-muted)' }}>Days: {days}</label>
                                    <input type="range" min={1} max={21} value={days} onChange={(e) => setDays(Number(e.target.value))} />
                                    <label style={{ fontSize: '0.78rem', color: 'var(--tb-muted)' }}>Travelers: {travelers}</label>
                                    <input type="range" min={1} max={10} value={travelers} onChange={(e) => setTravelers(Number(e.target.value))} />
                                    <label style={{ fontSize: '0.78rem', color: 'var(--tb-muted)' }}>Travel Style</label>
                                    <select className="tb-select-sm" value={tier} onChange={(e) => setTier(e.target.value as 'budget' | 'mid' | 'luxury')}>
                                        <option value="budget">Backpacker (₹2,000/day)</option>
                                        <option value="mid">Mid-Range (₹5,000/day)</option>
                                        <option value="luxury">Luxury (₹12,500/day)</option>
                                    </select>
                                    <div style={{ marginTop: '0.4rem', padding: '0.65rem', borderRadius: 9, background: 'var(--tb-chip-bg)', textAlign: 'center' }}>
                                        <div style={{ fontSize: '0.74rem', color: 'var(--tb-muted)' }}>Estimated Total</div>
                                        <div style={{ fontSize: '1.25rem', fontWeight: 700 }}>₹{totalEstimateInr.toLocaleString()}</div>
                                        <div style={{ fontSize: '0.75rem', color: 'var(--tb-muted)' }}>
                                            ≈ ${(totalEstimateInr * FX_RATES.USD.perInr).toFixed(0)} USD
                                        </div>
                                    </div>
                                </div>

                                <div className="tb-panel-card">
                                    <strong style={{ fontSize: '0.92rem' }}><i className="fas fa-coins me-2"></i>Quick INR Converter</strong>
                                    <input
                                        type="number"
                                        className="tb-input-sm"
                                        value={inrAmount}
                                        min={0}
                                        onChange={(e) => setInrAmount(Math.max(0, Number(e.target.value)))}
                                    />
                                    <select className="tb-select-sm" value={currency} onChange={(e) => setCurrency(e.target.value as 'USD' | 'EUR' | 'GBP' | 'AED')}>
                                        <option value="USD">USD ($)</option>
                                        <option value="EUR">EUR (€)</option>
                                        <option value="GBP">GBP (£)</option>
                                        <option value="AED">AED</option>
                                    </select>
                                    <div style={{ fontSize: '1.05rem', fontWeight: 700, textAlign: 'center', paddingTop: '0.25rem' }}>
                                        ₹{inrAmount.toLocaleString()} ≈ {fx.symbol}{convertedAmount} {currency}
                                    </div>
                                </div>
                            </>
                        )}

                        {toolkitTab === 'saved' && (
                            <>
                                <div className="tb-panel-card">
                                    <strong style={{ fontSize: '0.92rem' }}><i className="fas fa-phone-volume me-2" style={{ color: '#f43f5e' }}></i>India Tourist SOS Helplines</strong>
                                    <div className="tb-sos-item"><span>National Emergency</span><span className="tb-sos-num">112</span></div>
                                    <div className="tb-sos-item"><span>Incredible India Helpline</span><span className="tb-sos-num">1363</span></div>
                                    <div className="tb-sos-item"><span>Medical / Ambulance</span><span className="tb-sos-num">108</span></div>
                                    <div className="tb-sos-item"><span>Railway Inquiry</span><span className="tb-sos-num">139</span></div>
                                    <div className="tb-sos-item"><span>Women Helpline</span><span className="tb-sos-num">1091</span></div>
                                </div>

                                <div className="tb-sidebar-section-title" style={{ padding: 0 }}>Saved Guides ({savedItems.length})</div>
                                {savedItems.length === 0 ? (
                                    <div className="tb-panel-card" style={{ fontSize: '0.82rem', color: 'var(--tb-muted)' }}>
                                        Click <strong>Save</strong> under any bot response to bookmark itineraries and travel tips here.
                                    </div>
                                ) : (
                                    savedItems.map(item => (
                                        <div key={item.id} className="tb-panel-card">
                                            <div className="tb-place-card-top">
                                                <strong style={{ fontSize: '0.84rem' }}>{item.title}</strong>
                                                <button type="button" className="tb-msg-action" onClick={() => handleDeleteSaved(item.id)} aria-label="Remove saved">
                                                    <i className="fas fa-trash"></i>
                                                </button>
                                            </div>
                                            <div style={{ fontSize: '0.74rem', color: 'var(--tb-muted)' }}>Saved at {item.savedAt}</div>
                                            <div className="tb-saved-actions">
                                                <button type="button" className="tb-mini-btn" onClick={() => handlePdfSaved(item)}>
                                                    <i className="fas fa-file-pdf me-1"></i>PDF
                                                </button>
                                                <button type="button" className="tb-mini-btn" onClick={() => void handleShareSaved(item)}>
                                                    <i className="fas fa-share-nodes me-1"></i>Share
                                                </button>
                                                <button type="button" className="tb-mini-btn" onClick={() => handleDeleteSaved(item.id)}>
                                                    <i className="fas fa-trash me-1"></i>Delete
                                                </button>
                                            </div>
                                            {shareLinks[item.id] && (
                                                <a className="tb-share-link" href={shareLinks[item.id]} target="_blank" rel="noreferrer">{shareLinks[item.id]}</a>
                                            )}
                                        </div>
                                    ))
                                )}
                            </>
                        )}
                    </div>
                </aside>
            )}
        </div>
    );
};

export default Chatbot;
