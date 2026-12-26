import SiteHeader from './SiteHeader';
import SiteFooter from './SiteFooter';
import { PROFILE } from '../config';
import './SubPages.css';

type InfoKey = 'about' | 'privacy' | 'terms' | 'contact';

const TITLES: Record<InfoKey, string> = {
    about: 'About TravelBuddy AI',
    privacy: 'Privacy Policy',
    terms: 'Terms of Use',
    contact: 'Contact',
};

const ProfileLinks: React.FC = () => {
    const links = [
        { href: PROFILE.github, label: 'GitHub', icon: 'fa-brands fa-github' },
        { href: PROFILE.linkedin, label: 'LinkedIn', icon: 'fa-brands fa-linkedin' },
        { href: PROFILE.resume, label: 'Resume (PDF)', icon: 'fa-regular fa-file-lines' },
        { href: PROFILE.email ? `mailto:${PROFILE.email}` : '', label: PROFILE.email, icon: 'fa-regular fa-envelope' },
    ].filter(l => l.href);
    if (links.length === 0) return null;
    return (
        <div className="sub-actions" style={{ marginTop: '0.8rem' }}>
            {links.map(l => (
                <a
                    key={l.label}
                    href={l.href}
                    className="sub-btn sub-btn-ghost"
                    target={l.href.startsWith('mailto:') ? undefined : '_blank'}
                    rel={l.href.startsWith('mailto:') ? undefined : 'noreferrer'}
                >
                    <i className={l.icon}></i> {l.label}
                </a>
            ))}
        </div>
    );
};

