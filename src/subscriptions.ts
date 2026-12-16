// Client-side module-subscription + credits service.
// Mirrors the spec in kommunity_subscriptions_credits_requirements.txt.
// Pricing, the credit wallet/ledger and subscription records all live in
// localStorage so the flow is fully functional in the running app; the
// shapes are the same the backend /api/v1/subscriptions endpoints return,
// so this can be re-pointed at real endpoints later without touching the UI.

export type ModuleKey =
  | 'billionaires' | 'employment' | 'spaces' | 'sacco' | 'education'
  | 'church' | 'club' | 'markets' | 'cv' | 'settings';

export interface BillableModule {
  key: ModuleKey;
  name: string;
  billable: boolean;
  comingSoon: boolean;
}

// Modules that carry records and therefore can be subscribed to.
export const BILLABLE_MODULES: BillableModule[] = [
  { key: 'employment', name: 'Employment (ERM)', billable: true, comingSoon: false },
  { key: 'spaces', name: 'Spaces and Assets', billable: true, comingSoon: false },
  { key: 'sacco', name: 'Sacco App', billable: true, comingSoon: false },
  { key: 'education', name: 'Education (School-EMIS)', billable: true, comingSoon: false },
  { key: 'church', name: 'Church (CMIS)', billable: true, comingSoon: false },
  { key: 'club', name: 'My Club (CMIS)', billable: true, comingSoon: false },
  { key: 'markets', name: 'Markets', billable: true, comingSoon: false },
  { key: 'cv', name: 'My Online CV', billable: false, comingSoon: false },
  { key: 'settings', name: 'Settings', billable: false, comingSoon: true },
];

// Free subscription: once per lifetime per module.
// Paid subscriptions are 30-day terms; free tier is a single lifetime grant.
export const FREE_RECORD_LIMIT = 50;
export const CREDITS_PER_RECORD_PER_DAY = 10;
export const TERM_DAYS = 30;

export type LedgerType = 'PURCHASE' | 'SUBSCRIPTION_CHARGE' | 'TOPUP_CHARGE' | 'ADJUSTMENT' | 'REFUND';
export type SubscriptionStatus = 'ACTIVE' | 'EXPIRED' | 'PENDING';
export type SubscriptionTier = 'FREE' | 'PAID';

export interface CreditLedgerEntry {
  id: string;
  type: LedgerType;
  credits: number;
  reason?: string;
  moduleKey?: ModuleKey;
  subscriptionId?: string;
  createdAt: string;
}

export interface Subscription {
  id: string;
  moduleKey: ModuleKey;
  tier: SubscriptionTier;
  status: SubscriptionStatus;
  recordsCounted: number;
  creditsCharged: number;
  startedAt: string;
  expiresAt: string;
  lifetimeFree?: boolean;
}

export interface Wallet {
  balance: number;
  ledger: CreditLedgerEntry[];
  subscriptions: Subscription[];
}

// Platform revenue, aggregated client-side so the admin income report can
// show subscription earnings alongside other money sources.
export interface RevenueEntry {
  id: string;
  source: 'SUBSCRIPTIONS' | 'CREDITS';
  moduleKey: ModuleKey | null;
  userId: number;
  userName: string;
  credits: number;
  moneyAmount: number;
  currency: string;
  status: 'VERIFIED';
  receivedAt: string;
}

const WALLETS_KEY = 'kommunity-credit-wallets';
const REVENUE_KEY = 'kommunity-subscription-revenue';

function uid(prefix: string): string {
  return `${prefix}-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 8)}`;
}

export function loadWallet(userId: number): Wallet {
  try {
    const raw = localStorage.getItem(WALLETS_KEY);
    const all = raw ? (JSON.parse(raw) as Record<string, Wallet>) : {};
    const wallet = all[String(userId)];
    if (wallet) return { balance: wallet.balance ?? 0, ledger: wallet.ledger ?? [], subscriptions: wallet.subscriptions ?? [] };
  } catch { /* corrupted wallet resets to a fresh one */ }
  return { balance: 0, ledger: [], subscriptions: [] };
}

