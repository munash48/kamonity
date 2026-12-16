import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Bell, CalendarDays, Crown, Home, Image as ImageIcon, Moon, Plus, Search, Sun, Users, LogOut, User, Settings, HelpCircle, Edit } from 'lucide-react';
import { communityApi, type Advert, type DemoUser, type LeaderboardEntry, type NotificationItem, type PostComment, type UploadedMedia } from './api';
import { useCommunity, type Post } from './store';
import { formatRelativeTime } from './time';
import { PostComposer, PostComposerState } from './components/PostComposer';
import { ProfileMenu } from './components/ProfileMenu';
import { ProfilePage } from './components/ProfilePage';
import { EditProfilePage } from './components/EditProfilePage';
import { PreferencesPage } from './components/PreferencesPage';
import { NotificationsPage } from './components/NotificationsPage';
import { HelpPage } from './components/HelpPage';
import { AdvertStack } from './components/AdvertStack';
import { ChatPanel } from './components/ChatPanel';
import { ModuleSuggestionModal } from './components/ModuleSuggestionModal';
import { AdvertiserModal } from './components/AdvertiserModal';
import { AuthPage } from './components/AuthPage';
import { ProfileCompletionPage, type CompleteProfile } from './components/ProfileCompletionPage';
import { AdminDashboard } from './components/AdminDashboard';
import { HighlightedText } from './components/HighlightedText';
import { GroupsPage } from './components/GroupsPage';
import { EventsPage } from './components/EventsPage';
import { MediaGallery } from './components/MediaGallery';
import { UserAvatar } from './components/UserAvatar';
import { applyPointUpdates, connectPointsRealtime } from './pointsRealtime';
import { useConfirm } from './components/ConfirmDialog';
import { useVerifiedUsers, VerifiedName } from './components/VerifiedName';
import { SpacesPage } from './components/SpacesPage';
import { RentingPage } from './components/RentingPage';
import { EducationPage } from './components/EducationPage';
import { SaccoPage } from './components/SaccoPage';
import { ChurchPage } from './components/ChurchPage';
import { ClubPage } from './components/ClubPage';
import { MarketsPage } from './components/MarketsPage';
import { EmploymentPage } from './components/EmploymentPage';
import { SubscribeLauncher } from './components/SubscribeLauncher';
import './spaces.css';
import './education.css';
import './sacco.css';
import './church.css';
import './club.css';
import './markets.css';
import './employment.css';
import { hasActiveSubscription } from './subscriptions';

const tabs = ['Feed', 'Groups', 'Events', 'Reels', 'Gallery', 'Podcast', 'Renting', 'Assets'];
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
function Face({ name, avatarUrl }: { name: string; avatarUrl?: string | null }) {
  return <UserAvatar name={name} url={avatarUrl} />;
}

function Modal({ title, close, children }: { title?: string; close: () => void; children: React.ReactNode }) {
  return (
    <div className="post-modal-backdrop" onClick={close}>
      <section className="post-modal" onClick={e => e.stopPropagation()}>
        <div className="post-modal-header">
          {title && <h2>{title}</h2>}
          <button className="post-modal-close" onClick={close}>✕</button>
        </div>
        {children}
      </section>
    </div>
  );
}

