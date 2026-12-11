import { afterEach, describe, expect, it, vi } from 'vitest';
import { communityApi } from '../api';

afterEach(()=>{vi.restoreAllMocks();vi.unstubAllGlobals();});

describe('Spaces module API',()=>{
 it('loads listings using the existing KOMMUNITY bearer session',async()=>{
  const result=[{id:2,ownerUserId:7,title:'Sunny apartment',location:'Kampala',description:'Bright place',spaceType:'APARTMENT',bedrooms:2,monthlyRentUgx:850000,status:'AVAILABLE',createdAt:'2026-01-01T00:00:00Z',updatedAt:'2026-01-01T00:00:00Z'}];
  const fetchMock=vi.fn().mockResolvedValue({ok:true,json:async()=>result});vi.stubGlobal('fetch',fetchMock);
  await expect(communityApi.getSpacesListings('kommunity-session','Kampala')).resolves.toMatchObject(result);
  expect(fetchMock).toHaveBeenCalledWith('/api/v1/spaces/listings?q=Kampala',expect.objectContaining({headers:expect.objectContaining({Authorization:'Bearer kommunity-session'})}));
 });
 it('loads and marks notifications using the shared bearer token',async()=>{
  const batch={items:[{id:4,postId:null,activityType:'POST_COMMENT',digestCount:1,message:'A member commented',deepLink:'/posts/4',createdAt:'2026-02-01T10:00:00Z',readAt:null}],unreadCount:1};
  const fetchMock=vi.fn().mockResolvedValue({ok:true,json:async()=>batch});vi.stubGlobal('fetch',fetchMock);
  await communityApi.getNotifications(7,'kommunity-session');
  await communityApi.markNotificationsViewed(7,[4],'kommunity-session');
  expect(fetchMock).toHaveBeenNthCalledWith(1,'/api/v1/users/7/notifications',expect.objectContaining({headers:expect.objectContaining({Authorization:'Bearer kommunity-session'})}));
  expect(fetchMock).toHaveBeenNthCalledWith(2,'/api/v1/users/7/notifications/mark-viewed',expect.objectContaining({headers:expect.objectContaining({Authorization:'Bearer kommunity-session'}),body:JSON.stringify({ids:[4]})}));
 });
 it('creates a listing with the existing bearer session',async()=>{
  const input={title:'Sunny apartment',location:'Kampala',description:'Bright place',spaceType:'APARTMENT',bedrooms:2,monthlyRentUgx:850000};
  const fetchMock=vi.fn().mockResolvedValue({ok:true,json:async()=>({id:2,ownerUserId:7,...input,status:'AVAILABLE'})});vi.stubGlobal('fetch',fetchMock);
  await communityApi.createSpaceListing(input,'kommunity-session');
  expect(fetchMock).toHaveBeenCalledWith('/api/v1/spaces/listings',expect.objectContaining({method:'POST',headers:expect.objectContaining({Authorization:'Bearer kommunity-session'}),body:JSON.stringify(input)}));
 });
});
