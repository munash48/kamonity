import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Bell, Building2, Crown, Home, LogOut, MapPin, Moon, Plus, Search, Sun, Trash2, User, Users } from 'lucide-react';
import { ProfileMenu } from './ProfileMenu';
import { ModuleAdvertStack } from './ModuleAdvertStack';
import { SubscribeLauncher } from './SubscribeLauncher';
import { hasActiveSubscription } from '../subscriptions';
import { communityApi, type NotificationItem, type SpaceListing } from '../api';

const empty = { title: '', location: '', description: '', spaceType: 'APARTMENT' as const, bedrooms: 1, monthlyRentUgx: 0 };

const tabs = ['Browse', 'Rent', 'Land', 'Building', 'Room', 'Utilities'];

const modules = ['Billionaires', 'Employment (ERM)', 'Spaces and Assets', 'Sacco App', 'Education (School-EMIS)', 'Church (CMIS)', 'My Club (CMIS)', 'Markets', 'My Online CV', 'Settings'];

const moduleKeyMap: Record<string, string> = {
  'Billionaires': 'billionaires',
  'Employment (ERM)': 'employment',
  'Spaces and Assets': 'spaces',
  'Sacco App': 'sacco',
  'Education (School-EMIS)': 'education',
  'Church (CMIS)': 'church',
  'My Club (CMIS)': 'club',
  'Markets': 'markets',
  'My Online CV': 'cv',
  'Settings': 'settings',
};

function menuSubBadge(moduleName: string, userId: number) {
  const key = moduleKeyMap[moduleName];
  if (!key) return null;
  return hasActiveSubscription(userId, key as any) ? (
    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg" style={{verticalAlign: 'middle', marginLeft: 6}}>
      <circle cx="12" cy="12" r="10" fill="#237544"/>
      <polyline points="20 6 9 17 4 12" fill="none" stroke="white" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round"/>
    </svg>
  ) : null;
}

