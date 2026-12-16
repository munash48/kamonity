import { useMemo, useState } from 'react';
import { CreditCard, X } from 'lucide-react';
import {
  BILLABLE_MODULES, ModuleKey, quote, subscribe, loadWallet,
  creditsToUgx, priceBreakdown, subscriptionBadge, hasFreeLifetimeSubscription,
  type Quote, type SubscribeResult, type Subscription,
} from '../subscriptions';

type Props = {
  userId: number;
  userName?: string;
  recordCounts?: Partial<Record<ModuleKey, number>>;
  onRequireAuth?: () => void;
};

export function SubscribeLauncher({ userId, userName, recordCounts = {}, onRequireAuth }: Props) {
  const [open, setOpen] = useState(false);
  const [selected, setSelected] = useState<ModuleKey[]>([]);
  const [busy, setBusy] = useState(false);
  const [result, setResult] = useState<SubscribeResult | null>(null);
  const [error, setError] = useState('');
  const [walletTick, setWalletTick] = useState(0);

  const badge = useMemo(() => subscriptionBadge(userId), [userId, walletTick]);
  const wallet = useMemo(() => loadWallet(userId), [userId, walletTick, result]);
  const quoteNow: Quote | null = useMemo(
    () => (selected.length ? quote(selected, recordCounts, userId) : null),
    [selected, recordCounts, userId, walletTick],
  );

  const activeSubs = useMemo(() => {
    const map = new Map<ModuleKey, Subscription>();
    wallet.subscriptions.forEach(s => {
      if (s.status === 'ACTIVE' && new Date(s.expiresAt).getTime() > Date.now()) {
        map.set(s.moduleKey, s);
      }
    });
    return map;
  }, [wallet, walletTick]);

  function remainingDays(moduleKey: ModuleKey): number | null {
    const sub = activeSubs.get(moduleKey);
    if (!sub) return null;
    const ms = new Date(sub.expiresAt).getTime() - Date.now();
    return Math.max(0, Math.ceil(ms / 86400000));
  }

  const toggle = (key: ModuleKey, billable: boolean, comingSoon: boolean) => {
    if (!billable || comingSoon) return;
    setSelected(prev => prev.includes(key) ? prev.filter(k => k !== key) : [...prev, key]);
    setResult(null);
  };

  const confirm = async () => {
    if (!selected.length || busy) return;
    setBusy(true);
    setError('');
    try {
      const res = subscribe(userId, userName ?? 'You', selected, recordCounts);
      setResult(res);
      setSelected([]);
      setWalletTick(t => t + 1);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not subscribe.');
    } finally {
      setBusy(false);
    }
  };

  const close = () => { setOpen(false); setResult(null); };

  const onClick = () => {
    if (!userId || userId === 0) { onRequireAuth?.(); return; }
    setOpen(true);
  };

  const billableRows = BILLABLE_MODULES;

  const hasFreeLifetime = useMemo(() => {
    const set = new Set<ModuleKey>();
    billableRows.forEach(mod => {
      if (hasFreeLifetimeSubscription(userId, mod.key)) set.add(mod.key);
    });
    return set;
  }, [userId, walletTick]);

  return (
    <>
      <button
        className="module-suggestion-launcher subscribe-launcher"
        onClick={onClick}
        aria-label="Subscribe to a module"
      >
        <CreditCard size={16} /> Subscribe to Apps
        {badge.active && (
          <span className="subscribe-badge" title="A subscription needs renewing">
            <i />{badge.count}
          </span>
        )}
      </button>

      {open && userId !== 0 && (
        <div className="post-modal-backdrop subscribe-backdrop" onMouseDown={event => { if (event.target === event.currentTarget) close(); }}>
          <section className="post-modal subscribe-dialog" role="dialog" aria-modal="true" aria-labelledby="subscribe-title">
            <header className="post-modal-header">
              <h2 id="subscribe-title">Module subscriptions</h2>
              <button type="button" className="post-modal-close" aria-label="Close subscriptions" onClick={close}><X size={18} /></button>
            </header>

            <div className="subscribe-wallet">
              <span>Your credits: <strong>{wallet.balance.toLocaleString()}</strong></span>
            </div>

            {result ? (
              <div className="subscribe-success" role="status">
                <p>
                  You're subscribed.{result.active.length ? ` ${result.active.map(a => `${a.name} until ${new Date(a.expiresAt).toLocaleDateString()}`).join(' · ')}` : ''}
                </p>
                {result.purchased > 0 && <p>Topped up {result.purchased.toLocaleString()} credits to cover your subscription.</p>}
                <button type="button" className="primary-button" onClick={close}>Close</button>
              </div>
            ) : (
              <>
                <ul className="subscribe-list">
                  {billableRows.map(mod => {
                    const checked = selected.includes(mod.key);
                    const records = recordCounts[mod.key] ?? 0;
                    const alreadyFree = hasFreeLifetime.has(mod.key);
                    return (
                      <li key={mod.key} className={`subscribe-row ${mod.comingSoon ? 'subscribe-row-soon' : ''} ${alreadyFree ? 'subscribe-row-free' : ''}`}>
                        {!alreadyFree ? (
                          <input
                            type="checkbox"
                            id={`subscribe-${mod.key}`}
                            checked={checked}
                            disabled={!mod.billable || mod.comingSoon}
                            onChange={() => toggle(mod.key, mod.billable, mod.comingSoon)}
                          />
                        ) : (
                          <span className="subscribe-lifetime-badge" title="Free lifetime subscription">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                              <circle cx="12" cy="12" r="10" fill="#237544"/>
                              <polyline points="20 6 9 17 4 12" fill="none" stroke="white" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"/>
                            </svg>
                          </span>
                        )}
                        <label htmlFor={`subscribe-${mod.key}`} className="subscribe-row-name">{mod.name}</label>
                        <span className="subscribe-row-records">{mod.comingSoon ? 'Coming soon' : `${records} record${records === 1 ? '' : 's'}`}</span>
                        <span className={`subscribe-row-cost ${mod.comingSoon ? '' : records <= 50 ? 'is-free' : ''}`}>
                          {mod.comingSoon ? '—' : alreadyFree ? 'Free (lifetime)' : (() => {
                            const days = remainingDays(mod.key);
                            if (days !== null) return `Free (${days} day${days === 1 ? '' : 's'})`;
                            if (records <= 50) return 'Free';
                            return `${(records * 10 * 30).toLocaleString()} credits`;
                          })()}
                        </span>
                      </li>
                    );
                  })}
                </ul>

                {quoteNow && quoteNow.lines.length > 0 && (
                  <div className="subscribe-breakdown">
                    {quoteNow.lines.filter(l => l.billable && !l.comingSoon).map(l => (
                      <p key={l.moduleKey}>{l.name}: {priceBreakdown(l.records)}</p>
                    ))}
                    <div className="subscribe-total">Total credits needed: <strong>{quoteNow.totalCredits.toLocaleString()}</strong></div>
                    {quoteNow.shortfall > 0 && (
                      <p className="subscribe-shortfall">You need {quoteNow.shortfall.toLocaleString()} more credits ({creditsToUgx(quoteNow.shortfall).toLocaleString()} UGX).</p>
                    )}
                  </div>
                )}

                {error && <p className="module-suggestion-error" role="alert">{error}</p>}

                <div className="module-suggestion-actions">
                  <button type="button" className="outline-button" onClick={close} disabled={busy}>Cancel</button>
                  <button
                    type="button"
                    className="primary-button"
                    disabled={!selected.length || busy}
                    onClick={() => void confirm()}
                  >
                    {busy ? 'Subscribing…' : quoteNow && quoteNow.shortfall > 0
                      ? `Buy ${quoteNow.shortfall.toLocaleString()} credits and subscribe`
                      : 'Subscribe'}
                  </button>
                </div>
              </>
            )}
          </section>
        </div>
      )}
    </>
  );
}
