import { useEffect, useState } from 'react';
import { Moon, Search, Sun } from 'lucide-react';
import { communityApi, type AdminAdvert, type AdminReport, type AdminSummary, type AdminUser, type AdminSuggestion, type AdminInsights, type AdPaymentLedgerRow } from '../api';
import { ProfileMenu } from './ProfileMenu';

const permissionOptions = [
  ['REVIEW_REPORTS', 'Review post reports'],
  ['REVIEW_ADVERTS', 'Review adverts'],
] as const;

export function AdminDashboard({ adminUserId, user, query, onQueryChange, dark, onToggleTheme, onSignOut }: { adminUserId:number; user:{id:number;name:string;email:string}; query:string; onQueryChange:(value:string)=>void; dark:boolean; onToggleTheme:()=>void; onSignOut: () => void }) {
  const [summary, setSummary] = useState<AdminSummary | null>(null);
  const [reports, setReports] = useState<AdminReport[]>([]);
  const [adverts, setAdverts] = useState<AdminAdvert[]>([]);
  const [users, setUsers] = useState<AdminUser[]>([]);
  const [suggestions, setSuggestions] = useState<AdminSuggestion[]>([]);
  const [insights, setInsights] = useState<AdminInsights | null>(null);
  const [paymentLedger, setPaymentLedger] = useState<AdPaymentLedgerRow[]>([]);
  const [earningsOpen,setEarningsOpen]=useState(false);
  const [profileTarget,setProfileTarget]=useState<{userId:number;name:string}|null>(null);
  const [suggestionToReject,setSuggestionToReject]=useState<AdminSuggestion|null>(null);
  const [rejectReason,setRejectReason]=useState('');
  const [profileStats,setProfileStats]=useState<import('../api').PublicProfile|null>(null);
  const [profileFollow,setProfileFollow]=useState(false);
  const [activeStat, setActiveStat] = useState<keyof AdminSummary | null>(null);
  const [modalLoading, setModalLoading] = useState(false);
  const [selectedUser, setSelectedUser] = useState<number | null>(null);
  const [staffEnabled, setStaffEnabled] = useState(false);
  const [staffPermissions, setStaffPermissions] = useState<string[]>([]);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const token = () => localStorage.getItem('kommunity-access-token') || '';

  const load = async () => {
    setLoading(true); setError('');
    try {
      const auth = token();
      const results=await Promise.allSettled([
        communityApi.getAdminSummary(auth),communityApi.getAdminReports(auth),communityApi.getAdminAdverts(auth),communityApi.getAdminUsers(auth),communityApi.getAdminModuleSuggestions({token:auth,size:100}),communityApi.getAdminInsights(auth),communityApi.getAdminAdPaymentLedger(auth),
      ]);
      const failures:string[]=[];
      if(results[0].status==='fulfilled')setSummary(results[0].value);else failures.push('statistics');
      if(results[1].status==='fulfilled')setReports(results[1].value);else failures.push('reports');
      if(results[2].status==='fulfilled')setAdverts(results[2].value);else failures.push('adverts');
      if(results[3].status==='fulfilled'){
        setUsers(results[3].value);
        if(selectedUser!==null){const user=results[3].value.find(row=>row.id===selectedUser);if(user){setStaffEnabled(user.role==='STAFF');setStaffPermissions(user.permissions);}}
      }else failures.push('users');
      if(results[4].status==='fulfilled')setSuggestions(results[4].value.items);else failures.push('suggestions');
      if(results[5].status==='fulfilled')setInsights(results[5].value);else failures.push('insights');
      if(results[6].status==='fulfilled')setPaymentLedger(results[6].value);else failures.push('payment ledger');
      if(failures.length)setError(`Some dashboard data could not load: ${failures.join(', ')}. Other database results remain available.`);
    } catch (err) { setError(err instanceof Error ? err.message : 'Could not load admin dashboard.'); }
    finally { setLoading(false); }
  };

  useEffect(() => { void load(); }, []);
  useEffect(()=>{let alive=true;if(!profileTarget){setProfileStats(null);setProfileFollow(false);return;}const auth=token();Promise.all([communityApi.getPublicProfile(profileTarget.userId),communityApi.getFollowStats(profileTarget.userId,auth)]).then(([profile,stats])=>{if(alive){setProfileStats(profile);setProfileFollow(stats.following);}}).catch(err=>{if(alive)setError(err instanceof Error?err.message:'Could not load this profile.');});return()=>{alive=false;};},[profileTarget?.userId]);
  const toggleProfileFollow=async()=>{if(!profileTarget)return;setBusy(true);try{const result=profileFollow?await communityApi.unfollowUser(profileTarget.userId,token()):await communityApi.followUser(profileTarget.userId,token());setProfileFollow(result.following);const refreshed=await communityApi.getPublicProfile(profileTarget.userId);setProfileStats(refreshed);}catch(err){setError(err instanceof Error?err.message:'Could not update follow.');}finally{setBusy(false);}};
  useEffect(()=>{if(!activeStat)return;const close=(event:KeyboardEvent)=>{if(event.key==='Escape')setActiveStat(null);};window.addEventListener('keydown',close);return()=>window.removeEventListener('keydown',close);},[activeStat]);

  const openStat = async (key:keyof AdminSummary) => {
    setActiveStat(key);setModalLoading(true);setError('');
    try {
      const auth=token();
      if(key==='approvedAdverts'||key==='pendingAdverts'||key==='rejectedAdverts'){
        const status=key==='approvedAdverts'?'APPROVED':key==='rejectedAdverts'?'REJECTED':'PENDING';setAdverts(await communityApi.getAdminAdverts(auth,status));
      } else if(key==='openReports') setReports(await communityApi.getAdminReports(auth,'OPEN'));
      else if(key==='approvedSuggestions'||key==='pendingSuggestions'||key==='rejectedSuggestions'){
        if(key==='pendingSuggestions'){
          const [fresh,review]=await Promise.all([communityApi.getAdminModuleSuggestions({token:auth,status:'NEW',size:100}),communityApi.getAdminModuleSuggestions({token:auth,status:'UNDER_REVIEW',size:100})]);setSuggestions([...fresh.items,...review.items]);
        } else {const status=key==='approvedSuggestions'?'PLANNED':'DECLINED';setSuggestions((await communityApi.getAdminModuleSuggestions({token:auth,status,size:100})).items);}
      }
    } catch(err){setError(err instanceof Error?err.message:'Could not load these dashboard items.');}
    finally{setModalLoading(false);}
  };
  const reviewReport = async (id: number, status: 'ACTIONED' | 'DISMISSED') => {
    setBusy(true); setError('');
    try { await communityApi.reviewAdminReport(id, status, token()); await load(); }
    catch (err) { setError(err instanceof Error ? err.message : 'Report review failed.'); }
    finally { setBusy(false); }
  };
  const reviewAdvert = async (id: number, status: 'APPROVED' | 'REJECTED') => {
    setBusy(true); setError('');
    try { await communityApi.reviewAdminAdvert(id, status, token()); await load(); }
    catch (err) { setError(err instanceof Error ? err.message : 'Advert review failed.'); }
    finally { setBusy(false); }
  };
  const reviewSuggestion = async (suggestion:AdminSuggestion,status:'UNDER_REVIEW'|'PLANNED'|'DECLINED',adminNote?:string)=>{
    setBusy(true);setError('');
    try{await communityApi.updateAdminModuleSuggestion(suggestion.id,{token:token(),adminUserId,status,adminNote});await load();}
    catch(err){setError(err instanceof Error?err.message:'Suggestion review failed.');}
    finally{setBusy(false);}
  };
  const approveSuggestion=(suggestion:AdminSuggestion)=>{void reviewSuggestion(suggestion,'PLANNED');};
  const rejectSuggestion=(suggestion:AdminSuggestion)=>{setRejectReason('');setSuggestionToReject(suggestion);};
  const submitSuggestionRejection=async(event:React.FormEvent)=>{event.preventDefault();if(!suggestionToReject||!rejectReason.trim())return;await reviewSuggestion(suggestionToReject,'DECLINED',rejectReason.trim());setSuggestionToReject(null);setRejectReason('');};
  const selectUser = (id: number) => {
    setSelectedUser(id);
    const user = users.find(row => row.id === id);
    setStaffEnabled(user?.role === 'STAFF');
    setStaffPermissions(user?.permissions || []);
  };
  const search=query.trim().toLowerCase();
  const visibleReports=reports.filter(row=>!search||`${row.postId} ${row.author} ${row.content} ${row.reason} ${row.details||''}`.toLowerCase().includes(search));
  const visibleAdverts=adverts.filter(row=>!search||`${row.id} ${row.owner} ${row.title||''} ${row.description||''} ${row.linkUrl||''}`.toLowerCase().includes(search));
  const visibleSuggestions=suggestions.filter(row=>!search||`${row.name} ${row.description} ${row.status}`.toLowerCase().includes(search));
  const saveStaffAccess = async () => {
    if (selectedUser === null) return;
    setBusy(true); setError('');
    try {
      await communityApi.assignAdminStaff(selectedUser, { enabled: staffEnabled, permissions: staffEnabled ? staffPermissions : [] }, token());
      await load();
    } catch (err) { setError(err instanceof Error ? err.message : 'Permission update failed.'); }
    finally { setBusy(false); }
  };

  return <div className="app-shell admin-app-shell">
    <header className="topbar">
      <a className="brand" href="#"><span className="brand-mark">K</span><span className="brand-word">KOMMUNITY</span></a>
      <label className="search-box"><Search size={16}/><input aria-label="Search dashboard records" value={query} onChange={event=>onQueryChange(event.target.value)} placeholder="Search dashboard records"/></label>
      <nav className="top-actions"><button className="icon-button" aria-label="Toggle theme" onClick={onToggleTheme}>{dark?<Sun/>:<Moon/>}</button><ProfileMenu user={user} onLogout={onSignOut} items={[{label:'Log out',onClick:onSignOut,destructive:true}]}/></nav>
    </header>
    <main className="admin-dashboard">
    <header className="admin-dashboard-header"><div><span className="eyebrow">KOMMUNITY · ADMINISTRATION</span><h1>Admin dashboard</h1><p>Review approvals, handle post reports, and delegate scoped admin work.</p></div><div><button className="outline-button" onClick={() => void load()} disabled={loading}>Refresh</button></div></header>
    {error && <p className="admin-dashboard-error" role="alert">{error}</p>}
    {loading && !summary ? <section className="admin-dashboard-panel"><p>Loading dashboard data…</p></section> : <>
      <section className="admin-insights-grid" aria-label="Earnings and community insights">
        <article className="admin-dashboard-panel admin-insight-card"><div className="admin-panel-heading"><div><h2>Verified ad earnings</h2><p>Accrued from signed, verified payments and campaign dates.</p></div><button className="outline-button" onClick={()=>setEarningsOpen(true)}>Ledger · {paymentLedger.length}</button></div>{insights?.verifiedAdEarnings.length?insights.verifiedAdEarnings.map(item=><div className="admin-insight-money" key={item.currency}><strong>{new Intl.NumberFormat(undefined,{maximumFractionDigits:2}).format(item.earnedAmount)}</strong><span>{item.currency}</span><small>verified paid: {new Intl.NumberFormat(undefined,{maximumFractionDigits:2}).format(item.verifiedPaidAmount)} {item.currency}</small></div>):<p className="admin-empty">No verified payments recorded.</p>}</article>
        <article className="admin-dashboard-panel admin-insight-card"><div className="admin-panel-heading"><div><h2>Leaderboard</h2><p>Top users by persisted points.</p></div></div>{insights?.leaderboard.length?<ol className="admin-insight-list">{insights.leaderboard.slice(0,5).map((item,index)=><li key={item.userId}><span className="admin-insight-rank">{index+1}</span><button type="button" className="profile-name-link" onClick={()=>setProfileTarget({userId:item.userId,name:item.name})}>{item.name}</button><strong>{item.points} pts</strong></li>)}</ol>:<p className="admin-empty">No leaderboard data.</p>}</article>
        <article className="admin-dashboard-panel admin-insight-card"><div className="admin-panel-heading"><div><h2>Trending posts</h2><p>Active posts ranked by points and votes.</p></div></div>{insights?.trendingPosts.length?<ol className="admin-insight-list admin-trending-list">{insights.trendingPosts.slice(0,5).map((item,index)=><li key={item.id}><span className="admin-insight-rank">{index+1}</span><span className="admin-trending-copy"><b>{item.author}</b><small>{item.content}</small></span><strong>{item.points} pts</strong></li>)}</ol>:<p className="admin-empty">No trending posts.</p>}</article>
      </section>
      <section className="admin-dashboard-panel" aria-label="Suggested modules for review"><div className="admin-panel-heading"><div><h2>Suggested modules</h2><p>Approve useful proposals or reject them with a reason. Approved proposals are marked Planned.</p></div><span className="admin-count-pill">{suggestions.filter(item=>item.status==='NEW'||item.status==='UNDER_REVIEW').length} awaiting review</span></div>{suggestions.filter(item=>['NEW','UNDER_REVIEW','PLANNED','DECLINED','DUPLICATE'].includes(item.status)).length===0?<p className="admin-empty">No module suggestions have been submitted.</p>:<div className="admin-review-list">{suggestions.filter(item=>['NEW','UNDER_REVIEW','PLANNED','DECLINED','DUPLICATE'].includes(item.status)).map(item=><article className="admin-review-card" key={item.id}><div className="admin-review-meta"><b>{item.name}</b><span>{item.status.replace('_',' ')}</span><time>{new Date(item.createdAt).toLocaleString()}</time></div><p>{item.description}</p><p className="admin-review-author">{item.supporterCount} supporter(s){item.reviewer?` · Reviewed by ${item.reviewer}`:''}{item.adminNote?` · Note: ${item.adminNote}`:''}</p>{['NEW','UNDER_REVIEW'].includes(item.status)&&<div className="admin-review-actions"><button className="primary-button" disabled={busy} onClick={()=>approveSuggestion(item)}>Approve · mark planned</button><button className="outline-button" disabled={busy} onClick={()=>rejectSuggestion(item)}>Reject</button></div>}</article>)}</div>}</section>
      {suggestionToReject&&<div className="admin-modal-backdrop" onMouseDown={event=>{if(event.target===event.currentTarget&&!busy)setSuggestionToReject(null);}}><section className="admin-stat-modal admin-review-suggestion-modal" role="dialog" aria-modal="true" aria-labelledby="review-suggestion-title"><header><div><span className="eyebrow">MODULE REVIEW</span><h2 id="review-suggestion-title">Reject “{suggestionToReject.name}”</h2></div><button className="post-modal-close" type="button" aria-label="Close rejection dialog" disabled={busy} onClick={()=>setSuggestionToReject(null)}>×</button></header><form className="admin-suggestion-rejection-form" onSubmit={submitSuggestionRejection}><p>Enter a reason for the proposer and the review history.</p><label htmlFor="suggestion-reject-reason">Rejection reason</label><textarea id="suggestion-reject-reason" autoFocus required minLength={3} maxLength={500} value={rejectReason} onChange={event=>setRejectReason(event.target.value)} placeholder="Explain why this module was declined."/><div className="admin-review-actions"><button className="outline-button" type="button" disabled={busy} onClick={()=>setSuggestionToReject(null)}>Cancel</button><button className="primary-button" type="submit" disabled={busy||rejectReason.trim().length<3}>{busy?'Saving…':'Confirm rejection'}</button></div></form></section></div>}
      {profileTarget&&<div className="admin-modal-backdrop" onMouseDown={event=>{if(event.target===event.currentTarget)setProfileTarget(null);}}><section className="admin-stat-modal" role="dialog" aria-modal="true" aria-labelledby="admin-user-profile-title"><header><div><span className="eyebrow">COMMUNITY PROFILE</span><h2 id="admin-user-profile-title">{profileStats?.name||profileTarget.name}</h2></div><button className="post-modal-close" aria-label="Close profile" onClick={()=>setProfileTarget(null)}>×</button></header><div className="admin-stat-modal-content">{profileStats?<><p>{profileStats.role} · {profileStats.points} points</p><div className="admin-profile-counts"><b>{profileStats.followerCount} followers</b><b>{profileStats.followingCount} following</b></div><button className={profileFollow?'outline-button':'primary-button'} disabled={busy} onClick={()=>void toggleProfileFollow()}>{profileFollow?'Following':'Follow'}</button></>:<p className="admin-empty">Loading profile…</p>}</div></section></div>}
      {earningsOpen&&<div className="admin-modal-backdrop" onMouseDown={event=>{if(event.target===event.currentTarget)setEarningsOpen(false);}}><section className="admin-stat-modal" role="dialog" aria-modal="true" aria-labelledby="ad-payment-ledger-title"><header><div><span className="eyebrow">VERIFIED PAYMENTS</span><h2 id="ad-payment-ledger-title">Ad payment ledger</h2></div><button className="post-modal-close" aria-label="Close ad payment ledger" onClick={()=>setEarningsOpen(false)}>×</button></header><div className="admin-stat-modal-content">{paymentLedger.length===0?<p className="admin-empty">No signed, verified ad payment events have been recorded.</p>:<div className="admin-review-list">{paymentLedger.map(entry=><article className="admin-review-card" key={entry.id}><div className="admin-review-meta"><b>{entry.advertTitle||`Advert #${entry.advertId}`}</b><span>{entry.currency} {entry.earnedAmount.toLocaleString()} earned / {entry.paidAmount.toLocaleString()} paid</span></div><p>Campaign: {new Date(entry.campaignStartAt).toLocaleString()} – {new Date(entry.campaignEndAt).toLocaleString()}</p><p className="admin-review-author">Verified {new Date(entry.verifiedAt).toLocaleString()} · Transaction {entry.transactionId}</p></article>)}</div>}</div></section></div>}
      <section className="admin-stat-grid" aria-label="Approval statistics">
        <Stat label="Approved adverts" value={summary?.approvedAdverts ?? 0} tone="approved" onClick={()=>void openStat('approvedAdverts')} />
        <Stat label="Pending adverts" value={summary?.pendingAdverts ?? 0} tone="pending" onClick={()=>void openStat('pendingAdverts')} />
        <Stat label="Rejected adverts" value={summary?.rejectedAdverts ?? 0} tone="rejected" onClick={()=>void openStat('rejectedAdverts')} />
        <Stat label="Approved suggestions" value={summary?.approvedSuggestions ?? 0} tone="approved" onClick={()=>void openStat('approvedSuggestions')} />
        <Stat label="Pending suggestions" value={summary?.pendingSuggestions ?? 0} tone="pending" onClick={()=>void openStat('pendingSuggestions')} />
        <Stat label="Rejected suggestions" value={summary?.rejectedSuggestions ?? 0} tone="rejected" onClick={()=>void openStat('rejectedSuggestions')} />
        <Stat label="Open post reports" value={summary?.openReports ?? 0} tone="reports" onClick={()=>void openStat('openReports')} />
        <Stat label="Posts / users / staff" value={`${summary?.totalPosts ?? 0} / ${summary?.totalUsers ?? 0} / ${summary?.staffUsers ?? 0}`} tone="neutral" />
      </section>
      {activeStat&&<div className="admin-modal-backdrop" onMouseDown={e=>{if(e.target===e.currentTarget)setActiveStat(null);}}><section className="admin-stat-modal" role="dialog" aria-modal="true" aria-labelledby="admin-stat-modal-title"><header><div><span className="eyebrow">ADMIN · RECORDS</span><h2 id="admin-stat-modal-title">{statLabel(activeStat)}</h2></div><button className="post-modal-close" aria-label="Close records" onClick={()=>setActiveStat(null)}>×</button></header><div className="admin-stat-modal-content">{modalLoading?<p className="admin-empty">Loading matching records…</p>:activeStat.endsWith('Adverts')?adverts.length===0?<p className="admin-empty">No matching adverts.</p>:<div className="admin-review-list">{visibleAdverts.map(ad=><article className="admin-review-card" key={ad.id}><div className="admin-review-meta"><b>{ad.title||`Advert #${ad.id}`}</b><span>{ad.owner}</span><time>{new Date(ad.createdAt).toLocaleString()}</time></div><p>{ad.description}</p>{ad.linkUrl&&<a href={ad.linkUrl} target="_blank" rel="noreferrer">{ad.linkUrl}</a>}<p className="admin-review-author">{ad.totalAmountUgx??'Not supplied'} UGX</p>{activeStat==='pendingAdverts'&&<div className="admin-review-actions"><button className="primary-button" disabled={busy} onClick={()=>void reviewAdvert(ad.id,'APPROVED')}>Approve</button><button className="outline-button" disabled={busy} onClick={()=>void reviewAdvert(ad.id,'REJECTED')}>Reject</button></div>}</article>)}</div>:activeStat==='openReports'?visibleReports.length===0?<p className="admin-empty">No open reports match this search.</p>:<div className="admin-review-list">{visibleReports.map(report=><article className="admin-review-card" key={report.id}><div className="admin-review-meta"><b>Post #{report.postId}</b><span>{report.reason}</span><span>Reported {report.reportCount} {report.reportCount===1?'time':'times'}</span><time>{new Date(report.createdAt).toLocaleString()}</time></div><p className="admin-review-author">By {report.author}</p><p>{report.content}</p>{report.details&&<blockquote>{report.details}</blockquote>}<div className="admin-review-actions"><button className="primary-button" disabled={busy} onClick={()=>void reviewReport(report.id,'ACTIONED')}>Action · hide post</button><button className="outline-button" disabled={busy} onClick={()=>void reviewReport(report.id,'DISMISSED')}>Dismiss</button></div></article>)}</div>:visibleSuggestions.length===0?<p className="admin-empty">No matching suggestions.</p>:<div className="admin-review-list">{visibleSuggestions.map(item=><article className="admin-review-card" key={item.id}><div className="admin-review-meta"><b>{item.name}</b><span>{item.status.replace('_',' ')}</span><time>{new Date(item.createdAt).toLocaleString()}</time></div><p>{item.description}</p><p className="admin-review-author">{item.supporterCount} supporter(s)</p>{activeStat==='pendingSuggestions'&&<div className="admin-review-actions">{item.status==='NEW'&&<button className="outline-button" disabled={busy} onClick={()=>void reviewSuggestion(item,'UNDER_REVIEW')}>Start review</button>}{item.status!=='PLANNED'&&<button className="primary-button" disabled={busy} onClick={()=>void reviewSuggestion(item,'PLANNED')}>Approve · mark planned</button>}<button className="outline-button" disabled={busy} onClick={()=>rejectSuggestion(item)}>Reject with reason</button></div>}</article>)}</div>}</div></section></div>}

      <section className="admin-dashboard-panel"><div className="admin-panel-heading"><div><h2>Staff permissions</h2><p>Grant STAFF role and only the selected capabilities. ADMIN accounts cannot be changed here.</p></div></div>
        <div className="admin-permission-layout"><label className="admin-user-picker">Select user<select value={selectedUser ?? ''} onChange={e => e.target.value && selectUser(Number(e.target.value))}><option value="">Choose a user</option>{users.filter(user => user.role !== 'ADMIN').map(user => <option key={user.id} value={user.id}>{user.name} · {user.email} · {user.role}</option>)}</select></label>
          {selectedUser !== null && <div className="admin-permission-editor"><label className="admin-toggle"><input type="checkbox" checked={staffEnabled} onChange={e => setStaffEnabled(e.target.checked)} /> Assign STAFF role</label>{staffEnabled && <div className="admin-permission-options">{permissionOptions.map(([code,label]) => <label key={code}><input type="checkbox" checked={staffPermissions.includes(code)} onChange={e => setStaffPermissions(existing => e.target.checked ? [...new Set([...existing,code])] : existing.filter(value => value !== code))} />{label}</label>)}</div>}<button className="primary-button" disabled={busy} onClick={() => void saveStaffAccess()}>Save staff access</button></div>}
        </div>
        <div className="admin-staff-list">{users.filter(user => user.role === 'STAFF').map(user => <div key={user.id}><b>{user.name}</b><span>{user.permissions.map(permission => permissionOptions.find(([code]) => code === permission)?.[1] || permission).join(', ') || 'No permissions assigned'}</span></div>)}</div>
      </section>
    </>}
    </main>
  </div>;
}

function Stat({ label, value, tone, onClick }: { label: string; value: number | string; tone: string; onClick?:()=>void }) {
  return <button type="button" className={`admin-stat-card admin-stat-${tone}${onClick?' admin-stat-clickable':''}`} onClick={onClick} disabled={!onClick} aria-label={`${label}: ${value}. ${onClick?'Open matching items':''}`}><span>{label}{onClick&&<small> View items</small>}</span><strong>{value}</strong></button>;
}

function statLabel(key:keyof AdminSummary){
  const labels:Record<keyof AdminSummary,string>={approvedAdverts:'Approved adverts',pendingAdverts:'Pending adverts to approve',rejectedAdverts:'Rejected adverts',approvedSuggestions:'Approved suggestions',pendingSuggestions:'Suggestions awaiting review',rejectedSuggestions:'Rejected suggestions',openReports:'Post reports to review',totalPosts:'Total posts',totalUsers:'Total users',staffUsers:'Staff users'};
  return labels[key];
}
