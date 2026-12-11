import type { Post } from './store';
import { formatRelativeTime } from './time';

export type LeaderboardEntry = { userId: number; name: string; points: number; avatarUrl?:string|null };
export type DemoUser = { id: number; name: string; points: number; email?:string; avatarUrl?:string|null };
export type FollowStats = {userId:number;followerCount:number;followingCount:number;following:boolean;avatarUrl?:string|null};
export type FollowMember={id:number;name:string;avatarUrl:string|null};
export type GroupMember={id:number;name:string;avatarUrl:string|null;role:'OWNER'|'MEMBER';joinedAt:string};
export type EventAttendee={id:number;name:string;avatarUrl:string|null;response:'GOING';updatedAt:string};
export type DirectMessage={id:number;senderId:number;recipientId:number;senderName:string;senderAvatarUrl:string|null;recipientName:string;recipientAvatarUrl:string|null;body:string;sentAt:string;readAt:string|null};
export type SharedConversation={type:'GROUP'|'EVENT';id:number;title:string;participantCount:number;lastMessage:string|null;lastMessageAt:string|null};
export type ConversationMessage={id:number;scope:'GROUP'|'EVENT';conversationId:number;senderId:number;senderName:string;senderAvatarUrl?:string|null;body:string;sentAt:string};
export type DirectMessageSettings={userId:number;muteWalletReminders:boolean;muteDirectMessageNotifications:boolean;updatedAt:string};
export type CommunityGroup={id:number;name:string;description:string|null;ownerId:number;ownerName:string;ownerAvatarUrl?:string|null;createdAt?:string;memberCount:number;topicId?:number|null;topicTitle?:string|null;joined?:boolean;rejected?:boolean;isOwner?:boolean;topic?:GroupTopic|null;replies?:GroupReply[]};
export type GroupTopic={id:number;groupId?:number;authorId?:number;title:string;body:string;status:string;createdAt:string;editedAt?:string|null;mediaAssetId?:number|null};
export type GroupReply={id:number;topicId:number;parentId:number|null;level:number;authorId:number;authorName:string;authorAvatarUrl?:string|null;body:string;status:string;createdAt:string;editedAt?:string|null;likes:number;rejects:number;myReaction?:string|null;replies?:GroupReply[]};
export type CommunityEvent={id:number;ownerId:number;ownerName:string;ownerAvatarUrl?:string|null;title:string;description:string;location:string;startsAt:string;endsAt:string|null;status:'UPCOMING'|'PAST'|'HIDDEN'|'DEACTIVATED'|'DELETED';goingCount:number;maybeCount:number;attendedCount:number;commentCount:number;shareCount:number;reportCount:number;myResponse:string|null;pointsFrozen:boolean;media:Array<{id:number;type:'PHOTO'|'REEL';url:string;posterUrl:string|null;status:string;contentType:string}>;tags:string[];comments?:EventComment[]};
export type EventComment={id:number;eventId:number;authorId:number;authorName:string;authorAvatarUrl?:string|null;body:string;phase:'RECOMMENDATION'|'OBSERVATION';status:string;createdAt:string};
export type PostComment = { id: number; userId: number; authorName: string; authorAvatarUrl?:string|null; content: string; createdAt: string };
export type PublicProfile = {userId:number;name:string;role:string;points:number;followerCount:number;followingCount:number;avatarUrl?:string|null;verified?:boolean};
export type VerificationStatus={id:number|null;userId:number;userName:string|null;email:string|null;amountUgx:number;status:'NONE'|'PENDING'|'APPROVED'|'REJECTED'|'EXPIRED';paymentMethod:'MOBILE_MONEY'|'BANK_TRANSFER'|null;subscriptionTerm:'MONTHLY'|'ANNUAL'|null;transactionId:string|null;requestedAt:string|null;reviewedAt:string|null;expiresAt:string|null;adminNote:string|null};
export type InvitationResponse = { invitationId: number; unique: boolean; message: string; whatsappUrl: string | null };
export type NotificationItem = { id: number; postId: number | null; activityType: string; digestCount: number; message: string; deepLink: string | null; createdAt: string; readAt: string | null };
export type NotificationBatch = { items: NotificationItem[]; unreadCount: number };
export type UploadedMedia = { id: number; type: 'PHOTO'|'REEL'|'AUDIO'; status: 'PROCESSING'|'READY'|'FAILED'|'HIDDEN'|'DEACTIVATED'|'DELETED'; url: string; title?:string; externalUrl?:string|null; posterUrl: string|null; width: number|null; height: number|null; durationSeconds: number|null; failureReason: string|null; ownerId?:number; ownerName?:string; ownerAvatarUrl?:string|null; createdAt?:string; sizeBytes?:number; bitrateKbps?:number|null; likeCount?:number; reportCount?:number; shareCount?:number; commentCount?:number; liked?:boolean; shared?:boolean; pointsFrozen?:boolean; waveformUrl?:string|null };
export type MediaComment={id:number;itemId:number;authorId:number;authorName:string;authorAvatarUrl?:string|null;body:string;status:string;reportCount:number;createdAt:string};
export type MediaPage={items:UploadedMedia[];nextCursor:number;hasMore:boolean};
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

