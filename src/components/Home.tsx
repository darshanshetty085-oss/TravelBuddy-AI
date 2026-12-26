import { useEffect, useState, type MouseEvent } from 'react';
import { PROFILE } from '../config';
import { readStoredAuth, loginUrl } from '../lib/auth';
import './Home.css';

interface WeatherCard {
    city: string;
    temp: number;
    wind: number;
    label: string;
    icon: string;
}

const WEATHER_CITIES = [
    { city: 'New Delhi', lat: 28.6139, lon: 77.2090 },
    { city: 'Mumbai', lat: 19.0760, lon: 72.8777 },
    { city: 'Jaipur', lat: 26.9124, lon: 75.7873 },
    { city: 'Kochi', lat: 9.9312, lon: 76.2673 },
    { city: 'Manali', lat: 32.2396, lon: 77.1887 },
];

function describeWeather(code: number): { label: string; icon: string } {
    if (code === 0) return { label: 'Clear sky', icon: 'fa-sun' };
    if (code <= 3) return { label: code === 1 ? 'Mostly clear' : 'Partly cloudy', icon: 'fa-cloud-sun' };
    if (code === 45 || code === 48) return { label: 'Fog', icon: 'fa-smog' };
    if (code >= 51 && code <= 57) return { label: 'Drizzle', icon: 'fa-cloud-rain' };
    if (code >= 61 && code <= 67) return { label: 'Rain', icon: 'fa-cloud-showers-heavy' };
    if (code >= 71 && code <= 77) return { label: 'Snow', icon: 'fa-snowflake' };
    if (code >= 80 && code <= 82) return { label: 'Showers', icon: 'fa-cloud-rain' };
    if (code === 85 || code === 86) return { label: 'Snow showers', icon: 'fa-snowflake' };
    if (code >= 95) return { label: 'Thunderstorm', icon: 'fa-cloud-bolt' };
    return { label: 'Cloudy', icon: 'fa-cloud' };
}

