# 🌐 FOOD RESCUE INDIA — Web App (PWA → APK)

Yeh **FOOD RESCUE INDIA** ka complete mobile-first web app hai — same branding
(FOOD RESCUE INDIA · Save Food. Share Hope.), same features jo Android app me hain,
aur **100% offline-capable** (service worker + localStorage). Koi paid API nahi, koi
backend nahi — ₹0 budget.

## 📁 Files

```
webapp/
├── index.html      # App shell (splash, onboarding, auth, 5 tabs, overlays)
├── styles.css      # Green-and-white brand design system
├── app.js          # Saara logic: data store, flows, roles, impact
├── manifest.json   # PWA manifest (APK converters isi se read karte hain)
├── sw.js           # Service worker (offline cache)
├── icons/          # 192/512 + maskable icons
├── img/            # Onboarding illustrations
└── fonts/          # Inter (woff2)
```

## 🧪 Local run

```bash
cd webapp
python3 -m http.server 8080
# browser: http://localhost:8080
```

## 🏗️ APK banane ke 3 tarike (sab free)

### Option A — PWA Builder (recommended, signed APK)

1. Pehle web app ko **permanent HTTPS link** pe host karo — **GitHub Pages**:
   - GitHub repo → **Settings → Pages**
   - Source: **Deploy from a branch** → Branch: `main` (ya apni working branch) → Folder: `/ (root)` → **Save**
   - 1–2 min me site live: `https://<username>.github.io/<repo>/webapp/`
2. https://www.pwabuilder.com kholo → apna URL paste karo → **Start**
3. **Package for stores → Android → Download** → ZIP me **signed APK + AAB** milte hain
   (Play Store ready). Zero code, zero cost.

### Option B — WebIntoApp (URL → APK, sabse simple)

1. https://webintoapp.com → free account → **New App → Author & upload URL**
2. Apna hosted URL paste karo → build → **APK download**

### Option C — AppsGeyser (instant)

1. https://appsgeyser.com → **Website** template
2. URL paste karo → **Create** → APK ready download

## 📱 App ke andar kya hai

- Splash + 4 onboarding slides + login/register (4 roles: Food Donor, NGO, Volunteer, Admin)
- Role-aware dashboard: meals / kg / CO₂ / active rescues
- Post Surplus Food form (category chips, quantity, fresh-until & pickup time, address)
- Discover: search + filters (All / Veg / Pickup today / Nearby first)
- Claim flow (NGO) — **6-point food safety checklist** pehle confirm karna zaroori
- Volunteer flow: volunteer → **4-digit pickup verification code** → Confirm Delivery
- Admin: NGO verification queue (approve / reject)
- My Rescues (history, status filters) + Impact Tracker (meals, kg, CO₂, people fed, weekly goal)
- Demo data pre-seeded (Chennai) — localStorage me save hota hai, device-wise alag

## ⚠️ Notes

- Data **per-device** save hota hai (localStorage) — real backend baad me jod sakte ho.
- APK wrapper tools (Option B/C) app ko WebView me kholte hain; service worker wahan
  bhi kaam karta hai to app **offline bhi chalega**.
- Play Store pe publish karna ho to **Option A ka signed AAB** use karo.