export type AuthUser = { id: number; name: string; email: string; role: string; status: string; profileComplete: boolean; mustChangePassword: boolean; avatarUrl?:string|null; accessToken: string };
export type AdminSummary = { approvedAdverts:number; pendingAdverts:number; rejectedAdverts:number; approvedSuggestions:number; pendingSuggestions:number; rejectedSuggestions:number; openReports:number; totalPosts:number; totalUsers:number; staffUsers:number; pendingVerifications:number; approvedVerifications:number };
export type AdminReport = { id:number; postId:number; author:string; content:string; postStatus:string; reportCount:number; reason:string; details:string|null; createdAt:string; status:string };
export type AdminAdvert = { id:number; owner:string; title:string|null; description:string|null; linkUrl:string|null; createdAt:string; totalAmountUgx:number|null };
export type AdminUser = { id:number; name:string; email:string; role:string; status:string; permissions:string[] };
export type AdminInsights = { verifiedAdEarnings:Array<{currency:string;earnedAmount:number;verifiedPaidAmount:number}>; leaderboard:Array<{userId:number;name:string;points:number}>; trendingPosts:Array<{id:number;author:string;content:string;points:number;votes:number;reportCount:number;createdAt:string}> };
export type AdPaymentLedgerRow = { id:number;advertId:number;advertTitle:string;currency:string;paidAmount:number;earnedAmount:number;campaignStartAt:string;campaignEndAt:string;verifiedAt:string;transactionId:string };
export type IncomeReport = {startDate:string;endDate:string;totals:Array<{currency:string;campaignEarnings:number;verificationEarnings:number;totalEarnings:number}>};
export type SpaceListing={id:number;ownerUserId:number;title:string;location:string;description:string;spaceType:string;bedrooms:number;monthlyRentUgx:number;status:'AVAILABLE'|'RENTED'|'REMOVED';createdAt:string;updatedAt:string};

export type TenancyApplicationSummary = {
  id: number;
  applicantId: number;
  applicantName: string;
  roomId: number;
  roomName: string;
  landlord: string;
  startDate: string;
  occupants: number;
  note: string | null;
  status: 'PENDING' | 'APPROVED' | 'DECLINED';
  createdAt: string;
};

