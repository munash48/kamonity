import type { Post } from './store';
import { formatRelativeTime } from './time';

export type LeaderboardEntry = { userId: number; name: string; points: number };
export type DemoUser = { id: number; name: string; points: number; email?:string };
export type FollowStats = {userId:number;followerCount:number;followingCount:number;following:boolean};
export type CommunityGroup={id:number;name:string;description:string|null;ownerId:number;ownerName:string;memberCount:number;topicId?:number|null;topicTitle?:string|null;joined?:boolean;rejected?:boolean;isOwner?:boolean;topic?:GroupTopic|null;replies?:GroupReply[]};
export type GroupTopic={id:number;title:string;body:string;status:string;createdAt:string;editedAt?:string|null;mediaAssetId?:number|null};
export type GroupReply={id:number;topicId:number;parentId:number|null;level:number;authorId:number;authorName:string;body:string;status:string;createdAt:string;editedAt?:string|null;likes:number;rejects:number;myReaction?:string|null;replies?:GroupReply[]};
export type PostComment = { id: number; userId: number; authorName: string; content: string; createdAt: string };
export type PublicProfile = {userId:number;name:string;role:string;points:number;followerCount:number;followingCount:number};
export type InvitationResponse = { invitationId: number; unique: boolean; message: string; whatsappUrl: string | null };
export type NotificationItem = { id: number; postId: number | null; activityType: string; digestCount: number; message: string; deepLink: string | null; createdAt: string; readAt: string | null };
export type NotificationBatch = { items: NotificationItem[]; unreadCount: number };
export type UploadedMedia = { id: number; type: 'PHOTO'|'REEL'; status: 'PROCESSING'|'READY'|'FAILED'; url: string; posterUrl: string|null; width: number|null; height: number|null; durationSeconds: number|null; failureReason: string|null };
export type PostReportResponse = { postId: number; reportCount: number; status: string };
export type SystemSuggestionResponse = { id: number; name: string; description: string; status: string; createdAt: string };
export type AdminSuggestion = { id: number; name: string; nameNormalized: string; description: string; status: string; primarySuggestionId: number | null; adminNote: string | null; reviewer: string | null; createdAt: string; reviewedAt: string | null; updatedAt: string; supporterCount: number };
export type AdminSuggestionPage = { items: AdminSuggestion[]; page: number; size: number; totalItems: number; totalPages: number };
export type AdminSuggestionDetail = { suggestion: AdminSuggestion; suggester: string; audit: Array<{ adminId: number; admin: string; oldStatus: string; newStatus: string; note: string | null; createdAt: string }> };

export type Advert = {
  id: number;
  ownerName: string;
  mediaKey: string | null;
  mediaType: 'IMAGE' | 'VIDEO' | 'GIF' | null;
  line1: string | null;
  line2: string | null;
  line3: string | null;
  linkUrl: string | null;
  status: 'PENDING' | 'APPROVED' | 'REJECTED' | 'EXPIRED';
  transactionId: string | null;
  amount: number;
  currency: string;
  createdAt: string;
  approvedAt: string | null;
  title?: string | null;
  description?: string | null;
  rejectionReason?: string | null;
  rejectedAt?: string | null;
  active?: boolean;
  lastModifiedBy?: number | null;
  lastModifiedDate?: string | null;
  approvalVersion?: number;
  supersedesId?: number | null;
  durationDays?: number | null;
  pricePerDayUgx?: number | null;
  totalAmountUgx?: number | null;
  transactionDetails?: string | null;
  paymentCurrency?: string;
  clickCount?: number;
  expiresAt?: string | null;
  paymentUsage?: {paymentVerified:boolean;totalPaidDays:number;remainingDays:number;totalAmountPaid:number;amountUsed:number;amountNotUsed:number;currency:string};
};

