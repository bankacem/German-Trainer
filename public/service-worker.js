const CACHE_VERSION = 'german-trainer-v1';
const VOCAB_CACHE = 'german-trainer-vocab-v1';

const CORE_ASSETS = [
  '/',
  '/manifest.json',
  '/icons/icon-192.svg',
  '/icons/icon-512.svg',
  '/data/a1_units.json'
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_VERSION).then((cache) => {
      return cache.addAll(CORE_ASSETS).catch(() => Promise.resolve());
    })
  );
  self.skipWaiting();
});

self.addEventListener('activate', (event) => {
  const allowedCaches = new Set([CACHE_VERSION, VOCAB_CACHE]);
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(
        keys
          .filter((key) => !allowedCaches.has(key))
          .map((key) => caches.delete(key))
      )
    )
  );
  self.clients.claim();
});

// Cache learned vocabulary snapshots and offline curriculum JSON
self.addEventListener('message', (event) => {
  if (!event.data || event.data.type !== 'CACHE_LEARNED_VOCAB') return;
  const payload = JSON.stringify({
    updatedAt: Date.now(),
    words: event.data.words || []
  });
  event.waitUntil(
    caches.open(VOCAB_CACHE).then((cache) =>
      cache.put(
        new Request('/offline-learned-vocab.json'),
        new Response(payload, {
          headers: { 'Content-Type': 'application/json' }
        })
      )
    )
  );
});

self.addEventListener('fetch', (event) => {
  const { request } = event;
  if (request.method !== 'GET') return;

  const url = new URL(request.url);
  if (url.origin !== self.location.origin) return;

  // Stale-while-revalidate for vocabulary & curriculum JSON
  if (url.pathname.endsWith('.json') || url.pathname === '/offline-learned-vocab.json') {
    event.respondWith(
      caches.open(VOCAB_CACHE).then(async (cache) => {
        const cached = await cache.match(request);
        const networkPromise = fetch(request)
          .then((response) => {
            if (response && response.ok) {
              cache.put(request, response.clone());
            }
            return response;
          })
          .catch(() => cached);
        return cached || networkPromise;
      })
    );
    return;
  }

  // Network-first with cache fallback for app shell
  event.respondWith(
    fetch(request)
      .then((response) => {
        if (response && response.ok) {
          const copy = response.clone();
          caches.open(CACHE_VERSION).then((cache) => cache.put(request, copy));
        }
        return response;
      })
      .catch(() => caches.match(request))
  );
});