export type TenancySummary = {
  id: number;
  roomId: number;
  tenantId: number;
  tenantName: string;
  startDate: string;
  endDate: string | null;
  monthlyRent: number;
  securityDeposit: number;
  status: 'ACTIVE' | 'ENDED' | 'TERMINATED';
  createdAt: string;
};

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
  authorAvatarUrl?:string|null;
  author?: { id: number; name: string; avatarUrl?:string|null };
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
  return { id: post.id, userId:post.author?.id??post.authorUserId??undefined, avatarUrl:post.author?.avatarUrl??post.authorAvatarUrl??null, name: post.author?.name ?? post.authorName, role: 'Community member', time: formatRelativeTime(post.createdAt), body, tags: body.match(/#[\w]+/g) ?? [], votes: post.votes, comments: post.comments, shares: post.shares, points: post.points, reportCount: post.reportCount ?? 0, voted: false, avatar: post.authorName.split(/\s+/).map((part) => part[0]).join('').slice(0, 2).toUpperCase(), tone: 'lavender', media: post.media ?? null, mediaLink };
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
  async uploadAvatar(file:File,token:string):Promise<string>{const form=new FormData();form.append('file',file);const response=await fetch('/api/v1/users/me/avatar',{method:'POST',headers:{Authorization:`Bearer ${token}`},body:form});if(!response.ok){let message=`Avatar upload failed (${response.status})`;try{const body=await response.json();if(body.message)message=body.message;}catch{/* ignored */}throw new Error(message);}const result=await response.json() as {avatarUrl:string};return result.avatarUrl;},
  changePassword(token:string,currentPassword:string,newPassword:string):Promise<AuthUser>{return request<AuthUser>('/auth/password',{method:'PUT',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify({currentPassword,newPassword})});},
  logout(token: string): Promise<void> { return request<void>('/auth/logout', { method: 'POST', headers: { Authorization: `Bearer ${token}` } }); },
  completeProfile(token: string, profile: { dateOfBirth: string; gender: string; country: string; districtOrCity: string; occupation: string; bio: string; interestTags: string[] }): Promise<AuthUser> { return request<AuthUser>('/auth/me/profile', { method: 'PUT', headers: { Authorization: `Bearer ${token}` }, body: JSON.stringify(profile) }); },
  async getPosts(): Promise<Post[]> { return (await request<ApiPost[]>('/posts')).map(mapPost); },
  getUsers(): Promise<DemoUser[]> { return request<DemoUser[]>('/users'); },
  getUsersWithAvatars():Promise<Array<{id:number;name:string;points:number;avatarUrl:string|null}>>{return request('/users');},
  getPublicProfile(userId:number):Promise<PublicProfile>{return request<PublicProfile>(`/users/${userId}/public-profile`);},
  getFollowStats(userId:number,token:string):Promise<FollowStats>{return request<FollowStats>(`/users/${userId}/follow-stats`,{headers:{Authorization:`Bearer ${token}`}});},
  getMyVerification(token:string):Promise<VerificationStatus>{return request('/users/me/verification',{headers:{Authorization:`Bearer ${token}`}});},
  requestVerification(paymentMethod:'MOBILE_MONEY'|'BANK_TRANSFER',subscriptionTerm:'MONTHLY'|'ANNUAL',transactionId:string|undefined,token:string):Promise<VerificationStatus>{return request('/users/me/verification',{method:'POST',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify({paymentMethod,subscriptionTerm,transactionId})});},
  getPendingVerifications(token:string):Promise<VerificationStatus[]>{return request('/admin/dashboard/verifications',{headers:{Authorization:`Bearer ${token}`}});},
  reviewVerification(id:number,status:'APPROVED'|'REJECTED',note:string|undefined,token:string):Promise<VerificationStatus>{return request(`/admin/dashboard/verifications/${id}`,{method:'PATCH',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify({status,note})});},
  followUser(userId:number,token:string):Promise<FollowStats>{return request<FollowStats>(`/users/${userId}/follow`,{method:'POST',headers:{Authorization:`Bearer ${token}`}});},
  unfollowUser(userId:number,token:string):Promise<FollowStats>{return request<FollowStats>(`/users/${userId}/follow`,{method:'DELETE',headers:{Authorization:`Bearer ${token}`}});},
  getUserVotes(userId: number): Promise<number[]> { return request<number[]>(`/users/${userId}/votes`); },
  getFollowers(userId:number,token:string):Promise<FollowMember[]>{return request(`/users/${userId}/followers`,{headers:{Authorization:`Bearer ${token}`}});},
  getFollowing(userId:number,token:string):Promise<FollowMember[]>{return request(`/users/${userId}/following`,{headers:{Authorization:`Bearer ${token}`}});},
  getDirectMessageFriends(token:string,q=''):Promise<FollowMember[]>{return request(`/direct-messages/friends?q=${encodeURIComponent(q)}`,{headers:{Authorization:`Bearer ${token}`}});},
  getGroupConversations(token:string,q=''):Promise<SharedConversation[]>{return request(`/conversations/groups?q=${encodeURIComponent(q)}`,{headers:{Authorization:`Bearer ${token}`}});},
  getEventConversations(token:string,q=''):Promise<SharedConversation[]>{return request(`/conversations/events?q=${encodeURIComponent(q)}`,{headers:{Authorization:`Bearer ${token}`}});},
  getSharedConversation(type:'GROUP'|'EVENT',id:number,token:string):Promise<ConversationMessage[]>{return request(`/conversations/${type.toLowerCase()}/${id}`,{headers:{Authorization:`Bearer ${token}`}});},
  sendSharedConversationMessage(type:'GROUP'|'EVENT',id:number,body:string,token:string):Promise<ConversationMessage>{return request(`/conversations/${type.toLowerCase()}/${id}`,{method:'POST',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify({body})});},
  getDirectMessages(peerId:number,token:string):Promise<DirectMessage[]>{return request(`/direct-messages/${peerId}`,{headers:{Authorization:`Bearer ${token}`}});},
  sendDirectMessage(peerId:number,body:string,token:string):Promise<DirectMessage>{return request(`/direct-messages/${peerId}`,{method:'POST',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify({body})});},
  markDirectMessagesRead(peerId:number,token:string):Promise<{updated:number}>{return request(`/direct-messages/${peerId}/read`,{method:'POST',headers:{Authorization:`Bearer ${token}`}});},
  getDirectMessageUnreadCount(token:string):Promise<{unreadCount:number}>{return request('/direct-messages/unread-count',{headers:{Authorization:`Bearer ${token}`}});},
  getUserSettings(userId:number,token:string):Promise<DirectMessageSettings>{return request(`/users/${userId}/settings`,{headers:{Authorization:`Bearer ${token}`}});},
  updateUserSettings(userId:number,input:Partial<Pick<DirectMessageSettings,'muteWalletReminders'|'muteDirectMessageNotifications'>>,token:string):Promise<DirectMessageSettings>{return request(`/users/${userId}/settings`,{method:'PUT',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify(input)});},
  getEvents(token:string,q='',options:{week?:boolean;hidden?:boolean}={}):Promise<CommunityEvent[]>{const params=new URLSearchParams({q,week:String(Boolean(options.week)),hidden:String(Boolean(options.hidden))});return request<CommunityEvent[]>(`/events?${params}`,{headers:{Authorization:`Bearer ${token}`}});},
  getEvent(id:number,token:string):Promise<CommunityEvent>{return request<CommunityEvent>(`/events/${id}`,{headers:{Authorization:`Bearer ${token}`}});},
  getEventAttendees(id:number,token:string):Promise<EventAttendee[]>{return request(`/events/${id}/attendees`,{headers:{Authorization:`Bearer ${token}`}});},
  createEvent(input:{title:string;description:string;location:string;startsAt:string;endsAt?:string|null;mediaAssetIds:number[];tags:string[]},token:string):Promise<CommunityEvent>{return request<CommunityEvent>('/events',{method:'POST',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify(input)});},
  respondEvent(id:number,response:'GOING'|'MAYBE'|'NOT_INTERESTED',token:string):Promise<CommunityEvent>{return request<CommunityEvent>(`/events/${id}/response`,{method:'PUT',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify({response})});},
  removeEventResponse(id:number,token:string):Promise<CommunityEvent>{return request<CommunityEvent>(`/events/${id}/response`,{method:'DELETE',headers:{Authorization:`Bearer ${token}`}});},
  getEventComments(id:number,token:string,phase?:string):Promise<EventComment[]>{const suffix=phase?`?phase=${encodeURIComponent(phase)}`:'';return request<EventComment[]>(`/events/${id}/comments${suffix}`,{headers:{Authorization:`Bearer ${token}`}});},
  addEventComment(id:number,body:string,token:string):Promise<EventComment>{return request<EventComment>(`/events/${id}/comments`,{method:'POST',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify({body})});},
  shareEvent(id:number,token:string):Promise<{shared:boolean;eventId:number}>{return request(`/events/${id}/share`,{method:'POST',headers:{Authorization:`Bearer ${token}`}});},
  deleteEvent(id:number,token:string):Promise<{deleted:boolean}>{return request(`/events/${id}`,{method:'DELETE',headers:{Authorization:`Bearer ${token}`}});},
  editEvent(id:number,input:{title:string;description:string;location:string;startsAt?:string;endsAt?:string|null;mediaAssetIds?:number[];tags?:string[]},token:string):Promise<CommunityEvent>{return request<CommunityEvent>(`/events/${id}`,{method:'PATCH',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify(input)});},
  reportEvent(id:number,input:{reasonCode:string;details?:string;commentId?:number},token:string):Promise<{reported:boolean;reportCount:number}>{return request(`/events/${id}/${input.commentId?`comments/${input.commentId}/`:''}report`,{method:'POST',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify({reasonCode:input.reasonCode,details:input.details})});},
  getGroups(token:string,q=''):Promise<CommunityGroup[]>{ return request<CommunityGroup[]>(`/groups?q=${encodeURIComponent(q)}`,{headers:{Authorization:`Bearer ${token}`}});},
  getGroup(id:number,token:string):Promise<CommunityGroup>{return request<CommunityGroup>(`/groups/${id}`,{headers:{Authorization:`Bearer ${token}`}});},
  getGroupMembers(id:number,token:string):Promise<GroupMember[]>{return request(`/groups/${id}/members`,{headers:{Authorization:`Bearer ${token}`}});},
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

  getNotifications(userId: number,token?:string): Promise<NotificationBatch> { return request<NotificationBatch>(`/users/${userId}/notifications`,{headers:token?{Authorization:`Bearer ${token}`}:undefined}); },
  markNotificationsViewed(userId: number, ids: number[],token?:string): Promise<NotificationBatch> {
    return request<NotificationBatch>(`/users/${userId}/notifications/mark-viewed`, { method: 'POST', headers:token?{Authorization:`Bearer ${token}`}:undefined, body: JSON.stringify({ ids }) });
  },
  addPodcastAudioLink(title:string,url:string,token:string):Promise<UploadedMedia>{return request('/media/audio-link',{method:'POST',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify({title,url})});},
  async uploadMedia(userId: number, kind: 'photo' | 'reel' | 'audio', file: File, trimStartSeconds = 0, trimEndSeconds?: number, token?: string): Promise<UploadedMedia> {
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
  getMedia(id: number,token?:string): Promise<UploadedMedia> { return request<UploadedMedia>(`/media/${id}`,{headers:token?{Authorization:`Bearer ${token}`}:{}}); },
  async getMediaPage(kind:'REEL'|'PICTURE'|'AUDIO',cursor:number|null=null,size=10,token?:string):Promise<MediaPage>{const query=new URLSearchParams({kind,size:String(size)});if(cursor!==null)query.set('cursor',String(cursor));const response=await fetch(`/api/v1/media?${query}`,{headers:token?{Authorization:`Bearer ${token}`}:{}});if(!response.ok){let message=`API request failed (${response.status})`;try{const body=await response.json();if(body.message)message=body.message;}catch{/* ignored */}throw new Error(`${response.status} ${message}`);}return response.json() as Promise<MediaPage>;},

  likeMedia(id:number,token:string):Promise<UploadedMedia>{return request(`/media/${id}/like`,{method:'PUT',headers:{Authorization:`Bearer ${token}`}});},
  unlikeMedia(id:number,token:string):Promise<UploadedMedia>{return request(`/media/${id}/like`,{method:'DELETE',headers:{Authorization:`Bearer ${token}`}});},
  shareMedia(id:number,token:string):Promise<UploadedMedia>{return request(`/media/${id}/share`,{method:'POST',headers:{Authorization:`Bearer ${token}`}});},
  deleteMedia(id:number,token:string):Promise<{deleted:boolean}>{return request(`/media/${id}`,{method:'DELETE',headers:{Authorization:`Bearer ${token}`}});},
  async getMediaComments(id:number,cursor:number|null=null,size=20,token?:string):Promise<MediaPage>{const query=new URLSearchParams({size:String(size)});if(cursor!==null)query.set('cursor',String(cursor));const response=await fetch(`/api/v1/media/${id}/comments?${query}`,{headers:token?{Authorization:`Bearer ${token}`}:{}});if(!response.ok){let message=`API request failed (${response.status})`;try{const body=await response.json();if(body.message)message=body.message;}catch{/* ignored */}throw new Error(`${response.status} ${message}`);}return response.json() as Promise<MediaPage>;},

  addMediaComment(id:number,body:string,token:string):Promise<MediaComment>{return request(`/media/${id}/comments`,{method:'POST',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify({body})});},
  deleteMediaComment(id:number,token:string):Promise<{deleted:boolean}>{return request(`/media-comments/${id}`,{method:'DELETE',headers:{Authorization:`Bearer ${token}`}});},
  reportMedia(id:number,input:{reasonCode:string;details?:string;commentId?:number},token:string):Promise<{reported:boolean;reportCount:number}>{return request(input.commentId?`/media/${id}/comments/${input.commentId}/report`:`/media/${id}/report`,{method:'POST',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify({reasonCode:input.reasonCode,details:input.details})});},
  recordMediaView(mediaId: number, sessionKey: string): Promise<{ accepted: boolean }> {
    return request(`/media/${mediaId}/view`, { method: 'POST', headers: { 'X-Viewer-Session': sessionKey } });
  },
  getLeaderboard(): Promise<LeaderboardEntry[]> { return request<LeaderboardEntry[]>('/leaderboard'); },
  suggestModule(userId: number, name: string, description: string, token?: string): Promise<SystemSuggestionResponse> {
    return request<SystemSuggestionResponse>('/module-suggestions', { method: 'POST', body: JSON.stringify({ userId, name, description }), headers: token ? { Authorization: `Bearer ${token}` } : undefined });
  },
  getAdminSummary(token:string):Promise<AdminSummary>{return request<AdminSummary>('/admin/dashboard/summary',{headers:{Authorization:`Bearer ${token}`}});},
  resetAdminPoints(password:string,token:string):Promise<{usersReset:number}>{return request('/admin/dashboard/points/reset',{method:'POST',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify({password})});},
  getSpacesListings(token:string,q=''):Promise<SpaceListing[]>{return request(`/spaces/listings?q=${encodeURIComponent(q)}`,{headers:{Authorization:`Bearer ${token}`}});},
  createSpaceListing(input:Pick<SpaceListing,'title'|'location'|'description'|'spaceType'|'bedrooms'|'monthlyRentUgx'>,token:string):Promise<SpaceListing>{return request('/spaces/listings',{method:'POST',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify(input)});},
  updateSpaceListing(id:number,input:Pick<SpaceListing,'title'|'location'|'description'|'spaceType'|'bedrooms'|'monthlyRentUgx'>,token:string):Promise<SpaceListing>{return request(`/spaces/listings/${id}`,{method:'PUT',headers:{Authorization:`Bearer ${token}`},body:JSON.stringify(input)});},
  deleteSpaceListing(id:number,token:string):Promise<void>{return request(`/spaces/listings/${id}`,{method:'DELETE',headers:{Authorization:`Bearer ${token}`}});},
  getAdminInsights(token:string):Promise<AdminInsights>{return request<AdminInsights>('/admin/dashboard/insights',{headers:{Authorization:`Bearer ${token}`}});},
  getAdminAdPaymentLedger(token:string):Promise<AdPaymentLedgerRow[]>{return request<AdPaymentLedgerRow[]>('/admin/dashboard/ad-payments',{headers:{Authorization:`Bearer ${token}`}});},
  getAdminIncomeReport(startDate:string,endDate:string,token:string):Promise<IncomeReport>{const params=new URLSearchParams({startDate,endDate});return request<IncomeReport>(`/admin/dashboard/income-report?${params}`,{headers:{Authorization:`Bearer ${token}`}});},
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

  getRentingApplications(userId: number, token: string): Promise<TenancyApplicationSummary[]> {
    return request<TenancyApplicationSummary[]>(`/renting/applications?userId=${userId}`, { headers: { Authorization: `Bearer ${token}` } });
  },
  getPendingRentingApplications(token: string): Promise<TenancyApplicationSummary[]> {
    return request<TenancyApplicationSummary[]>('/renting/applications/pending', { headers: { Authorization: `Bearer ${token}` } });
  },
  createRentingApplication(input: { userId: number; roomId: number; startDate: string; occupants: number; note?: string }, token: string): Promise<{ id: number; roomId: number; status: string; createdAt: string; message: string }> {
    return request('/renting/applications', { method: 'POST', headers: { Authorization: `Bearer ${token}` }, body: JSON.stringify(input) });
  },
  approveRentingApplication(id: number, adminId: number, token: string): Promise<TenancyApplicationSummary> {
    return request(`/renting/applications/${id}/approve?adminId=${adminId}`, { method: 'POST', headers: { Authorization: `Bearer ${token}` } });
  },
  declineRentingApplication(id: number, adminId: number, reason: string, token: string): Promise<TenancyApplicationSummary> {
    return request(`/renting/applications/${id}/decline`, { method: 'POST', headers: { Authorization: `Bearer ${token}` }, body: JSON.stringify({ adminId, reason }) });
  },
  getMyTenancies(userId: number, token: string): Promise<TenancySummary[]> {
    return request<TenancySummary[]>(`/renting/tenancies?userId=${userId}`, { headers: { Authorization: `Bearer ${token}` } });
  },
  getAllActiveTenancies(token: string): Promise<TenancySummary[]> {
    return request<TenancySummary[]>('/renting/tenancies/active', { headers: { Authorization: `Bearer ${token}` } });
  },
};
