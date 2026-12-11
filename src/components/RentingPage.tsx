import { useCallback, useEffect, useState } from 'react';
import { communityApi, type TenancyApplicationSummary, type TenancySummary } from '../api';

export function RentingPage({ userId, token }: {
  userId: number;
  token: string;
}) {
  const [applications, setApplications] = useState<TenancyApplicationSummary[]>([]);
  const [tenancies, setTenancies] = useState<TenancySummary[]>([]);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setError('');
    try {
      const [apps, tenancies] = await Promise.all([
        communityApi.getRentingApplications(userId, token),
        communityApi.getMyTenancies(userId, token),
      ]);
      setApplications(apps);
      setTenancies(tenancies);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not load applications.');
    }
  }, [token, userId]);

  useEffect(() => { void load(); }, [load]);

  return (
    <section className="renting-module">
      <div className="renting-hero">
        <span className="eyebrow">KOMMUNITY MODULE · RENTING</span>
        <h1>Find your space in the KOMMUNITY.</h1>
        <p>Apply for rooms and manage your tenancy.</p>
      </div>

      <div className="renting-section">
        <h2>Your Applications</h2>
        {error && <p role="alert">{error}</p>}
        {applications.length === 0 ? (
          <p>No pending applications.</p>
        ) : (
          <div className="applications-list">
            {applications.map(app => (
              <div key={app.id} className="application-card">
                <div className="application-info">
                  <strong>{app.roomName}</strong>
                  <span>Application {app.status}</span>
                  {app.startDate && <span>Start: {app.startDate}</span>}
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      <div className="renting-section">
        <h2>Your Tenancies</h2>
        {tenancies.length === 0 ? (
          <p>No active tenancies.</p>
        ) : (
          <div className="tenancies-list">
            {tenancies.map(tenancy => (
              <div key={tenancy.id} className="tenancy-card">
                <div className="tenancy-info">
                  <strong>Room #{tenancy.roomId}</strong>
                  <span>Status: {tenancy.status}</span>
                  {tenancy.startDate && <span>Start: {tenancy.startDate}</span>}
                  {tenancy.endDate && <span>End: {tenancy.endDate}</span>}
                  {tenancy.monthlyRent && <span>Monthly: UGX {tenancy.monthlyRent?.toLocaleString()}</span>}
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </section>
  );
}