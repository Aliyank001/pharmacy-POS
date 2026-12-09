import { useState } from 'react';
import type { FormEvent } from 'react';
import { Link } from 'react-router';
import { api } from './api';
import type { Admin } from './api';

export default function AuthPage({signup, setupRequired, demo, onAuthenticated}: {signup:boolean; setupRequired:boolean; demo:boolean; onAuthenticated:(admin:Admin)=>void|Promise<void>}) {
  const [form,setForm] = useState({name:'',email:demo?'demo@mediflow.local':'',cnic:'',password:demo?'Demo123!':'',confirmPassword:''});
  const [error,setError] = useState(''),[busy,setBusy]=useState(false),[showPassword,setShowPassword]=useState(false);
  const set=(key:keyof typeof form,value:string)=>setForm(f=>({...f,[key]:value}));
  const startDemo=async()=>{
    if(busy)return;
    setBusy(true);setError('');
    try {
      const admin=await api<Admin>('/auth/login','POST',{email:'demo@mediflow.local',password:'Demo123!'});
      await onAuthenticated(admin);
    } catch(e){setError(e instanceof Error?e.message:'Unable to open the demo. Please try again.');}
    finally{setBusy(false);}
  };
  const submit=async(event:FormEvent)=>{
    event.preventDefault(); if(busy)return;setError('');
    if(signup) {
      const cnic=form.cnic.trim();
      if(!/^(?:[1-9][0-9]{12}|[1-9][0-9]{4}-[0-9]{7}-[0-9])$/.test(cnic)||new Set(cnic.replaceAll('-','')).size===1){setError('Enter a valid 13-digit CNIC or XXXXX-XXXXXXX-X.');return;}
      if(form.password!==form.confirmPassword){setError('Passwords do not match.');return;}
      if(form.password.length<8||form.password.length>64||!/[a-z]/.test(form.password)||!/[A-Z]/.test(form.password)||!/[0-9]/.test(form.password)||! /[^a-zA-Z0-9\s]/.test(form.password)||/\s/.test(form.password)){setError('Use 8–64 characters with uppercase, lowercase, a number and a symbol, without spaces.');return;}
    }
    setBusy(true);
    try {const admin=await api<Admin>(signup?'/auth/signup':'/auth/login','POST',signup?form:{email:form.email,password:form.password});setForm({...form,password:'',confirmPassword:'',cnic:''});await onAuthenticated(admin);}
    catch(e){setError(e instanceof Error?e.message:'Unable to sign in.');}
    finally{setBusy(false);}
  };
  const closed=signup&&!setupRequired;
  if(demo)return <main className="auth-loading"><section className="auth-card demo-entry"><span className="badge green">INTERACTIVE JAVA PORTFOLIO</span><h2>Try MediFlow Pharmacy POS</h2><p className="auth-intro">Explore a working pharmacy with 8 sample medicines and 5 previous bills. Select a medicine, complete a cash sale and print a receipt.</p><button className="primary auth-submit" disabled={busy} onClick={()=>void startDemo()}>{busy?'Opening your demo…':'Open demo account →'}</button>{error&&<p className="inline-error" role="alert">{error}</p>}<p className="auth-switch">No signup, CNIC or personal details required.</p><div className="auth-local"><span>◉</span><p>Your workspace is temporary and separate from other visitors. Refresh restores the sample data. Changes are not saved to a database.</p></div><details className="demo-login-details"><summary>Demo login details</summary><p>Email: <code>demo@mediflow.local</code></p><p>Password: <code>Demo123!</code></p></details><p className="auth-switch"><a href="https://github.com/Aliyank001/pharmacy-POS" target="_blank" rel="noopener noreferrer">View Java project on GitHub ↗</a></p></section></main>;
  return <div className="auth-shell"><aside className="auth-story"><Link to="/login" className="brand"><span className="brand-icon">✚</span><span>MediFlow<small>PHARMACY WORKSPACE</small></span></Link><div className="auth-story-copy"><p className="eyebrow">YOUR PHARMACY. IN GOOD HANDS.</p><h1>One workspace.<br/>A better working day.</h1><p>Keep your medicines organized, your stock accounted for, and every sale connected.</p><div className="auth-feature"><span>✚</span><div><strong>Know your inventory</strong><small>Medicines, batches and expiry in one place.</small></div></div><div className="auth-feature"><span>▦</span><div><strong>Make every checkout count</strong><small>Accurate bills and a record of every unit.</small></div></div></div><p className="auth-footnote">Java Spring Boot · React · Single pharmacy</p></aside><main className="auth-main"><div className="auth-card"><span className="badge green">{demo?"PORTFOLIO DEMO":"ADMIN WORKSPACE"}</span><h2>{demo?'Try the pharmacy demo':closed?'Your admin account is ready':signup?'Create your admin account':'Welcome back.'}</h2><p className="auth-intro">{demo?'Explore medicines, inventory and billing with sample data. Refresh any time to start over.':closed?'An admin is already registered for this pharmacy. Sign in to continue.':signup?'Set up the first admin for your pharmacy. Signup closes once the account is created.':'Sign in to manage your pharmacy and pick up where you left off.'}</p>{demo&&<div className="demo-credentials"><strong>Public demo login</strong><p>Email: <code>demo@mediflow.local</code></p><p>Password: <code>Demo123!</code></p></div>}{closed?<Link className="primary auth-submit" to="/login">Go to login →</Link>:<form onSubmit={submit}>{error&&<p className="inline-error" role="alert">{error}</p>}{signup&&<label>Full name<input autoComplete="name" required minLength={2} maxLength={100} value={form.name} onChange={e=>set('name',e.target.value)} placeholder="Your full name"/></label>}<label>Email address<input type="email" autoComplete="username" required maxLength={254} value={form.email} onChange={e=>set('email',e.target.value)} placeholder="admin@example.com"/></label>{signup&&<label>CNIC<input aria-label="CNIC" inputMode="numeric" autoComplete="off" required maxLength={15} value={form.cnic} onChange={e=>set('cnic',e.target.value)} placeholder="12345-1234567-1" aria-describedby="cnic-help"/><small id="cnic-help" className="auth-help">13 digits, with or without hyphens. Format validation only.</small></label>}<label>Password<div className="password-field"><input aria-label="Password" type={showPassword?'text':'password'} autoComplete={signup?'new-password':'current-password'} required minLength={signup?8:undefined} maxLength={64} value={form.password} onChange={e=>set('password',e.target.value)} placeholder={signup?'Create a strong password':'Enter your password'}/><button type="button" onClick={()=>setShowPassword(!showPassword)} aria-label={showPassword?'Hide password':'Show password'}>{showPassword?'Hide':'Show'}</button></div>{signup&&<small className="auth-help">8–64 characters: uppercase, lowercase, number and symbol. No spaces.</small>}</label>{signup&&<label>Confirm password<input type={showPassword?'text':'password'} autoComplete="new-password" required maxLength={64} value={form.confirmPassword} onChange={e=>set('confirmPassword',e.target.value)} placeholder="Enter the password again"/></label>}<button className="primary auth-submit" disabled={busy}>{busy?'Please wait…':signup?'Create admin account →':demo?'Try demo →':'Log in →'}</button></form>}<p className="auth-switch">{demo?<span>No signup or personal details required.</span>:signup?<><span>Already have an account? </span><Link to="/login">Log in</Link></>:setupRequired?<><span>First time here? </span><Link to="/signup">Create admin account</Link></>:<span>Signup is closed. Use the registered admin account.</span>}</p><div className="auth-local"><span>◉</span><p>{demo?'Temporary sandbox. Nothing is saved to a database. Refresh resets only your sample workspace.':'Accounts and pharmacy data stay saved after restart. Use synthetic details for testing.'}</p></div></div></main></div>;
}





