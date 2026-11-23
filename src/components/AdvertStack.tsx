import { Plus, ExternalLink, Check } from 'lucide-react';
import type { Advert } from '../api';

type AdvertStackProps = {
  adverts: Advert[];
  onAdClick: (advertId:number) => void;
  showSubmitButton: boolean;
  onSubmitClick: () => void;
};

export function AdvertStack({ adverts, onAdClick, showSubmitButton, onSubmitClick }: AdvertStackProps) {
  const activeAdverts = adverts.filter(a => a.status === 'APPROVED');

  return (
    <div className="advert-stack">
      {activeAdverts.map((ad, index) => (
        <AdvertCard key={ad.id} advert={ad} index={index} onClick={onAdClick} />
      ))}

      <button className="advert-submit-btn" onClick={onSubmitClick} disabled={!showSubmitButton}>
        <Plus size={20} />
        <span>Advertise</span>
      </button>
    </div>
  );
}

type AdvertCardProps = {
  advert: Advert;
  index: number;
  onClick: (advertId:number) => void;
};

function AdvertCard({ advert, index, onClick }: AdvertCardProps) {
  const renderMedia = () => {
    if (!advert.mediaKey) return null;

    const mediaUrl = `/api/v1/media/files/${advert.mediaKey}`;

    if (advert.mediaType === 'VIDEO' || advert.mediaType === 'GIF') {
      return (
        <video
          src={mediaUrl}
          poster={mediaUrl + '.poster'}
          muted
          loop
          playsInline
          className="advert-media"
          autoPlay
        />
      );
    }
    return (
      <img src={mediaUrl} alt="Advert" className="advert-media" />
    );
  };

  return (
    <div
      className={`advert-card ${index === 0 ? 'advert-card-top' : ''}`}
      onClick={() => void onClick(advert.id)}
    >
      <div className="advert-media-wrapper">
        {renderMedia()}
        {advert.linkUrl && (
          <div className="advert-overlay">
            <ExternalLink size={16} />
          </div>
        )}
      </div>

      <div className="advert-overlay-text">
        {(advert.title || advert.line1) && <div className="advert-line advert-title">{advert.title || advert.line1}</div>}
        {advert.description ? <div className="advert-line">{advert.description}</div> : <>{advert.line2 && <div className="advert-line">{advert.line2}</div>}{advert.line3 && <div className="advert-line">{advert.line3}</div>}</>}
      </div>

      {advert.linkUrl && (
        <a
          href={advert.linkUrl}
          target="_blank"
          rel="noopener noreferrer sponsored"
          className="advert-link"
          onClick={event=>{event.preventDefault();event.stopPropagation();onClick(advert.id);window.location.assign(advert.linkUrl!);}}
        >
          <Check size={12} />
          <span>Sponsored</span>
        </a>
      )}
    </div>
  );
}