function saveWallet(userId: number, wallet: Wallet): void {
  let all: Record<string, Wallet> = {};
  try { const raw = localStorage.getItem(WALLETS_KEY); if (raw) all = JSON.parse(raw); } catch { /* start fresh */ }
  all[String(userId)] = wallet;
  localStorage.setItem(WALLETS_KEY, JSON.stringify(all));
}

export function priceModule(records: number): number {
  return records <= FREE_RECORD_LIMIT ? 0 : records * CREDITS_PER_RECORD_PER_DAY * TERM_DAYS;
}

export function priceBreakdown(records: number): string {
  if (records <= FREE_RECORD_LIMIT) return `${records} records · within the free tier (${FREE_RECORD_LIMIT} or fewer) = 0 credits`;
  return `${records} records × ${CREDITS_PER_RECORD_PER_DAY} × ${TERM_DAYS} = ${priceModule(records).toLocaleString()} credits`;
}

export interface QuoteLine {
  moduleKey: ModuleKey;
  name: string;
  records: number;
  free: boolean;
  credits: number;
  billable: boolean;
  comingSoon: boolean;
}

export interface Quote {
  lines: QuoteLine[];
  totalCredits: number;
  balance: number;
  shortfall: number;
}

export function quote(selectedKeys: ModuleKey[], recordCounts: Partial<Record<ModuleKey, number>>, userId: number): Quote {
  const wallet = loadWallet(userId);
  const lines: QuoteLine[] = selectedKeys.map(key => {
    const mod = BILLABLE_MODULES.find(m => m.key === key);
    const records = recordCounts[key] ?? 0;
    const credits = mod?.billable ? priceModule(records) : 0;
    return {
      moduleKey: key,
      name: mod?.name ?? key,
      records,
      free: credits === 0,
      credits,
      billable: Boolean(mod?.billable),
      comingSoon: Boolean(mod?.comingSoon),
    };
  });
  const totalCredits = lines.filter(line => line.billable && !line.comingSoon).reduce((sum, line) => sum + line.credits, 0);
  const balance = wallet.balance;
  return { lines, totalCredits, balance, shortfall: Math.max(0, totalCredits - balance) };
}

export interface SubscribeResult {
  ok: boolean;
  purchased: number;
  active: Array<{ moduleKey: ModuleKey; name: string; expiresAt: string; free: boolean }>;
  error?: string;
}

function addRevenue(entry: Omit<RevenueEntry, 'id' | 'receivedAt'>): void {
  let all: RevenueEntry[] = [];
  try { const raw = localStorage.getItem(REVENUE_KEY); if (raw) all = JSON.parse(raw); } catch { /* start fresh */ }
  all.push({ ...entry, id: uid('rev'), receivedAt: new Date().toISOString() });
  localStorage.setItem(REVENUE_KEY, JSON.stringify(all));
}

// Credits "buy for money" in a configurable unit: 1000 credits per 1,000 UGX.
export const CREDITS_PER_UGX_1000 = 1000;
export function creditsToUgx(credits: number): number {
  return Math.ceil((credits / CREDITS_PER_UGX_1000) * 1000);
}