export type AuthUser = { id: number; name: string; email: string; role: string; status: string; profileComplete: boolean; mustChangePassword: boolean; accessToken: string };
export type AdminSummary = { approvedAdverts:number; pendingAdverts:number; rejectedAdverts:number; approvedSuggestions:number; pendingSuggestions:number; rejectedSuggestions:number; openReports:number; totalPosts:number; totalUsers:number; staffUsers:number };
export type AdminReport = { id:number; postId:number; author:string; content:string; postStatus:string; reportCount:number; reason:string; details:string|null; createdAt:string; status:string };
export type AdminAdvert = { id:number; owner:string; title:string|null; description:string|null; linkUrl:string|null; createdAt:string; totalAmountUgx:number|null };
export type AdminUser = { id:number; name:string; email:string; role:string; status:string; permissions:string[] };
export type AdminInsights = { verifiedAdEarnings:Array<{currency:string;earnedAmount:number;verifiedPaidAmount:number}>; leaderboard:Array<{userId:number;name:string;points:number}>; trendingPosts:Array<{id:number;author:string;content:string;points:number;votes:number;reportCount:number;createdAt:string}> };
export type AdPaymentLedgerRow = { id:number;advertId:number;advertTitle:string;currency:string;paidAmount:number;earnedAmount:number;campaignStartAt:string;campaignEndAt:string;verifiedAt:string;transactionId:string };

export type PaymentInitiation = {
  paymentUrl: string;
  transactionId: string;
  amount: number;
  currency: string;
};

type ApiPost = {
  id: number;
  authorName: string;
  authorUserId?:number|null;
  author?: { id: number; name: string };
  content: string;
  points: number;
  votes: number;
  comments: number;
  shares: number;
  reportCount?: number;
  createdAt: string;
  media?: UploadedMedia | null;
};

