import { useEffect, useState } from 'react';
import { BadgeCheck } from 'lucide-react';
import { communityApi } from '../api';

const verificationCache = new Map<number, Promise<boolean>>();

export function useVerifiedUsers(userIds: Array<number | null | undefined>) {
  const idsKey = [...new Set(userIds.filter((id): id is number => typeof id === 'number' && id > 0))].sort((a, b) => a - b).join(',');
  const [verifiedUsers, setVerifiedUsers] = useState<Record<number, boolean>>({});

  useEffect(() => {
    let active = true;
    const ids = idsKey ? idsKey.split(',').map(Number) : [];
    void Promise.all(ids.map(async id => {
      let result = verificationCache.get(id);
      if (!result) {
        result = communityApi.getPublicProfile(id).then(profile => Boolean(profile.verified)).catch(() => false);
        verificationCache.set(id, result);
      }
      return [id, await result] as const;
    })).then(entries => {
      if (active) setVerifiedUsers(current => ({ ...current, ...Object.fromEntries(entries) }));
    });
    return () => { active = false; };
  }, [idsKey]);

  return verifiedUsers;
}

export function VerifiedName({ name, verified, className = '' }: { name: string; verified?: boolean; className?: string }) {
  return <span className={`verified-name ${className}`.trim()}>{name}{verified && <span className="verified-badge" title="KOMMUNITY verified account" aria-label="KOMMUNITY verified account"><BadgeCheck size={16}/></span>}</span>;
}
