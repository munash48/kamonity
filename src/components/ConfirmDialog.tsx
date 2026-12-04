import { createContext, useCallback, useContext, useEffect, useRef, useState, type ReactNode } from 'react';
import { AlertTriangle } from 'lucide-react';

type ConfirmOptions = {
  title: string;
  message: string;
  confirmLabel?: string;
  cancelLabel?: string;
  danger?: boolean;
};
type PendingConfirm = ConfirmOptions & { resolve: (accepted: boolean) => void };
const ConfirmContext = createContext<((options: ConfirmOptions) => Promise<boolean>) | null>(null);

export function ConfirmProvider({ children }: { children: ReactNode }) {
  const [pending, setPending] = useState<PendingConfirm | null>(null);
  const pendingRef = useRef<PendingConfirm | null>(null);
  pendingRef.current = pending;
  const confirm = useCallback((options: ConfirmOptions) => new Promise<boolean>((resolve) => {
    setPending({ ...options, resolve });
  }), []);
  const finish = useCallback((accepted: boolean) => {
    const current = pendingRef.current;
    if (!current) return;
    pendingRef.current = null;
    setPending(null);
    current.resolve(accepted);
  }, []);

  useEffect(() => {
    if (!pending) return;
    const previous = document.activeElement as HTMLElement | null;
    const focusTimer = window.setTimeout(() => document.querySelector<HTMLElement>('.confirm-dialog button:not(:disabled)')?.focus(), 0);
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') { event.preventDefault(); finish(false); }
      if (event.key === 'Tab') {
        const buttons = Array.from(document.querySelectorAll<HTMLElement>('.confirm-dialog button:not(:disabled)'));
        if (buttons.length < 2) return;
        if (event.shiftKey && document.activeElement === buttons[0]) { event.preventDefault(); buttons[buttons.length - 1].focus(); }
        else if (!event.shiftKey && document.activeElement === buttons[buttons.length - 1]) { event.preventDefault(); buttons[0].focus(); }
      }
    };
    document.addEventListener('keydown', onKeyDown);
    return () => {
      window.clearTimeout(focusTimer);
      document.removeEventListener('keydown', onKeyDown);
      previous?.focus();
    };
  }, [pending, finish]);

  return <ConfirmContext.Provider value={confirm}>
    {children}
    {pending&&<div className="confirm-backdrop" onMouseDown={event=>{if(event.target===event.currentTarget)finish(false);}}>
      <section className="confirm-dialog" role="alertdialog" aria-modal="true" aria-labelledby="confirm-dialog-title" aria-describedby="confirm-dialog-message">
        <div className={`confirm-dialog-icon${pending.danger?' confirm-dialog-icon-danger':''}`}><AlertTriangle size={20}/></div>
        <h2 id="confirm-dialog-title">{pending.title}</h2>
        <p id="confirm-dialog-message">{pending.message}</p>
        <footer><button type="button" className="outline-button" onClick={()=>finish(false)}>{pending.cancelLabel||'Cancel'}</button><button type="button" className={pending.danger?'confirm-danger-button':'primary-button'} onClick={()=>finish(true)}>{pending.confirmLabel||'Confirm'}</button></footer>
      </section>
    </div>}
  </ConfirmContext.Provider>;
}

export function useConfirm() {
  const confirm = useContext(ConfirmContext);
  if (!confirm) throw new Error('useConfirm must be used inside ConfirmProvider');
  return confirm;
}
