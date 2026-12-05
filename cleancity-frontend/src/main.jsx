/**
 * React entry point, global stylesheet, error recovery boundary and production service worker registration.
 */
import { ErrorBoundary } from './features/enhancements/Reliability';
import React, { Suspense } from 'react';
import { createRoot } from 'react-dom/client';
import App from './App';
import './style.css';
createRoot(document.getElementById('root')).render(<ErrorBoundary><Suspense fallback={<section className="panel"><p>Loading CleanCity workspace...</p></section>}><App /></Suspense></ErrorBoundary>);
if (import.meta.env.PROD && 'serviceWorker' in navigator)
    window.addEventListener('load', () => navigator.serviceWorker.register('/sw.js').catch(console.error));
