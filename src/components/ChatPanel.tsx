import { Client, type IMessage } from '@stomp/stompjs';
import { useEffect, useRef, useState, type FormEvent } from 'react';
import { Send, Users, X } from 'lucide-react';
import { HighlightedText } from './HighlightedText';

type ChatMessage = { id: string; userId: number; userName: string; text: string; sentAt: string };

export function ChatPanel({ open, userId, userName, onClose }: { open: boolean; userId: number; userName: string; onClose: () => void }) {
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [text, setText] = useState('');
  const [connected, setConnected] = useState(false);
  const [error, setError] = useState('');
  const client = useRef<Client | null>(null);
  const list = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!open) return;
    const stomp = new Client({
      brokerURL: `${location.protocol === 'https:' ? 'wss' : 'ws'}://${location.host}/ws`,
      reconnectDelay: 3000,
      onConnect: () => {
        setConnected(true);
        setError('');
        stomp.subscribe('/topic/chat', (frame: IMessage) => {
          try {
            const incoming = JSON.parse(frame.body) as ChatMessage;
            setMessages(previous => [...previous, incoming].slice(-100));
          } catch { setError('Received an invalid chat message.'); }
        });
      },
      onDisconnect: () => setConnected(false),
      onWebSocketClose: () => setConnected(false),
      onWebSocketError: () => setError('Chat connection unavailable; reconnecting.'),
    });
    client.current = stomp;
    stomp.activate();
    return () => {
      setConnected(false);
      client.current = null;
      void stomp.deactivate();
    };
  }, [open]);

  useEffect(() => { list.current?.scrollTo({ top: list.current.scrollHeight, behavior: 'smooth' }); }, [messages]);

  const send = (event: FormEvent) => {
    event.preventDefault();
    const message = text.trim();
    if (!message || !client.current?.connected) return;
    client.current.publish({ destination: '/app/chat.send', body: JSON.stringify({ userId, userName, text: message }) });
    setText('');
  };

  if (!open) return null;
  return <section className="chat-window" aria-label="Community chat">
    <header><div className="chat-title"><Users size={18} /><div><b>Community chat</b><small>{connected ? 'Connected · live room' : 'Connecting…'}</small></div></div><button aria-label="Close chat" onClick={onClose}><X size={18} /></button></header>
    <div className="chat-messages" ref={list} aria-live="polite">
      {messages.length === 0 && <p className="chat-system"><span>💬</span><p>Welcome to the community chat. Messages appear here for everyone connected.</p></p>}
      {messages.map(message => <div key={message.id} className={`chat-bubble ${message.userId === userId ? 'own-message' : 'system-message'}`}><b>{message.userName}</b><br /><HighlightedText text={message.text}/><small>{new Date(message.sentAt).toLocaleTimeString()}</small></div>)}
    </div>
    {error && <p role="status" className="chat-transport">{error}</p>}
    <form className="chat-compose" onSubmit={send}><input aria-label="Message" value={text} onChange={e => setText(e.target.value)} maxLength={1000} placeholder={connected ? 'Write a message…' : 'Waiting for chat…'} disabled={!connected} /><button className="chat-send" aria-label="Send message" disabled={!connected || !text.trim()}><Send size={15} /></button></form>
    <div className="chat-transport">Messages are live and not stored after disconnect.</div>
  </section>;
}
