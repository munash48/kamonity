import { describe,expect,it } from 'vitest';
import { applyPointUpdates } from './pointsRealtime';
import type { LeaderboardEntry } from './api';

describe('real-time points updates',()=>{
 const rows:LeaderboardEntry[]=[{userId:1,name:'Ada',points:3},{userId:2,name:'Bea',points:5}];
 it('replaces a changed balance and resorts the leaderboard',()=>{
  expect(applyPointUpdates(rows,{userId:1,points:7})).toEqual([{userId:1,name:'Ada',points:7},{userId:2,name:'Bea',points:5}]);
 });
 it('does not alter unrelated rows for users outside the current leaderboard',()=>{
  expect(applyPointUpdates(rows,{userId:99,points:120})).toBe(rows);
 });
});
