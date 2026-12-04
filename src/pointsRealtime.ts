import { Client, type IMessage } from '@stomp/stompjs';
import type { LeaderboardEntry } from './api';

export type PointUpdate={userId:number;points:number};
export function connectPointsRealtime(onUpdate:(update:PointUpdate)=>void,onConnection?:(connected:boolean)=>void):()=>void{
 const client=new Client({brokerURL:`${location.protocol==='https:'?'wss':'ws'}://${location.host}/ws`,reconnectDelay:1500,heartbeatIncoming:10000,heartbeatOutgoing:10000,debug:()=>{}});
 client.onConnect=()=>{onConnection?.(true);client.subscribe('/topic/points',(frame:IMessage)=>{try{const update=JSON.parse(frame.body) as PointUpdate;if(Number.isFinite(update.userId)&&Number.isFinite(update.points))onUpdate(update);}catch{/* malformed broadcast ignored */}});};
 client.onWebSocketClose=()=>onConnection?.(false);client.onStompError=()=>onConnection?.(false);client.activate();return()=>{onConnection?.(false);void client.deactivate();};
}
export function applyPointUpdates(rows:LeaderboardEntry[],update:PointUpdate):LeaderboardEntry[]{const index=rows.findIndex(row=>row.userId===update.userId);if(index<0)return rows;const next=rows.map(row=>row.userId===update.userId?{...row,points:update.points}:row);return next.sort((a,b)=>b.points-a.points);}
