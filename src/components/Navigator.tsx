import { useState, useEffect, useRef } from 'react';
import { Button, Modal } from 'react-bootstrap';
import { apiFetch } from '../lib/api';
import './Navigator.css';

interface Attraction {
    name: string;
    distance: string;
    rating: string | number;
    hours: string;
    description: string;
    top: string;
    left: string;
}

const FALLBACK_ATTRACTIONS: Record<string, Attraction> = {
    gateway: {
        name: "Gateway of India",
        distance: "200m",
        rating: "4.7",
        hours: "Open 24 hrs",
        description: "An iconic arch monument built in 20th-century Indo-Saracenic style. Mumbai's most famous landmark.",
        top: '40%',
        left: '60%'
    },
    marine: {
        name: "Marine Drive",
        distance: "500m",
        rating: "4.5",
        hours: "Open 24 hrs",
        description: "A 3-km curved seaside road offering panoramic views of the Arabian Sea (Queen's Necklace).",
        top: '30%',
        left: '30%'
    },
    taj: {
        name: "Taj Mahal Palace",
        distance: "250m",
        rating: "4.8",
        hours: "24 hrs",
        description: "A legendary luxury hotel known for its architectural splendor and historical significance.",
        top: '55%',
        left: '20%'
    }
};

const MARKER_POSITIONS = [
    { top: '38%', left: '58%' },
    { top: '28%', left: '28%' },
    { top: '56%', left: '22%' },
    { top: '48%', left: '72%' },
    { top: '24%', left: '66%' },
];

