/* DualCalculator service worker — offline-first app shell.
 * The cache name changes whenever index.html changes (stamped at build time), which is what
 * makes browsers install the new worker and lets the page offer a "new version" reload. */
const CACHE = 'dualcalculator-v104-22tools';
const CACHE_PREFIX = 'dualcalculator-';

// Must be fetched for the install to succeed. A missing core file means a broken deploy, so we want a retry.
const CORE = ['./index.html'];
// Nice to have offline. One missing file must never block the install.
const OPTIONAL = ['./manifest.webmanifest', './icon.svg', './icon-192.png', './icon-512.png', './apple-touch-icon.png', './favicon-48.png'];

async function precache(cache, url, required) {
  try {
    const res = await fetch(new Request(url, { cache: 'reload' }));
    if (!res.ok) throw new Error(url + ' → HTTP ' + res.status);
    await cache.put(url, res.clone());
    if (url === './index.html') await cache.put('./', res);
  } catch (err) {
    if (required) throw err;
  }
}

self.addEventListener('install', (event) => {
  event.waitUntil((async () => {
    const cache = await caches.open(CACHE);
    await Promise.all([
      ...CORE.map((u) => precache(cache, u, true)),
      ...OPTIONAL.map((u) => precache(cache, u, false))
    ]);
    await self.skipWaiting();
  })());
});

self.addEventListener('activate', (event) => {
  event.waitUntil((async () => {
    const keys = await caches.keys();
    await Promise.all(keys.filter((k) => k.startsWith(CACHE_PREFIX) && k !== CACHE).map((k) => caches.delete(k)));
    await self.clients.claim();
  })());
});

function fetchWithTimeout(request, ms) {
  const ctl = typeof AbortController === 'function' ? new AbortController() : null;
  const timer = ctl ? setTimeout(() => ctl.abort(), ms) : 0;
  return fetch(request, ctl ? { signal: ctl.signal } : undefined).finally(() => clearTimeout(timer));
}

const cacheable = (res) => res && res.ok && res.type === 'basic' && !res.redirected;

/** Page loads: the network wins when it answers quickly, so updates arrive; otherwise the cached copy opens instantly. */
async function handleNavigation(event) {
  const cache = await caches.open(CACHE);
  try {
    const res = await fetchWithTimeout(event.request, 4000);
    if (cacheable(res)) event.waitUntil(cache.put('./index.html', res.clone()));
    return res;
  } catch (err) {
    const cached = (await cache.match('./index.html', { ignoreSearch: true })) || (await cache.match('./', { ignoreSearch: true }));
    return cached || Response.error();
  }
}

/** Everything else on our own origin: serve from cache immediately, refresh it in the background. */
async function staleWhileRevalidate(event) {
  const cache = await caches.open(CACHE);
  const cached = await cache.match(event.request);
  const refresh = fetch(event.request)
    .then((res) => { if (cacheable(res)) cache.put(event.request, res.clone()); return res; })
    .catch(() => null);
  if (cached) { event.waitUntil(refresh); return cached; }
  return (await refresh) || Response.error();
}

self.addEventListener('fetch', (event) => {
  const request = event.request;
  if (request.method !== 'GET') return;
  const url = new URL(request.url);
  if (url.origin !== self.location.origin) return; // ads, fonts, analytics: never touch third parties
  if (request.mode === 'navigate') event.respondWith(handleNavigation(event));
  else event.respondWith(staleWhileRevalidate(event));
});
