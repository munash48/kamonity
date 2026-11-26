import { afterEach, describe, expect, it, vi } from 'vitest';
import { communityApi } from './api';

describe('community API client', () => {
  afterEach(() => { vi.restoreAllMocks(); vi.unstubAllGlobals(); });
  it('loads posts and maps the backend model', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: true, json: async () => [{ id: 7, authorName: 'Ada Lovelace', content: 'Hello #KOMMUNITY', points: 3, votes: 2, comments: 1, shares: 0, createdAt: '2025-01-01T00:00:00Z' }] }));
    const posts = await communityApi.getPosts();
    expect(posts[0]).toMatchObject({ id: 7, name: 'Ada Lovelace', body: 'Hello #KOMMUNITY', votes: 2, tags: ['#KOMMUNITY'] });
  });
  it('lists groups with bearer authentication and URL-encoded search', async () => {
    const fetchMock=vi.fn().mockResolvedValue({ok:true,json:async()=>[{id:4,name:'Kampala Makers',ownerId:2,ownerName:'Ada',memberCount:3,joined:true}]});
    vi.stubGlobal('fetch',fetchMock);
    const groups=await communityApi.getGroups('session-token','Kampala & makers');
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/groups?q=Kampala%20%26%20makers',expect.objectContaining({headers:expect.objectContaining({Authorization:'Bearer session-token'})}));
    expect(groups[0]).toMatchObject({id:4,name:'Kampala Makers',joined:true});
  });
  it('creates groups and submits replies through authenticated group endpoints', async () => {
    const fetchMock=vi.fn().mockResolvedValue({ok:true,json:async()=>({id:9,name:'Makers',ownerId:2,memberCount:1})});
    vi.stubGlobal('fetch',fetchMock);
    await communityApi.createGroup({name:'Makers',description:'Build locally'},'session-token');
    await communityApi.addGroupReply(9,12,'An answer','session-token');
    expect(fetchMock).toHaveBeenNthCalledWith(1,'/api/v1/groups',expect.objectContaining({method:'POST',headers:expect.objectContaining({Authorization:'Bearer session-token'}),body:JSON.stringify({name:'Makers',description:'Build locally'})}));
    expect(fetchMock).toHaveBeenNthCalledWith(2,'/api/v1/groups/9/topics/12/replies',expect.objectContaining({method:'POST',headers:expect.objectContaining({Authorization:'Bearer session-token'}),body:JSON.stringify({body:'An answer',parentId:undefined})}));
  });
  it('loads public user profiles without exposing email', async () => {
    const fetchMock = vi.fn().mockResolvedValue({ ok: true, json: async () => ({ userId: 8, name: 'Amina', role: 'USER', points: 9, followerCount: 3, followingCount: 2 }) });
    vi.stubGlobal('fetch', fetchMock);
    const profile = await communityApi.getPublicProfile(8);
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/users/8/public-profile', expect.any(Object));
    expect(profile).toMatchObject({ name: 'Amina', followerCount: 3, followingCount: 2 });
  });
  it('follows a user through the authenticated idempotent route', async () => {
    const fetchMock = vi.fn().mockResolvedValue({ ok: true, json: async () => ({ userId: 8, followerCount: 5, followingCount: 2, following: true }) });
    vi.stubGlobal('fetch', fetchMock);
    const result = await communityApi.followUser(8, 'session-token');
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/users/8/follow', expect.objectContaining({ method: 'POST', headers: expect.objectContaining({ Authorization: 'Bearer session-token' }) }));
    expect(result).toMatchObject({ userId: 8, followerCount: 5, following: true });
  });
  it('loads my adverts using the session bearer token', async () => {
    const fetchMock=vi.fn().mockResolvedValue({ok:true,json:async()=>[]});
    vi.stubGlobal('fetch',fetchMock);
    await communityApi.getMyAdverts(3,'session-token');
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/adverts/mine?userId=3',expect.objectContaining({headers:expect.objectContaining({Authorization:'Bearer session-token'})}));
  });
  it('loads comments for selected post', async () => {
    const fetchMock = vi.fn().mockResolvedValue({ ok: true, json: async () => [{ id: 2, userId: 4, authorName: 'Amina', content: 'Thanks!', createdAt: '2026-01-01T00:00:00Z' }] });
    vi.stubGlobal('fetch', fetchMock);
    const comments = await communityApi.getComments(91);
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/posts/91/comments', expect.any(Object));
    expect(comments[0]).toMatchObject({ authorName: 'Amina', content: 'Thanks!' });
  });
  it('posts module suggestions to the module suggestions endpoint', async () => {
    const fetchMock = vi.fn().mockResolvedValue({ ok: true, json: async () => ({ id: 17, name: 'Health Clinics', description: 'A shared place for community health services and information.', status: 'NEW', createdAt: '2026-11-19T00:00:00Z' }) });
    vi.stubGlobal('fetch', fetchMock);
    const result = await communityApi.suggestModule(3, 'Health Clinics', 'A shared place for community health services and information.', 'test-token');
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/module-suggestions', expect.objectContaining({ method: 'POST', headers: expect.objectContaining({ Authorization: 'Bearer test-token' }), body: JSON.stringify({ userId: 3, name: 'Health Clinics', description: 'A shared place for community health services and information.' }) }));
    expect(result).toMatchObject({ status: 'NEW', name: 'Health Clinics' });
  });
  it('submits a new module suggestion with the logged-in user token', async () => {
    const fetchMock=vi.fn().mockResolvedValue({ok:true,json:async()=>({id:44,name:'Community Health',description:'A useful local health directory for nearby residents.',status:'NEW',createdAt:'2026-01-01T00:00:00Z'})});
    vi.stubGlobal('fetch',fetchMock);
    const result=await communityApi.suggestModule(3,'Community Health','A useful local health directory for nearby residents.','session-token');
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/module-suggestions',expect.objectContaining({method:'POST',headers:expect.objectContaining({Authorization:'Bearer session-token'}),body:JSON.stringify({userId:3,name:'Community Health',description:'A useful local health directory for nearby residents.'})}));
    expect(result.status).toBe('NEW');
  });
  it('sends rejection reason in admin suggestion review payload', async () => {
    const fetchMock = vi.fn().mockResolvedValue({ok:true,json:async()=>({id:6,status:'DECLINED'})});
    vi.stubGlobal('fetch',fetchMock);
    await communityApi.updateAdminModuleSuggestion(6,{token:'admin-token',adminUserId:11,status:'DECLINED',adminNote:'Not in current scope'});
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/admin/module-suggestions/6',expect.objectContaining({method:'PATCH',body:JSON.stringify({adminUserId:11,status:'DECLINED',adminNote:'Not in current scope'})}));
  });
  it('sends admin suggestion approval and rejection statuses', async () => {
    const fetchMock = vi.fn().mockResolvedValue({ ok: true, json: async () => ({ id: 6, status: 'PLANNED' }) });
    vi.stubGlobal('fetch', fetchMock);
    await communityApi.updateAdminModuleSuggestion(6,{token:'admin-token',adminUserId:11,status:'PLANNED'});
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/admin/module-suggestions/6',expect.objectContaining({method:'PATCH',body:JSON.stringify({adminUserId:11,status:'PLANNED'})}));
    fetchMock.mockResolvedValue({ok:true,json:async()=>({id:6,status:'DECLINED'})});
    await communityApi.updateAdminModuleSuggestion(6,{token:'admin-token',adminUserId:11,status:'DECLINED',adminNote:'Outside current scope'});
    expect(fetchMock).toHaveBeenLastCalledWith('/api/v1/admin/module-suggestions/6',expect.objectContaining({method:'PATCH',body:JSON.stringify({adminUserId:11,status:'DECLINED',adminNote:'Outside current scope'})}));
  });
  it('loads persisted admin earnings, leaderboard, and trending insights', async () => {
    const fetchMock = vi.fn().mockResolvedValue({ ok: true, json: async () => ({ verifiedAdEarnings: [{ currency: 'USD', earnedAmount: 50, verifiedPaidAmount: 100 } ], leaderboard: [{ userId: 1, name: 'Ada', points: 50 }], trendingPosts: [{ id: 2, author: 'Ada', content: 'Trending', points: 7, votes: 6, reportCount: 0, createdAt: '2026-01-01T00:00:00Z' }] }) });
    vi.stubGlobal('fetch', fetchMock);
    const result = await communityApi.getAdminInsights('admin-token');
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/admin/dashboard/insights', expect.objectContaining({ headers: expect.objectContaining({ Authorization: 'Bearer admin-token' }) }));
    expect(result.verifiedAdEarnings[0]).toMatchObject({ currency: 'USD', earnedAmount: 50, verifiedPaidAmount: 100 });
    expect(result.leaderboard[0].name).toBe('Ada');
    expect(result.trendingPosts[0].id).toBe(2);
  });
  it('preserves persisted post report counts for the review modal', async () => {
    const fetchMock = vi.fn().mockResolvedValue({ ok: true, json: async () => [{ id: 8, postId: 22, author: 'Ada', content: 'Reported post', postStatus: 'ACTIVE', reportCount: 4, reason: 'SPAM', details: null, createdAt: '2026-01-01T00:00:00Z', status: 'OPEN' }] });
    vi.stubGlobal('fetch', fetchMock);
    const reports = await communityApi.getAdminReports('admin-token');
    expect(reports[0]).toMatchObject({ postId: 22, reportCount: 4, reason: 'SPAM' });
  });
  it('requests randomized ads with viewer identity and records clicks', async () => {
    const fetchMock = vi.fn().mockResolvedValue({ ok: true, json: async () => ({ recorded: true, clicks: 3 }) });
    vi.stubGlobal('fetch', fetchMock);
    await communityApi.getActiveAdverts('browser-viewer-key');
    await communityApi.recordAdvertClick(12, 'browser-viewer-key');
    expect(fetchMock).toHaveBeenNthCalledWith(1, '/api/v1/adverts/active?viewer=browser-viewer-key', expect.any(Object));
    expect(fetchMock).toHaveBeenNthCalledWith(2, '/api/v1/adverts/12/click', expect.objectContaining({ method: 'POST', headers: expect.objectContaining({ 'X-Viewer-Key': 'browser-viewer-key' }) }));
  });
  it('loads the persisted verified payment ledger', async () => {
    const fetchMock = vi.fn().mockResolvedValue({ ok: true, json: async () => [{ id: 1, advertId: 9, advertTitle: 'Campaign', currency: 'UGX', paidAmount: 14000, earnedAmount: 7000, campaignStartAt: '2026-01-01T00:00:00Z', campaignEndAt: '2026-01-15T00:00:00Z', verifiedAt: '2026-01-01T00:00:00Z', transactionId: 'provider-txn-1' }] });
    vi.stubGlobal('fetch', fetchMock);
    const rows = await communityApi.getAdminAdPaymentLedger('admin-token');
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/admin/dashboard/ad-payments', expect.objectContaining({ headers: expect.objectContaining({ Authorization: 'Bearer admin-token' }) }));
    expect(rows[0]).toMatchObject({ paidAmount: 14000, earnedAmount: 7000, currency: 'UGX' });
  });
  it('loads dashboard statistics with admin authorization', async () => {
    const fetchMock = vi.fn().mockResolvedValue({ ok: true, json: async () => ({ approvedAdverts: 3, pendingAdverts: 2, rejectedAdverts: 1, approvedSuggestions: 4, pendingSuggestions: 5, rejectedSuggestions: 2, openReports: 7, totalPosts: 20, totalUsers: 10, staffUsers: 1 }) });
    vi.stubGlobal('fetch', fetchMock);
    const result = await communityApi.getAdminSummary('admin-token');
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/admin/dashboard/summary', expect.objectContaining({ headers: expect.objectContaining({ Authorization: 'Bearer admin-token' }) }));
    expect(result.openReports).toBe(7);
  });
  it('loads the selected advert status for dashboard statistic modals', async () => {
    const fetchMock = vi.fn().mockResolvedValue({ ok: true, json: async () => [] });
    vi.stubGlobal('fetch', fetchMock);
    await communityApi.getAdminAdverts('admin-token', 'APPROVED');
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/admin/dashboard/adverts?status=APPROVED', expect.objectContaining({ headers: expect.objectContaining({ Authorization: 'Bearer admin-token' }) }));
  });
  it('assigns scoped staff permissions using an authorized admin request', async () => {
    const fetchMock = vi.fn().mockResolvedValue({ ok: true, json: async () => ({ id: 4, name: 'Staff Member', email: 'staff@example.test', role: 'STAFF', status: 'ACTIVE', permissions: ['REVIEW_REPORTS'] }) });
    vi.stubGlobal('fetch', fetchMock);
    await communityApi.assignAdminStaff(4, { enabled: true, permissions: ['REVIEW_REPORTS'] }, 'admin-token');
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/admin/dashboard/users/4/staff', expect.objectContaining({ method: 'PATCH', headers: expect.objectContaining({ Authorization: 'Bearer admin-token' }), body: JSON.stringify({ enabled: true, permissions: ['REVIEW_REPORTS'] }) }));
  });
  it('sends a single email invitation for the selected demo user', async () => {
    const fetchMock = vi.fn().mockResolvedValue({ ok: true, json: async () => ({ invitationId: 9, unique: true, message: 'sent', whatsappUrl: null }) });
    vi.stubGlobal('fetch', fetchMock);
    await communityApi.sendInvitation(3, { email: 'person@example.com' });
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/invitations/send', expect.objectContaining({ method: 'POST', body: JSON.stringify({ inviterUserId: 3, email: 'person@example.com' }) }));
  });
});