function PostMedia({ post }: { post: Post }) {
  const link = post.mediaLink;
  const pathname = link ? new URL(link, window.location.href).pathname.toLowerCase() : '';
  const imageLink = /\.(avif|gif|jpe?g|png|webp|bmp)$/.test(pathname);
  const thumbnailLink=Boolean(link&&new URL(link,window.location.href).hostname==='encrypted-tbn0.gstatic.com');
  const videoLink = /\.(m3u8|mp4|mov|ogv|webm)$/.test(pathname);

  return <>
    {post.media?.type === 'PHOTO' && <img className="post-media" src={post.media.url} alt="Post attachment" loading="lazy" />}
    {post.media?.type === 'REEL' && <video className="post-media" src={post.media.url} poster={post.media.posterUrl || undefined} controls playsInline preload="metadata" />}
    {post.media?.type === 'AUDIO' && <audio className="post-audio" src={post.media.url} controls preload="metadata" aria-label="Post audio attachment" />}
    {link && (imageLink||thumbnailLink) && <img className={`post-media post-media-linked-image${thumbnailLink?' post-media-thumbnail':''}`} src={link} alt="Linked post media" loading="lazy" />}
    {link && videoLink && <video className="post-media" src={link} controls playsInline preload="metadata" />}
    {link && !imageLink && !thumbnailLink && !videoLink && <iframe className="post-media post-media-embed" src={link} title="Embedded post media" loading="lazy" referrerPolicy="strict-origin-when-cross-origin" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share" allowFullScreen />}
  </>;
}

export default function App() {
  const confirm = useConfirm();
  const { dark, toggleTheme, activeTab, setTab, activeModule, setModule, posts, setPosts, setApiConnected, currentUser, setCurrentUser, chatOpen, setChatOpen } = useCommunity();
  const [userId, setUserId] = useState(0);
  const [authChecked, setAuthChecked] = useState(false);
  const [profileGateOpen, setProfileGateOpen] = useState(false);
  const [profileError, setProfileError] = useState('');
  const profileDraft: CompleteProfile = {dateOfBirth:'',gender:'',country:'',districtOrCity:'',occupation:'',bio:'',interestTags:''};
  const [leaders, setLeaders] = useState<LeaderboardEntry[]>([]);
  const [adverts, setAdverts] = useState<Advert[]>([]);
  const [advertiserOpen, setAdvertiserOpen] = useState(false);

  const [inviteOpen, setInviteOpen] = useState(false);
  const [inviteKind, setInviteKind] = useState<'email' | 'whatsapp'>('email');
  const [inviteValue, setInviteValue] = useState('');
  const [inviteMessage, setInviteMessage] = useState('');
  const [waUrl, setWaUrl] = useState('');

  const [details, setDetails] = useState<Post | null>(null);
  const [comments, setComments] = useState<PostComment[]>([]);
  const [commentText, setCommentText] = useState('');
  const [drafts, setDrafts] = useState<Record<number, string>>({});
  const [error, setError] = useState('');
  const [toastMessage,setToastMessage]=useState('');

  const [composerState, setComposerState] = useState<PostComposerState>({
    text: '',
    mode: 'text',
    url: '',
    file: null,
    trimStart: 0,
    trimEnd: 60,
  });

  const [media, setMedia] = useState<UploadedMedia | null>(null);
  const [busy, setBusy] = useState(false);

  const [noticeOpen, setNoticeOpen] = useState(false);
  const [noticeItems, setNoticeItems] = useState<NotificationItem[]>([]);
  const [unread, setUnread] = useState(0);
  const noticeRef = useRef<HTMLDivElement>(null);

  const [reportOpen, setReportOpen] = useState<Post | null>(null);
  const [reportReason, setReportReason] = useState('');

  const [profilePage, setProfilePage] = useState<'profile' | 'edit' | 'preferences' | 'notifications' | 'help' | null>(null);
  const [viewedUser,setViewedUser]=useState<{id:number;name:string;email?:string;avatarUrl?:string|null}|null>(null);
  const [dmPeer,setDmPeer]=useState<{id:number;name:string;avatarUrl?:string|null}|null>(null);
  const [dmUnread,setDmUnread]=useState(0);
  const [communityUsers,setCommunityUsers]=useState<DemoUser[]>([]);

  const [query, setQuery] = useState('');
  const [suggestionOpen, setSuggestionOpen] = useState(false);
  const [adminOpen, setAdminOpen] = useState(false);
  const suggestionTriggerRef = useRef<HTMLButtonElement>(null);
  const [suggestionMessage, setSuggestionMessage] = useState('');
  const [suggestionSuccess, setSuggestionSuccess] = useState(false);
  const [suggestionBusy, setSuggestionBusy] = useState(false);
  const [adminDetail, setAdminDetail] = useState<import('./api').AdminSuggestionDetail | null>(null);
  const [adminRole, setAdminRole] = useState(false);
  const [spacesRoute,setSpacesRoute]=useState(()=>window.location.pathname==='/spaces'||sessionStorage.getItem('kommunity-post-login-route')==='/spaces');
  const [educationRoute,setEducationRoute]=useState(()=>window.location.pathname==='/education'||sessionStorage.getItem('kommunity-post-login-route')==='/education');
  const [saccoRoute,setSaccoRoute]=useState(()=>window.location.pathname==='/sacco'||sessionStorage.getItem('kommunity-post-login-route')==='/sacco');
  const [churchRoute,setChurchRoute]=useState(()=>window.location.pathname==='/church'||sessionStorage.getItem('kommunity-post-login-route')==='/church');
  const [clubRoute,setClubRoute]=useState(()=>window.location.pathname==='/club'||sessionStorage.getItem('kommunity-post-login-route')==='/club');
  const [marketsRoute,setMarketsRoute]=useState(()=>window.location.pathname==='/markets'||sessionStorage.getItem('kommunity-post-login-route')==='/markets');
  const [employmentRoute,setEmploymentRoute]=useState(()=>window.location.pathname==='/employment'||sessionStorage.getItem('kommunity-post-login-route')==='/employment');
  const [adminSuggestions, setAdminSuggestions] = useState<import('./api').AdminSuggestion[]>([]);
  const [adminSuggestionQuery, setAdminSuggestionQuery] = useState('');
  const [adminSuggestionError, setAdminSuggestionError] = useState('');
  const [adminStatus, setAdminStatus] = useState('NEW');
  const [adminFrom, setAdminFrom] = useState('');
  const [adminTo, setAdminTo] = useState('');
  const [selectedAdminIds, setSelectedAdminIds] = useState<number[]>([]);
  const [selectedSuggestion, setSelectedSuggestion] = useState<import('./api').AdminSuggestion | null>(null);
  const [adminNote, setAdminNote] = useState('');
  const [primarySuggestionId, setPrimarySuggestionId] = useState('');
  const [visiblePostCount, setVisiblePostCount] = useState(10);
  const showMoreRef = useRef<HTMLDivElement>(null);

  useEffect(()=>{if(!toastMessage)return;const timer=window.setTimeout(()=>setToastMessage(''),2800);return()=>window.clearTimeout(timer);},[toastMessage]);

  useEffect(() => {
    document.documentElement.dataset.theme = dark ? 'dark' : 'light';
    const token = localStorage.getItem('kommunity-access-token');
    if (!token) return;
    try {
      JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')));
    } catch { /* expired or malformed tokens are rejected by the API */ }
  }, [dark]);
  useEffect(()=>{const onPop=()=>{setSpacesRoute(window.location.pathname==='/spaces');setEducationRoute(window.location.pathname==='/education');setSaccoRoute(window.location.pathname==='/sacco');setChurchRoute(window.location.pathname==='/church');setClubRoute(window.location.pathname==='/club');setMarketsRoute(window.location.pathname==='/markets');setEmploymentRoute(window.location.pathname==='/employment');};window.addEventListener('popstate',onPop);return()=>window.removeEventListener('popstate',onPop);},[]);
  const leaveSpaces=()=>{window.history.pushState({},'', '/');setSpacesRoute(false);setEducationRoute(false);setSaccoRoute(false);setChurchRoute(false);setClubRoute(false);setMarketsRoute(false);setEmploymentRoute(false);};

  const installSession = (session: import('./api').AuthUser) => {
    localStorage.setItem('kommunity-access-token', session.accessToken);
    if(sessionStorage.getItem('kommunity-post-login-route')==='/spaces'){sessionStorage.removeItem('kommunity-post-login-route');window.history.replaceState({},'', '/spaces');setSpacesRoute(true);}
    setUserId(session.id);
    setCurrentUser({id:session.id,name:session.name,email:session.email,avatarUrl:session.avatarUrl||null,role:session.role,profileComplete:session.profileComplete,mustChangePassword:session.mustChangePassword});
    setAdminRole(session.role==='ADMIN');
    if(session.mustChangePassword){setError('This account requires a password change before continuing.');return;}
    setProfileGateOpen(!session.profileComplete);
    if(!session.profileComplete)setTab('Coming Soon');
    if(session.role==='ADMIN'||session.role==='STAFF')setTab('Admin');
  };

  useEffect(() => {
    const token=localStorage.getItem('kommunity-access-token');
    if(!token){setAuthChecked(true);return;}
    communityApi.getMe(token).then(installSession).catch(err=>{if(err instanceof Error&&err.message.startsWith('401 ')){localStorage.removeItem('kommunity-access-token');setCurrentUser(null);setUserId(0);}else setError('Could not verify your session. Please retry without signing out.');}).finally(()=>setAuthChecked(true));
  }, []);

  useEffect(() => {
    let viewerKey=localStorage.getItem('kommunity-ad-viewer-key');
    if(!viewerKey){viewerKey=crypto.randomUUID();localStorage.setItem('kommunity-ad-viewer-key',viewerKey);}
    let alive=true;
    const refreshHome=async()=>{try{const [p,l,a,u]=await Promise.all([communityApi.getPosts(),communityApi.getLeaderboard(),communityApi.getActiveAdverts(viewerKey||undefined),communityApi.getUsers()]);if(!alive)return;setPosts(p);setLeaders(l);setAdverts(a);setCommunityUsers(u);setApiConnected(true);}catch{if(alive)setApiConnected(false);}};
    void refreshHome();
    const timer=window.setInterval(()=>void refreshHome(),180000);
    const disconnectPoints=connectPointsRealtime(update=>setLeaders(current=>applyPointUpdates(current,update)));
    return()=>{alive=false;window.clearInterval(timer);disconnectPoints();};
  },[setPosts,setApiConnected]);

  const recordAdvertClick=(advertId:number)=>{const key=localStorage.getItem('kommunity-ad-viewer-key')||crypto.randomUUID();localStorage.setItem('kommunity-ad-viewer-key',key);void communityApi.recordAdvertClick(advertId,key).catch(()=>{});};

  useEffect(() => {
    const openAdminSuggestions=()=>{void loadAdminSuggestions().then(()=>setAdminOpen(true));};
    window.addEventListener('kommunity:open-suggestion-admin',openAdminSuggestions);
    return()=>window.removeEventListener('kommunity:open-suggestion-admin',openAdminSuggestions);
  },[]);

  useEffect(() => {
    if (!noticeOpen) return;
    const f = (e: MouseEvent) => {
      if (noticeRef.current && !noticeRef.current.contains(e.target as Node)) setNoticeOpen(false);
    };
    document.addEventListener('mousedown', f);
    return () => document.removeEventListener('mousedown', f);
  }, [noticeOpen]);

  const refresh = async () => {
    setPosts(await communityApi.getPosts());
    setLeaders(await communityApi.getLeaderboard());
  };

  const notices = async () => {
    if(!currentUser){openAuth('login');return;}
    if (noticeOpen) { setNoticeOpen(false); return; }
    setNoticeOpen(true);
    const b = await communityApi.getNotifications(userId);
    const shown = b.items.slice(0, 5);
    setNoticeItems(shown);
    setUnread(b.unreadCount);
    if(shown.length){
      setNoticeItems(items=>items.map(item=>shown.some(visible=>visible.id===item.id)?{...item,readAt:item.readAt||new Date().toISOString()}:item));
      setUnread(Math.max(0,b.unreadCount-shown.filter(item=>!item.readAt).length));
      try{const marked=await communityApi.markNotificationsViewed(userId,shown.filter(item=>!item.readAt).map(item=>item.id));setNoticeItems(items=>items.map(item=>shown.some(visible=>visible.id===item.id)?{...item,readAt:item.readAt||new Date().toISOString()}:item));setUnread(marked.unreadCount);}
      catch{const latest=await communityApi.getNotifications(userId).catch(()=>null);if(latest)setUnread(latest.unreadCount);}
    }
  };

  const publish = async (e: React.FormEvent) => {
    e.preventDefault();
    if(!currentUser){openAuth('login');return;}
    if(!currentUser.profileComplete){setProfileGateOpen(true);return;}
    setBusy(true);
    try {
      let asset: UploadedMedia | undefined;
      const { text, file } = composerState;
      let uploadedAudio = false;

      if (file) {
        const kind = file.type.startsWith('video/') ? 'reel' : file.type.startsWith('audio/') ? 'audio' : 'photo';
        uploadedAudio = kind === 'audio';
        asset = await communityApi.uploadMedia(userId, kind, file, composerState.trimStart, composerState.trimEnd,localStorage.getItem('kommunity-access-token')||undefined);
        const processingStarted = Date.now();
        while (!uploadedAudio && asset.status === 'PROCESSING' && Date.now() - processingStarted < 120000) {
          await new Promise(resolve => window.setTimeout(resolve, 1500));
          asset = await communityApi.getMedia(asset.id);
        }
        if (asset.status === 'FAILED') throw Error(asset.failureReason || 'Media processing failed.');
        if (asset.status !== 'READY') throw Error('Media is still processing. Keep the draft and try again shortly.');
        setMedia(asset);
      }

      const textBody = text.trim();
      const mediaUrl = composerState.url.trim();
      const body = [textBody, mediaUrl].filter(Boolean).join('\n') || (asset ? uploadedAudio ? `Audio: ${file?.name || 'audio attachment'}` : 'Media attachment' : '');
      if (!body) return;

      const p = await communityApi.createPost(body, userId, asset?.id,localStorage.getItem('kommunity-access-token')||undefined);
      setPosts([p, ...posts]);
      await refresh();
      setComposerState({ text: '', mode: 'text', url: '', file: null, trimStart: 0, trimEnd: 60 });
      setMedia(null);
    } catch (e) {
      setError(String(e));
    } finally {
      setBusy(false);
    }
  };

  const openDetails = async (p: Post) => {
    setDetails(p);
    try {
      setComments(await communityApi.getComments(p.id));
    } catch (e) {
      setError(String(e));
    }
  };

  const commentPost = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!details || !commentText.trim()) return;
    try {
      if(!currentUser){openAuth('login');return;}if(!currentUser.profileComplete){setProfileGateOpen(true);return;}
      await communityApi.createComment(details.id, userId, commentText.trim(),localStorage.getItem('kommunity-access-token')||undefined);
      setComments(await communityApi.getComments(details.id));
      setCommentText('');
      await refresh();
    } catch (e) {
      setError(String(e));
    }
  };

  const votePost = async (p: Post) => {
    try {
      if(!currentUser){openAuth('login');return;}if(!currentUser.profileComplete){setProfileGateOpen(true);return;}
      await communityApi.vote(p.id, userId,localStorage.getItem('kommunity-access-token')||undefined);
      await refresh();
    } catch (e) {
      const message=e instanceof Error?e.message:String(e);
      if(message.startsWith('409 ')||message.toLowerCase().includes('already voted')){setToastMessage('You already voted for this post.');return;}
      setError(message);
    }
  };

  const sharePost = async (p: Post) => {
    try {
      if(!currentUser){openAuth('login');return;}if(!currentUser.profileComplete){setProfileGateOpen(true);return;}
      await communityApi.sharePost(p.id, userId,localStorage.getItem('kommunity-access-token')||undefined);
      await refresh();
    } catch (e) {
      setError(String(e));
    }
  };

  const addInlineComment = async (e: React.FormEvent, p: Post) => {
    e.preventDefault();
    if (!drafts[p.id]?.trim()) return;
    try {
      if(!currentUser){openAuth('login');return;}if(!currentUser.profileComplete){setProfileGateOpen(true);return;}
      await communityApi.createComment(p.id, userId, drafts[p.id].trim(),localStorage.getItem('kommunity-access-token')||undefined);
      setDrafts({ ...drafts, [p.id]: '' });
      await refresh();
    } catch (e) {
      setError(String(e));
    }
  };

  const openReport = (p: Post) => {
    setReportOpen(p);
    setReportReason('');
  };

  const closeReport = () => {
    setReportOpen(null);
    setReportReason('');
  };

  const submitReport = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!reportReason.trim()) return;
    try {
      if(!currentUser){openAuth('login');return;}if(!currentUser.profileComplete){setProfileGateOpen(true);return;}
      await communityApi.reportPost(reportOpen!.id, userId, 'OTHER', reportReason.trim(),localStorage.getItem('kommunity-access-token')||undefined);
      await refresh();
      closeReport();
    } catch (e) {
      setError(String(e));
    }
  };

  const invite = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      if(!currentUser){openAuth('login');return;}
      const r = await communityApi.sendInvitation(userId, inviteKind === 'email' ? { email: inviteValue } : { phone: inviteValue },localStorage.getItem('kommunity-access-token')||undefined);
      setInviteMessage(r.message);
      setWaUrl(r.whatsappUrl || '');
      await refresh();
    } catch (e) {
      setInviteMessage(String(e));
    }
  };

  const reportPost = (p: Post) => openReport(p);

  const openSuggestion = () => { setSuggestionSuccess(false); setSuggestionMessage(''); setSuggestionOpen(true); };
  const closeSuggestion = () => setSuggestionOpen(false);
  const openRegistration = () => { setSuggestionOpen(false); openAuth('register'); };

  const submitModuleSuggestion = async (name: string, description: string) => {
    setSuggestionBusy(true); setSuggestionMessage('');
    try {
      const token = localStorage.getItem('kommunity-access-token') || undefined;
      await communityApi.suggestModule(userId, name, description, token);
      setSuggestionSuccess(true);
    } catch (err) {
      const message = err instanceof Error ? err.message : '';
      if (message.includes('429') || message.includes('TOO_MANY_REQUESTS')) setSuggestionMessage("You have reached today's limit of 3 suggestions. Please try again tomorrow.");
      else if (message.includes('409') || message.includes('CONFLICT')) setSuggestionMessage('You already sent this suggestion.');
      else if (message.includes('401') || message.includes('UNAUTHORIZED')) setSuggestionMessage('Please sign in to suggest a module.');
      else setSuggestionMessage("We couldn't send your suggestion. Please try again.");
    } finally { setSuggestionBusy(false); }
  };

  const loadAdminSuggestions = async (status = adminStatus, q = adminSuggestionQuery) => {
    setAdminSuggestionError('');
    try {
      const token = localStorage.getItem('kommunity-access-token');
      if (!token) throw new Error('Admin authentication token is missing.');
      const page = await communityApi.getAdminModuleSuggestions({ token, status: status || undefined, q: q || undefined, from: adminFrom || undefined, to: adminTo || undefined });
      setAdminSuggestions(page.items);
      setSelectedAdminIds(ids => ids.filter(id => page.items.some(item => item.id === id)));
    } catch (err) { setAdminSuggestionError(err instanceof Error ? err.message : 'Could not load module suggestions.'); }
  };

  const batchUpdateSuggestions = async (status: string) => {
    const token = localStorage.getItem('kommunity-access-token');
    if (!token) { setAdminSuggestionError('Admin authentication token is missing.'); return; }
    if (!selectedAdminIds.length) { setAdminSuggestionError('Select at least one suggestion.'); return; }
    if (status === 'DECLINED' && !await confirm({title:'Decline selected suggestions?',message:'Add a reason to each suggestion in its detail view before declining. Continue with the selected records?',confirmLabel:'Decline selected',danger:true})) return;
    try {
      await communityApi.batchUpdateAdminModuleSuggestions(selectedAdminIds, { token, adminUserId: userId, status, adminNote: status === 'DECLINED' ? 'Declined in batch; reason pending admin follow-up.' : undefined });
      setSelectedAdminIds([]); await loadAdminSuggestions();
    } catch (err) { setAdminSuggestionError(err instanceof Error ? err.message : 'Batch update failed.'); }
  };

  const exportAdminSuggestions = async () => {
    const token = localStorage.getItem('kommunity-access-token');
    if (!token) { setAdminSuggestionError('Admin authentication token is missing.'); return; }
    const params = new URLSearchParams();
    if (adminStatus) params.set('status', adminStatus);
    if (adminSuggestionQuery) params.set('q', adminSuggestionQuery);
    if (adminFrom) params.set('from', adminFrom);
    if (adminTo) params.set('to', adminTo);
    try {
      const response = await fetch(`/api/v1/admin/module-suggestions/export?${params}`, { headers: { Authorization: `Bearer ${token}` } });
      if (!response.ok) throw new Error(`Export failed (${response.status}).`);
      const url = URL.createObjectURL(await response.blob());
      const anchor = document.createElement('a'); anchor.href = url; anchor.download = 'module-suggestions.csv'; anchor.click(); URL.revokeObjectURL(url);
    } catch (err) { setAdminSuggestionError(err instanceof Error ? err.message : 'Could not export suggestions.'); }
  };

  const updateSuggestionStatus = async (status: string) => {
    if (!selectedSuggestion) return;
    const token = localStorage.getItem('kommunity-access-token');
    if (!token) { setAdminSuggestionError('Admin authentication token is missing.'); return; }
    if (status === 'DECLINED' && !adminNote.trim()) { setAdminSuggestionError('A decline reason is required.'); return; }
    if (status === 'DUPLICATE' && !primarySuggestionId) { setAdminSuggestionError('Choose the suggestion to keep.'); return; }
    if (status === 'DUPLICATE' && Number(primarySuggestionId) === selectedSuggestion.id) { setAdminSuggestionError('Choose a different suggestion to keep.'); return; }
    try {
      await communityApi.updateAdminModuleSuggestion(selectedSuggestion.id, { token, adminUserId: userId, status, adminNote: adminNote || undefined, primarySuggestionId: status === 'DUPLICATE' ? Number(primarySuggestionId) : undefined });
      setSelectedSuggestion(null); setAdminNote(''); setPrimarySuggestionId(''); await loadAdminSuggestions();
    } catch (err) { setAdminSuggestionError(err instanceof Error ? err.message : 'Could not update suggestion.'); }
  };

  const saveProfile = async(profile: { name: string; email: string; avatarUrl: string | null }) => {
    const token=localStorage.getItem('kommunity-access-token')||'';
    const session=await communityApi.getMe(token);
    setCurrentUser({id:session.id,name:session.name,email:session.email,avatarUrl:session.avatarUrl||profile.avatarUrl,role:session.role,profileComplete:session.profileComplete,mustChangePassword:session.mustChangePassword,avatarColor:currentUser?.avatarColor});
    await Promise.all([communityApi.getUsers().then(setCommunityUsers),communityApi.getLeaderboard().then(setLeaders)]);
  };

  const logout = async () => {
    const token=localStorage.getItem('kommunity-access-token');
    if(token)try{await communityApi.logout(token);}catch{/* local logout still clears session */}
    localStorage.removeItem('kommunity-access-token');
    setCurrentUser(null);setUserId(0);setAdminRole(false);setProfileGateOpen(false);setAuthChecked(true);
  };

  const openAuth = (_tab:'login'|'register'='login')=>{if(spacesRoute)sessionStorage.setItem('kommunity-post-login-route','/spaces');window.location.assign('/login');};
  const saveCompletedProfile = async (profile:CompleteProfile)=>{
    const token=localStorage.getItem('kommunity-access-token');if(!token)return;
    try{const session=await communityApi.completeProfile(token,{...profile,interestTags:profile.interestTags.split(',').map(x=>x.trim()).filter(Boolean)});installSession(session);setProfileGateOpen(false);setProfileError('');}
    catch(err){setProfileError(err instanceof Error?err.message:'Complete all profile fields before posting.');}
  };
  useEffect(()=>{if(!currentUser)return;const token=localStorage.getItem('kommunity-access-token')||'';const updateUnread=()=>void communityApi.getDirectMessageUnreadCount(token).then(result=>setDmUnread(result.unreadCount)).catch(()=>{});updateUnread();const timer=window.setInterval(updateUnread,20000);return()=>window.clearInterval(timer);},[currentUser?.id]);
  const requireLogin = (action:()=>void)=>{if(!currentUser){openAuth('login');return;}if(!currentUser.profileComplete){setProfileGateOpen(true);return;}action();};
  const openUserProfile=(target:{id:number;name:string;email?:string;avatarUrl?:string|null})=>{const known=communityUsers.find(person=>person.id===target.id);setViewedUser({id:target.id,name:target.name,email:target.email||known?.email,avatarUrl:target.avatarUrl||known?.avatarUrl||null});};
  const handleProfileMenuItem = (page: 'profile' | 'edit' | 'preferences' | 'notifications' | 'help') => {
    setProfilePage(page);
  };

