import { useEffect, useState } from 'react';
import { AdvertStack } from './AdvertStack';
import { communityApi, type Advert } from '../api';

export function ModuleAdvertStack() {
  const [adverts, setAdverts] = useState<Advert[]>([]);

  useEffect(() => {
    let alive = true;
    const key = localStorage.getItem('kommunity-ad-viewer-key') || crypto.randomUUID();
    localStorage.setItem('kommunity-ad-viewer-key', key);
    communityApi.getActiveAdverts(key).then(list => {
      if (alive) setAdverts(list);
    }).catch(() => {
      // display-only; a missing ad feed should not break the module
    });
    return () => { alive = false; };
  }, []);

  return (
    <section className="adverts-section module-adverts">
      <AdvertStack adverts={adverts} onAdClick={() => {}} showSubmitButton={false} onSubmitClick={() => {}} />
    </section>
  );
}