export function SpacesPage({ token, userId, user, dark, onToggleTheme, onBack, onLogout }: {
  token: string;
  userId: number;
  user: { id: number; name: string; email: string; avatarUrl?: string | null };
  dark: boolean;
  onToggleTheme: () => void;
  onBack: () => void;
  onLogout: () => void;
}) {
  const [listings, setListings] = useState<SpaceListing[]>([]);
  const [query, setQuery] = useState('');
  const [draft, setDraft] = useState(empty);
  const [creating, setCreating] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [noticesOpen, setNoticesOpen] = useState(false);
  const [notices, setNotices] = useState<NotificationItem[]>([]);
  const [unread, setUnread] = useState(0);
  const noticeRef = useRef<HTMLDivElement>(null);
  const [activeTab, setActiveTab] = useState('Browse');

  const load = useCallback(async () => {
    setError('');
    try {
      setListings(await communityApi.getSpacesListings(token, query));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not load spaces.');
    }
  }, [token, query]);

  useEffect(() => { void load(); }, [load]);

  useEffect(() => {
    if (!noticesOpen) return;
    const close = (event: MouseEvent) => {
      if (noticeRef.current && !noticeRef.current.contains(event.target as Node)) setNoticesOpen(false);
    };
    document.addEventListener('mousedown', close);
    return () => document.removeEventListener('mousedown', close);
  }, [noticesOpen]);

  const openNotifications = async () => {
    if (noticesOpen) { setNoticesOpen(false); return; }
    setNoticesOpen(true);
    try {
      const batch = await communityApi.getNotifications(userId, token);
      const shown = batch.items.slice(0, 5);
      setNotices(shown);
      setUnread(batch.unreadCount);
      if (shown.length) {
        setNotices(items => items.map(item => shown.some(visible => visible.id === item.id) ? { ...item, readAt: item.readAt || new Date().toISOString() } : item));
        const marked = await communityApi.markNotificationsViewed(userId, shown.filter(item => !item.readAt).map(item => item.id), token);
        setUnread(marked.unreadCount);
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not load notifications.');
    }
  };

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setError('');
    try {
      await communityApi.createSpaceListing({ ...draft, monthlyRentUgx: Number(draft.monthlyRentUgx) }, token);
      setDraft(empty);
      setCreating(false);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not create listing.');
    } finally {
      setBusy(false);
    }
  };

  const remove = async (id: number) => {
    if (!window.confirm('Remove this space listing?')) return;
    try {
      await communityApi.deleteSpaceListing(id, token);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not remove listing.');
    }
  };

  const myListings = useMemo(() => listings.filter(item => item.ownerUserId === userId), [listings, userId]);

  const getFilteredListings = () => {
    if (activeTab === 'Browse') return listings;
    if (activeTab === 'My Listings') return myListings;
    if (activeTab === 'Rent') return listings.filter(item => ['APARTMENT', 'HOUSE', 'ROOM', 'OFFICE', 'SHOP'].includes(item.spaceType));
    if (activeTab === 'Land') return listings.filter(item => item.spaceType === 'LAND');
    if (activeTab === 'Building') return listings.filter(item => item.spaceType === 'HOUSE' || item.spaceType === 'APARTMENT' || item.spaceType === 'OFFICE');
    if (activeTab === 'Room') return listings.filter(item => item.spaceType === 'ROOM');
    if (activeTab === 'Utilities') return listings.filter(item => item.spaceType === 'OTHER' || item.spaceType === 'SHOP');
    return listings;
  };

  const browseListings = useMemo(() => getFilteredListings(), [listings, myListings, activeTab]);

  const getResultsTitle = () => {
    if (activeTab === 'Browse') return 'Available spaces';
    if (activeTab === 'My Listings') return 'My listings';
    if (activeTab === 'Rent') return 'Rentable spaces';
    if (activeTab === 'Land') return 'Land listings';
    if (activeTab === 'Building') return 'Building listings';
    if (activeTab === 'Room') return 'Room listings';
    if (activeTab === 'Utilities') return 'Utility spaces';
    return 'Available spaces';
  };

  const menuIcon = (i: number) => (i === 0 ? <Crown size={16} /> : i === 3 ? <Home size={16} /> : <Users size={16} />);

  return (
    <div className="app-shell spaces-shell" data-theme={dark ? "dark" : "light"}>
      <header className="topbar spaces-app-topbar">
        <a className="brand spaces-shell-brand" href="/" onClick={event => { event.preventDefault(); onBack(); }}>
          <span className="brand-mark"><span>K</span></span>
          <span className="brand-word">KOMMUNITY</span>
        </a>
        <span className="spaces-header-title">SPACES{hasActiveSubscription(userId, 'spaces') ? (
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg" style={{verticalAlign: 'middle', marginLeft: 6}}>
            <circle cx="12" cy="12" r="10" fill="#237544"/>
            <polyline points="20 6 9 17 4 12" fill="none" stroke="white" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round"/>
          </svg>
        ) : null}</span>
        <nav className="top-actions">
          <div className="spaces-notice-wrap" ref={noticeRef}>
            <button className="icon-button notification-anchor" aria-label={`Notifications ${unread} unread`} aria-expanded={noticesOpen} onClick={() => void openNotifications()}>
              <Bell />
              {unread > 0 && <i>{Math.min(unread, 99)}</i>}
            </button>
            {noticesOpen && (
              <section className="notification-popover spaces-notification-popover" aria-label="Notifications">
                <header className="notification-popover-header">
                  <div><span className="eyebrow">YOUR ACTIVITY</span><h2>Notifications</h2></div>
                  <span className="notification-unread-count">{unread} unread</span>
                </header>
                {notices.length === 0 ? (
                  <p className="notification-popover-empty">You're all caught up</p>
                ) : (
                  <div className="notification-menu-list">
                    {notices.map(item => (
                      <button key={item.id} className="notification-menu-item" onClick={() => { setNoticesOpen(false); if (item.deepLink) location.assign(item.deepLink); }}>
                        <span className={`notification-menu-marker ${item.readAt ? 'notification-menu-read' : ''}`} aria-hidden="true" />
                        <span className="notification-menu-copy">
                          <span className="notification-menu-message">{item.message}</span>
                          <small>{new Date(item.createdAt).toLocaleString()}</small>
                        </span>
                      </button>
                    ))}
                  </div>
                )}
              </section>
            )}
          </div>
          <button className="icon-button spaces-theme-toggle" aria-label={dark ? 'Switch to light mode' : 'Switch to dark mode'} onClick={onToggleTheme}>
            {dark ? <Sun /> : <Moon />}
          </button>
          <ProfileMenu user={user} onLogout={onLogout} items={[
            { label: 'View profile', icon: <User size={16} />, onClick: () => {} },
            { label: 'Log out', icon: <LogOut size={16} />, onClick: onLogout, destructive: true },
          ]} />
        </nav>
      </header>

      <main className="layout-grid">
        <aside className="left-column">
          <section className="side-card menu-card">
            <div className="side-heading">YOUR KOMMUNITY</div>
            {modules.map((m, i) => (
              <button key={m} className={`menu-item ${m === 'Spaces and Assets' ? 'menu-active' : ''}`} onClick={() => {
                if (m === 'Spaces and Assets') onBack();
                else if (m === 'Billionaires') { window.location.href = '/'; }
                else if (m === 'Education (School-EMIS)') { window.open('/education', '_blank', 'noopener,noreferrer'); }
                else if (m === 'Sacco App') { window.open('/sacco', '_blank', 'noopener,noreferrer'); }
                else if (m === 'Church (CMIS)') { window.open('/church', '_blank', 'noopener,noreferrer'); }
                else if (m === 'My Club (CMIS)') { window.open('/club', '_blank', 'noopener,noreferrer'); }
                else if (m === 'Markets') { window.open('/markets', '_blank', 'noopener,noreferrer'); }
                else if (m === 'Employment (ERM)') { window.open('/employment', '_blank', 'noopener,noreferrer'); }
              }}>
                <span className="menu-icon">{menuIcon(i)}</span>
                <span>{m}{menuSubBadge(m, userId)}</span>
              </button>
            ))}
            <button className="menu-item">
              <span className="menu-icon"><Users size={16} /></span>
              <span>Assets Registry</span>
            </button>
          </section>
          <button className="module-suggestion-launcher" onClick={() => {}}>
            <Plus size={16} /> Suggest new module
          </button>
          <SubscribeLauncher userId={userId} userName={user.name} />
        </aside>

        <section className="feed-column">
          <div className="welcome-line">
            <div>
              <span className="eyebrow">KOMMUNITY · YOUR NETWORK</span>
              <h1>Your community, <em>in motion.</em></h1>
            </div>
          </div>

          <nav className="feed-tabs">
            {tabs.map(t => (
              <button key={t} className={activeTab === t ? 'tab-active' : ''} onClick={() => setActiveTab(t)}>
                {t}
              </button>
            ))}
          </nav>

          {error && <p className="spaces-error" role="alert">{error}</p>}

          <section className="spaces-page">
            <div className="spaces-hero">
              <span className="spaces-eyebrow">KOMMUNITY MODULE · SPACES</span>
              <h1>Find a place to call your own.</h1>
              <p>Discover homes and rooms from the KOMMUNITY network. Sign in once with your KOMMUNITY account.</p>
              <div className="spaces-search">
                <Search size={18} />
                <input value={query} onChange={e => setQuery(e.target.value)} placeholder="Search by title or location" />
                <button className="spaces-primary" onClick={() => setCreating(v => !v)}>
                  <Plus size={17} /> List a space
                </button>
              </div>
            </div>

            {creating && (
              <form className="spaces-form" onSubmit={submit}>
                <h2>List your space</h2>
                <div className="spaces-form-grid">
                  <label>Listing title
                    <input required maxLength={120} value={draft.title} onChange={e => setDraft({ ...draft, title: e.target.value })} placeholder="Sunny two-bedroom apartment" />
                  </label>
                  <label>Location
                    <input required maxLength={180} value={draft.location} onChange={e => setDraft({ ...draft, location: e.target.value })} placeholder="Kololo, Kampala" />
                  </label>
                  <label>Space type
                    <select value={draft.spaceType} onChange={e => setDraft({ ...draft, spaceType: e.target.value as typeof draft.spaceType })}>
                      {['APARTMENT', 'HOUSE', 'ROOM', 'OFFICE', 'SHOP', 'LAND', 'OTHER'].map(type => <option key={type} value={type}>{type}</option>)}
                    </select>
                  </label>
                  <label>Bedrooms
                    <input type="number" min="0" max="50" value={draft.bedrooms} onChange={e => setDraft({ ...draft, bedrooms: Number(e.target.value) })} />
                  </label>
                  <label>Monthly rent · UGX
                    <input type="number" min="1" required value={draft.monthlyRentUgx || ''} onChange={e => setDraft({ ...draft, monthlyRentUgx: Number(e.target.value) })} />
                  </label>
                  <label className="spaces-form-wide">Description
                    <textarea required maxLength={4000} rows={4} value={draft.description} onChange={e => setDraft({ ...draft, description: e.target.value })} placeholder="Describe the space and what is included." />
                  </label>
                </div>
                <div className="spaces-form-actions">
                  <button type="button" className="spaces-secondary" onClick={() => setCreating(false)}>Cancel</button>
                  <button className="spaces-primary" disabled={busy}>{busy ? 'Publishing…' : 'Publish listing'}</button>
                </div>
              </form>
            )}

            <div className="spaces-results-heading">
              <div>
                <h2>{getResultsTitle()}</h2>
                <span>{browseListings.length} listing{browseListings.length === 1 ? '' : 's'}</span>
              </div>
            </div>

            {browseListings.length === 0 ? (
              <div className="spaces-empty">
                <Building2 size={30} />
                <b>No spaces found</b>
                <span>Try another search or publish the first listing.</span>
              </div>
            ) : (
              <div className="spaces-grid">
                {browseListings.map(item => (
                  <article className="spaces-card" key={item.id}>
                    <div className="spaces-card-art">
                      <Building2 size={34} />
                      <span>{item.spaceType.replace(/_/g, ' ')}</span>
                    </div>
                    <div className="spaces-card-body">
                      <div className="spaces-card-place">
                        <MapPin size={14} />
                        {item.location}
                      </div>
                      <h3>{item.title}</h3>
                      <p>{item.description}</p>
                      <div className="spaces-card-footer">
                        <strong>UGX {item.monthlyRentUgx.toLocaleString()} <small>/ month</small></strong>
                        <span>{item.bedrooms} bed{item.bedrooms === 1 ? '' : 's'}</span>
                      </div>
                      {item.ownerUserId === userId && (
                        <button className="spaces-remove" onClick={() => void remove(item.id)}>
                          <Trash2 size={14} /> Remove listing
                        </button>
                      )}
                    </div>
                  </article>
                ))}
              </div>
            )}

            <footer className="spaces-footer">One KOMMUNITY identity · Spaces data is isolated in its own module database.</footer>
          </section>
        </section>

        <aside className="right-column">
          <ModuleAdvertStack />
        </aside>
      </main>
    </div>
  );
}
