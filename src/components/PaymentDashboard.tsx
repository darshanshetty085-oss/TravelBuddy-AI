import React, { useState, useEffect } from 'react';
import axios from 'axios';
import { QRCodeSVG } from 'qrcode.react';
import './PaymentDashboard.css';

interface PaymentResponse {
    data?: {
        instrumentResponse?: {
            intentUrl?: string;
        };
    };
}

// Same-origin API: works behind the Vite proxy, Nginx, or Spring Boot static hosting
const BACKEND_URL = '';

const PaymentDashboard: React.FC<{ amount: number; userId: string; label?: string }> = ({ amount, userId, label }) => {
    const [psp, setPsp] = useState<'PHONEPE' | 'PAYTM'>('PHONEPE');
    const [orderId, setOrderId] = useState<string | null>(null);
    const [paymentData, setPaymentData] = useState<PaymentResponse | null>(null);
    const [status, setStatus] = useState<'PENDING' | 'SUCCESS' | 'FAILED'>('PENDING');
    const [loading, setLoading] = useState(false);
    const [confirming, setConfirming] = useState(false);

    const handleCreateOrder = async () => {
        setLoading(true);
        try {
            const response = await axios.post(`${BACKEND_URL}/api/payment/create-order`, {
                amount,
                userId,
                psp
            });

            if (response.data.success) {
                setOrderId(response.data.orderId);
                setPaymentData(response.data.pspResponse);
                setStatus('PENDING');
            }
        } catch (error) {
            console.error("Order Creation Failed:", error);
            alert("Payment initiation failed. Please try again.");
        } finally {
            setLoading(false);
        }
    };

    const handleConfirmPayment = async () => {
        if (!orderId || confirming) return;
        setConfirming(true);
        try {
            const response = await axios.post(`${BACKEND_URL}/api/payment/confirm/${orderId}`);
            if (response.data.status === 'SUCCESS') {
                setStatus('SUCCESS');
            }
        } catch (error) {
            console.error("Payment Confirmation Failed:", error);
            alert("Could not confirm the payment. Please try again.");
        } finally {
            setConfirming(false);
        }
    };

    // Polling for Status
    useEffect(() => {
        let interval: ReturnType<typeof setInterval>;
        if (orderId && status === 'PENDING') {
            interval = setInterval(async () => {
                try {
                    const response = await axios.get(`${BACKEND_URL}/api/payment/status/${orderId}`);
                    if (response.data.status === 'SUCCESS') {
                        setStatus('SUCCESS');
                        clearInterval(interval);
                    } else if (response.data.status === 'FAILED') {
                        setStatus('FAILED');
                        clearInterval(interval);
                    }
                } catch (error) {
                    console.error("Status Check Failed:", error);
                }
            }, 5000); // Poll every 5 seconds
        }
        return () => clearInterval(interval);
    }, [orderId, status]);

    if (status === 'SUCCESS') {
        return (
            <div className="payment-page">
                <div className="payment-container success">
                    <div className="status-icon">✅</div>
                    <h2>Payment Successful!</h2>
                    <p>Demo project — this payment is simulated. No money was charged.</p>
                    <p>Order ID: {orderId}</p>
                    {label && <p>Paid for <strong>{label}</strong>: ₹{amount.toLocaleString()}</p>}
                    <div className="payment-actions">
                        <button onClick={() => window.location.assign('/explore')}>Back to Explore</button>
                        <button className="secondary" onClick={() => window.location.assign('/')}>Home</button>
                    </div>
                </div>
            </div>
        );
    }

    if (status === 'FAILED') {
        return (
            <div className="payment-page">
                <div className="payment-container failed">
                    <div className="status-icon">❌</div>
                    <h2>Payment Failed</h2>
                    <p>Order ID: {orderId}</p>
                    <div className="payment-actions">
                        <button onClick={() => { setStatus('PENDING'); setOrderId(null); setPaymentData(null); }}>Try Again</button>
                        <button className="secondary" onClick={() => window.location.assign('/explore')}>Back to Explore</button>
                    </div>
                </div>
            </div>
        );
    }

    return (
        <div className="payment-page">
            <div className="payment-container">
                <a href="/explore" className="payment-back">← Back to Explore</a>
                <h2>Select Payment Method</h2>
                <p className="payment-demo-note">Demo project — bookings and payments are simulated. Do not scan or pay this QR code.</p>
                {label && <p className="payment-label">Paying for: <strong>{label}</strong></p>}
                <div className="psp-selector">
                    <button
                        type="button"
                        className={psp === 'PHONEPE' ? 'active' : ''}
                        disabled={Boolean(orderId)}
                        onClick={() => setPsp('PHONEPE')}
                    >
                        PhonePe
                    </button>
                    <button
                        type="button"
                        className={psp === 'PAYTM' ? 'active' : ''}
                        disabled={Boolean(orderId)}
                        onClick={() => setPsp('PAYTM')}
                    >
                        Paytm
                    </button>
                </div>

                <div className="payment-summary">
                    <p>Total Amount: <strong>₹{amount.toLocaleString()}</strong></p>
                </div>

                {!orderId ? (
                    <button
                        className="pay-btn"
                        onClick={handleCreateOrder}
                        disabled={loading}
                    >
                        {loading ? "Initializing..." : `Pay with ${psp === 'PHONEPE' ? 'PhonePe' : 'Paytm'}`}
                    </button>
                ) : (
                    <div className="qr-section">
                        <h3>Scan QR to Pay</h3>
                        {paymentData?.data?.instrumentResponse?.intentUrl ? (
                            <div className="qr-box">
                                <QRCodeSVG value={paymentData.data.instrumentResponse.intentUrl} size={220} />
                                <p>Demo QR code — do not pay</p>
                                <p className="payment-demo-note">Demo project — bookings and payments are simulated. No real UPI payment is taken.</p>
                            </div>
                        ) : (
                            <p>Could not load the UPI payment details. Please create a new order.</p>
                        )}
                        <p className="payment-order">Order ID: {orderId}</p>
                        <button className="pay-btn confirm-btn" disabled={confirming} onClick={() => void handleConfirmPayment()}>
                            {confirming ? 'Confirming...' : 'I have paid — Confirm payment'}
                        </button>
                        <div className="polling-status">
                            <div className="spinner"></div>
                            Waiting for payment confirmation...
                        </div>
                    </div>
                )}
            </div>
        </div>
    );
};

export default PaymentDashboard;
