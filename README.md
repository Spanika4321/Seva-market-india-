# 🌱 FOOD RESCUE INDIA

**Save Food. Share Hope.**

A community-powered food rescue platform that connects restaurants, bakeries, caterers and
event organizers with verified NGOs, community kitchens and volunteers to rescue surplus food
and deliver it to people who need it.

---

## ✨ What the app does

| Feature | Description |
| --- | --- |
| 🍛 **Food donation posting** | Donors post surplus food with quantity, category, freshness window and pickup details in under a minute |
| 📍 **Nearby food discovery** | Live feed of rescue listings around you with search and quick filters (veg, pickup today, nearby first) |
| 🤝 **Food claiming** | Verified NGOs and community kitchens claim the food that fits their kitchen |
| 🔐 **Pickup verification** | 4-digit verification codes keep every handover accountable |
| 🛡️ **Food safety checklist** | Six-point safety checklist must be confirmed before any food changes hands |
| ✅ **NGO verification** | Admins review and verify NGO partners before they can participate |
| 📜 **Donation history** | Every rescue is tracked from posted → claimed → picked up → delivered |
| 📊 **Impact tracking** | Meals rescued, kilograms of food saved, CO₂ emissions avoided and people fed |

## 👥 Four roles

1. **Food Donor** — restaurants, bakeries, caterers, event organizers and households sharing surplus food
2. **NGO / Food Receiver** — verified NGOs, shelters and community kitchens claiming nearby food
3. **Volunteer** — pickups and delivery between donors and receivers
4. **Admin** — NGO verification queue, community monitoring and full rescue oversight

## 🌐 Web App (PWA → APK)

A complete **mobile-first web app version** lives in [`webapp/`](webapp/) — same branding,
same features, fully offline-capable (PWA + service worker). Run it with
`cd webapp && python3 -m http.server 8080` or host it on GitHub Pages, then wrap it into an
APK with PWA Builder / WebIntoApp / AppsGeyser — step-by-step Hinglish guide:
[`webapp/README.md`](webapp/README.md).

## 🎨 Design

An original premium **green-and-white** design system built on Material 3:

- **Primary:** Deep Green `#0E5E40` · **Secondary:** Fresh Green `#2FAE68`
- **Background:** White / Light Cream `#FAF7F0`
- **Typography:** Inter (Regular / SemiBold / Bold / ExtraBold)
- Custom adaptive launcher icon, splash experience, onboarding illustrations and stat cards
- See [`design/BRAND_GUIDELINES.md`](design/BRAND_GUIDELINES.md) for the full brand kit

## 🛠 Technology (₹0 budget)

| Layer | Choice |
| --- | --- |
| Language | Kotlin (100% — no Java sources) |
| UI | Material 3 + AndroidX, ViewBinding, single-activity-per-screen + fragments |
| Data | On-device demo store (SharedPreferences + JSON), seed data for Chennai — **no backend, no paid APIs** |
| Build | Gradle 8.7 + Kotlin DSL, AGP 8.5, minSdk 24 / targetSdk 34 |
| CI | GitHub Actions builds debug + release APK artifacts on every push |

> **Demo mode:** authentication and data are local and seeded, so every screen works offline
> with realistic sample food rescues. Swapping `data/DataStore.kt` for a real backend later
> requires no UI changes.

## 🚀 Build & run

```bash
# open in Android Studio (Ladybug or newer) and press Run,
# or build from the command line:
./gradlew assembleDebug      # debug APK  → app/build/outputs/apk/debug/
./gradlew assembleRelease    # release APK → app/build/outputs/apk/release/
```

Requirements: JDK 17 and the Android SDK (API 34). GitHub Actions builds the APKs
automatically on every push — grab them from the **Artifacts** section of a workflow run.

## 🧪 Demo accounts

Any valid email + any password (6+ characters) signs in — the app creates the account on the
fly. To explore the full flow set, register with a chosen role:

- **Food Donor** → post surplus food from the dashboard
- **NGO / Food Receiver** → claim live listings via Discover (confirm the safety checklist first)
- **Volunteer** → volunteer for claimed pickups, then confirm pickup (verification code) and delivery
- **Admin** → review the NGO verification queue on the dashboard

## 📁 Project structure

```
app/src/main/java/com/foodrescueindia/app/
├── FoodRescueApp.kt            # Application class
├── model/Models.kt             # Role, Donation, FoodCategory, ImpactStats…
├── data/DataStore.kt           # Local demo store + Chennai seed data
├── data/SessionManager.kt      # Signed-in session
└── ui/
    ├── common/                 # Extensions, StatCardView, adapters
    └── screens/                # Splash, Onboarding, Login, Register, Main,
                                # Home, Discover, Rescues, Impact, Profile,
                                # CreateDonation, DonationDetail,
                                # SafetyChecklist, About
```

## 📄 License

© 2026 Food Rescue India. Built with care in India 🇮🇳 — free for every community.
