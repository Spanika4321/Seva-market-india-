/* ============================================================
   FOOD RESCUE INDIA — Save Food. Share Hope.
   Web app (PWA) · vanilla JS · local demo store (localStorage)
   ============================================================ */
(() => {
'use strict';

/* ---------------- constants ---------------- */
const LS_STORE  = 'foodrescue_store_v1';
const LS_SESSION = 'foodrescue_session_v1';
const LS_SEEN   = 'foodrescue_seen_v1';

const ROLES = { DONOR:'Food Donor', NGO:'NGO / Food Receiver', VOLUNTEER:'Volunteer', ADMIN:'Admin' };
const STATUSES = {
  AVAILABLE:'Available', CLAIMED:'Claimed', PICKED_UP:'Picked Up',
  DELIVERED:'Delivered', EXPIRED:'Expired', CANCELLED:'Cancelled'
};
const CATS = {
  COOKED:{label:'Cooked Meals', ic:'🍛'}, BAKERY:{label:'Bakery & Sweets', ic:'🥐'},
  FRUITS:{label:'Fruits & Vegetables', ic:'🍎'}, PACKAGED:{label:'Packaged Food', ic:'📦'},
  BEVERAGES:{label:'Beverages', ic:'☕'}, GRAINS:{label:'Grains & Staples', ic:'🌾'},
  EVENT:{label:'Event Leftovers', ic:'🎉'}, OTHER:{label:'Other', ic:'✨'}
};
const SAFETY_ITEMS = [
  'Food is freshly prepared or packaged and unopened',
  'Food has not been kept at room temperature for more than 2–3 hours',
  'Packaging is intact, sealed and hygienic',
  'No signs of spoilage — smell, texture and colour are normal',
  'Allergen information is shared with the receiver',
  'Cold food stays cold, hot food stays hot until handover'
];
const WEEKLY_GOAL = 20;

const HOUR = 3600e3, DAY = 24 * HOUR;

/* ---------------- state ---------------- */
let store = null;
let user = null;
let route = 'home';
let obIndex = 0;
let regRole = null;
let searchQ = '';
let discoverFilter = 'ALL';
let rescueFilter = null;
let currentDetailId = null;
let safetyState = new Array(6).fill(false);

/* ---------------- tiny helpers ---------------- */
const $  = (id) => document.getElementById(id);
const esc = (s) => String(s == null ? '' : s)
  .replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;')
  .replace(/"/g,'&quot;').replace(/'/g,'&#39;');
const num = (n) => Number(n || 0).toLocaleString('en-IN');
const kg  = (n) => { const r = Math.round(n * 10) / 10; return Number.isInteger(r) ? num(r) : r.toFixed(1); };

const fmtD  = (ms) => new Date(ms).toLocaleDateString('en-IN', { day:'numeric', month:'short' });
const fmtDT = (ms) => new Date(ms).toLocaleString('en-IN', { day:'numeric', month:'short', hour:'numeric', minute:'2-digit' });
const fmtT  = (ms) => new Date(ms).toLocaleTimeString('en-IN', { hour:'numeric', minute:'2-digit' });

function timeLeft(ms) {
  const diff = ms - Date.now();
  if (diff <= 0) return '';
  const mins = Math.floor(diff / 60000), hrs = Math.floor(mins / 60);
  if (hrs < 1)  return mins + ' min left';
  if (hrs < 24) return hrs + 'h left';
  return Math.floor(hrs / 24) + 'd left';
}
function toLocalInput(ms) {
  const d = new Date(ms), p = (n) => String(n).padStart(2, '0');
  return d.getFullYear() + '-' + p(d.getMonth()+1) + '-' + p(d.getDate()) + 'T' + p(d.getHours()) + ':' + p(d.getMinutes());
}
let toastTimer = null;
function toast(msg) {
  const t = $('toast');
  t.textContent = msg;
  t.classList.remove('hidden');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => t.classList.add('hidden'), 2600);
}
function showModal(html) { $('modalBox').innerHTML = html; $('modal').classList.remove('hidden'); }
function closeModal()   { $('modal').classList.add('hidden'); }

/* ---------------- data store ---------------- */
function newId() { return Math.random().toString(36).slice(2, 10); }

function seed() {
  const now = Date.now();
  const D = (o) => Object.assign({
    id:newId(), description:'', isVeg:true, createdAt:now,
    status:'AVAILABLE', claimedBy:'', claimedAt:0, volunteerBy:'',
    pickedUpAt:0, deliveredAt:0, pickupCode:''
  }, o);
  const donations = [
    D({ title:'Veg biryani — 40 boxes', description:'Freshly prepared vegetarian biryani packed in sealed food-grade boxes from tonight\u2019s bulk order.',
      category:'COOKED', quantity:'40 meals', meals:40, freshUntil:now+5*HOUR, pickupBy:now+4*HOUR,
      address:'12, Usman Road, T. Nagar', city:'Chennai', area:'T. Nagar', distanceKm:1.2,
      donorName:'Ananda Bhavan', phone:'9840012345', createdAt:now-2*HOUR }),
    D({ title:'Assorted bread & buns', description:'Today\u2019s unsold bread, buns and croissants. Sealed packs, baked this morning.',
      category:'BAKERY', quantity:'25 packs', meals:25, freshUntil:now+9*HOUR, pickupBy:now+8*HOUR,
      address:'5, Sastri Avenue, Adyar', city:'Chennai', area:'Adyar', distanceKm:3.4,
      donorName:'Bake Theory', phone:'9840077889', createdAt:now-4*HOUR }),
    D({ title:'Seasonal fruit crates', description:'Mixed banana, papaya and guava crates from the wholesale market. Ripe — best used today.',
      category:'FRUITS', quantity:'8 crates (~60 kg)', meals:60, freshUntil:now+14*HOUR, pickupBy:now+12*HOUR,
      address:'Koyambedu Market Road', city:'Chennai', area:'Koyambedu', distanceKm:6.8,
      donorName:'Koyambedu Wholesale Traders', phone:'9123456780', createdAt:now-6*HOUR }),
    D({ title:'Packaged biscuits & namkeen', description:'Unopened packaged snacks with 3+ months shelf life. Ideal for take-home ration kits.',
      category:'PACKAGED', quantity:'4 cartons', meals:20, freshUntil:now+30*HOUR, pickupBy:now+28*HOUR,
      address:'78, Luz Church Road, Mylapore', city:'Chennai', area:'Mylapore', distanceKm:4.1,
      donorName:'Grand Sweets', phone:'9841122334', createdAt:now-8*HOUR }),
    D({ title:'Filter coffee & tea thermoses', description:'Sealed beverage thermoses from this evening\u2019s cafe service. Still hot.',
      category:'BEVERAGES', quantity:'3 thermoses (~15 cups)', meals:15, freshUntil:now+3*HOUR, pickupBy:now+2*HOUR,
      address:'2nd Avenue, Anna Nagar', city:'Chennai', area:'Anna Nagar', distanceKm:5.0,
      donorName:'Cafe Meraki', phone:'9962771234', createdAt:now-1*HOUR }),
    D({ title:'Wedding buffet surplus — veg meals', description:'Hot buffet meals from a wedding reception. Packed hygienically by the catering team.',
      category:'EVENT', quantity:'80 meals', meals:80, freshUntil:now+8*HOUR, pickupBy:now+6*HOUR,
      address:'CAT Road, Guindy', city:'Chennai', area:'Guindy', distanceKm:2.5,
      donorName:'Sri Catering Services', phone:'9840984098', createdAt:now-3*HOUR,
      status:'CLAIMED', claimedBy:'Udhavum Karangal Foundation', claimedAt:now-HOUR, pickupCode:'2468' }),
    D({ title:'Rice & dal sacks', description:'Sealed 10 kg sacks of rice and toor dal from a temple donation drive.',
      category:'GRAINS', quantity:'12 sacks (~120 kg)', meals:120, freshUntil:now+40*HOUR, pickupBy:now+38*HOUR,
      address:'Mount Poonamallee Road, Porur', city:'Chennai', area:'Porur', distanceKm:7.9,
      donorName:'Sri Annadhana Trust', phone:'9444012345', createdAt:now-7*HOUR,
      status:'PICKED_UP', claimedBy:'Banyan Community Kitchen', claimedAt:now-5*HOUR,
      volunteerBy:'Divya R', pickedUpAt:now-2*HOUR, pickupCode:'1357' }),
    D({ title:'Festival sweets boxes', description:'Sealed mysore pak and laddu boxes from festival stock. Collected and delivered to a shelter.',
      category:'BAKERY', quantity:'30 boxes', meals:30, freshUntil:now-DAY, pickupBy:now-DAY,
      address:'100 Feet Road, Velachery', city:'Chennai', area:'Velachery', distanceKm:2.2,
      donorName:'Sweet Talk Bakery', phone:'9791012345', createdAt:now-2*DAY-HOUR,
      status:'DELIVERED', claimedBy:'Udhavum Karangal Foundation', claimedAt:now-2*DAY,
      volunteerBy:'Arun K', pickedUpAt:now-2*DAY+3*HOUR, deliveredAt:now-2*DAY+5*HOUR, pickupCode:'9876' }),
    D({ title:'Evening buffet surplus', description:'Conference buffet surplus delivered to a community kitchen in Mylapore.',
      category:'EVENT', quantity:'55 meals', meals:55, freshUntil:now-3*DAY, pickupBy:now-3*DAY,
      address:'GST Road, St. Thomas Mount', city:'Chennai', area:'St. Thomas Mount', distanceKm:4.8,
      donorName:'Grand Meridian Caterers', phone:'9884012345', createdAt:now-4*DAY-2*HOUR,
      status:'DELIVERED', claimedBy:'Banyan Community Kitchen', claimedAt:now-4*DAY,
      volunteerBy:'Vikram S', pickedUpAt:now-4*DAY+2*HOUR, deliveredAt:now-4*DAY+4*HOUR, pickupCode:'5555' }),
    D({ title:'Fresh idli-dosa batter', description:'Batter tubs not collected in time — past best-before, marked expired for safety.',
      category:'OTHER', quantity:'18 tubs', meals:18, freshUntil:now-2*HOUR, pickupBy:now-3*HOUR,
      address:'Beach Road, Adyar', city:'Chennai', area:'Adyar', distanceKm:3.0,
      donorName:'Darshini Kitchen', phone:'9094012345', createdAt:now-20*HOUR })
  ];
  const ngos = [
    { id:newId(), ngoName:'Udhavum Karangal Foundation', regNo:'TN/2019/0087',
      contactPerson:'Meena R (98400 12345)', kitchenAddress:'Community kitchen, Mylapore',
      submittedAt:now-2*DAY, status:'PENDING' },
    { id:newId(), ngoName:'Banyan Community Kitchen', regNo:'TN/2017/0433',
      contactPerson:'Suresh P (99620 55441)', kitchenAddress:'Kitchen annex, Adyar',
      submittedAt:now-DAY, status:'PENDING' },
    { id:newId(), ngoName:'Anna Nagar Food Bank', regNo:'TN/2015/0121',
      contactPerson:'Fatima A (91230 88776)', kitchenAddress:'Food bank hub, Anna Nagar',
      submittedAt:now-5*DAY, status:'VERIFIED' }
  ];
  const users = [{ name:'Demo Admin', email:'admin@foodrescueindia.org', phone:'9000000000',
    city:'Chennai', role:'ADMIN', memberSince:now-30*DAY, verified:true }];
  store = { donations, ngos, users };
  saveStore();
}

function loadStore() {
  try {
    const raw = localStorage.getItem(LS_STORE);
    if (raw) { store = JSON.parse(raw); }
  } catch (e) { store = null; }
  if (!store || !Array.isArray(store.donations)) seed();
  expireStale();
}
function saveStore() {
  try { localStorage.setItem(LS_STORE, JSON.stringify(store)); } catch (e) { /* private mode */ }
}
function expireStale() {
  let changed = false;
  store.donations.forEach(d => {
    if (d.status === 'AVAILABLE' && d.freshUntil < Date.now()) { d.status = 'EXPIRED'; changed = true; }
  });
  if (changed) saveStore();
}

function loadSession() {
  try { user = JSON.parse(localStorage.getItem(LS_SESSION) || 'null'); }
  catch (e) { user = null; }
}
function saveSession() { try { localStorage.setItem(LS_SESSION, JSON.stringify(user)); } catch (e) {} }
function clearSession() { user = null; try { localStorage.removeItem(LS_SESSION); } catch (e) {} }

/* ---------------- queries & impact ---------------- */
const byId  = (id) => store.donations.find(d => d.id === id);
const ngoByName = (name) => store.ngos.some(n => n.ngoName.toLowerCase() === String(name).toLowerCase() && n.status === 'VERIFIED');
const availableDonations = () => store.donations
  .filter(d => d.status === 'AVAILABLE').sort((a, b) => a.distanceKm - b.distanceKm);
function rescuesFor(u) {
  const all = store.donations;
  const mine = u.role === 'DONOR'     ? all.filter(d => d.donorName === u.name)
             : u.role === 'NGO'       ? all.filter(d => d.claimedBy === u.name)
             : u.role === 'VOLUNTEER' ? all.filter(d => d.volunteerBy === u.name)
             : all;
  return mine.slice().sort((a, b) => b.createdAt - a.createdAt);
}
function impactFor(u) {
  const delivered = rescuesFor(u).filter(d => d.status === 'DELIVERED');
  return statsOf(delivered);
}
function weeklyImpact(u) {
  const weekAgo = Date.now() - 7 * DAY;
  const delivered = rescuesFor(u).filter(d => d.status === 'DELIVERED' && d.deliveredAt >= weekAgo);
  return statsOf(delivered);
}
function statsOf(delivered) {
  const meals = delivered.reduce((s, d) => s + (d.meals || 0), 0);
  return { meals, rescues: delivered.length, kg: meals * 0.4, co2: meals * 0.4 * 2.5, people: meals };
}
function areaLine(d) {
  if (d.area && d.distanceKm) return d.area + ' · ' + d.distanceKm.toFixed(1) + ' km';
  return d.area || d.city;
}

/* ---------------- view routing ---------------- */
function showView(id) {
  ['view-splash','view-onboarding','view-auth','view-main'].forEach(v => $(v).classList.add('hidden'));
  $(id).classList.remove('hidden');
  window.scrollTo(0, 0);
}
function enterApp() {
  showView('view-main');
  setRoute('home');
}
function setRoute(r) {
  route = r;
  ['home','discover','rescues','impact','profile'].forEach(p => $('page-' + p).classList.add('hidden'));
  $('page-' + r).classList.remove('hidden');
  document.querySelectorAll('#bottomNav .nav-item').forEach(b =>
    b.classList.toggle('active', b.dataset.route === r));
  ({ home:renderHome, discover:renderDiscover, rescues:renderRescues,
     impact:renderImpact, profile:renderProfile })[r]();
  window.scrollTo(0, 0);
}

/* ---------------- shared snippets ---------------- */
function statHTML(ic, val, lbl) {
  return '<div class="stat"><div class="ic">' + ic + '</div>' +
    '<div class="val">' + esc(val) + '</div><div class="lbl">' + esc(lbl) + '</div></div>';
}
function feedCardHTML(d) {
  const t = timeLeft(d.freshUntil);
  return '<div class="dcard" data-action="open-detail" data-id="' + d.id + '">' +
    '<div class="dcard-top"><div class="dcard-ic">' + CATS[d.category].ic + '</div>' +
    '<div class="dcard-h"><div class="dcard-title">' + esc(d.title) + '</div>' +
    '<div class="dcard-donor">' + esc(d.donorName) + ' · ' + esc(areaLine(d)) + '</div></div>' +
    '<span class="pill st-' + d.status.toLowerCase() + '">' + STATUSES[d.status] + '</span></div>' +
    '<div class="dcard-desc">' + esc(d.description || d.quantity) + '</div>' +
    '<div class="dcard-meta"><span class="m"><b>' + esc(d.quantity) + '</b></span>' +
    '<span class="m">' + esc(areaLine(d)) + '</span><span class="spacer"></span>' +
    (t ? '<span class="time">⏰ ' + t + '</span>' : '') + '</div></div>';
}
function rescueRowHTML(d) {
  let sub;
  if (d.volunteerBy) sub = 'Volunteer: ' + d.volunteerBy;
  else if (d.claimedBy) sub = 'Claimed by ' + d.claimedBy;
  else sub = d.donorName + ' · ' + areaLine(d);
  const when = d.status === 'DELIVERED' ? d.deliveredAt : d.status === 'PICKED_UP' ? d.pickedUpAt
             : d.status === 'CLAIMED' ? d.claimedAt : d.createdAt;
  return '<div class="dcard" data-action="open-detail" data-id="' + d.id + '">' +
    '<div class="dcard-top"><div class="dcard-ic">' + CATS[d.category].ic + '</div>' +
    '<div class="dcard-h"><div class="dcard-title">' + esc(d.title) + '</div>' +
    '<div class="dcard-donor">' + esc(sub) + '</div></div>' +
    '<div style="text-align:right"><span class="pill st-' + d.status.toLowerCase() + '">' + STATUSES[d.status] + '</span>' +
    '<div class="dcard-donor" style="margin-top:4px">' + fmtD(when) + '</div></div></div></div>';
}

/* ---------------- HOME ---------------- */
function renderHome() {
  const imp = impactFor(user);
  const activeCount = rescuesFor(user).filter(d =>
    ['AVAILABLE','CLAIMED','PICKED_UP'].includes(d.status)).length;
  const dashTitle = { DONOR:'Donor Dashboard', NGO:'NGO Dashboard',
    VOLUNTEER:'Volunteer Dashboard', ADMIN:'Admin Dashboard' }[user.role];

  const postLabel = user.role === 'DONOR' ? 'Post Surplus Food'
                  : user.role === 'ADMIN' ? 'Verify NGO' : 'Nearby Food';
  const postIcon  = user.role === 'DONOR' ? '➕' : user.role === 'ADMIN' ? '🛡️' : '🧭';

  let html =
    '<div class="hero"><div class="hero-row"><div>' +
    '<div class="hero-greet">Namaste, ' + esc(user.name.split(' ')[0]) + '</div>' +
    '<div class="hero-sub">Save Food. Share Hope.</div></div>' +
    '<img class="hero-logo" src="./icons/icon-192.png" alt="Food Rescue India logo"></div>' +
    '<div class="hero-title">' + dashTitle + '</div>' +
    '<div class="stat-grid">' +
      statHTML('💚', num(imp.meals), 'Meals rescued') +
      statHTML('⚖️', kg(imp.kg), 'Food saved (kg)') +
      statHTML('🌱', kg(imp.co2), 'CO₂ avoided (kg)') +
      statHTML('⏳', num(activeCount), 'Active rescues') +
    '</div></div>' +
    '<div class="page-pad"><div class="section-title first">Quick actions</div>' +
    '<div class="qa-grid">' +
      '<div class="qa" data-action="qa-post"><div class="ic">' + postIcon + '</div><div class="lbl">' + postLabel + '</div></div>' +
      '<div class="qa" data-action="qa-nearby"><div class="ic">🧭</div><div class="lbl">Nearby Food</div></div>' +
      '<div class="qa" data-action="open-safety-screen"><div class="ic">🛡️</div><div class="lbl">Food Safety Checklist</div></div>' +
      '<div class="qa" data-action="qa-history"><div class="ic">🕘</div><div class="lbl">Donation History</div></div>' +
    '</div>';

  if (user.role === 'ADMIN') {
    html += '<div class="section-title">NGO Verification</div><div class="card-list">';
    if (store.ngos.length === 0) html += '<div class="empty">No NGOs waiting for verification.</div>';
    store.ngos.forEach(n => {
      const st = n.status === 'PENDING' ? '<span class="pill st-claimed">Pending review</span>'
               : n.status === 'VERIFIED' ? '<span class="pill st-delivered">Verified NGO ✓</span>'
               : '<span class="pill st-cancelled">Rejected</span>';
      html += '<div class="dcard" style="cursor:default"><div class="dcard-top">' +
        '<div class="dcard-ic">🤝</div><div class="dcard-h">' +
        '<div class="dcard-title">' + esc(n.ngoName) + '</div>' +
        '<div class="sub-line">Reg. ' + esc(n.regNo) + ' · ' + fmtD(n.submittedAt) + '</div></div>' + st + '</div>' +
        '<div class="sub-line" style="margin-top:10px">Contact: ' + esc(n.contactPerson) + '</div>' +
        '<div class="sub-line">Community kitchen: ' + esc(n.kitchenAddress) + '</div>';
      if (n.status === 'PENDING') {
        html += '<div class="ngo-actions">' +
          '<button class="btn btn-outline" style="color:var(--tomato);border-color:var(--tomato)" data-action="ngo-reject" data-id="' + n.id + '">Reject</button>' +
          '<button class="btn btn-primary" data-action="ngo-approve" data-id="' + n.id + '">Verify NGO</button></div>';
      }
      html += '</div>';
    });
    html += '</div>';
  } else {
    html += '<div class="section-title">Live rescue feed</div><div class="card-list">';
    const feed = availableDonations();
    if (feed.length === 0) html += '<div class="empty">No food rescue listings yet.<br>Be the first hero — post surplus food!</div>';
    feed.forEach(d => html += feedCardHTML(d));
    html += '</div>';
  }
  html += '</div>';
  $('page-home').innerHTML = html;
}

/* ---------------- DISCOVER ---------------- */
function renderDiscover() {
  const chips = [['ALL','All'],['VEG','Vegetarian'],['TODAY','Pickup today'],['NEARBY','Nearby first']];
  let html =
    '<div class="page-pad"><div class="section-title first" style="font-size:24px;font-weight:800;color:var(--pri-dark)">Discover Food</div>' +
    '<p class="sub" style="margin-top:4px">Surplus food waiting to be rescued near you</p>' +
    '<div class="searchbar"><span>🔍</span>' +
    '<input id="searchInput" type="text" placeholder="Search food, area or category…" value="' + esc(searchQ) + '">' +
    (searchQ ? '<button class="clear" data-action="clear-search">✕</button>' : '') + '</div>' +
    '<div class="chip-row">' +
    chips.map(([k, l]) => '<button class="chip' + (discoverFilter === k ? ' sel' : '') + '" data-action="chip-discover" data-k="' + k + '">' + l + '</button>').join('') +
    '</div><div class="card-list">';

  const endToday = new Date(); endToday.setHours(23,59,59,999);
  const q = searchQ.trim().toLowerCase();
  let list = availableDonations().filter(d => {
    if (q && !(d.title + ' ' + d.area + ' ' + d.city + ' ' + d.category + ' ' + CATS[d.category].label)
        .toLowerCase().includes(q)) return false;
    if (discoverFilter === 'VEG' && !d.isVeg) return false;
    if (discoverFilter === 'TODAY' && d.freshUntil > endToday.getTime()) return false;
    return true;
  });
  if (discoverFilter === 'NEARBY') list = list.slice().sort((a, b) => a.distanceKm - b.distanceKm);
  if (list.length === 0) html += '<div class="empty">No rescue listings match.<br>Try another category or clear the filters.</div>';
  list.forEach(d => html += feedCardHTML(d));
  html += '</div></div>';
  $('page-discover').innerHTML = html;
  const si = $('searchInput');
  if (si) {
    si.addEventListener('input', () => { searchQ = si.value; renderDiscoverPreserveFocus(); });
    if (searchQ) { si.focus(); si.setSelectionRange(searchQ.length, searchQ.length); }
  }
}
function renderDiscoverPreserveFocus() {
  renderDiscover();
}

/* ---------------- RESCUES ---------------- */
function renderRescues() {
  const opts = [null,'AVAILABLE','CLAIMED','PICKED_UP','DELIVERED','EXPIRED'];
  let html = '<div class="page-pad">' +
    '<div class="section-title first" style="font-size:24px;font-weight:800;color:var(--pri-dark)">My Rescues</div>' +
    '<p class="sub" style="margin-top:4px">Every rescue you have been part of</p>' +
    '<div class="chip-row">' +
    opts.map(s => '<button class="chip' + (rescueFilter === s ? ' sel' : '') + '" data-action="chip-rescue" data-k="' + (s || 'ALL') + '">' +
      (s ? STATUSES[s] : 'All') + '</button>').join('') +
    '</div><div class="card-list">';
  const all = rescuesFor(user);
  const list = rescueFilter ? all.filter(d => d.status === rescueFilter) : all;
  if (list.length === 0) html += '<div class="empty">No rescues yet.<br>Claim nearby food or post your first donation!</div>';
  list.forEach(d => html += rescueRowHTML(d));
  html += '</div></div>';
  $('page-rescues').innerHTML = html;
}

/* ---------------- IMPACT ---------------- */
function renderImpact() {
  const imp = impactFor(user);
  const wk = weeklyImpact(user);
  const pct = Math.min(100, Math.round((wk.meals / WEEKLY_GOAL) * 100));
  let html = '<div class="page-pad">' +
    '<div class="section-title first" style="font-size:24px;font-weight:800;color:var(--pri-dark)">Impact Tracker</div>' +
    '<p class="sub" style="margin-top:4px">Your rescue footprint so far</p>' +
    '<div class="impact-hero"><div class="ic">💚</div>' +
    '<div class="big">' + num(imp.meals) + '</div><div class="cap">Meals rescued</div>' +
    '<div class="eq">That\u2019s roughly ' + num(imp.meals) + ' meals — food that would have gone to waste.</div></div>' +
    '<div class="stat-grid">' +
      statHTML('⚖️', kg(imp.kg), 'Food saved (kg)') +
      statHTML('🌱', kg(imp.co2), 'CO₂ avoided (kg)') +
      statHTML('✅', num(imp.rescues), 'Completed rescues') +
      statHTML('👥', num(imp.people), 'People fed') +
    '</div>' +
    '<div class="week-card"><h3>This week</h3>' +
    '<p>' + num(wk.rescues) + ' rescues completed this week — ' + num(wk.meals) + ' meals rescued.</p>' +
    '<div class="progress"><i style="width:' + pct + '%"></i></div>' +
    '<div class="goal">' + num(wk.meals) + ' meals towards your weekly goal of ' + WEEKLY_GOAL + '</div></div>';
  if (imp.meals === 0) {
    html += '<div class="empty" style="margin-top:14px"><div style="font-size:28px">🌱</div><br><b>Your impact story starts here</b><br>Complete your first food rescue and watch this page fill with hope.</div>';
  }
  html += '</div>';
  $('page-impact').innerHTML = html;
}

/* ---------------- PROFILE ---------------- */
function renderProfile() {
  const verified = user.verified || ngoByName(user.name);
  let html = '<div class="page-pad">' +
    '<div class="prof-card"><div class="prof-row">' +
    '<div class="prof-av">🧑</div><div style="flex:1;min-width:0">' +
    '<div class="prof-name">' + esc(user.name) + '</div>' +
    '<div class="prof-role"><span class="tag">' + ROLES[user.role] + '</span>' +
    (verified ? '<span style="font-size:14px" title="Verified">✅</span>' : '') + '</div>' +
    '<div class="prof-since">Member since ' + fmtD(user.memberSince) + ' ' + new Date(user.memberSince).getFullYear() + '</div>' +
    '</div></div></div>' +
    '<div class="list-card">' +
      '<button class="lrow" data-action="nav-route" data-route="rescues"><span class="ic">🕘</span>Donation history<span class="chev">›</span></button>' +
      '<button class="lrow" data-action="open-safety-screen"><span class="ic">🛡️</span>Food safety checklist<span class="chev">›</span></button>' +
    '</div>' +
    '<div class="list-card">' +
      '<button class="lrow" data-action="open-about"><span class="ic">ℹ️</span>About the app<span class="chev">›</span></button>' +
      '<button class="lrow" data-action="share"><span class="ic">📤</span>Share Food Rescue India<span class="chev">›</span></button>' +
    '</div>' +
    '<button class="btn btn-outline btn-block" style="color:var(--tomato);border-color:var(--tomato);margin-top:22px" data-action="logout">Sign Out</button>' +
    '<div class="version-line">Food Rescue India · v1.0.0-web</div>' +
    '<div class="version-line" style="margin-top:6px">Made with care in India 🇮🇳</div></div>';
  $('page-profile').innerHTML = html;
}

/* ---------------- DETAIL SCREEN ---------------- */
function openDetail(id) {
  currentDetailId = id;
  safetyState = new Array(6).fill(false);
  renderDetail();
  $('screen-detail').classList.remove('hidden');
}
function renderDetail() {
  const d = byId(currentDetailId);
  if (!d) { closeScreens(); return; }
  const u = user;
  const t = timeLeft(d.freshUntil);
  const showCode = d.pickupCode && ['CLAIMED','PICKED_UP','DELIVERED'].includes(d.status);
  const canToggle = u.role === 'NGO' && d.status === 'AVAILABLE';

  let safetyHTML = '';
  SAFETY_ITEMS.forEach((item, i) => {
    safetyHTML += '<div class="safety-row' + (safetyState[i] ? ' done' : '') + (canToggle ? ' click' : '') +
      '" ' + (canToggle ? 'data-action="toggle-safety" data-i="' + i + '"' : '') + '>' +
      '<span class="box">✓</span><span>' + esc(item) + '</span></div>';
  });

  let claimHTML = '';
  if (d.claimedBy) {
    claimHTML = '<div class="facts"><div class="poster-row"><div class="ic">🤝</div><div class="grow">' +
      '<div class="facts cap">Claimed by</div><div class="val">' + esc(d.claimedBy) +
      (ngoByName(d.claimedBy) ? ' ✅' : '') + '</div></div></div>' +
      '<div class="sub-line" style="margin-top:8px">' +
      (d.volunteerBy ? 'Volunteer: ' + esc(d.volunteerBy) : 'Waiting for a pickup volunteer') + '</div></div>';
  }

  const allChecked = safetyState.every(Boolean);
  let actionHTML = '';
  const btn = (act, label, cls, enabled) =>
    '<button class="btn btn-primary btn-block ' + (cls || '') + '" data-action="' + act + '"' +
    (enabled === false ? ' disabled' : '') + '>' + label + '</button>';

  if (d.status === 'AVAILABLE' && u.role === 'NGO') {
    actionHTML = allChecked ? btn('claim', 'Claim This Food') : btn('noop', 'Confirm all safety checks →', '', false);
  } else if (d.status === 'AVAILABLE' && u.role === 'DONOR' && d.donorName === u.name) {
    actionHTML = btn('cancel-donation', 'Cancel Donation', 'btn-danger');
  } else if (d.status === 'AVAILABLE' && u.role === 'VOLUNTEER') {
    actionHTML = btn('noop', 'Waiting for an NGO to claim…', '', false);
  } else if (d.status === 'CLAIMED' && u.role === 'VOLUNTEER' && !d.volunteerBy) {
    actionHTML = btn('volunteer', 'Volunteer to Deliver');
  } else if (d.status === 'CLAIMED' && u.role === 'VOLUNTEER' && d.volunteerBy === u.name) {
    actionHTML = btn('pickup', 'Confirm Pickup');
  } else if (d.status === 'CLAIMED' && u.role === 'NGO' && d.claimedBy === u.name) {
    actionHTML = btn('noop', 'Waiting for a pickup volunteer…', '', false);
  } else if (d.status === 'PICKED_UP' && u.role === 'VOLUNTEER' && d.volunteerBy === u.name) {
    actionHTML = btn('deliver', 'Confirm Delivery');
  }

  $('screen-detail').innerHTML =
    '<div class="screen-bar"><button class="back" data-action="detail-back">←</button><h2>Food Details</h2></div>' +
    '<div class="screen-body">' +
    '<div class="det-hero"><div class="cat"><div class="ic">' + CATS[d.category].ic + '</div>' +
    '<span>' + CATS[d.category].label + '</span></div>' +
    '<h3>' + esc(d.title) + '</h3>' +
    '<div class="pills"><span class="pill solid">' + STATUSES[d.status] + '</span>' +
    (d.isVeg ? '<span class="pill solid">Veg</span>' : '') +
    (t ? '<span class="time-left">⏰ ' + t + '</span>' : '') + '</div></div>' +

    '<div class="facts" style="margin-top:12px"><div class="poster-row">' +
    '<div class="ic">🏪</div><div class="grow"><div class="facts cap">Posted by</div>' +
    '<div class="val">' + esc(d.donorName) + '</div></div>' +
    '<a class="call-btn" href="tel:' + esc(d.phone) + '">📞</a></div></div>' +

    '<div class="facts"><div class="row2">' +
    '<div><div class="cap">Quantity</div><div class="val">' + esc(d.quantity) + '</div></div>' +
    '<div><div class="cap">Fresh until</div><div class="val">' + fmtDT(d.freshUntil) + '</div></div></div>' +
    '<hr><div class="cap">Pickup</div><div class="desc">' + esc(d.address) + '</div>' +
    '<div class="sub-line" style="margin-top:6px">Pickup before ' + fmtT(d.pickupBy) + ' · ' + esc(areaLine(d)) + '</div></div>' +

    '<div class="facts"><div class="desc-cap">Description</div><div class="desc">' +
    esc(d.description || 'No description provided.') + '</div></div>' +
    claimHTML +

    (showCode ? '<div class="code-box"><span class="ic">🔐</span><div><div class="lbl">Pickup verification code</div>' +
      '<div class="code">' + esc(d.pickupCode) + '</div></div></div>' : '') +

    '<div class="facts"><div class="desc-cap" style="display:flex;align-items:center;gap:8px">🛡️ Food safety checklist</div>' +
    '<div class="safety-list">' + safetyHTML + '</div>' +
    '<div class="safety-note">If any point fails, please do not rescue the food. When in doubt, throw it out.</div></div>' +
    '</div>' +
    (actionHTML ? '<div class="screen-foot">' + actionHTML + '</div>' : '');
}
function closeScreens() {
  ['screen-detail','screen-create','screen-safety','screen-about'].forEach(s => $(s).classList.add('hidden'));
  currentDetailId = null;
}

/* ---------------- create donation ---------------- */
function openCreate() {
  const now = Date.now();
  $('screen-create').innerHTML =
    '<div class="screen-bar"><button class="back" data-action="create-back">←</button><h2>Post Surplus Food</h2></div>' +
    '<div class="screen-body">' +
    '<p class="sub" style="margin-top:14px">Fill in the details — a nearby NGO can claim it in minutes.</p>' +
    '<label class="field"><span>Food title</span><input id="dnTitle" type="text" placeholder="e.g. Fresh veg biryani — 40 boxes"></label>' +
    '<div class="form-title-cap">Food category</div>' +
    '<div class="cat-row" id="catRow"></div>' +
    '<label class="field"><span>Description</span><textarea id="dnDesc" rows="3" placeholder="What is the food? How is it packed?"></textarea></label>' +
    '<div class="btn-row"><label class="field"><span>Quantity (approx.)</span><input id="dnQty" type="text" placeholder="e.g. 40 meals / 12 kg"></label>' +
    '<label class="field"><span>Meals (approx.)</span><input id="dnMeals" type="number" min="1" placeholder="40"></label></div>' +
    '<div class="btn-row"><label class="field"><span>Fresh until</span><input id="dnFresh" type="datetime-local" value="' + toLocalInput(now + 6*HOUR) + '"></label>' +
    '<label class="field"><span>Pickup by</span><input id="dnPickup" type="datetime-local" value="' + toLocalInput(now + 5*HOUR) + '"></label></div>' +
    '<label class="field"><span>Pickup address</span><textarea id="dnAddr" rows="2" placeholder="Restaurant, bakery or event venue address"></textarea></label>' +
    '<div class="btn-row"><label class="field"><span>City</span><input id="dnCity" type="text" value="' + esc(user.city || 'Chennai') + '"></label>' +
    '<label class="field"><span>Contact person</span><input id="dnContact" type="text" value="' + esc(user.name) + '"></label></div>' +
    '</div>' +
    '<div class="screen-foot"><button class="btn btn-primary btn-block" data-action="create-submit">Post Food Donation</button></div>';
  let catHTML = '';
  Object.keys(CATS).forEach(k => {
    catHTML += '<button class="chip' + (k === 'COOKED' ? ' sel' : '') + '" data-action="cat-select" data-k="' + k + '">' + CATS[k].label + '</button>';
  });
  $('catRow').innerHTML = catHTML;
  $('screen-create').dataset.cat = 'COOKED';
  $('screen-create').classList.remove('hidden');
}

/* ---------------- safety screen ---------------- */
function openSafetyScreen() {
  let rows = '';
  SAFETY_ITEMS.forEach((item, i) => {
    rows += '<label class="safety-row click" style="margin-top:6px"><input type="checkbox" class="safchk" data-i="' + i + '" style="width:20px;height:20px;accent-color:var(--pri);flex:0 0 20px;margin-top:2px"><span>' + esc(item) + '</span></label>';
  });
  $('screen-safety').innerHTML =
    '<div class="screen-bar"><button class="back" data-action="safety-back">←</button><h2>Food Safety Checklist</h2></div>' +
    '<div class="screen-body"><p class="sub" style="margin-top:14px">Confirm these points before handing over or accepting food</p>' +
    '<div class="facts" style="margin-top:14px"><div class="safety-list">' + rows + '</div></div>' +
    '<div class="safety-warn">⚠️ If any point fails, please do not rescue the food. When in doubt, throw it out.</div></div>' +
    '<div class="screen-foot"><button class="btn btn-primary btn-block" id="safetyBtn" data-action="safety-confirm" disabled>All Checked — Proceed</button></div>';
  $('screen-safety').querySelectorAll('.safchk').forEach(cb => {
    cb.addEventListener('change', () => {
      const all = Array.from($('screen-safety').querySelectorAll('.safchk')).every(c => c.checked);
      $('safetyBtn').disabled = !all;
    });
  });
  $('screen-safety').classList.remove('hidden');
}

/* ---------------- about screen ---------------- */
function openAbout() {
  $('screen-about').innerHTML =
    '<div class="screen-bar"><button class="back" data-action="about-back">←</button><h2>About</h2></div>' +
    '<div class="screen-body">' +
    '<div class="about-card"><img src="./icons/icon-192.png" alt="Food Rescue India logo">' +
    '<h3>FOOD RESCUE INDIA</h3><div class="tag">Save Food. Share Hope.</div>' +
    '<p>Food Rescue India is a community-powered food rescue platform that connects restaurants, bakeries, caterers and event organizers with verified NGOs, community kitchens and volunteers to rescue surplus food and deliver it to people who need it.</p>' +
    '<p style="margin-top:12px;font-size:12px;font-weight:600;letter-spacing:.05em;color:var(--faint)">VERSION 1.0.0-WEB</p></div>' +
    '<div class="about-block"><h4>Our mission</h4><p>No good food should reach the dustbin while anyone sleeps hungry. We make rescuing surplus food simple, safe and verifiable — one pickup at a time.</p></div>' +
    '<div class="about-block"><h4>How it works</h4><p>1. Donors post surplus food with pickup details.<br>2. Verified NGOs claim the food that fits their kitchen.<br>3. Volunteers pick up and deliver with verification codes.<br>4. Everyone tracks meals rescued and CO₂ avoided.</p></div>' +
    '<div class="about-block"><h4>What we stand for</h4><p>• Zero waste, zero hunger<br>• Verified and accountable partners<br>• Food safety first, always<br>• Free for every community</p></div>' +
    '<div class="contact-card"><span class="ic">📧</span><div><div class="cap">Reach us</div><b>hello@foodrescueindia.org</b></div></div>' +
    '<div class="version-line">Made with care in India 🇮🇳</div></div>';
  $('screen-about').classList.remove('hidden');
}

/* ---------------- onboarding ---------------- */
function initOnboarding() {
  const slides = [
    { img:'./img/login.png', t:'Rescue Surplus Food',      b:'Restaurants, bakeries, caterers and event organizers post surplus food in seconds instead of letting good food go to waste.' },
    { img:'./img/ob1.png',   t:'Find Food Nearby',         b:'Verified NGOs and community kitchens discover nearby rescue listings on a live feed, sorted by pickup window and distance.' },
    { img:'./img/ob2.png',   t:'Deliver With Volunteers',  b:'Volunteers pick up and hand over food with simple verification codes, keeping every rescue safe, tracked and accountable.' },
    { img:'./img/ob3.png',   t:'Track Your Impact',        b:'Watch meals rescued, kilograms of food saved and CO₂ emissions avoided grow with every completed rescue.' }
  ];
  $('obSlides').innerHTML = slides.map(s =>
    '<div class="ob-slide"><img src="' + s.img + '" alt=""><h2>' + s.t + '</h2><p>' + s.b + '</p></div>').join('');
  $('obDots').innerHTML = slides.map((s, i) => '<i class="' + (i === 0 ? 'on' : '') + '"></i>').join('');
  obIndex = 0;
  $('obNext').textContent = 'Continue';
}
function obGo(delta) {
  const slidesEl = $('obSlides');
  const count = slidesEl.children.length;
  if (delta === 1) {
    if (obIndex < count - 1) { obIndex++; syncOb(); slidesEl.scrollTo({ left: slidesEl.clientWidth * obIndex, behavior:'smooth' }); }
    else finishOnboarding();
  }
}
function syncOb() {
  $('obDots').querySelectorAll('i').forEach((d, i) => d.classList.toggle('on', i === obIndex));
  $('obNext').textContent = obIndex === 3 ? 'Get Started' : 'Continue';
}
function finishOnboarding() {
  try { localStorage.setItem(LS_SEEN, '1'); } catch (e) {}
  showView('view-auth');
}

/* ---------------- auth ---------------- */
function doLogin() {
  const email = $('loginEmail').value.trim();
  const pass  = $('loginPassword').value;
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) { toast('Please enter a valid email address'); return; }
  if (pass.length < 6) { toast('Password must be at least 6 characters'); return; }
  const existing = store.users.find(u => u.email.toLowerCase() === email.toLowerCase());
  user = existing || {
    name: email.split('@')[0].replace(/[._-]/g, ' ').replace(/\b\w/g, c => c.toUpperCase()),
    email, phone:'', city:'Chennai', role:'DONOR', memberSince:Date.now(), verified:false
  };
  saveSession();
  toast('Welcome back!');
  enterApp();
}
function doRegister() {
  const name = $('regName').value.trim();
  const email = $('regEmail').value.trim();
  const phone = $('regPhone').value.trim();
  const city = $('regCity').value.trim();
  const p1 = $('regPassword').value, p2 = $('regConfirm').value;
  if (!name) { toast('Please enter your full name'); return; }
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) { toast('Please enter a valid email address'); return; }
  if (phone.length !== 10 || !/^\d+$/.test(phone)) { toast('Please enter a valid 10-digit mobile number'); return; }
  if (!city) { toast('Please enter your city'); return; }
  if (p1.length < 6) { toast('Password must be at least 6 characters'); return; }
  if (p1 !== p2) { toast('Passwords do not match'); return; }
  if (!regRole) { toast('Please choose a role'); return; }
  user = { name, email, phone, city, role:regRole, memberSince:Date.now(), verified:false };
  store.users = store.users.filter(u => u.email.toLowerCase() !== email.toLowerCase());
  store.users.push(user);
  saveStore(); saveSession();
  toast('Account created. Welcome aboard!');
  enterApp();
}

