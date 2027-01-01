const CACHE = "oceanfood-v136";
const CORE = ["./", "./index.html", "./manifest.json", "./icon-192.png", "./icon-512.png", "./icon-maskable-512.png", "./apple-touch-icon.png", "./logo-header.png"];
const CDN = [
  "https://cdn.jsdelivr.net/npm/@supabase/supabase-js@2.45.4/dist/umd/supabase.js",
  "https://cdnjs.cloudflare.com/ajax/libs/xlsx/0.18.5/xlsx.full.min.js"
];
self.addEventListener("install", e => {
  e.waitUntil(caches.open(CACHE).then(async c => {
    await Promise.all(CORE.map(u => c.add(u).catch(() => {})));
    await Promise.all(CDN.map(u => fetch(u, {mode: "no-cors"}).then(r => c.put(u, r)).catch(() => {})));
  }));
  self.skipWaiting();
});
self.addEventListener("activate", e => {
  e.waitUntil(caches.keys().then(ks => Promise.all(ks.filter(k => k !== CACHE).map(k => caches.delete(k)))).then(() => self.clients.claim()));
});
self.addEventListener("fetch", e => {
  const req = e.request;
  if (req.method !== "GET") return;
  const url = new URL(req.url);
  if (url.hostname === "cdnjs.cloudflare.com" || url.hostname === "cdn.jsdelivr.net") {
    e.respondWith(caches.match(req).then(hit => hit || fetch(req).then(r => { const cp = r.clone(); caches.open(CACHE).then(c => c.put(req, cp)); return r; })));
    return;
  }
  if (url.origin !== location.origin) return; // سوبابيز وباقي الخدمات بتعدّي عادي
  // الصفحة: النسخة الجديدة من النت لو متاح (بمهلة 4 ثواني)، وإلا النسخة المحفوظة
  e.respondWith((async () => {
    const cache = await caches.open(CACHE);
    try {
      const ctl = new AbortController(); const t = setTimeout(() => ctl.abort(), 4000);
      const r = await fetch(req, {signal: ctl.signal}); clearTimeout(t);
      if (r.ok) cache.put(req, r.clone());
      return r;
    } catch (err) {
      return (await cache.match(req, {ignoreSearch: true})) || (req.mode === "navigate" ? await cache.match("./index.html") : Response.error());
    }
  })());
});

self.addEventListener("push", e => {
  let d = {};
  try{ d = e.data ? e.data.json() : {}; }catch(err){ d = {}; }
  const DEF = [
    {action: "sold", title: "الاذن اتباع كله ✅"},
    {action: "return", title: "الاذن مرتجع ❌"},
    {action: "snooze", title: "سيبه لبكره 💹"}
  ];
  const acts = (Array.isArray(d.actions) && d.actions.length)
    ? d.actions.filter(a => a && a.action && a.title).map(a => ({action: String(a.action), title: String(a.title)}))
    : DEF;
  e.waitUntil(self.registration.showNotification(d.title || "أوشين فود", {
    body: d.body || "", tag: "of-old-vouchers", icon: "icon-192.png",
    /* تنبيه سوبابيز ملخص لكل الأذون، فمفيش إذن واحد مقصود: كل زرار بيشتغل على القائمة كلها */
    data: {url: d.url || "./?old=1", num: d.perVoucher ? String(d.num || "") : ""},
    actions: acts
  }));
});
self.addEventListener("notificationclick", e => {
  e.notification.close();
  const d = e.notification.data || {};
  const num = d.num || "";
  const act = e.action || "";
  const target = (d.url || "./?old=1") + (num ? "&num=" + encodeURIComponent(num) : "") + (act ? "&act=" + encodeURIComponent(act) : "");
  e.waitUntil((async () => {
    const all = await self.clients.matchAll({type:"window", includeUncontrolled:true});
    for(const c of all){
      if(String(c.url).indexOf(self.location.origin) === 0){
        try{ await c.focus(); c.postMessage({type:"of-old-voucher", num:num, act:act}); return; }catch(err){}
      }
    }
    await self.clients.openWindow(target);
  })());
});
