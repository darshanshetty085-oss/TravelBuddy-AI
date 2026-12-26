import { useEffect, useState } from 'react';
import SiteHeader from './SiteHeader';
import SiteFooter from './SiteFooter';
import { apiFetch } from '../lib/api';
import { copyText, markdownToHtml } from '../lib/itinerary';
import './SubPages.css';

interface SharedItinerary {
    title: string;
    content: string;
    createdAt?: string;
}

const ItineraryPage: React.FC = () => {
    const id = new URLSearchParams(window.location.search).get('id') ?? '';
    const [itinerary, setItinerary] = useState<SharedItinerary | null>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [copied, setCopied] = useState(false);

    useEffect(() => {
        if (!id) {
            setError('This share link is missing an itinerary id.');
            setLoading(false);
            return;
        }
        const load = async () => {
            try {
                const res = await apiFetch(`/api/share/${encodeURIComponent(id)}`);
                if (!res.ok) {
                    setError(res.status === 404 ? 'This itinerary was not found or the link is wrong.' : 'Something went wrong, please retry.');
                    return;
                }
                const data: SharedItinerary = await res.json();
                setItinerary(data);
            } catch {
                setError('Something went wrong, please retry.');
            } finally {
                setLoading(false);
            }
        };
        void load();
    }, [id]);

    const shareAgain = async () => {
        if (await copyText(window.location.href)) {
            setCopied(true);
            window.setTimeout(() => setCopied(false), 2000);
        }
    };

    return (
        <div className="subpage">
            <SiteHeader />
            <main className="sub-wrap narrow">
                {loading && <div className="sub-empty">Loading itinerary...</div>}
                {error && !loading && (
                    <>
                        <div className="sub-error">{error}</div>
                        <a href="/chat" className="sub-btn"><i className="fas fa-robot"></i> Plan a new trip with AI</a>
                    </>
                )}
                {itinerary && (
                    <>
                        <div className="no-print" style={{ display: 'flex', gap: '0.6rem', flexWrap: 'wrap', marginBottom: '1rem' }}>
                            <button type="button" className="sub-btn" onClick={() => window.print()}>
                                <i className="fas fa-file-pdf"></i> Save as PDF / Print
                            </button>
                            <button type="button" className="sub-btn sub-btn-ghost" onClick={() => void shareAgain()}>
                                <i className={`fas fa-${copied ? 'check' : 'link'}`}></i> {copied ? 'Link copied' : 'Copy link'}
                            </button>
                            <a href="/chat" className="sub-btn sub-btn-ghost"><i className="fas fa-robot"></i> Plan another trip</a>
                        </div>
                        <article className="sub-card itinerary-sheet">
                            <h1 className="sub-title" style={{ marginBottom: '0.8rem' }}>{itinerary.title}</h1>
                            <div
                                className="itinerary-body"
                                dangerouslySetInnerHTML={{ __html: markdownToHtml(itinerary.content) }}
                            />
                        </article>
                    </>
                )}
            </main>
            <SiteFooter />
        </div>
    );
};

export default ItineraryPage;
