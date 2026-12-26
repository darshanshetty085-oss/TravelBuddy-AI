import { useCallback, useEffect, useState, type FormEvent } from 'react';
import SiteHeader from './SiteHeader';
import SiteFooter from './SiteFooter';
import { apiFetch } from '../lib/api';
import { FRIENDLY_ERROR } from '../lib/itinerary';
import './SubPages.css';

interface Review {
    review_id: number;
    author_name: string;
    place_name: string | null;
    place_type: string | null;
    rating: number;
    review_text: string | null;
    visit_date: string | null;
    helpful_count: number;
}

interface AttractionOption {
    attr_id: number;
    name: string;
}

function currentUserName(): string {
    try {
        const raw = localStorage.getItem('tb_auth');
        if (!raw) return '';
        const parsed = JSON.parse(raw) as { user?: { name?: string } };
        return parsed.user?.name ?? '';
    } catch {
        // Ignore corrupted storage
        return '';
    }
}

function currentUserId(): number {
    try {
        const raw = localStorage.getItem('tb_auth');
        if (!raw) return 0;
        const parsed = JSON.parse(raw) as { user?: { userId?: number } };
        return parsed.user?.userId ?? 0;
    } catch {
        // Ignore corrupted storage
        return 0;
    }
}

const Community: React.FC = () => {
    const [reviews, setReviews] = useState<Review[]>([]);
    const [places, setPlaces] = useState<AttractionOption[]>([]);
    const [loading, setLoading] = useState(true);
    const [authorName, setAuthorName] = useState(() => currentUserName());
    const [placeId, setPlaceId] = useState('');
    const [rating, setRating] = useState(5);
    const [reviewText, setReviewText] = useState('');
    const [visitDate, setVisitDate] = useState('');
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [notice, setNotice] = useState<string | null>(null);

    const loadAll = useCallback(async () => {
        try {
            const [rRes, aRes] = await Promise.all([apiFetch('/api/reviews'), apiFetch('/api/attractions')]);
            if (rRes.ok) {
                const rows: Review[] = await rRes.json();
                setReviews(rows);
            }
            if (aRes.ok) {
                const rows: AttractionOption[] = await aRes.json();
                setPlaces(rows.map(r => ({ attr_id: r.attr_id, name: r.name })));
            }
            if (rRes.ok && aRes.ok) setError(null);
        } catch {
            setError(FRIENDLY_ERROR);
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        void loadAll();
    }, [loadAll]);

    const handleSubmit = async (e: FormEvent) => {
        e.preventDefault();
        setError(null);
        setNotice(null);
        if (!placeId) {
            setError('Please choose a place to review.');
            return;
        }
        if (!reviewText.trim()) {
            setError('Please write a short review.');
            return;
        }
        const place = places.find(p => String(p.attr_id) === placeId);
        setBusy(true);
        try {
            const res = await apiFetch('/api/reviews', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    userId: currentUserId(),
                    authorName: authorName.trim() || 'Traveler',
                    placeId: Number(placeId),
                    placeName: place?.name ?? null,
                    placeType: 'attraction',
                    rating,
                    reviewText: reviewText.trim(),
                    visitDate: visitDate || null,
                }),
            });
            const data: { success?: boolean; error?: string } = await res.json();
            if (!res.ok || !data.success) {
                setError(data.error ?? FRIENDLY_ERROR);
                return;
            }
            setReviewText('');
            setVisitDate('');
            setNotice('Thanks! Your review is now live.');
            await loadAll();
        } catch {
            setError(FRIENDLY_ERROR);
        } finally {
            setBusy(false);
        }
    };

    const voteHelpful = async (reviewId: number) => {
        try {
            const res = await apiFetch(`/api/reviews/${reviewId}/vote`, { method: 'POST' });
            if (res.ok) {
                await loadAll();
            } else {
                setError('Could not register your vote.');
            }
        } catch {
            setError('Could not register your vote.');
        }
    };

    return (
        <div className="subpage">
            <SiteHeader active="community" />

            <main className="sub-wrap narrow">
                <h1 className="sub-title">Traveler Community</h1>
                <p className="sub-subtitle">
                    Sample reviews for this demo. Share your own experience and mark helpful reviews to guide others.
                </p>
                <p className="sub-note">
                    <i className="fas fa-circle-info me-2"></i>
                    Sample data: the starting reviews on this page are written for the demo, not by real travelers.
                    New reviews you post are saved by the demo app.
                </p>

                {notice && <div className="sub-notice">{notice}</div>}
                {error && <div className="sub-error">{error}</div>}

                <div className="sub-form-card">
                    <h2 className="sub-card-title" style={{ marginBottom: '1rem' }}><i className="fas fa-pen-nib me-2"></i>Write a review</h2>
                    <form onSubmit={(e) => void handleSubmit(e)}>
                        <div className="sub-form-grid">
                            <div className="sub-field">
                                <label htmlFor="review-place">Place</label>
                                <select id="review-place" value={placeId} onChange={(e) => setPlaceId(e.target.value)}>
                                    <option value="">Select a place...</option>
                                    {places.map(p => (
                                        <option key={p.attr_id} value={String(p.attr_id)}>{p.name}</option>
                                    ))}
                                </select>
                            </div>
                            <div className="sub-field">
                                <label htmlFor="review-rating">Rating</label>
                                <select id="review-rating" value={rating} onChange={(e) => setRating(Number(e.target.value))}>
                                    {[5, 4, 3, 2, 1].map(n => (
                                        <option key={n} value={n}>{'⭐'.repeat(n)} ({n}/5)</option>
                                    ))}
                                </select>
                            </div>
                            <div className="sub-field">
                                <label htmlFor="review-author">Your name</label>
                                <input id="review-author" type="text" placeholder="Traveler" value={authorName} onChange={(e) => setAuthorName(e.target.value)} />
                            </div>
                            <div className="sub-field">
                                <label htmlFor="review-date">Visit date</label>
                                <input id="review-date" type="date" value={visitDate} onChange={(e) => setVisitDate(e.target.value)} />
                            </div>
                        </div>
                        <div className="sub-field">
                            <label htmlFor="review-text">Your experience</label>
                            <textarea id="review-text" rows={3} placeholder="Best time to go, tickets, food nearby, tips for other travelers..." value={reviewText} onChange={(e) => setReviewText(e.target.value)} />
                        </div>
                        <button type="submit" className="sub-btn" disabled={busy}>
                            {busy ? 'Posting...' : 'Post review'}
                        </button>
                    </form>
                </div>

                <h2 className="sub-section-title">
                    Latest Reviews ({reviews.length}) <span className="sub-status demo-tag">Sample data</span>
                </h2>
                {loading ? (
                    <div className="sub-empty">Loading reviews...</div>
                ) : reviews.length === 0 ? (
                    <div className="sub-empty">No reviews yet. Be the first to share your experience!</div>
                ) : (
                    <div className="sub-grid" style={{ gridTemplateColumns: '1fr' }}>
                        {reviews.map(r => (
                            <article key={r.review_id} className="sub-card">
                                <div className="sub-review-head">
                                    <div>
                                        <span className="sub-review-author">{r.author_name || 'Traveler'}</span>
                                        {r.place_name && <span className="sub-muted"> • {r.place_name}</span>}
                                    </div>
                                    <span className="sub-stars" aria-label={`${r.rating} out of 5 stars`}>
                                        {'★'.repeat(r.rating)}{'☆'.repeat(Math.max(0, 5 - r.rating))}
                                    </span>
                                </div>
                                {r.review_text && <p className="sub-desc">{r.review_text}</p>}
                                <div className="sub-review-head" style={{ marginTop: '0.3rem' }}>
                                    <span className="sub-muted">{r.visit_date ? `Visited ${r.visit_date}` : 'Traveler review'}</span>
                                    <button type="button" className="sub-helpful" onClick={() => void voteHelpful(r.review_id)}>
                                        <i className="fas fa-thumbs-up"></i> Helpful ({r.helpful_count ?? 0})
                                    </button>
                                </div>
                            </article>
                        ))}
                    </div>
                )}
            </main>
            <SiteFooter />
        </div>
    );
};

export default Community;
