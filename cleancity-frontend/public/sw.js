/**
 * Service worker caches the public application shell and static resources. API requests are deliberately excluded.
 */
const CACHE = 'cleancity-shell-v1';
self.addEventListener('install', e => e.waitUntil(caches.open(CACHE).then(c => c.addAll(['./', './manifest.webmanifest', './icon-192.png', './icon-512.png']))));
self.addEventListener('activate', e => e.waitUntil(caches.keys().then(keys => Promise.all(keys.filter(k => k.startsWith('cleancity-shell-') && k !== CACHE).map(k => caches.delete(k))))));
self.addEventListener('fetch', e => { const u = new URL(e.request.url); if (e.request.method !== 'GET' || u.origin !== location.origin || u.pathname.includes('/api/'))
    return; if (e.request.mode !== 'navigate' && !['script', 'style', 'image', 'font'].includes(e.request.destination))
    return; e.respondWith(fetch(e.request).then(r => { if (r.ok) {
    const copy = r.clone();
    caches.open(CACHE).then(c => c.put(e.request, copy));
} return r; }).catch(() => caches.match(e.request).then(r => r || (e.request.mode === 'navigate' ? caches.match('./') : Response.error())))); });
