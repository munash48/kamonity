import React, { useRef, useState } from 'react';
import { User, Mail, Save, X } from 'lucide-react';
import { communityApi } from '../api';

export function EditProfilePage({ user, token, onClose, onSave }: { user: { id:number;name: string; email: string; avatarUrl?: string|null; avatarColor?: string }; token:string;onClose:()=>void;onSave: (profile: { name: string; email: string; avatarUrl: string | null }) => Promise<void> }) {
  const [name, setName] = useState(user.name);
  const [email, setEmail] = useState(user.email);
  const [avatarUrl] = useState<string|null>(user.avatarUrl || null);
  const [previewUrl,setPreviewUrl]=useState<string|null>(null);
  const [file,setFile]=useState<File|null>(null);
  const [busy,setBusy]=useState(false);
  const [error,setError]=useState('');
  const picker=useRef<HTMLInputElement>(null);

  const getInitials = (name: string) => name.split(/\s+/).map(x => x[0]).join('').slice(0, 2).toUpperCase();
  const getAvatarColor = (name: string) => {
    const colors = ['bg-blue-500', 'bg-green-500', 'bg-purple-500', 'bg-pink-500', 'bg-orange-500', 'bg-teal-500', 'bg-indigo-500', 'bg-red-500'];
    let hash = 0;
    for (let i = 0; i < name.length; i++) { hash = name.charCodeAt(i) + ((hash << 5) - hash); }
    return colors[Math.abs(hash) % colors.length];
  };

  const handleSave = async(e: React.FormEvent) => {
    e.preventDefault();setBusy(true);setError('');
    try { const storedAvatar=file?await communityApi.uploadAvatar(file,token):avatarUrl;await onSave({ name: name.trim(), email: email.trim(), avatarUrl:storedAvatar });onClose(); }
    catch(err){setError(err instanceof Error?err.message:'Could not save profile photo.');}
    finally{setBusy(false);}
  };

  return (
    <div className="page-container">
      <div className="edit-profile-page">
        <div className="page-header">
          <h1>Edit Profile</h1>
          <button className="outline-button" onClick={onClose}><X size={16} /> Cancel</button>
        </div>

        <form onSubmit={handleSave} className="edit-profile-form">
          <div className="form-section">
            <h2>Profile Photo</h2>
            <div className="avatar-upload">
              <div className="avatar-preview">
                {previewUrl||avatarUrl ? (
                  <img src={previewUrl||avatarUrl||''} alt="Profile photo preview" onError={e=>{e.currentTarget.style.display='none';const fallback=e.currentTarget.nextElementSibling as HTMLElement|null;if(fallback)fallback.style.display='grid';}} />
                ) : (
                  <span className={`avatar-initials ${getAvatarColor(name)}`} style={{display:previewUrl||avatarUrl?'none':'grid'}}>{getInitials(name)}</span>
                )}
              </div>
              <div className="avatar-controls">
                <button type="button" className="file-upload-button" onClick={()=>picker.current?.click()}>Change Photo</button>
                <input ref={picker} type="file" accept="image/jpeg,image/png,image/webp" hidden onChange={e=>{const selected=e.target.files?.[0];if(!selected)return;if(!['image/jpeg','image/png','image/webp'].includes(selected.type)||selected.size>2*1024*1024){setError('Choose a JPEG, PNG, or WebP image up to 2 MB.');e.currentTarget.value='';return;}setFile(selected);setPreviewUrl(URL.createObjectURL(selected));setError('');}}/>
                <p className="form-hint">JPEG, PNG, or WebP. Max 2MB. Photo is stored on KOMMUNITY.</p>
              </div>
            </div>
          </div>

          <div className="form-section">
            <h2>Basic Information</h2>
            <div className="form-grid">
              <div className="form-field">
                <label htmlFor="name">Display Name</label>
                <div className="input-with-icon">
                  <User size={18} />
                  <input
                    id="name"
                    type="text"
                    value={name}
                    onChange={(e) => setName(e.target.value)}
                    placeholder="Your name"
                    required
                  />
                </div>
              </div>
              <div className="form-field">
                <label htmlFor="email">Email Address</label>
                <div className="input-with-icon">
                  <Mail size={18} />
                  <input
                    id="email"
                    type="email"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    placeholder="you@example.com"
                    required
                  />
                </div>
              </div>
            </div>
          </div>

          {error&&<p className="auth-error" role="alert">{error}</p>}
          <div className="form-actions">
            <button type="button" className="outline-button" onClick={onClose} disabled={busy}>Cancel</button>
            <button type="submit" className="primary-button" disabled={busy}><Save size={16} /> {busy?'Saving…':'Save Changes'}</button>
          </div>
        </form>
      </div>
    </div>
  );
}