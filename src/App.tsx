import { useEffect, useState } from 'react';
import Home from './components/Home';
import Chatbot from './components/Chatbot';
import Navigator from './components/Navigator';
import Explore from './components/Explore';
import Login from './components/Login';
import Community from './components/Community';
import PaymentDashboard from './components/PaymentDashboard';
import MyBookings from './components/MyBookings';
import ItineraryPage from './components/ItineraryPage';
import InfoPage from './components/InfoPage';
import './App.css';

const PAGE_TITLES: Record<string, string> = {
  '/': 'TravelBuddy AI - Your AI Travel Companion for India',
  '/chat': 'AI Travel Studio - TravelBuddy AI',
  '/explore': 'Explore India - TravelBuddy AI',
  '/navigator': 'AR Navigator (Demo) - TravelBuddy AI',
  '/login': 'Account & Bookings - TravelBuddy AI',
  '/bookings': 'My Bookings - TravelBuddy AI',
  '/community': 'Traveler Community - TravelBuddy AI',
  '/payment': 'UPI Checkout - TravelBuddy AI',
  '/itinerary': 'Shared Itinerary - TravelBuddy AI',
  '/about': 'About - TravelBuddy AI',
  '/privacy': 'Privacy Policy - TravelBuddy AI',
  '/terms': 'Terms of Use - TravelBuddy AI',
  '/contact': 'Contact - TravelBuddy AI',
};

function readUserId(): string {
  try {
    const raw = localStorage.getItem('tb_auth');
    if (!raw) return 'guest';
    const parsed = JSON.parse(raw) as { user?: { userId?: number } };
    return String(parsed.user?.userId ?? 'guest');
  } catch {
    // Ignore corrupted storage
    return 'guest';
  }
}

function App() {
  const [currentPath, setCurrentPath] = useState(window.location.pathname);

  useEffect(() => {
    const handleLocationChange = () => {
      setCurrentPath(window.location.pathname);
    };
    window.addEventListener('popstate', handleLocationChange);

    // Patch pushState
    const originalPushState = window.history.pushState;
    window.history.pushState = function (...args: Parameters<History['pushState']>) {
        originalPushState.apply(this, args);
        handleLocationChange();
    };

    return () => {
        window.removeEventListener('popstate', handleLocationChange);
        window.history.pushState = originalPushState;
    };
  }, []);

  useEffect(() => {
    document.title = PAGE_TITLES[currentPath] ?? 'TravelBuddy AI';
  }, [currentPath]);

  // Basic Routing
  if (currentPath === '/chat') {
    return <Chatbot />;
  }
  if (currentPath === '/navigator') {
    return <Navigator />;
  }
  if (currentPath === '/explore') {
    return <Explore />;
  }
  if (currentPath === '/login') {
    return <Login />;
  }
  if (currentPath === '/community') {
    return <Community />;
  }
  if (currentPath === '/bookings') {
    return <MyBookings />;
  }
  if (currentPath === '/itinerary') {
    return <ItineraryPage />;
  }
  if (currentPath === '/about') {
    return <InfoPage page="about" />;
  }
  if (currentPath === '/privacy') {
    return <InfoPage page="privacy" />;
  }
  if (currentPath === '/terms') {
    return <InfoPage page="terms" />;
  }
  if (currentPath === '/contact') {
    return <InfoPage page="contact" />;
  }
  if (currentPath === '/payment') {
    const params = new URLSearchParams(window.location.search);
    const rawAmount = Number(params.get('amount'));
    const amount = Number.isFinite(rawAmount) && rawAmount > 0 ? rawAmount : 500;
    return (
      <PaymentDashboard
        amount={amount}
        userId={readUserId()}
        label={params.get('label') ?? undefined}
      />
    );
  }

  return <Home />;
}

export default App;