/* ---------------- actions / flows ---------------- */
function claimDonation() {
  const d = byId(currentDetailId); if (!d) return;
  if (!safetyState.every(Boolean)) { toast('Please confirm all safety points'); return; }
  d.status = 'CLAIMED'; d.claimedBy = user.name; d.claimedAt = Date.now();
  d.pickupCode = String(Math.floor(1000 + Math.random() * 9000));
  saveStore();
  toast('Food claimed! Please coordinate pickup with the donor.');
  renderDetail(); renderHome();
}
function volunteerForPickup() {
  const d = byId(currentDetailId); if (!d) return;
  d.volunteerBy = user.name; saveStore();
  toast('You are the delivery volunteer. Thank you!');
  renderDetail(); renderHome();
}
function pickupModal() {
  showModal('<h3>Confirm Pickup</h3><p>Enter the 4-digit pickup code shown to the donor and NGO.</p>' +
    '<input id="codeInput" type="number" inputmode="numeric" maxlength="4" placeholder="••••">' +
    '<div class="modal-btns"><button class="btn btn-outline" data-action="modal-close">Close</button>' +
    '<button class="btn btn-primary" data-action="pickup-confirm">Confirm</button></div>');
  setTimeout(() => { const i = $('codeInput'); if (i) i.focus(); }, 100);
}
function confirmPickup() {
  const code = ($('codeInput').value || '').trim();
  const d = byId(currentDetailId);
  if (d && code === d.pickupCode) {
    d.status = 'PICKED_UP'; d.pickedUpAt = Date.now(); saveStore(); closeModal();
    toast('Pickup confirmed at donor location.');
    renderDetail(); renderHome();
  } else {
    toast('That code doesn\u2019t match. Please check and try again.');
  }
}
function confirmDelivery() {
  const d = byId(currentDetailId); if (!d) return;
  d.status = 'DELIVERED'; d.deliveredAt = Date.now(); saveStore();
  toast('Delivery completed. Hope delivered! 🌱');
  renderDetail(); renderHome();
}
function cancelDonation() {
  const d = byId(currentDetailId); if (!d) return;
  showModal('<h3>Cancel this donation?</h3><p>The listing will be marked as cancelled and NGOs can no longer claim it.</p>' +
    '<div class="modal-btns"><button class="btn btn-outline" data-action="modal-close">Keep it</button>' +
    '<button class="btn btn-danger" data-action="cancel-confirm">Cancel Donation</button></div>');
}
function doCancelDonation() {
  const d = byId(currentDetailId); if (!d) return;
  d.status = 'CANCELLED'; saveStore(); closeModal(); closeScreens();
  toast('Donation cancelled.');
  renderHome();
}
function createSubmit() {
  const title = $('dnTitle').value.trim();
  const qty = $('dnQty').value.trim();
  const addr = $('dnAddr').value.trim();
  const contact = $('dnContact').value.trim();
  if (!title) { toast('Please give your food a title'); return; }
  if (!qty) { toast('Please describe the quantity'); return; }
  if (!addr) { toast('Please enter the pickup address'); return; }
  if (!contact) { toast('Please enter a contact person and number'); return; }
  const fresh = new Date($('dnFresh').value).getTime() || Date.now() + 6*HOUR;
  const pickup = new Date($('dnPickup').value).getTime() || Date.now() + 5*HOUR;
  const meals = Math.max(1, parseInt($('dnMeals').value, 10) || 10);
  const cat = $('screen-create').dataset.cat || 'COOKED';
  store.donations.unshift({
    id:newId(), title, description:$('dnDesc').value.trim(), category:cat,
    quantity:qty, meals, freshUntil:fresh, pickupBy:pickup, address:addr,
    city:$('dnCity').value.trim() || 'Chennai', area:addr.split(',')[0].trim() || 'Chennai',
    distanceKm:1 + (Date.now() % 60) / 10, donorName:user.name, phone:user.phone || '',
    isVeg:true, createdAt:Date.now(), status:'AVAILABLE', claimedBy:'', claimedAt:0,
    volunteerBy:'', pickedUpAt:0, deliveredAt:0, pickupCode:''
  });
  saveStore(); closeScreens();
  toast('Food posted! NGOs nearby have been notified.');
  setRoute('home');
}
function setNgoStatus(id, status) {
  const n = store.ngos.find(x => x.id === id); if (!n) return;
  n.status = status; saveStore();
  toast(status === 'VERIFIED' ? 'NGO verified ✓' : 'NGO application rejected');
  renderHome();
}
function shareApp() {
  const text = 'Food Rescue India — Save Food. Share Hope. Join me in rescuing surplus food and delivering it to people who need it.';
  if (navigator.share) {
    navigator.share({ title:'Food Rescue India', text, url:location.href }).catch(() => {});
  } else if (navigator.clipboard) {
    navigator.clipboard.writeText(text + ' ' + location.href).then(() => toast('Link copied — share the hope!'));
  } else toast(text);
}
function logout() {
  clearSession();
  showView('view-auth');
  $('panel-register').classList.add('hidden');
  $('panel-login').classList.remove('hidden');
  toast('Signed out. See you soon!');
}