function mapPost(post: ApiPost): Post {
  const urlMatch = post.content.match(/https?:\/\/[^\s<>"']+/i);
  const mediaLink = urlMatch?.[0].replace(/[),.!?]+$/, '') ?? null;
  const body = mediaLink ? post.content.replace(mediaLink, '').trim() : post.content;
  return { id: post.id, userId:post.author?.id??post.authorUserId??undefined, name: post.author?.name ?? post.authorName, role: 'Community member', time: formatRelativeTime(post.createdAt), body, tags: body.match(/#[\w]+/g) ?? [], votes: post.votes, comments: post.comments, shares: post.shares, points: post.points, reportCount: post.reportCount ?? 0, voted: false, avatar: post.authorName.split(/\s+/).map((part) => part[0]).join('').slice(0, 2).toUpperCase(), tone: 'lavender', media: post.media ?? null, mediaLink };
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`/api/v1${path}`, { ...init, headers: { 'Content-Type': 'application/json', ...init?.headers } });
  if (!response.ok) {
    let message = `API request failed (${response.status})`;
    try { const body = await response.json(); if (body.message) message = body.message; } catch { /* ignore response parsing */ }
    throw new Error(`${response.status} ${message}`);
  }
  return response.json() as Promise<T>;
}

export const communityApi = {
  login(email: string, password: string, keepMeLoggedIn = false): Promise<AuthUser> { return request<AuthUser>('/auth/login', { method: 'POST', body: JSON.stringify({ email, password, keepMeLoggedIn }) }); },
  register(input: { firstName: string; lastName: string; email: string; phone: string; password: string; keepMeLoggedIn?: boolean }): Promise<AuthUser> { return request<AuthUser>('/auth/register', { method: 'POST', body: JSON.stringify({ ...input, keepMeLoggedIn: Boolean(input.keepMeLoggedIn) }) }); },
  getMe(token: string): Promise<AuthUser> { return request<AuthUser>('/auth/me', { headers: { Authorization: `Bearer ${token}` } }); },
  changePassword(token:string,currentPassword:string,newPassword:string):Promise<AuthUser>{return request<AuthUser>('/auth/password',{method:'PUT',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify({currentPassword,newPassword})});},
  logout(token: string): Promise<void> { return request<void>('/auth/logout', { method: 'POST', headers: { Authorization: `Bearer ${token}` } }); },
  completeProfile(token: string, profile: { dateOfBirth: string; gender: string; country: string; districtOrCity: string; occupation: string; bio: string; interestTags: string[] }): Promise<AuthUser> { return request<AuthUser>('/auth/me/profile', { method: 'PUT', headers: { Authorization: `Bearer ${token}` }, body: JSON.stringify(profile) }); },
  async getPosts(): Promise<Post[]> { return (await request<ApiPost[]>('/posts')).map(mapPost); },
  getUsers(): Promise<DemoUser[]> { return request<DemoUser[]>('/users'); },
  getPublicProfile(userId:number):Promise<PublicProfile>{return request<PublicProfile>(`/users/${userId}/public-profile`);},
  getFollowStats(userId:number,token:string):Promise<FollowStats>{return request<FollowStats>(`/users/${userId}/follow-stats`,{headers:{Authorization:`Bearer ${token}`}});},
  followUser(userId:number,token:string):Promise<FollowStats>{return request<FollowStats>(`/users/${userId}/follow`,{method:'POST',headers:{Authorization:`Bearer ${token}`}});},
  unfollowUser(userId:number,token:string):Promise<FollowStats>{return request<FollowStats>(`/users/${userId}/follow`,{method:'DELETE',headers:{Authorization:`Bearer ${token}`}});},
  getUserVotes(userId: number): Promise<number[]> { return request<number[]>(`/users/${userId}/votes`); },
  getGroups(token:string,q=''):Promise<CommunityGroup[]>{return request<CommunityGroup[]>(`/groups?q=${encodeURIComponent(q)}`,{headers:{Authorization:`Bearer ${token}`}});},
  getGroup(id:number,token:string):Promise<CommunityGroup>{return request<CommunityGroup>(`/groups/${id}`,{headers:{Authorization:`Bearer ${token}`}});},
  createGroup(input:{name:string;description?:string},token:string):Promise<CommunityGroup>{return request<CommunityGroup>('/groups',{method:'POST',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify(input)});},
  renameGroup(id:number,input:{name:string;description?:string},token:string):Promise<CommunityGroup>{return request<CommunityGroup>(`/groups/${id}`,{method:'PATCH',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify(input)});},
  deleteGroup(id:number,token:string):Promise<{deleted:boolean}>{return request(`/groups/${id}`,{method:'DELETE',headers:{Authorization:`Bearer ${token}`}});},
  groupAction(id:number,action:'join'|'leave'|'reject',token:string):Promise<CommunityGroup|{left:boolean}|{rejected:boolean}>{return request(`/groups/${id}/${action}`,{method:'POST',headers:{Authorization:`Bearer ${token}`}});},
  getGroupTopicStack(id:number,token:string):Promise<GroupTopic[]>{return request(`/groups/${id}/topics/stack`,{headers:{Authorization:`Bearer ${token}`}});},
  postGroupTopic(id:number,input:{title:string;body:string;mediaAssetId?:number},token:string):Promise<CommunityGroup>{return request(`/groups/${id}/topics`,{method:'POST',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify(input)});},
  updateGroupTopic(id:number,topicId:number,input:{title:string;body:string},token:string):Promise<CommunityGroup>{return request(`/groups/${id}/topics/${topicId}`,{method:'PATCH',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify(input)});},
  deleteGroupTopic(id:number,topicId:number,token:string):Promise<{deleted:boolean;group:CommunityGroup}>{return request(`/groups/${id}/topics/${topicId}`,{method:'DELETE',headers:{Authorization:`Bearer ${token}`}});},
  addGroupReply(id:number,topicId:number,body:string,token:string,parentId?:number):Promise<GroupReply>{return request(`/groups/${id}/topics/${topicId}/replies`,{method:'POST',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify({body,parentId})});},
  updateGroupReply(id:number,body:string,token:string):Promise<GroupReply>{return request(`/group-replies/${id}`,{method:'PATCH',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify({body})});},
  deleteGroupReply(id:number,token:string):Promise<{deleted:boolean}>{return request(`/group-replies/${id}`,{method:'DELETE',headers:{Authorization:`Bearer ${token}`}});},
  reactGroupReply(id:number,value:'LIKE'|'REJECT',token:string):Promise<{id:number;likes:number;rejects:number;score:number}>{return request(`/group-replies/${id}/reaction`,{method:'PUT',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify({value})});},
  removeGroupReaction(id:number,token:string):Promise<{id:number;likes:number;rejects:number;score:number}>{return request(`/group-replies/${id}/reaction`,{method:'DELETE',headers:{Authorization:`Bearer ${token}`}});},
  reportGroupTopic(groupId:number,topicId:number,input:{reasonCode:string;details?:string},token:string):Promise<{reported:boolean}>{return request(`/groups/${groupId}/topics/${topicId}/report`,{method:'POST',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify(input)});},
  reportGroupReply(id:number,input:{reasonCode:string;details?:string},token:string):Promise<{reported:boolean}>{return request(`/group-replies/${id}/report`,{method:'POST',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify(input)});},
  async createPost(content: string, authorId: number, mediaAssetId?: number, token?: string): Promise<Post> {
    return mapPost(await request<ApiPost>('/posts', { method: 'POST', headers: token ? { Authorization: `Bearer ${token}` } : undefined, body: JSON.stringify({ authorId, content, mediaAssetId }) }));
  },
  async vote(id: number, userId: number, token?: string): Promise<Post> { return mapPost(await request<ApiPost>(`/posts/${id}/vote`, { method: 'POST', headers: token ? { Authorization: `Bearer ${token}` } : undefined, body: JSON.stringify({ userId }) })); },
  getComments(postId: number): Promise<PostComment[]> { return request<PostComment[]>(`/posts/${postId}/comments`); },
  createComment(postId: number, userId: number, content: string, token?: string): Promise<PostComment> {
    return request<PostComment>(`/posts/${postId}/comments`, { method: 'POST', headers: token ? { Authorization: `Bearer ${token}` } : undefined, body: JSON.stringify({ userId, content }) });
  },
  sendInvitation(inviterUserId: number, contact: { email?: string; phone?: string }, token?: string): Promise<InvitationResponse> {
    return request<InvitationResponse>('/invitations/send', { method: 'POST', headers: token ? { Authorization: `Bearer ${token}` } : undefined, body: JSON.stringify({ inviterUserId, ...contact }) });
  },
  async sharePost(postId: number, userId: number, token?: string): Promise<void> {
    await request(`/posts/${postId}/share`, { method: 'POST', headers: token ? { Authorization: `Bearer ${token}` } : undefined, body: JSON.stringify({ userId }) });
  },
  reportPost(postId: number, userId: number, reasonCode: string, details = '', token?: string): Promise<PostReportResponse> {
    return request<PostReportResponse>(`/posts/${postId}/report`, { method: 'POST', headers: token ? { Authorization: `Bearer ${token}` } : undefined, body: JSON.stringify({ userId, reasonCode, details }) });
  },

  getNotifications(userId: number): Promise<NotificationBatch> { return request<NotificationBatch>(`/users/${userId}/notifications`); },
  markNotificationsViewed(userId: number, ids: number[]): Promise<NotificationBatch> {
    return request<NotificationBatch>(`/users/${userId}/notifications/mark-viewed`, { method: 'POST', body: JSON.stringify({ ids }) });
  },
  async uploadMedia(userId: number, kind: 'photo' | 'reel', file: File, trimStartSeconds = 0, trimEndSeconds?: number, token?: string): Promise<UploadedMedia> {
    const form = new FormData();
    form.append('file', file);
    const query = new URLSearchParams({ userId: String(userId), kind, trimStartSeconds: String(trimStartSeconds) });
    if (trimEndSeconds !== undefined) query.set('trimEndSeconds', String(trimEndSeconds));
    const response = await fetch(`/api/v1/media/upload?${query}`, { method: 'POST', headers: token ? { Authorization: `Bearer ${token}` } : undefined, body: form });
    if (!response.ok) {
      let message = `Upload failed (${response.status})`;
      try { const body = await response.json(); if (body.message) message = body.message; } catch { /* ignore */ }
      throw new Error(message);
    }
    return response.json() as Promise<UploadedMedia>;
  },
  getMediaFeed(): Promise<UploadedMedia[]> { return request<UploadedMedia[]>('/media/feed'); },
  getMedia(id: number): Promise<UploadedMedia> { return request<UploadedMedia>(`/media/${id}`); },
  recordMediaView(mediaId: number, sessionKey: string): Promise<{ accepted: boolean }> {
    return request(`/media/${mediaId}/view`, { method: 'POST', headers: { 'X-Viewer-Session': sessionKey } });
  },
  getLeaderboard(): Promise<LeaderboardEntry[]> { return request<LeaderboardEntry[]>('/leaderboard'); },
  suggestModule(userId: number, name: string, description: string, token?: string): Promise<SystemSuggestionResponse> {
    return request<SystemSuggestionResponse>('/module-suggestions', { method: 'POST', body: JSON.stringify({ userId, name, description }), headers: token ? { Authorization: `Bearer ${token}` } : undefined });
  },
  getAdminSummary(token:string):Promise<AdminSummary>{return request<AdminSummary>('/admin/dashboard/summary',{headers:{Authorization:`Bearer ${token}`}});},
  getAdminInsights(token:string):Promise<AdminInsights>{return request<AdminInsights>('/admin/dashboard/insights',{headers:{Authorization:`Bearer ${token}`}});},
  getAdminAdPaymentLedger(token:string):Promise<AdPaymentLedgerRow[]>{return request<AdPaymentLedgerRow[]>('/admin/dashboard/ad-payments',{headers:{Authorization:`Bearer ${token}`}});},
  getAdminReports(token:string,status='OPEN'):Promise<AdminReport[]>{return request<AdminReport[]>(`/admin/dashboard/reports?status=${encodeURIComponent(status)}`,{headers:{Authorization:`Bearer ${token}`}});},
  reviewAdminReport(id:number,status:'ACTIONED'|'DISMISSED',token:string):Promise<AdminReport>{return request<AdminReport>(`/admin/dashboard/reports/${id}`,{method:'PATCH',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify({status})});},
  getAdminAdverts(token:string,status='PENDING'):Promise<AdminAdvert[]>{return request<AdminAdvert[]>(`/admin/dashboard/adverts?status=${encodeURIComponent(status)}`,{headers:{Authorization:`Bearer ${token}`}});},
  reviewAdminAdvert(id:number,status:'APPROVED'|'REJECTED',token:string):Promise<AdminAdvert>{return request<AdminAdvert>(`/admin/dashboard/adverts/${id}`,{method:'PATCH',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify({status})});},
  getAdminUsers(token:string):Promise<AdminUser[]>{return request<AdminUser[]>('/admin/dashboard/users',{headers:{Authorization:`Bearer ${token}`}});},
  assignAdminStaff(id:number,assignment:{enabled:boolean;permissions:string[]},token:string):Promise<AdminUser>{return request<AdminUser>(`/admin/dashboard/users/${id}/staff`,{method:'PATCH',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify(assignment)});},
  getAdminModuleSuggestions(params: { token: string; status?: string; q?: string; from?: string; to?: string; page?: number; size?: number }): Promise<AdminSuggestionPage> {
    const query = new URLSearchParams();
    Object.entries(params).forEach(([key, value]) => { if (value !== undefined && key !== 'token') query.set(key, String(value)); });
    return request<AdminSuggestionPage>(`/admin/module-suggestions?${query}`, { headers: { Authorization: `Bearer ${params.token}` } });
  },
  getAdminModuleSuggestion(id: number, token: string): Promise<AdminSuggestionDetail> {
    return request<AdminSuggestionDetail>(`/admin/module-suggestions/${id}`, { headers: { Authorization: `Bearer ${token}` } });
  },
  updateAdminModuleSuggestion(id: number, body: { token: string; adminUserId: number; status: string; adminNote?: string; primarySuggestionId?: number }): Promise<AdminSuggestion> {
    const { token, ...payload } = body;
    return request<AdminSuggestion>(`/admin/module-suggestions/${id}`, { method: 'PATCH', headers: { Authorization: `Bearer ${token}` }, body: JSON.stringify(payload) });
  },
  async batchUpdateAdminModuleSuggestions(ids: number[], body: { token: string; adminUserId: number; status: string; adminNote?: string }): Promise<void> {
    await Promise.all(ids.map(id => communityApi.updateAdminModuleSuggestion(id, body)));
  },

  getActiveAdverts(viewerKey?:string): Promise<Advert[]> { const query=viewerKey?`?viewer=${encodeURIComponent(viewerKey)}`:'';return request<Advert[]>(`/adverts/active${query}`); },
  recordAdvertClick(advertId:number,viewerKey:string):Promise<{recorded:boolean;clicks:number}>{return request<{recorded:boolean;clicks:number}>(`/adverts/${advertId}/click`,{method:'POST',headers:{'X-Viewer-Key':viewerKey}});},
  getAdPricePerDay(): Promise<{ pricePerDayUgx: number }> { return request<{ pricePerDayUgx: number }>('/adverts/pricing'); },
  getMyAdverts(userId: number,token?:string): Promise<Advert[]> { return request<Advert[]>(`/adverts/mine?userId=${userId}`,{headers:token?{Authorization:`Bearer ${token}`}:{}}); },
  async createUserAdvert(userId: number, values: { title: string; description: string; linkUrl: string; image: File; durationDays: number; transactionDetails: string }, token?: string): Promise<Advert> {
    const form = new FormData(); form.append('title', values.title); form.append('description', values.description); form.append('linkUrl', values.linkUrl); form.append('durationDays', String(values.durationDays)); form.append('transactionDetails', values.transactionDetails); form.append('file', values.image);
    const response = await fetch(`/api/v1/adverts/mine?userId=${userId}`, { method: 'POST', headers: token ? { Authorization: `Bearer ${token}` } : undefined, body: form });
    if (!response.ok) { let message = `API request failed (${response.status})`; try { const body = await response.json(); if (body.message) message = body.message; } catch { /* ignore */ } throw new Error(`${response.status} ${message}`); }
    return response.json() as Promise<Advert>;
  },
  async updateUserAdvert(id: number, userId: number, values: { title: string; description: string; linkUrl: string; durationDays: number; transactionDetails: string; image?: File }, token?: string): Promise<Advert> {
    const form = new FormData(); form.append('title', values.title); form.append('description', values.description); form.append('linkUrl', values.linkUrl); form.append('durationDays', String(values.durationDays)); form.append('transactionDetails', values.transactionDetails); if (values.image) form.append('file', values.image);
    const response = await fetch(`/api/v1/adverts/mine/${id}?userId=${userId}`, { method: 'PUT', headers: token ? { Authorization: `Bearer ${token}` } : undefined, body: form });
    if (!response.ok) { let message = `API request failed (${response.status})`; try { const body = await response.json(); if (body.message) message = body.message; } catch { /* ignore */ } throw new Error(`${response.status} ${message}`); }
    return response.json() as Promise<Advert>;
  },
  async deleteUserAdvert(id: number, userId: number, token?: string): Promise<void> {
    const response = await fetch(`/api/v1/adverts/mine/${id}?userId=${userId}`, { method: 'DELETE', headers: token ? { Authorization: `Bearer ${token}` } : undefined });
    if (!response.ok) { let message = `API request failed (${response.status})`; try { const body = await response.json(); if (body.message) message = body.message; } catch { /* ignore */ } throw new Error(`${response.status} ${message}`); }
  },
  async startPayment(userId: number, amount: number): Promise<PaymentInitiation> {
    const query = new URLSearchParams({ userId: String(userId), amount: String(amount) });
    return request<PaymentInitiation>(`/adverts/start-payment?${query}`, { method: 'POST' });
  },
  async verifyPayment(transactionId: string): Promise<boolean> {
    const result = await request<{ verified: boolean }>(`/adverts/verify-payment?${new URLSearchParams({ transactionId })}`, { method: 'POST' });
    return result.verified;
  },
  createAdvert(params: { userId: number; mediaAssetId?: number; line1: string; line2?: string; line3?: string; linkUrl?: string; transactionId: string }): Promise<Advert> {
    const query = new URLSearchParams({
      userId: String(params.userId),
      line1: params.line1,
      line2: params.line2 || '',
      line3: params.line3 || '',
      linkUrl: params.linkUrl || '',
    });
    if (params.mediaAssetId !== undefined) query.set('mediaAssetId', String(params.mediaAssetId));
    return request<Advert>(`/adverts/create?${query}`, {
      method: 'POST',
      headers: { 'X-Transaction-Id': params.transactionId },
    });
  },

  async fetchLinkPreview(url: string): Promise<{ title: string; description: string; image: string } | null> {
    try {
      const response = await fetch('/api/v1/link-preview', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ url }),
      });
      if (!response.ok) return null;
      const data = await response.json();
      return {
        title: data.title || '',
        description: data.description || '',
        image: data.image || '',
      };
    } catch {
      return null;
    }
  },
};
