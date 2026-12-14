const CACHE = 'street-legends-v1';
self.addEventListener('install', event => { self.skipWaiting(); });
self.addEventListener('activate', event => { event.waitUntil(clients.claim()); });
self.addEventListener('fetch', event => {
  const req = event.request;
  if (req.method !== 'GET' || new URL(req.url).origin !== self.location.origin) return;
  event.respondWith((async () => {
    const cache = await caches.open(CACHE);
    try {
      const response = await fetch(req);
      if (response && response.ok) cache.put(req, response.clone());
      return response;
    } catch (error) {
      const cached = await cache.match(req);
      if (cached) return cached;
      throw error;
    }
  })());
});