const Navigator = () => {
    const videoRef = useRef<HTMLVideoElement>(null);
    const [cameraError, setCameraError] = useState(false);
    const [attractions, setAttractions] = useState<Record<string, Attraction>>(FALLBACK_ATTRACTIONS);
    const [selectedId, setSelectedId] = useState<string | null>(null);
    const [showModal, setShowModal] = useState(false);
    const [showPanel, setShowPanel] = useState(false);

    useEffect(() => {
        let active = true;
        const loadAttractions = async () => {
            try {
                const res = await apiFetch('/api/attractions');
                if (!res.ok) return;
                const rows: Array<{
                    attr_id?: number;
                    name: string;
                    rating?: number;
                    timings?: string;
                    description?: string;
                    location?: string;
                }> = await res.json();
                if (!active || !Array.isArray(rows) || rows.length === 0) return;
                const mapped: Record<string, Attraction> = {};
                rows.slice(0, 5).forEach((row, idx) => {
                    const pos = MARKER_POSITIONS[idx % MARKER_POSITIONS.length];
                    const id = String(row.attr_id ?? idx);
                    mapped[id] = {
                        name: row.name,
                        distance: `${200 + idx * 150}m`,
                        rating: row.rating ?? '4.5',
                        hours: row.timings || 'Open daily',
                        description: row.description || row.location || '',
                        top: pos.top,
                        left: pos.left,
                    };
                });
                setAttractions(mapped);
            } catch {
                // Keep fallback attractions when backend is offline
            }
        };

        const startCamera = async () => {
            try {
                const stream = await navigator.mediaDevices.getUserMedia({
                    video: { facingMode: "environment" }
                });
                if (videoRef.current) {
                    videoRef.current.srcObject = stream;
                }
            } catch {
                setCameraError(true);
            }
        };

        const videoEl = videoRef.current;
        void loadAttractions();
        void startCamera();

        return () => {
            active = false;
            const stream = videoEl?.srcObject as MediaStream | null;
            stream?.getTracks().forEach(track => track.stop());
        };
    }, []);

    const handleMarkerClick = (id: string) => {
        setSelectedId(id);
        setShowModal(true);
    };

    const handleShowDirections = () => {
        if (!selectedId || !attractions[selectedId]) return;
        const name = attractions[selectedId].name;
        window.open(`https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(name)}`, '_blank');
    };

    const handleSearchRestaurants = () => {
        if (!selectedId || !attractions[selectedId]) return;
        const name = attractions[selectedId].name;
        window.open(`https://www.google.com/maps/search/?api=1&query=restaurants+near+${encodeURIComponent(name)}`, '_blank');
    };

    return (
        <div className="ar-navigator">
            <div className="ar-demo-badge" role="note">
                <strong>Demo</strong> — sample Mumbai attractions. Distances are fixed example values, not live GPS.
            </div>
            <div className="camera-container">
                <video ref={videoRef} autoPlay playsInline muted className="camera-feed"></video>
                
                {/* Visual Overlays */}
                {Object.entries(attractions).map(([id, attr]) => (
                    <div 
                        key={id} 
                        className="overlay-marker" 
                        style={{ top: attr.top, left: attr.left }}
                        onClick={() => handleMarkerClick(id)}
                    >
                        <div className="marker-content">
                            <strong>{attr.name}</strong><br />
                            <span className="rating">⭐ {attr.rating}</span><br />
                            <span className="distance">{attr.distance} →</span>
                        </div>
                    </div>
                ))}

                {/* Controls */}
                <div className="ar-controls">
                    <Button variant="light" className="control-btn" onClick={() => window.location.href = '/'}>
                        <i className="fas fa-home"></i>
                    </Button>
                    <Button variant="light" className="control-btn" onClick={() => setShowPanel(!showPanel)}>
                        <i className="fas fa-list"></i>
                    </Button>
                </div>
            </div>

            {/* Sidebar Panel */}
            <aside className={`nav-panel ${showPanel ? 'open' : ''}`}>
                <div className="panel-header">
                    <h4>Nearest Attractions (Demo)</h4>
                    <Button variant="link" onClick={() => setShowPanel(false)} className="close-panel">
                        <i className="fas fa-times"></i>
                    </Button>
                </div>
                <ul className="attractions-list">
                    {Object.entries(attractions).map(([id, attr]) => (
                        <li key={id} onClick={() => handleMarkerClick(id)}>
                            {attr.name} – {attr.distance}
                        </li>
                    ))}
                </ul>
            </aside>

            {/* Detail Modal */}
            <Modal show={showModal} onHide={() => setShowModal(false)} centered className="ar-detail-modal">
                <Modal.Header closeButton>
                    <Modal.Title>{selectedId && attractions[selectedId]?.name}</Modal.Title>
                </Modal.Header>
                <Modal.Body>
                    {selectedId && attractions[selectedId] && (
                        <>
                            <div className="details-info mb-3">
                                <strong><i className="fas fa-map-marker-alt"></i> Distance:</strong> {attractions[selectedId].distance}<br />
                                <strong><i className="fas fa-star text-warning"></i> Rating:</strong> {attractions[selectedId].rating}<br />
                                <strong><i className="fas fa-clock"></i> Open:</strong> {attractions[selectedId].hours}
                            </div>
                            <p className="description">{attractions[selectedId].description}</p>
                            <div className="d-flex gap-2">
                                <Button variant="primary" className="w-100" onClick={handleShowDirections}>
                                    <i className="fas fa-directions"></i> Show Directions
                                </Button>
                                <Button variant="secondary" className="w-100" onClick={handleSearchRestaurants}>
                                    <i className="fas fa-utensils"></i> Restaurants
                                </Button>
                            </div>
                        </>
                    )}
                </Modal.Body>
            </Modal>

            {/* Error Overlay */}
            {cameraError && (
                <div className="error-overlay">
                    <div className="error-content text-center">
                        <i className="fas fa-video-slash fa-3x mb-3"></i>
                        <h3>Camera Access Denied</h3>
                        <p>AR features require camera access. Please enable camera permissions.</p>
                        <Button variant="primary" onClick={() => window.location.reload()} className="me-2">Retry</Button>
                        <Button variant="secondary" onClick={() => window.location.href = '/'}>Exit AR</Button>
                    </div>
                </div>
            )}
        </div>
    );
};

export default Navigator;
