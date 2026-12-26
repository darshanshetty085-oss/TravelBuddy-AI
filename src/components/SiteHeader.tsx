import { useState } from 'react';
import './SubPages.css';

interface SiteHeaderProps {
    active?: 'home' | 'explore' | 'chat' | 'navigator' | 'community' | 'bookings' | 'account';
}

const LINKS: Array<{ key: NonNullable<SiteHeaderProps['active']>; href: string; label: string }> = [
    { key: 'home', href: '/', label: 'Home' },
    { key: 'explore', href: '/explore', label: 'Explore' },
    { key: 'chat', href: '/chat', label: 'AI Travel Studio' },
    { key: 'navigator', href: '/navigator', label: 'AR Navigator' },
    { key: 'community', href: '/community', label: 'Community' },
    { key: 'bookings', href: '/bookings', label: 'My Bookings' },
    { key: 'account', href: '/login.html', label: 'Account' },
];

const SiteHeader: React.FC<SiteHeaderProps> = ({ active }) => {
    const [open, setOpen] = useState(false);

    return (
        <header className="sub-header">
            <a href="/" className="sub-brand">
                <span className="sub-brand-icon"><i className="fas fa-compass"></i></span>
                <span>TravelBuddy AI</span>
            </a>
            <button
                type="button"
                className="sub-nav-toggle"
                aria-label={open ? 'Close menu' : 'Open menu'}
                aria-expanded={open}
                onClick={() => setOpen(prev => !prev)}
            >
                <i className={`fas fa-${open ? 'times' : 'bars'}`}></i>
            </button>
            <nav className={`sub-nav ${open ? 'open' : ''}`}>
                {LINKS.map(link => (
                    <a
                        key={link.key}
                        href={link.href}
                        className={active === link.key ? 'active' : ''}
                        onClick={() => setOpen(false)}
                    >
                        {link.label}
                    </a>
                ))}
            </nav>
        </header>
    );
};

export default SiteHeader;