const InfoPage: React.FC<{ page: InfoKey }> = ({ page }) => {
    return (
        <div className="subpage">
            <SiteHeader />
            <main className="sub-wrap narrow">
                <h1 className="sub-title">{TITLES[page]}</h1>

                {page === 'about' && (
                    <div className="sub-card info-card">
                        <p className="sub-desc">
                            TravelBuddy AI is an India-focused travel companion. It answers trip questions with a
                            retrieval-augmented chat guide, lets you explore places, hotels and tickets, book stays
                            with real dates and guest counts, pay by UPI in a demo checkout, and share saved
                            itineraries as a PDF or a link.
                        </p>
                        <h2 className="sub-section-title">What is inside</h2>
                        <ul className="info-list">
                            <li><strong>AI Travel Studio</strong> &mdash; contextual chat with guides for 30+ destinations, a budget calculator, currency converter and saved itineraries.</li>
                            <li><strong>Explore India</strong> &mdash; places, hotels and tickets with search, city filter and sorting by price or rating.</li>
                            <li><strong>My Bookings</strong> &mdash; hotel stays with check-in and check-out dates, ticket bookings, and cancel with inventory restore.</li>
                            <li><strong>Traveler Community</strong> &mdash; reviews with helpful votes.</li>
                            <li><strong>AR Navigator (demo)</strong> &mdash; camera overlay with sample Mumbai attractions. Distances are fixed example values, not live GPS.</li>
                            <li><strong>Admin dashboard</strong> &mdash; role-protected overview of users, bookings and reviews.</li>
                        </ul>
                        <h2 className="sub-section-title">Tech stack</h2>
                        <ul className="info-list">
                            <li><strong>Frontend:</strong> React 19, TypeScript, Vite, plain CSS</li>
                            <li><strong>Backend:</strong> Java 21, Spring Boot 3.4, Spring JDBC, Spring Cache</li>
                            <li><strong>Data:</strong> SQLite locally, PostgreSQL with pgvector in Docker</li>
                            <li><strong>Security:</strong> JWT tokens with BCrypt password hashing and role claims</li>
                            <li><strong>AI:</strong> TF-IDF retrieval over curated guides, agent-style tools and an MCP JSON-RPC server</li>
                            <li><strong>Docs &amp; tests:</strong> Swagger UI (OpenAPI), JUnit 5 with MockMvc, Docker Compose</li>
                        </ul>
                        <h2 className="sub-section-title">About the developer</h2>
                        <p className="sub-desc">
                            <strong>{PROFILE.name}</strong>
                            <br />
                            <span className="sub-muted">{PROFILE.role}</span>
                            {PROFILE.location ? ` • ${PROFILE.location}` : ''}
                        </p>
                        <p className="sub-desc">{PROFILE.bio}</p>
                        <ProfileLinks />
                    </div>
                )}

                {page === 'privacy' && (
                    <div className="sub-card info-card">
                        <p className="sub-desc">This page explains what TravelBuddy AI stores and why. It is a demo project, not a commercial service.</p>
                        <h2 className="sub-section-title">What we store</h2>
                        <ul className="info-list">
                            <li><strong>Account:</strong> your name, email and a BCrypt hash of your password. Plain passwords are never stored.</li>
                            <li><strong>Bookings and reviews:</strong> hotel bookings, ticket bookings and reviews that you create.</li>
                            <li><strong>Shared itineraries:</strong> the title and text you choose to share by link.</li>
                            <li><strong>Browser storage:</strong> your login token, chat messages and saved guides stay in your browser's local storage on this device.</li>
                        </ul>
                        <h2 className="sub-section-title">What we do not do</h2>
                        <ul className="info-list">
                            <li>No analytics, advertising or tracking scripts are loaded by this app.</li>
                            <li>No real payment is processed. The UPI checkout is a local demo.</li>
                            <li>Data is not sold or shared with third parties.</li>
                            <li>Weather data on the home page is fetched from Open-Meteo using only the city coordinates.</li>
                        </ul>
                        <h2 className="sub-section-title">Your choices</h2>
                        <p className="sub-desc">
                            You can clear your saved data at any time by logging out and clearing site data in your browser.
                            To delete an account or a shared itinerary, contact the developer through the Contact page.
                        </p>
                    </div>
                )}

                {page === 'terms' && (
                    <div className="sub-card info-card">
                        <p className="sub-desc">By using TravelBuddy AI, you agree to these simple rules.</p>
                        <h2 className="sub-section-title">Demo service</h2>
                        <ul className="info-list">
                            <li>TravelBuddy AI is a portfolio and learning project. Bookings, payments and cancellations are simulated and do not create a real reservation or charge.</li>
                            <li>Prices, availability, weather and AI answers are for planning only. Check official sources before you travel or pay.</li>
                            <li>Do not enter real payment details. The checkout is a demo only.</li>
                        </ul>
                        <h2 className="sub-section-title">Content and conduct</h2>
                        <ul className="info-list">
                            <li>You keep ownership of the reviews and itineraries you write. Do not post abusive or illegal content.</li>
                            <li>Shared itinerary links are public to anyone who has the link.</li>
                            <li>Photos of places come from Wikimedia Commons and Unsplash under their own licences; hotel photos are illustrative.</li>
                        </ul>
                        <h2 className="sub-section-title">No warranty</h2>
                        <p className="sub-desc">The service is provided as is, without warranty. The developer is not liable for decisions made from the information shown in the app.</p>
                    </div>
                )}

                {page === 'contact' && (
                    <div className="sub-card info-card">
                        <p className="sub-desc">
                            Hi, I am <strong>{PROFILE.name}</strong>, {PROFILE.role}. Questions, feedback or a job opportunity?
                            Reach me through the links below.
                        </p>
                        <ProfileLinks />
                        {PROFILE.email && (
                            <p className="sub-muted" style={{ marginTop: '0.9rem' }}>
                                Prefer email? Write to <a href={`mailto:${PROFILE.email}`} className="sub-inline-link">{PROFILE.email}</a>.
                            </p>
                        )}
                        <h2 className="sub-section-title">Open source</h2>
                        <p className="sub-desc">
                            Code, Swagger API docs, JUnit tests and the Docker setup are described in the project README on GitHub.
                        </p>
                    </div>
                )}
            </main>
            <SiteFooter />
        </div>
    );
};

export default InfoPage;