/* ---------------- global event delegation ---------------- */
document.addEventListener('click', (ev) => {
  const el = ev.target.closest('[data-action]');
  if (!el) return;
  const a = el.dataset.action;
  switch (a) {
    case 'ob-skip': finishOnboarding(); break;
    case 'ob-next': obGo(1); break;
    case 'go-register': $('panel-login').classList.add('hidden'); $('panel-register').classList.remove('hidden'); break;
    case 'go-login': $('panel-register').classList.add('hidden'); $('panel-login').classList.remove('hidden'); break;
    case 'login': doLogin(); break;
    case 'register': doRegister(); break;
    case 'role-select':
      regRole = el.dataset.role;
      document.querySelectorAll('.role-card').forEach(c => c.classList.toggle('sel', c.dataset.role === regRole));
      break;
    case 'nav': setRoute(el.dataset.route); break;
    case 'nav-route': setRoute(el.dataset.route); break;
    case 'qa-post':
      if (user.role === 'DONOR') openCreate();
      else if (user.role === 'ADMIN') setRoute('home');
      else setRoute('discover');
      break;
    case 'qa-nearby': setRoute('discover'); break;
    case 'open-safety-screen': openSafetyScreen(); break;
    case 'qa-history': setRoute('rescues'); break;
    case 'open-detail': openDetail(el.dataset.id); break;
    case 'chip-discover': discoverFilter = el.dataset.k; renderDiscover(); break;
    case 'chip-rescue': rescueFilter = el.dataset.k === 'ALL' ? null : el.dataset.k; renderRescues(); break;
    case 'clear-search': searchQ = ''; renderDiscover(); break;
    case 'open-create': openCreate(); break;
    case 'create-back': closeScreens(); break;
    case 'create-submit': createSubmit(); break;
    case 'cat-select':
      $('screen-create').dataset.cat = el.dataset.k;
      $('catRow').querySelectorAll('.chip').forEach(c => c.classList.toggle('sel', c.dataset.k === el.dataset.k));
      break;
    case 'safety-back': closeScreens(); break;
    case 'safety-confirm': toast('Food safety checklist confirmed ✓'); closeScreens(); break;
    case 'open-about': openAbout(); break;
    case 'about-back': closeScreens(); break;
    case 'detail-back': closeScreens(); break;
    case 'toggle-safety':
      safetyState[Number(el.dataset.i)] = !safetyState[Number(el.dataset.i)];
      renderDetail(); break;
    case 'claim': claimDonation(); break;
    case 'volunteer': volunteerForPickup(); break;
    case 'pickup': pickupModal(); break;
    case 'pickup-confirm': confirmPickup(); break;
    case 'deliver': confirmDelivery(); break;
    case 'cancel-donation': cancelDonation(); break;
    case 'cancel-confirm': doCancelDonation(); break;
    case 'noop': break;
    case 'ngo-approve': setNgoStatus(el.dataset.id, 'VERIFIED'); break;
    case 'ngo-reject': setNgoStatus(el.dataset.id, 'REJECTED'); break;
    case 'share': shareApp(); break;
    case 'logout': logout(); break;
    case 'modal-close': closeModal(); break;
  }
});
$('modal').addEventListener('click', (ev) => { if (ev.target.id === 'modal') closeModal(); });

/* ---------------- boot ---------------- */
function boot() {
  loadStore();
  loadSession();
  initOnboarding();

  setTimeout(() => {
    let seen = false;
    try { seen = localStorage.getItem(LS_SEEN) === '1'; } catch (e) {}
    if (!seen) showView('view-onboarding');
    else if (user) enterApp();
    else showView('view-auth');
  }, 1600);

  if ('serviceWorker' in navigator && (location.protocol === 'https:' || location.hostname === 'localhost')) {
    navigator.serviceWorker.register('./sw.js').catch(() => {});
  }
}
document.addEventListener('DOMContentLoaded', boot);
})();