const filtered = useMemo(() => posts.filter(p =>
    `${p.name} ${p.body} ${p.tags.join(' ')}`.toLowerCase().includes(query.toLowerCase())
  ), [posts, query]);
  const tabPosts = filtered;
  const visiblePosts = tabPosts.slice(0, visiblePostCount);
  const trendingPosts = useMemo(() => [...posts].sort((a, b) => (b.points ?? b.votes) - (a.points ?? a.votes)).slice(0, 5), [posts]);
  const verifiedUsers = useVerifiedUsers([...posts.map(post => post.userId), ...leaders.map(leader => leader.userId), ...comments.map(comment => comment.userId)]);

  useEffect(() => { setVisiblePostCount(10); }, [query, activeTab]);
  useEffect(() => {
    if (query || visiblePostCount >= tabPosts.length || !showMoreRef.current) return;
    const observer = new IntersectionObserver(entries => {
      if (entries.some(entry => entry.isIntersecting)) setVisiblePostCount(count => Math.min(count + 10, tabPosts.length));
    }, { rootMargin: '120px' });
    observer.observe(showMoreRef.current);
    return () => observer.disconnect();
  }, [tabPosts.length, visiblePostCount, query]);

  if(!authChecked)return <main className="auth-page"><section className="auth-card"><p>Checking your database session…</p></section></main>;
  if(!currentUser) {
    if (spacesRoute && window.location.pathname !== '/login') return <main className="spaces-shell spaces-signed-out"><header className="spaces-topbar"><a className="spaces-brand" href="/" onClick={event=>{event.preventDefault();leaveSpaces();}}>KOMMUNITY</a><button className="spaces-primary" onClick={()=>openAuth('login')}>Sign in</button></header><section><span className="spaces-eyebrow">SPACES MODULE</span><h1>One KOMMUNITY account. Every module.</h1><p>Sign in to KOMMUNITY to browse and list spaces.</p><button className="spaces-primary" onClick={()=>openAuth('login')}>Continue with KOMMUNITY</button></section></main>;
    if (educationRoute && window.location.pathname !== '/login') return <main className="education-shell education-signed-out"><header className="education-topbar"><a className="education-brand" href="/" onClick={event=>{event.preventDefault();leaveSpaces();}}>KOMMUNITY</a><button className="education-primary" onClick={()=>openAuth('login')}>Sign in</button></header><section><span className="education-eyebrow">EDUCATION MODULE</span><h1>One KOMMUNITY account. Every module.</h1><p>Sign in to KOMMUNITY to manage your school.</p><button className="education-primary" onClick={()=>openAuth('login')}>Continue with KOMMUNITY</button></section></main>;
    if (saccoRoute && window.location.pathname !== '/login') return <main className="sacco-shell sacco-signed-out"><header className="sacco-topbar"><a className="sacco-brand" href="/" onClick={event=>{event.preventDefault();leaveSpaces();}}>KOMMUNITY</a><button className="sacco-primary" onClick={()=>openAuth('login')}>Sign in</button></header><section><span className="sacco-eyebrow">SACCO MODULE</span><h1>One KOMMUNITY account. Every module.</h1><p>Sign in to KOMMUNITY to manage your Sacco.</p><button className="sacco-primary" onClick={()=>openAuth('login')}>Continue with KOMMUNITY</button></section></main>;
    if (churchRoute && window.location.pathname !== '/login') return <main className="church-shell church-signed-out"><header className="church-topbar"><a className="church-brand" href="/" onClick={event=>{event.preventDefault();leaveSpaces();}}>KOMMUNITY</a><button className="church-primary" onClick={()=>openAuth('login')}>Sign in</button></header><section><span className="church-eyebrow">CHURCH MODULE</span><h1>One KOMMUNITY account. Every module.</h1><p>Sign in to KOMMUNITY to manage your ministry.</p><button className="church-primary" onClick={()=>openAuth('login')}>Continue with KOMMUNITY</button></section></main>;
    if (clubRoute && window.location.pathname !== '/login') return <main className="club-shell club-signed-out"><header className="club-topbar"><a className="club-brand" href="/" onClick={event=>{event.preventDefault();leaveSpaces();}}>KOMMUNITY</a><button className="club-primary" onClick={()=>openAuth('login')}>Sign in</button></header><section><span className="club-eyebrow">CLUB MODULE</span><h1>One KOMMUNITY account. Every module.</h1><p>Sign in to KOMMUNITY to manage your club.</p><button className="club-primary" onClick={()=>openAuth('login')}>Continue with KOMMUNITY</button></section></main>;
    if (marketsRoute && window.location.pathname !== '/login') return <main className="markets-shell markets-signed-out"><header className="markets-topbar"><a className="markets-brand" href="/" onClick={event=>{event.preventDefault();leaveSpaces();}}>KOMMUNITY</a><button className="markets-primary" onClick={()=>openAuth('login')}>Sign in</button></header><section><span className="markets-eyebrow">MARKETS MODULE</span><h1>One KOMMUNITY account. Every module.</h1><p>Sign in to KOMMUNITY to trade in the market.</p><button className="markets-primary" onClick={()=>openAuth('login')}>Continue with KOMMUNITY</button></section></main>;
    if (employmentRoute && window.location.pathname !== '/login') return <main className="employment-shell employment-signed-out"><header className="employment-topbar"><a className="employment-brand" href="/" onClick={event=>{event.preventDefault();leaveSpaces();}}>KOMMUNITY</a><button className="employment-primary" onClick={()=>openAuth('login')}>Sign in</button></header><section><span className="employment-eyebrow">EMPLOYMENT MODULE</span><h1>One KOMMUNITY account. Every module.</h1><p>Sign in to KOMMUNITY to manage your team.</p><button className="employment-primary" onClick={()=>openAuth('login')}>Continue with KOMMUNITY</button></section></main>;
    return <AuthPage onAuthenticated={installSession}/>;
  }
  if(currentUser.mustChangePassword)return <main className="auth-page"><section className="auth-card"><h1>Change your password</h1><p>{error||'Your account must change its password before continuing.'}</p><form onSubmit={async e=>{e.preventDefault();const token=localStorage.getItem('kommunity-access-token');if(!token)return;const form=e.currentTarget;const data=new FormData(form);try{const session=await communityApi.changePassword(token,String(data.get('currentPassword')),String(data.get('newPassword')));installSession(session);}catch(err){setError(err instanceof Error?err.message:'Password change failed.');}}}><label>Current password<input name="currentPassword" type="password" required autoComplete="current-password"/></label><label>New password<input name="newPassword" type="password" required minLength={10} autoComplete="new-password"/></label><button className="primary-button">Change password</button></form><button className="auth-link" onClick={()=>void logout()}>Sign out</button></section></main>;
  if(spacesRoute&&currentUser)return <SpacesPage token={localStorage.getItem('kommunity-access-token')||''} userId={currentUser.id} user={{id:currentUser.id,name:currentUser.name,email:currentUser.email,avatarUrl:currentUser.avatarUrl}} dark={dark} onToggleTheme={toggleTheme} onBack={leaveSpaces} onLogout={()=>void logout()}/>;
  if(educationRoute&&currentUser)return <EducationPage token={localStorage.getItem('kommunity-access-token')||''} userId={currentUser.id} user={{id:currentUser.id,name:currentUser.name,email:currentUser.email,avatarUrl:currentUser.avatarUrl}} dark={dark} onToggleTheme={toggleTheme} onBack={leaveSpaces} onLogout={()=>void logout()}/>;
  if(saccoRoute&&currentUser)return <SaccoPage token={localStorage.getItem('kommunity-access-token')||''} userId={currentUser.id} user={{id:currentUser.id,name:currentUser.name,email:currentUser.email,avatarUrl:currentUser.avatarUrl}} dark={dark} onToggleTheme={toggleTheme} onBack={leaveSpaces} onLogout={()=>void logout()}/>;
  if(churchRoute&&currentUser)return <ChurchPage token={localStorage.getItem('kommunity-access-token')||''} userId={currentUser.id} user={{id:currentUser.id,name:currentUser.name,email:currentUser.email,avatarUrl:currentUser.avatarUrl}} dark={dark} onToggleTheme={toggleTheme} onBack={leaveSpaces} onLogout={()=>void logout()}/>;
  if(clubRoute&&currentUser)return <ClubPage token={localStorage.getItem('kommunity-access-token')||''} userId={currentUser.id} user={{id:currentUser.id,name:currentUser.name,email:currentUser.email,avatarUrl:currentUser.avatarUrl}} dark={dark} onToggleTheme={toggleTheme} onBack={leaveSpaces} onLogout={()=>void logout()}/>;
  if(marketsRoute&&currentUser)return <MarketsPage token={localStorage.getItem('kommunity-access-token')||''} userId={currentUser.id} user={{id:currentUser.id,name:currentUser.name,email:currentUser.email,avatarUrl:currentUser.avatarUrl}} dark={dark} onToggleTheme={toggleTheme} onBack={leaveSpaces} onLogout={()=>void logout()}/>;
  if(employmentRoute&&currentUser)return <EmploymentPage token={localStorage.getItem('kommunity-access-token')||''} userId={currentUser.id} user={{id:currentUser.id,name:currentUser.name,email:currentUser.email,avatarUrl:currentUser.avatarUrl}} dark={dark} onToggleTheme={toggleTheme} onBack={leaveSpaces} onLogout={()=>void logout()}/>;
  if(profileGateOpen&&!currentUser.profileComplete)return <ProfileCompletionPage initial={profileDraft} onSave={saveCompletedProfile} onSignOut={()=>void logout()} error={profileError}/>;
  if(currentUser.role==='ADMIN'&&activeTab==='Admin')return <AdminDashboard adminUserId={currentUser.id} user={currentUser} query={query} onQueryChange={setQuery} dark={dark} onToggleTheme={toggleTheme} onSignOut={()=>void logout()}/>;

  return (
    <div className="app-shell">
      <header className="topbar">
        <a className="brand" href="#">
          <span className="brand-mark">K</span>
          <span className="brand-word">KOMMUNITY</span>
        </a>
        <label className="search-box">
          <Search size={16} />
          <input value={query} onChange={e => setQuery(e.target.value)} placeholder="Search KOMMUNITY" />
        </label>
        <nav className="top-actions">
          <button className="icon-button" onClick={() => setTab('Feed')} aria-label="Home">
            <Home />
          </button>
          <button className="icon-button" onClick={() => setTab('Photos')} aria-label="Photos">
            <ImageIcon />
          </button>
          <button className="icon-button" onClick={() => setTab('Groups')} aria-label="Groups">
            <Users />
          </button>
          <button className="icon-button" onClick={() => setTab('Events')} aria-label="Events">
            <CalendarDays />
          </button>
          <div ref={noticeRef} className="notification-popover-anchor">
            <button className="icon-button notification-anchor" onClick={() => void notices()} aria-label={`Notifications ${unread} unread`} aria-expanded={noticeOpen}>
              <Bell />
              {unread > 0 && <i aria-label={`${unread} unread notifications`}>{Math.min(unread, 99)}</i>}
            </button>
            {noticeOpen && (
              <section className="notification-popover" aria-label="Notifications">
                <header className="notification-popover-header"><div><span className="eyebrow">YOUR ACTIVITY</span><h2>Notifications</h2></div><span className="notification-unread-count">{unread} unread</span></header>
                {noticeItems.length===0?<p className="notification-popover-empty">You’re all caught up.</p>:<div className="notification-menu-list">{noticeItems.map(n => (
                  <button key={n.id} className="notification-menu-item" onClick={() => {
                    setNoticeOpen(false);
                    if(n.activityType==='DIRECT_MESSAGE'&&n.deepLink){const peerId=Number(n.deepLink.split('/').filter(Boolean).pop());if(Number.isFinite(peerId)){const friend=communityUsers.find(person=>person.id===peerId);setDmPeer({id:peerId,name:friend?.name||'Friend',avatarUrl:friend?.avatarUrl||null});setChatOpen(true);void communityApi.markDirectMessagesRead(peerId,localStorage.getItem('kommunity-access-token')||'').then(()=>communityApi.getDirectMessageUnreadCount(localStorage.getItem('kommunity-access-token')||'')).then(result=>setDmUnread(result.unreadCount)).catch(()=>{});}return;}if (n.deepLink) location.assign(n.deepLink);
                  }}>
                    <span className={`notification-menu-marker ${n.readAt?'notification-menu-read':''}`} aria-hidden="true"/><span className="notification-menu-copy"><span className="notification-menu-message"><HighlightedText text={n.message}/></span><small>{formatRelativeTime(n.createdAt)}</small></span>
                  </button>
                ))}</div>}
              </section>
            )}
          </div>
          <button className="icon-button" onClick={toggleTheme}>
            {dark ? <Sun /> : <Moon />}
          </button>
          <ProfileMenu
            user={currentUser}
            onLogout={logout}
            items={[
              { label: 'View profile', icon: <User size={16} />, onClick: () => handleProfileMenuItem('profile') },
              { label: 'Edit profile', icon: <Edit size={16} />, onClick: () => handleProfileMenuItem('edit') },
              { label: 'Preferences', icon: <Settings size={16} />, onClick: () => handleProfileMenuItem('preferences') },
              { label: 'Notifications', icon: <Bell size={16} />, onClick: () => handleProfileMenuItem('notifications') },
              { label: 'Help & support', icon: <HelpCircle size={16} />, onClick: () => handleProfileMenuItem('help') },
              { divider: true },
              { label: 'Log out', icon: <LogOut size={16} />, onClick: logout, destructive: true },
            ]}
          />
        </nav>
      </header>

      <main className="layout-grid">
        <aside className="left-column">
          <section className="side-card menu-card">
            <div className="side-heading">YOUR KOMMUNITY</div>
            {modules.map((m, i) => (
              <button key={m} className={`menu-item ${activeModule === m ? 'menu-active' : ''}`}
                onClick={() => { setModule(m); if(m==='Employment (ERM)'){window.open('/employment','_blank','noopener,noreferrer');return;} if(m==='Spaces and Assets'){window.open('/spaces','_blank','noopener,noreferrer');return;} if(m==='Education (School-EMIS)'){window.open('/education','_blank','noopener,noreferrer');return;} if(m==='Sacco App'){window.open('/sacco','_blank','noopener,noreferrer');return;} if(m==='Church (CMIS)'){window.open('/church','_blank','noopener,noreferrer');return;} if(m==='My Club (CMIS)'){window.open('/club','_blank','noopener,noreferrer');return;} if(m==='Markets'){window.open('/markets','_blank','noopener,noreferrer');return;} if (m === 'My Online CV') setProfilePage('profile'); if (!['Employment (ERM)', 'Spaces and Assets', 'Education (School-EMIS)', 'Sacco App', 'Church (CMIS)', 'My Club (CMIS)', 'Markets', 'My Online CV'].includes(m)) setTab(i === 0 ? 'Feed' : 'Coming Soon'); }}>
                <span className="menu-icon">{i === 0 ? <Crown size={16} /> : i === 3 ? <Home size={16} /> : i === 4 ? <Users size={16} /> : <Users size={16} />}</span>
                <span>{m}{menuSubBadge(m, userId)}</span>
              </button>
            ))}
          </section>
          <button className="module-suggestion-launcher" ref={suggestionTriggerRef} onClick={openSuggestion}>
            <Plus size={16} /> Suggest new module
          </button>
          <SubscribeLauncher userId={userId} userName={currentUser?.name} onRequireAuth={() => openAuth('register')} />
          {adminRole && <button className="module-admin-launcher" onClick={async () => { await loadAdminSuggestions(); setAdminOpen(true); }}>Admin Dashboard · Module Suggestions</button>}
        </aside>

        <section className="feed-column">
          <div className="welcome-line">
            <div>
              <span className="eyebrow">KOMMUNITY · YOUR NETWORK</span>
              <h1>Your community, <em>in motion.</em></h1>
            </div>
            <button className="outline-button" onClick={() => requireLogin(()=>setInviteOpen(true))}>
              <Plus size={14} /> Invite
            </button>
          </div>

          <nav className="feed-tabs">
            {tabs.map(t => (
              <button key={t} className={activeTab === t ? 'tab-active' : ''} onClick={() => setTab(t)}>
                {t}
              </button>
            ))}
          </nav>

          {activeTab === 'Groups' ? (
            <GroupsPage userId={userId} token={localStorage.getItem('kommunity-access-token')||''} onToast={setToastMessage}/>
          ) : activeTab === 'Events' ? (
            <EventsPage userId={userId} token={localStorage.getItem('kommunity-access-token')||''} onToast={setToastMessage} onReport={async(eventId,commentId)=>{const reason=window.prompt('Report reason: SPAM, ABUSE, MISINFORMATION, HARASSMENT or OTHER','OTHER');if(!reason)return;try{await communityApi.reportEvent(eventId,{reasonCode:reason,commentId},localStorage.getItem('kommunity-access-token')||'');setToastMessage('Event report submitted.');}catch(e){setError(e instanceof Error?e.message:String(e));}}}/>
          ) : activeTab === 'Renting' ? (
            <RentingPage token={localStorage.getItem('kommunity-access-token')||''} userId={userId} />
          ) : activeTab === 'Assets' ? (
            <div className="renting-page"><h2>Assets Module</h2><p>Asset registry, rent tracking, and metadata management.</p></div>
          ) : ['Reels','Gallery','Podcast','Galleries'].includes(activeTab) ? (
            <MediaGallery kind={activeTab==='Reels'?'REEL':activeTab==='Podcast'?'AUDIO':'PICTURE'} userId={userId} token={localStorage.getItem('kommunity-access-token')||''} profileComplete={Boolean(currentUser?.profileComplete)} onAuth={()=>openAuth('register')} onProfile={(id,name)=>openUserProfile({id,name})} onToast={setToastMessage}/>
          ) : (
            <>
              {!query && (
                <>
                  <PostComposer
                    state={composerState}
                    setState={setComposerState}
                    busy={busy}
                    onSubmit={publish}
                    userId={userId}
                    media={media}
                  />
                  {error && <p role="alert">{error}</p>}
                </>
              )}

              <div className="posts-list">
                {visiblePosts.map(p => (
                  <article className="post-card" key={p.id}>
                    <header className="post-header">
                      <button type="button" className="post-author-profile-button" aria-label={`Open ${p.name} profile`} onClick={()=>{const match=communityUsers.find(person=>person.name===p.name);const targetId=p.userId??match?.id;if(targetId)openUserProfile({id:targetId,name:p.name,email:match?.email});}}><Face name={p.name} avatarUrl={p.avatarUrl}/></button>
                      <div className="post-author">
                        <b><button type="button" className="profile-name-link" onClick={()=>{const match=communityUsers.find(person=>person.name===p.name);const targetId=p.userId??match?.id;if(targetId)openUserProfile({id:targetId,name:p.name,email:match?.email});}}><VerifiedName name={p.name} verified={verifiedUsers[p.userId||0]}/></button></b>
                        <span className="post-time">{p.time}</span>
                      </div>
                    </header>

                    {p.body && (
                      <button className="post-body post-body-open" onClick={() => void openDetails(p)}>
                        <HighlightedText text={p.body} query={query} />
                      </button>
                    )}

                    <PostMedia post={p} />

                    <form className="inline-comment-form" onSubmit={e => void addInlineComment(e, p)}>
                      <input
                        placeholder="Write a comment"
                        value={drafts[p.id] || ''}
                        onChange={e => setDrafts({ ...drafts, [p.id]: e.target.value })}
                      />
                      <button className="primary-button">Comment</button>
                    </form>

                    <div className="post-stats">
                      <span>{p.votes} votes</span>
                      <span>{p.comments} comments</span>
                      <span>{p.shares} shares</span>
                      <span>{p.reportCount || 0} reports</span>
                    </div>

                    <div className="post-actions">
                      <button onClick={() => void votePost(p)}>Vote</button>
                      <button onClick={() => void openDetails(p)}>Comment</button>
                      <button onClick={() => void sharePost(p)}>Share</button>
                      <button onClick={() => void reportPost(p)}>Report</button>
                    </div>
                  </article>
                ))}
              </div>
              {!query && visiblePostCount < tabPosts.length && (
                <div className="feed-show-more" ref={showMoreRef}>
                  <button className="outline-button" onClick={() => setVisiblePostCount(count => Math.min(count + 10, tabPosts.length))}>Show more posts</button>
                </div>
              )}
            </>
          )}
        </section>

        <aside className="right-column">
          <section className="adverts-section" style={{ marginTop: 14 }}>
            <AdvertStack
              adverts={adverts}
              onAdClick={recordAdvertClick}
              showSubmitButton={true}
              onSubmitClick={() => requireLogin(()=>setAdvertiserOpen(true))}
            />
          </section>

          <section className="right-panel" style={{ marginTop: 12 }}>
            <h3>Leaderboard</h3>
            {leaders.slice(0, 5).map((u, i) => (
              <div className="leader-row" key={u.userId}>
                <span>{i + 1}</span>
                <button type="button" className="leader-profile-link" onClick={()=>openUserProfile({id:u.userId,name:u.name})}><Face name={u.name} avatarUrl={u.avatarUrl}/><VerifiedName name={u.name} verified={verifiedUsers[u.userId]}/></button>
                <span>{u.points} pts</span>
              </div>
            ))}
          </section>

          <section className="right-panel trending-posts-panel">
            <h3>Trending posts</h3>
            {trendingPosts.map((post, i) => (
              <button className="trending-post-row" key={post.id} onClick={() => void openDetails(post)}>
                <span>{i + 1}</span>
                <span><Face name={post.name} avatarUrl={post.avatarUrl}/><b><VerifiedName name={post.name} verified={verifiedUsers[post.userId||0]}/></b><small><HighlightedText text={post.body || 'Media post'}/></small></span>
                <strong>{post.points ?? post.votes} pts</strong>
              </button>
            ))}
          </section>
        </aside>
      </main>

      {details && (
        <Modal close={() => setDetails(null)}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '10px', marginBottom: '12px' }}>
            <Face name={details.name} avatarUrl={details.avatarUrl}/>
            <div>
              <b><VerifiedName name={details.name} verified={verifiedUsers[details.userId||0]}/></b>
              <span className="post-time">{details.time}</span>
            </div>
          </div>
          {details.body && <p><HighlightedText text={details.body}/></p>}
          <PostMedia post={details} />
          <div className="modal-post-stats">
            <span>{details.votes} votes</span>
            <span>{details.comments} comments</span>
            <span>{details.shares} shares</span>
            <span>{details.reportCount || 0} reports</span>
          </div>

          <form className="modal-comment-form" onSubmit={commentPost}>
            <div className="modal-comment-input-group">
              <input
                type="text"
                value={commentText}
                onChange={e => setCommentText(e.target.value)}
                placeholder="Write a comment"
                maxLength={2000}
              />
              <button type="submit" className="primary-button">Comment</button>
            </div>
          </form>

          <div className="post-modal-comments">
            {[...comments].reverse().map(c => (
              <div key={c.id} className="post-modal-comment-row">
                <Face name={c.authorName} avatarUrl={c.authorAvatarUrl}/>
                <div className="comment-author">
                  <div className="comment-byline">
                    <b><VerifiedName name={c.authorName} verified={verifiedUsers[c.userId]}/></b>
                    <span className="post-time">{formatRelativeTime(c.createdAt)}</span>
                  </div>
                  <p><HighlightedText text={c.content}/></p>
                </div>
              </div>
            ))}
          </div>
        </Modal>
      )}

      {inviteOpen && (
        <Modal title="Invite to KOMMUNITY" close={() => setInviteOpen(false)}>
          <div className="invite-switch">
            <button onClick={() => setInviteKind('email')}>Email</button>
            <button onClick={() => setInviteKind('whatsapp')}>WhatsApp</button>
          </div>
          <form onSubmit={invite}>
            <input required type={inviteKind === 'email' ? 'email' : 'tel'} value={inviteValue}
              onChange={e => setInviteValue(e.target.value)}
              placeholder={inviteKind === 'email' ? 'Email address' : 'Phone number'} />
            <button className="primary-button">Send invite</button>
          </form>
          <p>{inviteMessage}</p>
          {waUrl && <a href={waUrl} target="_blank" rel="noreferrer">Open WhatsApp</a>}
        </Modal>
      )}

      {reportOpen && (
        <Modal title="Report Post" close={closeReport}>
          <form onSubmit={submitReport}>
            <textarea value={reportReason} onChange={e => setReportReason(e.target.value)} placeholder="Reason for reporting..." rows={4} required />
            <div className="modal-actions">
              <button type="button" className="outline-button" onClick={closeReport}>Cancel</button>
              <button type="submit" className="primary-button">Submit Report</button>
            </div>
          </form>
        </Modal>
      )}

      {viewedUser&&<Modal title="Community profile" close={()=>setViewedUser(null)}><ProfilePage user={{...viewedUser,viewerId:currentUser?.id??0,token:localStorage.getItem('kommunity-access-token')||'',onMessage:peer=>{setDmPeer(peer);setViewedUser(null);setChatOpen(true);},onOpenProfile:member=>openUserProfile(member)}}/></Modal>}
      {profilePage === 'profile' && currentUser && (
        <Modal title="Profile" close={() => setProfilePage(null)}>
          <ProfilePage user={{id:currentUser.id,name:currentUser.name,email:currentUser.email,avatarUrl:currentUser.avatarUrl||undefined,avatarColor:currentUser.avatarColor,role:'Community Member',viewerId:currentUser.id,token:localStorage.getItem('kommunity-access-token')||'',onOpenProfile:member=>openUserProfile(member),onMessage:peer=>{setDmPeer(peer);setProfilePage(null);setChatOpen(true);}}}/>
        </Modal>
      )}

      {profilePage === 'edit' && currentUser && (
        <Modal title="Edit Profile" close={() => setProfilePage(null)}>
          <EditProfilePage token={localStorage.getItem('kommunity-access-token')||''} user={{
            id:currentUser.id,
            name: currentUser.name,
            email: currentUser.email,
            avatarUrl: currentUser.avatarUrl || undefined,
            avatarColor: currentUser.avatarColor,
          }} onSave={saveProfile} onClose={() => setProfilePage(null)} />
        </Modal>
      )}

      {profilePage === 'preferences' && currentUser && (
        <Modal title="Preferences" close={() => setProfilePage(null)}>
          <div className="preferences-modal-body"><PreferencesPage userId={userId} token={localStorage.getItem('kommunity-access-token')||''} onClose={() => setProfilePage(null)} /></div>
        </Modal>
      )}

      {profilePage === 'notifications' && (
        <Modal title="Notifications" close={() => setProfilePage(null)}>
          <NotificationsPage onClose={() => setProfilePage(null)} />
        </Modal>
      )}

      {profilePage === 'help' && (
        <Modal title="Help & Support" close={() => setProfilePage(null)}>
          <HelpPage onClose={() => setProfilePage(null)} />
        </Modal>
      )}

      {advertiserOpen && currentUser && <AdvertiserModal userId={userId} onClose={() => setAdvertiserOpen(false)} onChanged={async()=>{setAdverts(await communityApi.getActiveAdverts());}} />}
      <ModuleSuggestionModal open={suggestionOpen} busy={suggestionBusy} error={suggestionMessage} success={suggestionSuccess} onSubmit={submitModuleSuggestion} onClose={closeSuggestion} onRegister={openRegistration} signedIn={Boolean(currentUser)} />
      {adminOpen && <Modal title="Admin Dashboard · Module Suggestions" close={() => setAdminOpen(false)}>
        <div className="admin-module-suggestions">
          <div className="admin-suggestion-filters">
            <select aria-label="Filter by status" value={adminStatus} onChange={e => { setAdminStatus(e.target.value); void loadAdminSuggestions(e.target.value); }}><option value="">All statuses</option>{['NEW','UNDER_REVIEW','PLANNED','DECLINED','DUPLICATE'].map(status=><option key={status} value={status}>{status}</option>)}</select>
            <input aria-label="Search suggestions" placeholder="Search suggestions" value={adminSuggestionQuery} onChange={e=>setAdminSuggestionQuery(e.target.value)} />
            <input aria-label="From date" type="date" value={adminFrom} onChange={e=>setAdminFrom(e.target.value)} />
            <input aria-label="To date" type="date" value={adminTo} onChange={e=>setAdminTo(e.target.value)} />
            <button className="outline-button" onClick={()=>void loadAdminSuggestions()}>Apply filters</button>
            <button className="outline-button" onClick={()=>void exportAdminSuggestions()}>Export CSV</button>
          </div>
          <div className="admin-batch-actions"><label><input type="checkbox" checked={adminSuggestions.length>0&&adminSuggestions.every(item=>selectedAdminIds.includes(item.id))} onChange={e=>setSelectedAdminIds(e.target.checked?adminSuggestions.map(item=>item.id):[])} /> Select page</label><button disabled={!selectedAdminIds.length} onClick={()=>void batchUpdateSuggestions('UNDER_REVIEW')}>Batch: under review</button><button disabled={!selectedAdminIds.length} onClick={()=>void batchUpdateSuggestions('PLANNED')}>Batch: planned</button></div>
          {adminSuggestionError&&<p role="alert">{adminSuggestionError}</p>}
          <div className="admin-suggestion-list">{adminSuggestions.map(item=><div className="admin-suggestion-row" key={item.id}><input aria-label={`Select ${item.name}`} type="checkbox" checked={selectedAdminIds.includes(item.id)} onChange={e=>setSelectedAdminIds(ids=>e.target.checked?[...ids,item.id]:ids.filter(id=>id!==item.id))}/><button className="admin-suggestion-open" onClick={async()=>{setSelectedSuggestion(item);setAdminNote(item.adminNote||'');const token=localStorage.getItem('kommunity-access-token');if(token){try{setAdminDetail(await communityApi.getAdminModuleSuggestion(item.id,token));}catch(err){setAdminSuggestionError(err instanceof Error?err.message:'Could not load suggestion details.');}}}}><span><b>{item.name}</b><small>{item.supporterCount} supporters · {new Date(item.createdAt).toLocaleDateString()}</small></span><strong>{item.status}</strong></button></div>)}</div>
          {selectedSuggestion&&<section className="admin-suggestion-detail"><h3>{selectedSuggestion.name}</h3><p>{selectedSuggestion.description}</p><p>Suggested by {adminDetail?.suggester || 'Loading…'} · {selectedSuggestion.supporterCount} supporters · {new Date(selectedSuggestion.createdAt).toLocaleString()}</p><label>Admin note<textarea value={adminNote} maxLength={500} onChange={e=>setAdminNote(e.target.value)}/></label><label>Primary suggestion<select value={primarySuggestionId} onChange={e=>setPrimarySuggestionId(e.target.value)}><option value="">Choose primary suggestion</option>{adminSuggestions.filter(x=>x.nameNormalized===selectedSuggestion.nameNormalized&&x.id!==selectedSuggestion.id).map(x=><option key={x.id} value={x.id}>{x.name} · #{x.id}</option>)}</select></label><div className="admin-suggestion-actions"><button onClick={()=>void updateSuggestionStatus('UNDER_REVIEW')}>Mark under review</button><button onClick={()=>void updateSuggestionStatus('PLANNED')}>Mark planned</button><button onClick={()=>void updateSuggestionStatus('DECLINED')}>Decline</button><button onClick={()=>void updateSuggestionStatus('DUPLICATE')}>Mark duplicate</button></div><h4>Linked suggestions</h4>{adminSuggestions.filter(x=>x.nameNormalized===selectedSuggestion.nameNormalized).map(x=><p key={x.id}>{x.name} · #{x.id} · {x.status} · {new Date(x.createdAt).toLocaleDateString()}</p>)}<h4>Status history</h4>{adminDetail?.audit.map((row,i)=><p key={i}>{row.oldStatus} → {row.newStatus} · {row.admin} · {new Date(row.createdAt).toLocaleString()} {row.note}</p>)}</section>}
        </div>
      </Modal>}
      <ChatPanel open={chatOpen} userId={userId} userName={currentUser?.name || 'Community member'} token={localStorage.getItem('kommunity-access-token')||''} initialPeer={dmPeer?{...dmPeer,avatarUrl:dmPeer.avatarUrl??null}:null} onUnreadChange={setDmUnread} onClose={() => {setChatOpen(false);setDmPeer(null);}} />
      {!chatOpen && <button className="chat-launcher" aria-label={`Open messages ${dmUnread} unread`} onClick={() => setChatOpen(true)}><Users size={18} /><span>Messages</span>{dmUnread>0&&<i>{Math.min(dmUnread,99)}</i>}</button>}
      {toastMessage&&<div className="toast" role="status" aria-live="polite">{toastMessage}</div>}
    </div>
  );
}