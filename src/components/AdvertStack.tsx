import { useState } from 'react';
import '../advert-detail.css';
import { Plus, ExternalLink, Check, X } from 'lucide-react';
import type { Advert } from '../api';

type AdvertStackProps = {
  adverts: Advert[];
  onAdClick: (advertId:number) => void;
  showSubmitButton: boolean;
  onSubmitClick: () => void;
};

export function AdvertStack({ adverts, onAdClick, showSubmitButton, onSubmitClick }: AdvertStackProps) {
  const activeAdverts = adverts.filter(ad => ad.status === 'APPROVED' && ad.active !== false);
  return <div className="advert-stack">
    {activeAdverts.map((advert,index)=><AdvertCard key={advert.id} advert={advert} index={index} onClick={onAdClick}/>)}
    <button className="advert-submit-btn" onClick={onSubmitClick} disabled={!showSubmitButton}><Plus size={20}/><span>Advertise</span></button>
  </div>;
}

type AdvertCardProps = { advert:Advert; index:number; onClick:(advertId:number)=>void };

function AdvertCard({advert,index,onClick}:AdvertCardProps){
  const [detailsOpen,setDetailsOpen]=useState(false);
  const mediaUrl=advert.mediaKey?`/api/v1/media/files/${advert.mediaKey}`:null;
  const openDetails=()=>{onClick(advert.id);setDetailsOpen(true);};
  const openDestination=(event:React.MouseEvent<HTMLAnchorElement>)=>{
    event.preventDefault();event.stopPropagation();
    if(advert.linkUrl)window.open(advert.linkUrl,'_blank','noopener,noreferrer');
    onClick(advert.id);
  };
  const media=mediaUrl&&(advert.mediaType==='VIDEO'||advert.mediaType==='GIF')
    ?<video src={mediaUrl} poster={`${mediaUrl}.poster`} muted loop playsInline className="advert-media" autoPlay/>
    :mediaUrl?<img src={mediaUrl} alt={`${advert.title||advert.line1||'Advertisement'} by ${advert.ownerName}`} className="advert-media"/>:null;
  return <>
    <article className={`advert-card ${index===0?'advert-card-top':''}`}>
      <button type="button" className="advert-media-trigger" aria-label={`View ${advert.title||advert.line1||'advertisement'} details`} onClick={openDetails}>
        <div className="advert-media-wrapper">{media}{advert.linkUrl&&<span className="advert-overlay"><ExternalLink size={16}/></span>}</div>
      </button>
      <div className="advert-overlay-text">
        <div className="advert-owner-name">{advert.ownerName}</div>
        {advert.linkUrl?<a href={advert.linkUrl} target="_blank" rel="noopener noreferrer sponsored" className="advert-copy-link" onClick={openDestination}>{(advert.title||advert.line1)&&<div className="advert-line advert-title">{advert.title||advert.line1}</div>}{advert.description?<div className="advert-line">{advert.description}</div>:<>{advert.line2&&<div className="advert-line">{advert.line2}</div>}{advert.line3&&<div className="advert-line">{advert.line3}</div>}</>}</a>:<>{(advert.title||advert.line1)&&<div className="advert-line advert-title">{advert.title||advert.line1}</div>}{advert.description?<div className="advert-line">{advert.description}</div>:<>{advert.line2&&<div className="advert-line">{advert.line2}</div>}{advert.line3&&<div className="advert-line">{advert.line3}</div>}</>}</>}
      </div>
      {advert.linkUrl&&<a href={advert.linkUrl} target="_blank" rel="noopener noreferrer sponsored" className="advert-link" onClick={openDestination}><Check size={12}/><span>Sponsored · Visit advertiser</span></a>}
    </article>
    {detailsOpen&&<div className="advert-detail-backdrop" role="presentation" onMouseDown={event=>{if(event.target===event.currentTarget)setDetailsOpen(false);}}><section className="advert-detail-modal" role="dialog" aria-modal="true" aria-label={`${advert.title||advert.line1||'Advertisement'} details`}><header><div><small>SPONSORED · {advert.ownerName}</small><h2>{advert.title||advert.line1||'Advertisement'}</h2></div><button type="button" aria-label="Close advertisement details" onClick={()=>setDetailsOpen(false)}><X size={20}/></button></header>{mediaUrl&&(advert.mediaType==='VIDEO'||advert.mediaType==='GIF'?<video className="advert-detail-media" src={mediaUrl} poster={`${mediaUrl}.poster`} controls playsInline/>:<img className="advert-detail-media" src={mediaUrl} alt={`${advert.title||advert.line1||'Advertisement'} by ${advert.ownerName}`}/>)}<div className="advert-detail-copy"><b>{advert.ownerName}</b>{advert.description?<p>{advert.description}</p>:<p>{[advert.line2,advert.line3].filter(Boolean).join(' ')}</p>}{advert.expiresAt&&<small>Campaign ends {new Date(advert.expiresAt).toLocaleString()}</small>}{advert.linkUrl&&<a className="primary-button" href={advert.linkUrl} target="_blank" rel="noopener noreferrer sponsored" onClick={openDestination}>Visit advertiser <ExternalLink size={14}/></a>}</div></section></div>}
  </>;
}