const Home: React.FC = () => {
    const [scrolled, setScrolled] = useState(false);
    const [menuOpen, setMenuOpen] = useState(false);
    const [search, setSearch] = useState('');
    const [weather, setWeather] = useState<WeatherCard[]>([]);
    const [weatherState, setWeatherState] = useState<'loading' | 'ready' | 'error'>('loading');
    const [userName] = useState<string>(() => readStoredAuth()?.user.name ?? '');

    useEffect(() => {
        const handleScroll = () => {
            setScrolled(window.scrollY > 50);
        };
        window.addEventListener('scroll', handleScroll);
        return () => window.removeEventListener('scroll', handleScroll);
    }, []);

    useEffect(() => {
        let active = true;
        const loadWeather = async () => {
            try {
                const lats = WEATHER_CITIES.map(c => c.lat).join(',');
                const lons = WEATHER_CITIES.map(c => c.lon).join(',');
                const res = await fetch(
                    `https://api.open-meteo.com/v1/forecast?latitude=${lats}&longitude=${lons}&current=temperature_2m,weather_code,wind_speed_10m&timezone=auto`
                );
                if (!res.ok) throw new Error(`HTTP ${res.status}`);
                const data: unknown = await res.json();
                const rows = Array.isArray(data) ? data : [data];
                const cards: WeatherCard[] = [];
                rows.forEach((row, idx) => {
                    const current = (row as { current?: { temperature_2m?: number; weather_code?: number; wind_speed_10m?: number } }).current;
                    const city = WEATHER_CITIES[idx]?.city;
                    if (!city || !current || typeof current.temperature_2m !== 'number') return;
                    const desc = describeWeather(current.weather_code ?? 0);
                    cards.push({
                        city,
                        temp: Math.round(current.temperature_2m),
                        wind: Math.round(current.wind_speed_10m ?? 0),
                        label: desc.label,
                        icon: desc.icon,
                    });
                });
                if (!active) return;
                if (cards.length === 0) throw new Error('No weather data');
                setWeather(cards);
                setWeatherState('ready');
            } catch {
                if (active) setWeatherState('error');
            }
        };
        void loadWeather();
        return () => { active = false; };
    }, []);

    const navigateToChat = (query?: string) => {
        if (query) {
            sessionStorage.setItem('exploreQuery', query);
            sessionStorage.setItem('autoSendQuery', 'true');
        }
        // The AI chat needs a login. Send visitors to the login page first.
        if (!readStoredAuth()) {
            window.location.href = loginUrl('/chat');
            return;
        }
        window.history.pushState({}, '', '/chat');
    };

    const startJourney = (e: MouseEvent<HTMLAnchorElement>) => {
        e.preventDefault();
        setMenuOpen(false);
        navigateToChat();
    };

    const openExplore = (q?: string) => {
        window.history.pushState({}, '', q ? `/explore?q=${encodeURIComponent(q)}` : '/explore');
    };

    return (
        <div className="home-container">
            {/* Navigation */}
            <nav className={`navbar ${scrolled ? 'scrolled' : ''} ${menuOpen ? 'menu-open' : ''}`}>
                <div className="nav-container">
                    <a href="/" className="logo-container">
                        <div className="logo-icon">
                            <i className="fas fa-compass"></i>
                        </div>
                        <span className="logo-text">TravelBuddy AI</span>
                    </a>

                    <button
                        type="button"
                        className="nav-toggle"
                        aria-label={menuOpen ? 'Close menu' : 'Open menu'}
                        aria-expanded={menuOpen}
                        onClick={() => setMenuOpen(prev => !prev)}
                    >
                        <i className={`fas fa-${menuOpen ? 'times' : 'bars'}`}></i>
                    </button>

                    <div className="nav-drawer">
                        <div className="nav-menu">
                            <a href="/explore" className="nav-item" onClick={() => setMenuOpen(false)}>Destinations</a>
                            <a href="/chat" className="nav-item" onClick={(e) => { e.preventDefault(); setMenuOpen(false); navigateToChat('Golden Triangle Tour Delhi Agra Jaipur'); }}>Itineraries</a>
                            <a href="/chat" className="nav-item" onClick={(e) => { e.preventDefault(); setMenuOpen(false); navigateToChat('What are the best food destinations in India?'); }}>Food</a>
                            <a href="/navigator" className="nav-item" onClick={() => setMenuOpen(false)}>AR Navigator (Demo)</a>
                            <a href="/community" className="nav-item" onClick={() => setMenuOpen(false)}>Community</a>
                            <a href="/bookings" className="nav-item" onClick={() => setMenuOpen(false)}>My Bookings</a>
                        </div>

                        <div className="nav-actions">
                            <form className="search-box" onSubmit={(e) => { e.preventDefault(); setMenuOpen(false); openExplore(search.trim()); }}>
                                <i className="fas fa-search"></i>
                                <input
                                    type="text"
                                    placeholder="Search experiences..."
                                    value={search}
                                    onChange={(e) => setSearch(e.target.value)}
                                />
                            </form>
                            <a href={userName ? '/login' : '/login.html'} className="nav-item nav-login" onClick={() => setMenuOpen(false)}>
                                {userName ? `Hi, ${userName.split(' ')[0]}` : 'Login'}
                            </a>
                            <a href={userName ? '/chat' : loginUrl('/chat')} className="btn-get-started" onClick={(e) => { e.preventDefault(); setMenuOpen(false); navigateToChat(); }}>Get Started</a>
                        </div>
                    </div>
                </div>
            </nav>

            {/* Hero Section */}
            <section className="hero">
                <div className="hero-bg"></div>
                <div className="hero-overlay"></div>

                <div className="hero-content">
                    <div className="ai-badge">
                        <i className="fas fa-sparkles"></i>
                        AI-Powered Tourist Guide for India
                    </div>
                    <h1>AI-Curated Journeys.<br />Your India, Perfectly Planned.</h1>
                    <p>Unlock local insights, day-by-day itineraries, budget estimates, and practical tips for an unforgettable Indian adventure.</p>

                    <div className="hero-btns">
                        <a href="/chat" className="btn-glow" onClick={startJourney}>
                            Start Your AI Journey <i className="fas fa-arrow-right"></i>
                        </a>
                        <a href="/navigator" className="btn-outline">
                            <i className="fas fa-vr-cardboard"></i> AR Guide (Demo)
                        </a>
                    </div>

                    <div className="ai-atlas-container">
                        <img src="/static/images/ai_atlas.png" alt="AI Atlas" className="ai-atlas-img" />
                        <div className="ai-atlas-label">AI Atlas</div>
                    </div>
                </div>
            </section>

            {/* Features Section */}
            <section className="features">
                <div className="section-tag" style={{ textAlign: 'center' }}>Everything You Need</div>
                <h2 style={{ textAlign: 'center' }}>Your Complete Travel Companion</h2>

                <div className="features-grid">
                    {[
                        { icon: 'map-marked-alt', title: 'Place Discovery', desc: 'Temples, beaches, mountains, wildlife & more across India with photos and AI-powered suggestions.' },
                        { icon: 'route', title: 'Itinerary', desc: 'Day-by-day trip plans tailored to your interests, duration, and season.' },
                        { icon: 'rupee-sign', title: 'Budget', desc: 'Cost estimates for stay, food and transport in INR, with a quick currency converter.' },
                        { icon: 'poo-storm', title: 'Weather', desc: 'Live temperatures for major cities and the best season to visit each destination.' },
                        { icon: 'utensils', title: 'Food & Culture', desc: 'Discover local cuisine, vibrant festivals, customs and hidden gems.' },
                        { icon: 'vr-cardboard', title: 'AR Navigator (Demo)', desc: 'Demo camera overlay with sample Mumbai attractions. Distances are fixed example values, not live GPS.' },
                    ].map((f, i) => (
                        <div className="feature-card" key={i}>
                            <div className="f-icon"><i className={`fas fa-${f.icon}`}></i></div>
                            <h3>{f.title}</h3>
                            <p>{f.desc}</p>
                        </div>
                    ))}
                </div>
            </section>

            {/* Weather Section */}
            <section className="weather-map">
                <div className="weather-content">
                    <div className="weather-copy">
                        <div className="section-tag">Live Travel Weather</div>
                        <h2>Intelligent Climate Monitoring</h2>
                        <p>Live weather for major Indian cities. Ask the chat guide about the best season for any destination.</p>
                    </div>

                    <div className="weather-panel">
                        {weatherState === 'loading' && (
                            <div className="weather-grid" aria-label="Loading weather">
                                {WEATHER_CITIES.map(c => (
                                    <div className="weather-card weather-skeleton" key={c.city}>
                                        <span className="weather-city">{c.city}</span>
                                        <span className="weather-temp">--°C</span>
                                    </div>
                                ))}
                            </div>
                        )}
                        {weatherState === 'ready' && (
                            <div className="weather-grid">
                                {weather.map(w => (
                                    <div className="weather-card" key={w.city}>
                                        <span className="weather-city">{w.city}</span>
                                        <span className="weather-temp"><i className={`fas ${w.icon}`}></i> {w.temp}°C</span>
                                        <span className="weather-meta">{w.label} • Wind {w.wind} km/h</span>
                                    </div>
                                ))}
                            </div>
                        )}
                        {weatherState === 'error' && (
                            <div className="weather-fallback">
                                <i className="fas fa-cloud-sun"></i>
                                <div>
                                    <strong>Live weather is not available right now.</strong>
                                    <p>Best time for most of India: October to March. Check again later or ask the AI guide about the season for your destination.</p>
                                </div>
                            </div>
                        )}
                    </div>
                </div>
            </section>

            {/* Destinations Section */}
            <section className="destinations">
                <div className="section-tag">Popular Destinations</div>
                <h2>India Awaits You</h2>

                <div className="destinations-row">
                    {[
                        { name: 'Taj Mahal, Agra', tag: 'Heritage', img: '/static/images/dest_taj_mahal.jpg', credit: 'Wikimedia Commons', query: 'Tell me about Taj Mahal, Agra' },
                        { name: 'Kerala Backwaters', tag: 'Nature', img: '/static/images/dest_kerala.jpg', credit: 'Wikimedia Commons', query: 'Tell me about Kerala Backwaters' },
                        { name: 'Jaipur Pink City', tag: 'Culture & Markets', img: '/static/images/dest_jaipur.jpg', credit: 'Wikimedia Commons', query: 'Tell me about Jaipur Pink City' },
                        { name: 'Manali Valley', tag: 'Adventure', img: '/static/images/dest_manali.jpg', credit: 'Wikimedia Commons', query: 'Tell me about Manali Valley' },
                        { name: 'Leh-Ladakh', tag: 'Mountains & Culture', img: '/static/images/dest_leh.jpg', credit: 'Wikimedia Commons', query: 'Tell me about Leh-Ladakh' },
                    ].map((d, i) => (
                        <div className="dest-card" key={i} onClick={() => navigateToChat(d.query)}>
                            <img src={d.img} alt={d.name} loading="lazy" />
                            <div className="dest-overlay">
                                <div className="dest-tag">{d.tag}</div>
                                <div className="dest-name">{d.name}</div>
                            </div>
                        </div>
                    ))}
                </div>
            </section>

            {/* About the Developer */}
            <section className="developer-section" id="developer" aria-labelledby="developer-heading">
                <div className="developer-card">
                    <div className="developer-avatar" aria-hidden="true">DS</div>
                    <div className="developer-info">
                        <div className="section-tag">About the Developer</div>
                        <h2 id="developer-heading">{PROFILE.name}</h2>
                        <p className="developer-role">{PROFILE.role}</p>
                        <p className="developer-bio">{PROFILE.bio}</p>
                        <div className="developer-links">
                            <a href={PROFILE.github} target="_blank" rel="noreferrer" className="developer-link">
                                <i className="fab fa-github"></i> GitHub
                            </a>
                            {PROFILE.linkedin && (
                                <a href={PROFILE.linkedin} target="_blank" rel="noreferrer" className="developer-link">
                                    <i className="fab fa-linkedin"></i> LinkedIn
                                </a>
                            )}
                            <a href={PROFILE.resume} target="_blank" rel="noreferrer" className="developer-link">
                                <i className="fas fa-file-lines"></i> Resume
                            </a>
                            <a href={`mailto:${PROFILE.email}`} className="developer-link">
                                <i className="fas fa-envelope"></i> {PROFILE.email}
                            </a>
                        </div>
                    </div>
                </div>
            </section>

            {/* CTA Section */}
            <section className="cta">
                <div className="cta-overlay"></div>
                <div className="cta-inner">
                    <h2>Ready to Experience Your Ideal India?</h2>
                    <p>Plan your next trip with a guide that knows every city on your list.</p>
                    <a href="/chat" className="btn-glow" onClick={startJourney}>
                        Open Your Free AI Guide <i className="fas fa-wand-magic-sparkles"></i>
                    </a>
                </div>
            </section>

            {/* Footer */}
            <footer className="footer">
                <div className="footer-top">
                    <a href="/" className="logo-container">
                        <div className="logo-icon"><i className="fas fa-compass"></i></div>
                        <span className="logo-text">TravelBuddy AI</span>
                    </a>
                    <nav className="footer-links" aria-label="Footer">
                        <a href="/about">About</a>
                        <a href="/#developer">Developer</a>
                        <a href="/privacy">Privacy</a>
                        <a href="/terms">Terms</a>
                        <a href="/contact">Contact</a>
                        {PROFILE.github && <a href={PROFILE.github} target="_blank" rel="noreferrer">GitHub</a>}
                        {PROFILE.linkedin && <a href={PROFILE.linkedin} target="_blank" rel="noreferrer">LinkedIn</a>}
                        {PROFILE.resume && <a href={PROFILE.resume} target="_blank" rel="noreferrer">Resume</a>}
                    </nav>
                </div>
                <div className="footer-copy">
                    <p>&copy; {new Date().getFullYear()} TravelBuddy AI &mdash; Built with React, TypeScript &amp; Java Spring Boot</p>
                </div>
            </footer>
        </div>
    );
};

export default Home;
