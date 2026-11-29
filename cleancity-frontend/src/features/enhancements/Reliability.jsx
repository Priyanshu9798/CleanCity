import React, { useEffect, useState } from 'react';
import client from '../../api/axiosClient';
export function ConnectionStatus() {
    const [status, setStatus] = useState('checking');
    useEffect(() => {
        let active = true;
        const checkApi = async () => {
            if (!navigator.onLine) {
                if (active) setStatus('offline');
                return;
            }
            try {
                await client.get('/health', { timeout: 5000 });
                if (active) setStatus('online');
            } catch {
                if (active) setStatus('unavailable');
            }
        };
        const updateNetwork = () => { if (!navigator.onLine) setStatus('offline'); else checkApi(); };
        checkApi();
        const timer = setInterval(checkApi, 30000);
        window.addEventListener('online', updateNetwork);
        window.addEventListener('offline', updateNetwork);
        return () => {
            active = false;
            clearInterval(timer);
            window.removeEventListener('online', updateNetwork);
            window.removeEventListener('offline', updateNetwork);
        };
    }, []);
    const online = status === 'online';
    const label = {
        checking: 'Checking API...',
        online: '● API online · demos local',
        unavailable: '● API unavailable · demos local',
        offline: '● Offline'
    }[status];
    return <span role="status" title="Features without backend endpoints remain local demo-only." className={online ? 'connection online' : 'connection offline'}>{label}</span>;
}
/** Catch render failures and offer recovery without deleting the user's local records.
 * Async request errors must still be handled by the calling component.
 */
export class ErrorBoundary extends React.Component {
    state = { failed: false };
    static getDerivedStateFromError() { return { failed: true }; }
    componentDidCatch(error) { console.error('CleanCity render failure', error); }
    render() { return this.state.failed ? <section className="panel" role="alert"><h1>Something went wrong</h1><p>Your local data has not been intentionally cleared.</p><button onClick={() => location.reload()}>Reload workspace</button></section> : this.props.children; }
}
