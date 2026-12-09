// DevLog Service Worker for Progressive Web App (PWA)
const CACHE_NAME = 'devlog-cache-v2';
const ASSETS_TO_CACHE = [
  '/',
  '/index.html',
  '/phases.html',
  '/phase1/html/login.html',
  '/phase1/html/connectPlatforms.html',
  '/phase1/html/logSession.html',
  '/phase1/html/dashboard.html',
  '/phase2/client-server-flow.html',
  '/database-viewer.html',
  '/phase1/css/tokens.css',
  '/phase1/css/base.css',
  '/phase1/css/components.css',
  '/phase1/css/pages.css',
  '/phase1/css/app.css',
  '/phase1/js/validation.js',
  '/phase1/js/interactions.js',
  '/manifest.json',
  '/icon.svg',
  '/icon-192.png',
  '/icon-512.png'
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => {
      console.log('[DevLog SW] Caching app shell assets v2');
      return cache.addAll(ASSETS_TO_CACHE);
    }).then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((keys) => {
      return Promise.all(
        keys.map((key) => {
          if (key !== CACHE_NAME) {
            console.log('[DevLog SW] Removing old cache', key);
            return caches.delete(key);
          }
        })
      );
    }).then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (event) => {
  // Let API and Servlet calls go straight to network
  const url = new URL(event.request.url);
  if (url.pathname.includes('Servlet') || url.pathname.startsWith('/api/')) {
    return;
  }

  // Network-First with cache fallback for instant development updates & offline support
  event.respondWith(
    fetch(event.request)
      .then((networkResponse) => {
        if (networkResponse && networkResponse.status === 200) {
          const responseClone = networkResponse.clone();
          caches.open(CACHE_NAME).then((cache) => cache.put(event.request, responseClone));
        }
        return networkResponse;
      })
      .catch(() => caches.match(event.request))
  );
});
