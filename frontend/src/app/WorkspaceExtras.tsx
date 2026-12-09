import { useEffect, useRef } from 'react';
import { createPortal } from 'react-dom';
import { NavLink } from 'react-router';
import { available, money, today } from './api';
import type { Batch, Medicine } from './api';

export function Confirmation({title,description,confirm,cancel,label='Confirm'}:{title:string;description:string;confirm:()=>void;cancel:()=>void;label?:string}) {
  const ref=useRef<HTMLDialogElement>(null);
  useEffect(()=>{const el=ref.current;el?.showModal();return()=>el?.close();},[]);
  return createPortal(<dialog ref={ref} className="modal" aria-label={title} onCancel={cancel}><div className="modal-head"><h2>{title}</h2><button className="icon-button" aria-label="Close dialog" onClick={cancel}>×</button></div><p className="form-note">{description}</p><div className="modal-actions"><button className="secondary" autoFocus onClick={cancel}>Keep working</button><button className="primary" onClick={confirm}>{label}</button></div></dialog>,document.querySelector('.app-shell')||document.body);
}

export function InventoryHealth({medicines,batches}:{medicines:Medicine[];batches:Batch[]}) {
  const date=today(),limit=new Date(date+'T00:00:00Z');limit.setUTCDate(limit.getUTCDate()+30);
  const soon=limit.toISOString().slice(0,10);
  const expired=batches.filter(b=>b.quantity>0&&b.expiryDate<date);
  const near=batches.filter(b=>b.quantity>0&&b.expiryDate>=date&&b.expiryDate<=soon);
  const empty=medicines.filter(m=>m.active&&available(m,batches)===0);
  const worth=batches.filter(b=>b.expiryDate>=date&&medicines.some(m=>m.id===b.medicineId&&m.active)).reduce((sum,b)=>sum+b.quantity*Number(b.purchasePrice),0);
  return <section className="panel inventory-health"><div className="panel-head"><div><h2>Inventory health</h2><p>Current stock position · purchase-cost valuation</p></div><NavLink to="/stock" className="text-link">Review batches →</NavLink></div><div className="health-metrics"><div><span>Sellable stock cost</span><strong>{money(worth)}</strong><small>Unexpired stock of active medicines</small></div><div><span>Out of stock</span><strong>{empty.length}</strong><small>Active medicines with no sellable units</small></div><div><span>Expired units</span><strong>{expired.reduce((sum,b)=>sum+b.quantity,0)}</strong><small>Blocked from checkout</small></div></div>{near.length>0&&<div className="expiry-list"><h3>Expiring within 30 days</h3>{near.slice(0,5).map(b=><div key={b.id}><span><strong>{medicines.find(m=>m.id===b.medicineId)?.name}</strong><small>Batch {b.batchNumber} · {b.quantity} units</small></span><span className="badge amber">{b.expiryDate}</span></div>)}</div>}{expired.length>0&&<p className="inline-error">{expired.length} expired batches need review. Use Inventory to record any removal with a reason.</p>}</section>;
}

export function ConnectionNotice() {
  const ref=useRef<HTMLDivElement>(null);
  useEffect(()=>{const update=()=>{if(ref.current)ref.current.hidden=navigator.onLine;};update();window.addEventListener('online',update);window.addEventListener('offline',update);return()=>{window.removeEventListener('online',update);window.removeEventListener('offline',update);};},[]);
  return <div ref={ref} hidden className="offline-notice" role="alert">You are offline. Reconnect before billing. If checkout confirmation is pending, retry the same bill once connected.</div>;
}
