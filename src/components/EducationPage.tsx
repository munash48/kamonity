import { useEffect, useRef, useState } from 'react';
import { Bell, BookOpen, GraduationCap, LogOut, Moon, Plus, Search, Sun, User, Users, Utensils, DollarSign } from 'lucide-react';
import { ProfileMenu } from './ProfileMenu';
import { ModuleAdvertStack } from './ModuleAdvertStack';
import { SubscribeLauncher } from './SubscribeLauncher';
import { hasActiveSubscription } from '../subscriptions';
import { communityApi, type NotificationItem } from '../api';

const tabs = ['School', 'Classes', 'Students Mgt.', 'Staff Mgt.', 'Fees Mgt.', 'Class Rooms', 'Meals', 'Extra Curricular'];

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

export function EducationPage({ token, userId, user, dark, onToggleTheme, onBack, onLogout }: {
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
  const [activeTab, setActiveTab] = useState('School');

  useEffect(() => {
    const fetchNotifications = async () => {
      try {
        const batch = await communityApi.getNotifications(userId, token);
        setNotices(batch.items.slice(0, 5));
        setUnread(batch.unreadCount);
      } catch (e) {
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
    if (activeTab === 'School') return 'School Overview';
    if (activeTab === 'Classes') return 'Class Management';
    if (activeTab === 'Students Mgt.') return 'Student Records';
    if (activeTab === 'Staff Mgt.') return 'Staff Management';
    if (activeTab === 'Fees Mgt.') return 'Fee Management';
    if (activeTab === 'Class Rooms') return 'Classroom Allocation';
    if (activeTab === 'Meals') return 'Meal Management';
    if (activeTab === 'Extra Curricular') return 'Extra Curricular Activities';
    return 'Overview';
  };

  // Get icon for tab
  const getTabIcon = (tab: string) => {
    switch (tab) {
      case 'School': return <BookOpen size={14} />;
      case 'Classes': return <BookOpen size={14} />;
      case 'Students Mgt.': return <Users size={14} />;
      case 'Staff Mgt.': return <GraduationCap size={14} />;
      case 'Fees Mgt.': return <User size={14} />;
      case 'Class Rooms': return <BookOpen size={14} />;
      case 'Meals': return <Utensils size={14} />;
      case 'Extra Curricular': return <Users size={14} />;
      default: return <BookOpen size={14} />;
    }
  };

  return (
    <div className="app-shell education-shell" data-theme={dark ? "dark" : "light"}>
      <header className="topbar education-app-topbar">
        <a className="brand education-shell-brand" href="/" onClick={event => { event.preventDefault(); onBack(); }}>
          <span className="brand-mark"><span>K</span></span>
          <span className="brand-word">KOMMUNITY</span>
        </a>
        <span className="education-header-title">EDUCATION · SCHOOL-EMIS{hasActiveSubscription(userId, 'education') ? (
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg" style={{verticalAlign: 'middle', marginLeft: 6}}>
            <circle cx="12" cy="12" r="10" fill="#237544"/>
            <polyline points="20 6 9 17 4 12" fill="none" stroke="white" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round"/>
          </svg>
        ) : null}</span>
        <nav className="top-actions">
          <div className="education-notice-wrap" ref={noticeRef}>
            <button className="icon-button notification-anchor" aria-label={`Notifications ${unread} unread`} aria-expanded={noticesOpen} onClick={() => void openNotifications()}>
              <Bell />
              {unread > 0 && <i>{Math.min(unread, 99)}</i>}
            </button>
            {noticesOpen && (
              <section className="notification-popover education-notification-popover" aria-label="Notifications">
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
          <button className="icon-button education-theme-toggle" aria-label={dark ? 'Switch to light mode' : 'Switch to dark mode'} onClick={onToggleTheme}>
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
              <button key={m} className={`menu-item ${m === 'Education (School-EMIS)' ? 'menu-active' : ''}`} onClick={() => {
                if (m === 'Education (School-EMIS)') onBack();
                else if (m === 'Billionaires') { window.location.href = '/'; }
                else if (m === 'Spaces and Assets') { window.open('/spaces', '_blank', 'noopener,noreferrer'); }
                else if (m === 'Sacco App') { window.open('/sacco', '_blank', 'noopener,noreferrer'); }
                else if (m === 'Church (CMIS)') { window.open('/church', '_blank', 'noopener,noreferrer'); }
                else if (m === 'My Club (CMIS)') { window.open('/club', '_blank', 'noopener,noreferrer'); }
                else if (m === 'Markets') { window.open('/markets', '_blank', 'noopener,noreferrer'); }
                else if (m === 'Employment (ERM)') { window.open('/employment', '_blank', 'noopener,noreferrer'); }
              }}>
                <span className="menu-icon">{i === 0 ? <BookOpen size={16} /> : i === 3 ? <BookOpen size={16} /> : <Users size={16} />}</span>
                <span>{m}{menuSubBadge(m, userId)}</span>
              </button>
            ))}
            <button className="menu-item">
              <span className="menu-icon"><DollarSign size={16} /></span>
              <span>Fee Structure</span>
            </button>
            <button className="menu-item">
              <span className="menu-icon"><BookOpen size={16} /></span>
              <span>Timetables</span>
            </button>
            <button className="menu-item">
              <span className="menu-icon"><Users size={16} /></span>
              <span>Reports</span>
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
              <span className="eyebrow">KOMMUNITY · EDUCATION MODULE</span>
              <h1>Your school, <em>in sync.</em></h1>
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

          <section className="education-page">
            <div className="education-hero">
              <span className="education-eyebrow">KOMMUNITY MODULE · SCHOOL-EMIS</span>
              <h1>Manage your school with ease.</h1>
              <p>Class management, student records, staff administration, and more. Powered by KOMMUNITY identity.</p>
              <div className="education-search">
                <Search size={18} />
                <input value={query} onChange={e => setQuery(e.target.value)} placeholder="Search students, staff, classes..." />
                <button className="education-primary">
                  <Plus size={17} /> Add Record
                </button>
              </div>
            </div>

            <div className="education-results-heading">
              <div>
                <h2>{getResultsTitle()}</h2>
                <span>{browseData.length} record{browseData.length === 1 ? '' : 's'}</span>
              </div>
            </div>

            <div className="education-empty">
              <BookOpen size={30} />
              <b>Coming soon</b>
              <span>Connect your school's database to start managing records here.</span>
            </div>

            <footer className="education-footer">One KOMMUNITY identity · Education data synced with your school-EMIS.</footer>
          </section>
        </section>

        <aside className="right-column">
          <ModuleAdvertStack />
        </aside>
      </main>
    </div>
  );
}
