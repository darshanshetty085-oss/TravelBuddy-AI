import { PROFILE } from '../config';
import './SubPages.css';

const SiteFooter: React.FC = () => {
    const year = new Date().getFullYear();
    return (
        <footer className="site-footer">
            <div className="site-footer-top">
                <a href="/" className="sub-brand">
                    <span className="sub-brand-icon"><i className="fas fa-compass"></i></span>
                    <span>TravelBuddy AI</span>
                </a>
                <nav className="site-footer-links" aria-label="Footer">
                    <a href="/about">About</a>
                    <a href="/privacy">Privacy</a>
                    <a href="/terms">Terms</a>
                    <a href="/contact">Contact</a>
                    {PROFILE.github && <a href={PROFILE.github} target="_blank" rel="noreferrer">GitHub</a>}
                    {PROFILE.linkedin && <a href={PROFILE.linkedin} target="_blank" rel="noreferrer">LinkedIn</a>}
                    {PROFILE.resume && <a href={PROFILE.resume} target="_blank" rel="noreferrer">Resume</a>}
                </nav>
            </div>
            <div className="site-footer-copy">&copy; {year} TravelBuddy AI &mdash; React, TypeScript &amp; Java Spring Boot</div>
        </footer>
    );
};

export default SiteFooter;
