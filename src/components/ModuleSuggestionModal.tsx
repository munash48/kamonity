import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react';
import { X } from 'lucide-react';
import { useConfirm } from './ConfirmDialog';

type Props = {
  open: boolean;
  busy: boolean;
  error: string;
  success: boolean;
  onSubmit: (name: string, description: string) => Promise<void>;
  onClose: () => void;
  onRegister: () => void;
  signedIn: boolean;
};

export function ModuleSuggestionModal({ open, busy, error, success, onSubmit, onClose, onRegister, signedIn }: Props) {
  const confirm = useConfirm();
  const confirmRef = useRef(confirm);
  confirmRef.current = confirm;
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const nameRef = useRef<HTMLInputElement>(null);
  const wasOpen = useRef(false);
  const dirtyRef = useRef(false);
  const busyRef = useRef(busy);
  const successRef = useRef(success);
  const closeRef = useRef(onClose);
  dirtyRef.current = Boolean(name.trim() || description.trim());
  busyRef.current = busy;
  successRef.current = success;
  closeRef.current = onClose;
  const cancel = useCallback(async () => {
    if (busyRef.current) return;
    if (dirtyRef.current && !successRef.current && !await confirmRef.current({title:'Discard your suggestion?',message:'Your unsent suggestion will be lost.',confirmLabel:'Discard suggestion',danger:true})) return;
    closeRef.current();
  }, []);

  useEffect(() => {
    if (!open) { wasOpen.current = false; return; }
    if (!wasOpen.current) { setName(''); setDescription(''); wasOpen.current = true; }
    const previous = document.activeElement as HTMLElement | null;
    const timer = window.setTimeout(() => nameRef.current?.focus(), 0);
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') { event.preventDefault(); cancel(); }
      if (event.key === 'Tab') {
        const nodes = Array.from(document.querySelectorAll<HTMLElement>('.module-suggestion-dialog button:not(:disabled),.module-suggestion-dialog input:not(:disabled),.module-suggestion-dialog textarea:not(:disabled)'));
        if (nodes.length && event.shiftKey && document.activeElement === nodes[0]) { event.preventDefault(); nodes[nodes.length - 1].focus(); }
        else if (nodes.length && !event.shiftKey && document.activeElement === nodes[nodes.length - 1]) { event.preventDefault(); nodes[0].focus(); }
      }
    };
    document.addEventListener('keydown', onKeyDown);
    return () => { window.clearTimeout(timer); document.removeEventListener('keydown', onKeyDown); previous?.focus(); };
  }, [open, cancel]);

  useEffect(() => {
    if (!open || !success) return;
    const timer = window.setTimeout(onClose, 4000);
    return () => window.clearTimeout(timer);
  }, [open, success, onClose]);

  const trimmedName = name.trim();
  const trimmedDescription = description.trim();
  const nameInvalid = trimmedName.length > 0 && (trimmedName.length < 3 || trimmedName.length > 60);
  const descriptionInvalid = trimmedDescription.length > 0 && (trimmedDescription.length < 20 || trimmedDescription.length > 1000);
  const valid = trimmedName.length >= 3 && trimmedName.length <= 60 && trimmedDescription.length >= 20 && trimmedDescription.length <= 1000;
  const submit = async (event: FormEvent) => { event.preventDefault(); if (valid && !busy) await onSubmit(trimmedName, trimmedDescription); };

  if (!open) return null;
  return <div className="post-modal-backdrop module-suggestion-backdrop" onMouseDown={event => { if (event.target === event.currentTarget) cancel(); }}>
    <section className="post-modal module-suggestion-dialog" role="dialog" aria-modal="true" aria-labelledby="module-suggestion-title">
      <header className="post-modal-header"><h2 id="module-suggestion-title">New module suggestion</h2><button type="button" className="post-modal-close" aria-label="Close suggestion" onClick={cancel} disabled={busy}><X size={18} /></button></header>
      {!signedIn ? <div className="module-suggestion-success"><p>Please sign in to suggest a module.</p><button type="button" className="primary-button" onClick={onRegister}>Sign up</button></div> : success ? <div className="module-suggestion-success" role="status"><p>Thank you! Your suggestion was sent to the KOMMUNITY team.</p><button type="button" className="primary-button" onClick={onClose}>Close</button></div> : <form className="module-suggestion-form" onSubmit={submit}>
        <label htmlFor="module-suggestion-name">Module name</label>
        <input ref={nameRef} id="module-suggestion-name" value={name} onChange={event => setName(event.target.value)} maxLength={60} placeholder="e.g. Health Clinics" aria-invalid={nameInvalid} aria-describedby={nameInvalid ? 'module-name-error' : undefined} disabled={busy} required />
        {nameInvalid && <span className="field-error" id="module-name-error" aria-live="polite">Name must be 3–60 characters.</span>}
        <label htmlFor="module-suggestion-description">Description</label>
        <textarea id="module-suggestion-description" value={description} onChange={event => setDescription(event.target.value)} maxLength={1000} rows={5} placeholder="What would this module do, and who would use it?" aria-invalid={descriptionInvalid} aria-describedby="module-description-counter module-description-error" disabled={busy} required />
        <small id="module-description-counter" aria-live="polite">{trimmedDescription.length}/1,000 characters · {1000 - trimmedDescription.length} remaining</small>
        {descriptionInvalid && <span className="field-error" id="module-description-error" aria-live="polite">Description must be 20–1,000 characters.</span>}
        {error && <p className="module-suggestion-error" role="alert">{error}</p>}
        <div className="module-suggestion-actions"><button type="button" className="outline-button" onClick={cancel} disabled={busy}>Cancel</button><button type="submit" className="primary-button" disabled={!valid || busy}>{busy && <span className="suggestion-spinner" aria-hidden="true" />}{busy ? 'Submitting…' : 'Submit suggestion'}</button></div>
      </form>}
    </section>
  </div>;
}
