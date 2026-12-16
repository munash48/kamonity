import { useEffect, useRef, useState } from 'react';
import { Bell, Landmark, LogOut, Moon, PiggyBank, Plus, Search, Sun, User, Users } from 'lucide-react';
import { ProfileMenu } from './ProfileMenu';
import { ModuleAdvertStack } from './ModuleAdvertStack';
import { SubscribeLauncher } from './SubscribeLauncher';
import { hasActiveSubscription } from '../subscriptions';
import { communityApi, type NotificationItem } from '../api';

const tabs = ['Members', 'Savings', 'Loans', 'Payments', 'Contributions', 'Dividends', 'Reports', 'Meetings', 'Shareholder Account', 'Loan Calculator', 'Governance'];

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

export function SaccoPage({ token, userId, user, dark, onToggleTheme, onBack, onLogout }: {
  token: string;
  userId: number;
  user: { id: number; name: string; email: string; avatarUrl?: string | null };
  dark: boolean;
  onToggleTheme: () => void;
  onBack: () => void;
  onLogout: () => void;
}) {
  const [query, setQuery] = useState('');
  const [noticesOpen, setNoticesOpen] = useState(false);
  const [notices, setNotices] = useState<NotificationItem[]>([]);
  const [unread, setUnread] = useState(0);
  const noticeRef = useRef<HTMLDivElement>(null);
  const [activeTab, setActiveTab] = useState('Members');

  useEffect(() => {
    const fetchNotifications = async () => {
      try {
        const batch = await communityApi.getNotifications(userId, token);
        setNotices(batch.items.slice(0, 5));
        setUnread(batch.unreadCount);
      } catch {
        // silent - notifications are optional
      }
    };
    void fetchNotifications();
  }, [userId, token]);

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
  };

  const getFilteredData = () => {
    // Placeholder data - hook into API when available
    return [];
  };

  const browseData = getFilteredData();

  const getResultsTitle = () => {
    switch (activeTab) {
      case 'Members': return 'Member Directory';
      case 'Savings': return 'Savings Balances';
      case 'Loans': return 'Loan Book';
      case 'Payments': return 'Payments & Remittances';
      case 'Contributions': return 'Contribution Records';
      case 'Dividends': return 'Dividend Register';
      case 'Reports': return 'Financial Reports';
      case 'Meetings': return 'Meetings & Minutes';
      case 'Shareholder Account': return 'Shareholder Account';
      case 'Loan Calculator': return 'Loan Calculator';
      case 'Governance': return 'Governance';
      default: return 'Overview';
    }
  };

  const getTabIcon = (tab: string) => {
    switch (tab) {
      case 'Members': return <Users size={14} />;
      case 'Savings': return <PiggyBank size={14} />;
      case 'Loans': return <Landmark size={14} />;
      case 'Payments': return <User size={14} />;
      case 'Contributions': return <PiggyBank size={14} />;
      case 'Dividends': return <Landmark size={14} />;
      case 'Reports': return <Users size={14} />;
      case 'Meetings': return <Landmark size={14} />;
      case 'Shareholder Account': return <Landmark size={14} />;
      case 'Loan Calculator': return <PiggyBank size={14} />;
      case 'Governance': return <Users size={14} />;
      default: return <PiggyBank size={14} />;
    }
  };

  return (
    <div className="app-shell sacco-shell" data-theme={dark ? "dark" : "light"}>
      <header className="topbar sacco-app-topbar">
        <a className="brand sacco-shell-brand" href="/" onClick={event => { event.preventDefault(); onBack(); }}>
          <span className="brand-mark"><span>K</span></span>
          <span className="brand-word">KOMMUNITY</span>
        </a>
        <span className="sacco-header-title">SACCO · SAVINGS &amp; CREDIT{hasActiveSubscription(userId, 'sacco') ? (
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg" style={{verticalAlign: 'middle', marginLeft: 6}}>
            <circle cx="12" cy="12" r="10" fill="#237544"/>
            <polyline points="20 6 9 17 4 12" fill="none" stroke="white" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round"/>
          </svg>
        ) : null}</span>
        <nav className="top-actions">
          <div className="sacco-notice-wrap" ref={noticeRef}>
            <button className="icon-button notification-anchor" aria-label={`Notifications ${unread} unread`} aria-expanded={noticesOpen} onClick={() => void openNotifications()}>
              <Bell />
              {unread > 0 && <i>{Math.min(unread, 99)}</i>}
            </button>
            {noticesOpen && (
              <section className="notification-popover sacco-notification-popover" aria-label="Notifications">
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
          <button className="icon-button sacco-theme-toggle" aria-label={dark ? 'Switch to light mode' : 'Switch to dark mode'} onClick={onToggleTheme}>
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
              <button key={m} className={`menu-item ${m === 'Sacco App' ? 'menu-active' : ''}`} onClick={() => {
                if (m === 'Sacco App') onBack();
                else if (m === 'Billionaires') { window.location.href = '/'; }
                else if (m === 'Spaces and Assets') { window.open('/spaces', '_blank', 'noopener,noreferrer'); }
                else if (m === 'Education (School-EMIS)') { window.open('/education', '_blank', 'noopener,noreferrer'); }
                else if (m === 'Church (CMIS)') { window.open('/church', '_blank', 'noopener,noreferrer'); }
                else if (m === 'My Club (CMIS)') { window.open('/club', '_blank', 'noopener,noreferrer'); }
                else if (m === 'Markets') { window.open('/markets', '_blank', 'noopener,noreferrer'); }
                else if (m === 'Employment (ERM)') { window.open('/employment', '_blank', 'noopener,noreferrer'); }
              }}>
                <span className="menu-icon">{i === 0 ? <Users size={16} /> : i === 5 ? <PiggyBank size={16} /> : <Users size={16} />}</span>
                <span>{m}{menuSubBadge(m, userId)}</span>
              </button>
            ))}
          </section>
          <button className="module-suggestion-launcher" onClick={() => {}}>
            <Plus size={16} /> Suggest new module
          </button>
          <SubscribeLauncher userId={userId} userName={user.name} />
        </aside>

        <section className="feed-column">
          <div className="welcome-line">
            <div>
              <span className="eyebrow">KOMMUNITY · SACCO MODULE</span>
              <h1>Your co-op, <em>on balance.</em></h1>
            </div>
          </div>

          <nav className="feed-tabs">
            {tabs.map(t => (
              <button key={t} className={activeTab === t ? 'tab-active' : ''} onClick={() => setActiveTab(t)}>
                {getTabIcon(t)}
                {t}
              </button>
            ))}
          </nav>

          <section className="sacco-page">
            <div className="sacco-hero">
              <span className="sacco-eyebrow">KOMMUNITY MODULE · SACCO</span>
              <h1>Grow wealth, member by member.</h1>
              <p>Manage members, savings, loans, contributions, and dividends. Powered by KOMMUNITY identity.</p>
              <div className="sacco-search">
                <Search size={18} />
                <input value={query} onChange={e => setQuery(e.target.value)} placeholder="Search members, loans, payments..." />
                <button className="sacco-primary">
                  <Plus size={17} /> Add Record
                </button>
              </div>
            </div>

            <div className="sacco-results-heading">
              <div>
                <h2>{getResultsTitle()}</h2>
                <span>{browseData.length} record{browseData.length === 1 ? '' : 's'}</span>
              </div>
            </div>

            <div className="sacco-empty">
              <PiggyBank size={30} />
              <b>Coming soon</b>
              <span>Connect your Sacco ledger to start tracking members and loans here.</span>
            </div>

            <footer className="sacco-footer">One KOMMUNITY identity · Sacco data isolated in its own module.</footer>
          </section>
        </section>

        <aside className="right-column">
          <ModuleAdvertStack />
        </aside>
      </main>
    </div>
  );
}
