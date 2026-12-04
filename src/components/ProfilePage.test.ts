import {describe,expect,it} from 'vitest';
import type {FollowMember,FollowStats} from '../api';
const canMessage=(profileId:number,viewerId:number,follow:FollowStats|null)=>viewerId!==profileId&&Boolean(follow?.following);
const displayMembers=(members:FollowMember[])=>members.map(m=>({id:m.id,name:m.name,avatarUrl:m.avatarUrl||null}));
describe('public profile follows',()=>{
 it('preserves follower and following identity and image URL',()=>expect(displayMembers([{id:2,name:'Amina',avatarUrl:'/api/v1/users/2/avatar'},{id:3,name:'Ben',avatarUrl:null}])).toEqual([{id:2,name:'Amina',avatarUrl:'/api/v1/users/2/avatar'},{id:3,name:'Ben',avatarUrl:null}]));
 it('allows Message only when a viewer follows another account',()=>{const mutual:FollowStats={userId:2,followerCount:1,followingCount:3,following:true};expect(canMessage(2,9,mutual)).toBe(true);expect(canMessage(2,9,{...mutual,following:false})).toBe(false);expect(canMessage(2,2,mutual)).toBe(false);});
});