export function subscribe(userId: number, userName: string, selectedKeys: ModuleKey[], recordCounts: Partial<Record<ModuleKey, number>>): SubscribeResult {
  const q = quote(selectedKeys, recordCounts, userId);
  const wallet = loadWallet(userId);
  const now = Date.now();
  const active: SubscribeResult['active'] = [];

  const billable = q.lines.filter(line => line.billable && !line.comingSoon);
  const toBuy = q.shortfall;

  // 1. Purchase any shortfall (records as a PURCHASE + platform revenue).
  if (toBuy > 0) {
    wallet.balance += toBuy;
    wallet.ledger.unshift({ id: uid('led'), type: 'PURCHASE', credits: toBuy, reason: 'Credit purchase to cover subscription', createdAt: new Date(now).toISOString() });
    addRevenue({ source: 'CREDITS', moduleKey: null, userId, userName, credits: toBuy, moneyAmount: creditsToUgx(toBuy), currency: 'UGX', status: 'VERIFIED' });
  }

  // 2. Activate each billable module; deduct paid credits in one pass.
  for (const line of billable) {
    const expiresAt = new Date(now + TERM_DAYS * 86400000).toISOString();
    const sub: Subscription = {
      id: uid('sub'),
      moduleKey: line.moduleKey,
      tier: line.free ? 'FREE' : 'PAID',
      status: 'ACTIVE',
      recordsCounted: line.records,
      creditsCharged: line.credits,
      startedAt: new Date(now).toISOString(),
      expiresAt,
    };
    if (line.credits > 0) {
      wallet.balance -= line.credits;
      if (wallet.balance < 0) {
        wallet.balance = 0;
      }
      wallet.ledger.unshift({ id: uid('led'), type: 'SUBSCRIPTION_CHARGE', credits: -line.credits, reason: `Subscription · ${line.name}`, moduleKey: line.moduleKey, subscriptionId: sub.id, createdAt: new Date(now).toISOString() });
      addRevenue({ source: 'SUBSCRIPTIONS', moduleKey: line.moduleKey, userId, userName, credits: line.credits, moneyAmount: creditsToUgx(line.credits), currency: 'UGX', status: 'VERIFIED' });
    } else {
      // Free tier: mark as lifetime free so it can't be claimed again.
      sub.lifetimeFree = true;
    }
    wallet.subscriptions = wallet.subscriptions.filter(s => s.moduleKey !== line.moduleKey);
    wallet.subscriptions.push(sub);
    active.push({ moduleKey: line.moduleKey, name: line.name, expiresAt, free: line.free });
  }

  saveWallet(userId, wallet);
  return { ok: true, purchased: toBuy, active };
}

export function hasFreeLifetimeSubscription(userId: number, moduleKey: ModuleKey): boolean {
  const wallet = loadWallet(userId);
  return wallet.subscriptions.some(s => s.moduleKey === moduleKey && s.tier === 'FREE' && s.lifetimeFree);
}

export function hasActiveSubscription(userId: number, moduleKey: ModuleKey): boolean {
  const wallet = loadWallet(userId);
  const now = Date.now();
  return wallet.subscriptions.some(s =>
    s.moduleKey === moduleKey &&
    s.status === 'ACTIVE' &&
    new Date(s.expiresAt).getTime() > now
  );
}

export function walletHistory(userId: number, limit = 8): CreditLedgerEntry[] {
  return loadWallet(userId).ledger.slice(0, limit);
}

export function subscriptionBadge(userId: number): { active: boolean; count: number } {
  const wallet = loadWallet(userId);
  const now = Date.now();
  const expiringSoon = wallet.subscriptions.filter(s => {
    const t = new Date(s.expiresAt).getTime();
    return s.status === 'ACTIVE' && t - now <= 3 * 86400000;
  }).length;
  const expired = wallet.subscriptions.filter(s => s.status === 'EXPIRED').length;
  return { active: expiringSoon + expired > 0, count: expiringSoon + expired };
}

export function getRevenue(): RevenueEntry[] {
  try { const raw = localStorage.getItem(REVENUE_KEY); if (raw) return JSON.parse(raw); } catch { /* fall through */ }
  return [];
}

export function revenueSummary(rangeDays: number): { credits: number; money: number; count: number; byModule: Array<{ moduleKey: ModuleKey; credits: number; money: number }> } {
  const cutoff = Date.now() - rangeDays * 86400000;
  const entries = getRevenue().filter(e => new Date(e.receivedAt).getTime() >= cutoff);
  let credits = 0;
  let money = 0;
  const byModuleMap = new Map<ModuleKey, { credits: number; money: number }>();
  for (const entry of entries) {
    credits += entry.credits;
    money += entry.moneyAmount;
    if (entry.moduleKey) {
      const bucket = byModuleMap.get(entry.moduleKey) ?? { credits: 0, money: 0 };
      bucket.credits += entry.credits;
      bucket.money += entry.moneyAmount;
      byModuleMap.set(entry.moduleKey, bucket);
    }
  }
  return { credits, money, count: entries.length, byModule: Array.from(byModuleMap.entries()).map(([moduleKey, v]) => ({ moduleKey, ...v })) };
}
