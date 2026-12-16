import { useEffect, useRef, useState } from 'react';
import { Bell, Briefcase, LogOut, Moon, Plus, Search, Sun, User, Users, FileText, Building2, UserPlus, DollarSign } from 'lucide-react';
import { ProfileMenu } from './ProfileMenu';
import { ModuleAdvertStack } from './ModuleAdvertStack';
import { SubscribeLauncher } from './SubscribeLauncher';
import { hasActiveSubscription } from '../subscriptions';
import { communityApi, type NotificationItem } from '../api';

const tabs = ['Job Board', 'Applicants', 'Candidates', 'Interviews', 'Offers', 'Contracts', 'Payroll', 'Reports'];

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

export function EmploymentPage({ token, userId, user, dark, onToggleTheme, onBack, onLogout }: {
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
  const [activeTab, setActiveTab] = useState('Job Board');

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

  const browseData = [];

  const getResultsTitle = () => {
    switch (activeTab) {
      case 'Job Board': return 'Open Positions';
      case 'Applicants': return 'Application Inbox';
      case 'Candidates': return 'Candidate Pipeline';
      case 'Interviews': return 'Interview Schedule';
      case 'Offers': return 'Job Offers';
      case 'Contracts': return 'Employment Contracts';
      case 'Payroll': return 'Payroll Register';
      case 'Reports': return 'HR & Recruitment Reports';
      default: return 'Overview';
    }
  };

  const getTabIcon = (tab: string) => {
    switch (tab) {
      case 'Job Board': return <Briefcase size={14} />;
      case 'Applicants': return <UserPlus size={14} />;
      case 'Candidates': return <Users size={14} />;
      case 'Interviews': return <FileText size={14} />;
      case 'Offers': return <Building2 size={14} />;
      case 'Contracts': return <FileText size={14} />;
      case 'Payroll': return <DollarSign size={14} />;
      case 'Reports': return <Briefcase size={14} />;
      default: return <Briefcase size={14} />;
    }
  };

  const menuIcon = (i: number) => (i === 1 ? <Briefcase size={16} /> : <Users size={16} />);

  const openModule = (m: string) => {
    if (m === 'Employment (ERM)') onBack();
    else if (m === 'Billionaires') { window.location.href = '/'; }
    else if (m === 'Spaces and Assets') { window.open('/spaces', '_blank', 'noopener,noreferrer'); }
    else if (m === 'Sacco App') { window.open('/sacco', '_blank', 'noopener,noreferrer'); }
    else if (m === 'Education (School-EMIS)') { window.open('/education', '_blank', 'noopener,noreferrer'); }
    else if (m === 'Church (CMIS)') { window.open('/church', '_blank', 'noopener,noreferrer'); }
    else if (m === 'My Club (CMIS)') { window.open('/club', '_blank', 'noopener,noreferrer'); }
    else if (m === 'Markets') { window.open('/markets', '_blank', 'noopener,noreferrer'); }
  };

  return (
    <div className="app-shell employment-shell" data-theme={dark ? "dark" : "light"}>
      <header className="topbar employment-app-topbar">
        <a className="brand employment-shell-brand" href="/" onClick={event => { event.preventDefault(); onBack(); }}>
          <span className="brand-mark"><span>K</span></span>
          <span className="brand-word">KOMMUNITY</span>
        </a>
        <span className="employment-header-title">EMPLOYMENT · ERM{hasActiveSubscription(userId, 'employment') ? (
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg" style={{verticalAlign: 'middle', marginLeft: 6}}>
            <circle cx="12" cy="12" r="10" fill="#237544"/>
            <polyline points="20 6 9 17 4 12" fill="none" stroke="white" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round"/>
          </svg>
        ) : null}</span>
        <nav className="top-actions">
          <div className="employment-notice-wrap" ref={noticeRef}>
            <button className="icon-button notification-anchor" aria-label={`Notifications ${unread} unread`} aria-expanded={noticesOpen} onClick={() => void openNotifications()}>
              <Bell />
              {unread > 0 && <i>{Math.min(unread, 99)}</i>}
            </button>
            {noticesOpen && (
              <section className="notification-popover employment-notification-popover" aria-label="Notifications">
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
          <button className="icon-button employment-theme-toggle" aria-label={dark ? 'Switch to light mode' : 'Switch to dark mode'} onClick={onToggleTheme}>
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
              <button key={m} className={`menu-item ${m === 'Employment (ERM)' ? 'menu-active' : ''}`} onClick={() => { openModule(m); }}>
                <span className="menu-icon">{menuIcon(i)}</span>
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
              <span className="eyebrow">KOMMUNITY · EMPLOYMENT MODULE</span>
              <h1>Your workforce, <em>in place.</em></h1>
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

          <section className="employment-page">
            <div className="employment-hero">
              <span className="employment-eyebrow">KOMMUNITY MODULE · ERM</span>
              <h1>Hire with confidence.</h1>
              <p>Manage job postings, applicants, interviews, contracts, and payroll. Powered by KOMMUNITY identity.</p>
              <div className="employment-search">
                <Search size={18} />
                <input value={query} onChange={e => setQuery(e.target.value)} placeholder="Search roles, candidates, offers..." />
                <button className="employment-primary">
                  <Plus size={17} /> Post a Job
                </button>
              </div>
            </div>

            <div className="employment-results-heading">
              <div>
                <h2>{getResultsTitle()}</h2>
                <span>{browseData.length} record{browseData.length === 1 ? '' : 's'}</span>
              </div>
            </div>

            <div className="employment-empty">
              <Briefcase size={30} />
              <b>Coming soon</b>
              <span>Connect your recruitment records to start managing hires here.</span>
            </div>

            <footer className="employment-footer">One KOMMUNITY identity · Employment data isolated in its own module.</footer>
          </section>
        </section>

        <aside className="right-column">
          <ModuleAdvertStack />
        </aside>
      </main>
    </div>
  );
}
