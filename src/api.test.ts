import { afterEach, describe, expect, it, vi } from 'vitest';
import { communityApi } from './api';

describe('community API client', () => {
  afterEach(() => { vi.restoreAllMocks(); vi.unstubAllGlobals(); });
  it('loads posts and maps the backend model', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: true, json: async () => [{ id: 7, authorName: 'Ada Lovelace', content: 'Hello #KOMMUNITY', points: 3, votes: 2, comments: 1, shares: 0, createdAt: '2025-01-01T00:00:00Z' }] }));
    const posts = await communityApi.getPosts();
    expect(posts[0]).toMatchObject({ id: 7, name: 'Ada Lovelace', body: 'Hello #KOMMUNITY', votes: 2, tags: ['#KOMMUNITY'] });
  });
  it('loads public follower and following lists with avatar URLs', async () => {
    const fetchMock=vi.fn().mockResolvedValue({ok:true,json:async()=>[{id:8,name:'Bea',avatarUrl:'/api/v1/users/8/avatar'}]});vi.stubGlobal('fetch',fetchMock);
    await expect(communityApi.getFollowers(4,'session-token')).resolves.toMatchObject([{id:8,name:'Bea',avatarUrl:'/api/v1/users/8/avatar'}]);
    await communityApi.getFollowing(4,'session-token');
    expect(fetchMock).toHaveBeenNthCalledWith(1,'/api/v1/users/4/followers',expect.objectContaining({headers:expect.objectContaining({Authorization:'Bearer session-token'})}));
    expect(fetchMock).toHaveBeenNthCalledWith(2,'/api/v1/users/4/following',expect.objectContaining({headers:expect.objectContaining({Authorization:'Bearer session-token'})}));
  });
  it('searches mutual friends through the authenticated friends route', async()=>{const fetchMock=vi.fn().mockResolvedValue({ok:true,json:async()=>[{id:7,name:'Ada',avatarUrl:'/api/v1/users/7/avatar'}]});vi.stubGlobal('fetch',fetchMock);await expect(communityApi.getDirectMessageFriends('token','Ada Lovelace')).resolves.toMatchObject([{id:7,name:'Ada'}]);expect(fetchMock).toHaveBeenCalledWith('/api/v1/direct-messages/friends?q=Ada%20Lovelace',expect.objectContaining({headers:expect.objectContaining({Authorization:'Bearer token'})}));});
  it('loads shared group and event conversations and sends persisted conversation messages',async()=>{const fetchMock=vi.fn().mockResolvedValue({ok:true,json:async()=>({id:4,scope:'GROUP',conversationId:2,senderId:7,senderName:'Ada',body:'Hello',sentAt:'2026-01-01T00:00:00Z'})});vi.stubGlobal('fetch',fetchMock);await communityApi.getGroupConversations('token','makers');await communityApi.getEventConversations('token','music');await communityApi.getSharedConversation('GROUP',2,'token');await communityApi.sendSharedConversationMessage('EVENT',9,'Hi there','token');expect(fetchMock).toHaveBeenNthCalledWith(1,'/api/v1/conversations/groups?q=makers',expect.any(Object));expect(fetchMock).toHaveBeenNthCalledWith(2,'/api/v1/conversations/events?q=music',expect.any(Object));expect(fetchMock).toHaveBeenNthCalledWith(3,'/api/v1/conversations/group/2',expect.any(Object));expect(fetchMock).toHaveBeenNthCalledWith(4,'/api/v1/conversations/event/9',expect.objectContaining({method:'POST',body:JSON.stringify({body:'Hi there'})}));});
  it('loads media pages publicly and sends kind and cursor query parameters', async () => {
    const fetchMock=vi.fn().mockResolvedValue({ok:true,json:async()=>({items:[{id:8,type:'PHOTO',status:'READY'}],nextCursor:8,hasMore:true})});
    vi.stubGlobal('fetch',fetchMock);
    const page=await communityApi.getMediaPage('PICTURE',4,10);
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/media?kind=PICTURE&size=10&cursor=4',expect.objectContaining({headers:{}}));
    expect(page.items[0]).toMatchObject({id:8,status:'READY'});
  });
  it('likes, shares, and comments on media with bearer authentication', async () => {
    const fetchMock=vi.fn().mockResolvedValue({ok:true,json:async()=>({id:8,likeCount:1})});
    vi.stubGlobal('fetch',fetchMock);
    await communityApi.likeMedia(8,'session-token');
    await communityApi.shareMedia(8,'session-token');
    expect(fetchMock).toHaveBeenNthCalledWith(1,'/api/v1/media/8/like',expect.objectContaining({method:'PUT',headers:expect.objectContaining({Authorization:'Bearer session-token'})}));
    expect(fetchMock).toHaveBeenNthCalledWith(2,'/api/v1/media/8/share',expect.objectContaining({method:'POST',headers:expect.objectContaining({Authorization:'Bearer session-token'})}));
  });
  it('adds a direct audio link to the authenticated podcast library', async () => {
    const audio={id:91,type:'AUDIO',status:'READY',title:'Community conversations',url:'https://cdn.example.org/episode.mp3',externalUrl:'https://cdn.example.org/episode.mp3'};
    const fetchMock=vi.fn().mockResolvedValue({ok:true,json:async()=>audio});vi.stubGlobal('fetch',fetchMock);
    await expect(communityApi.addPodcastAudioLink('Community conversations','https://cdn.example.org/episode.mp3','session-token')).resolves.toMatchObject(audio);
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/media/audio-link',expect.objectContaining({method:'POST',headers:expect.objectContaining({Authorization:'Bearer session-token'}),body:JSON.stringify({title:'Community conversations',url:'https://cdn.example.org/episode.mp3'})}));
  });
  it('uploads profile photos as authenticated multipart content and returns the stored URL', async () => {
    const fetchMock=vi.fn().mockResolvedValue({ok:true,json:async()=>({avatarUrl:'/api/v1/users/9/avatar'})});vi.stubGlobal('fetch',fetchMock);
    const file=new File(['jpeg-data'],'avatar.jpg',{type:'image/jpeg'});const url=await communityApi.uploadAvatar(file,'session-token');
    expect(url).toBe('/api/v1/users/9/avatar');expect(fetchMock).toHaveBeenCalledWith('/api/v1/users/me/avatar',expect.objectContaining({method:'POST',headers:{Authorization:'Bearer session-token'},body:expect.any(FormData)}));
  });
  it('submits a monthly account verification request with payment details',async()=>{const result={id:12,userId:4,amountUgx:10000,status:'PENDING',paymentMethod:'MOBILE_MONEY',subscriptionTerm:'MONTHLY',transactionId:'MM123'};const fetchMock=vi.fn().mockResolvedValue({ok:true,json:async()=>result});vi.stubGlobal('fetch',fetchMock);await expect(communityApi.requestVerification('MOBILE_MONEY','MONTHLY','MM123','token')).resolves.toMatchObject(result);expect(fetchMock).toHaveBeenCalledWith('/api/v1/users/me/verification',expect.objectContaining({method:'POST',headers:expect.objectContaining({Authorization:'Bearer token'}),body:JSON.stringify({paymentMethod:'MOBILE_MONEY',subscriptionTerm:'MONTHLY',transactionId:'MM123'})}));});
  it('loads event listings with bearer authentication and event filters', async () => {
    const fetchMock=vi.fn().mockResolvedValue({ok:true,json:async()=>[{id:13,title:'Community dinner',status:'UPCOMING',goingCount:4,maybeCount:2}]});
    vi.stubGlobal('fetch',fetchMock);
    const events=await communityApi.getEvents('session-token','dinner',{week:true,hidden:false});
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/events?q=dinner&week=true&hidden=false',expect.objectContaining({headers:expect.objectContaining({Authorization:'Bearer session-token'})}));
    expect(events[0]).toMatchObject({id:13,title:'Community dinner',goingCount:4});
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
  it('uploads audio using the authenticated audio media route', async () => {
    const audio=new File(['audio-content'],'voice-note.mp3',{type:'audio/mpeg'});
    const fetchMock=vi.fn().mockResolvedValue({ok:true,json:async()=>({id:42,type:'AUDIO',status:'READY',url:'/api/v1/media/files/voice.mp3',posterUrl:null,width:null,height:null,durationSeconds:null,failureReason:null})});
    vi.stubGlobal('fetch',fetchMock);
    const result=await communityApi.uploadMedia(9,'audio',audio,0,undefined,'session-token');
    expect(fetchMock).toHaveBeenCalledWith(expect.stringContaining('/api/v1/media/upload?'),expect.objectContaining({method:'POST',headers:{Authorization:'Bearer session-token'}}));
    expect(result).toMatchObject({id:42,type:'AUDIO',status:'READY'});
    const [,options]=fetchMock.mock.calls[0];
    expect((options.body as FormData).get('file')).toBe(audio);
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
