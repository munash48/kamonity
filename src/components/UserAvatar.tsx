import { useEffect, useState } from 'react';
import { BadgeCheck } from 'lucide-react';

type Props={name:string;url?:string|null;className?:string;fallbackClassName?:string;title?:string;verified?:boolean};
const initials=(name:string)=>name.trim().split(/\s+/).filter(Boolean).map(part=>part[0]).join('').slice(0,2).toUpperCase()||'?';
export function UserAvatar({name,url,className='avatar avatar-lavender',fallbackClassName='',title,verified=false}:Props){const [failed,setFailed]=useState(false);useEffect(()=>setFailed(false),[url]);return <span className={`user-avatar ${className} ${verified?'user-avatar-verified':''}`} role="img" aria-label={`${title||`${name} avatar`}${verified?', KOMMUNITY verified':''}`}>{url&&!failed?<img src={url} alt="" onError={()=>setFailed(true)}/>:<span className={fallbackClassName}>{initials(name)}</span>}{verified&&<BadgeCheck className="verified-badge-icon" aria-hidden="true"/>}</span>;}
