import { useEffect, useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { Navigate, useLocation, useNavigate } from 'react-router';
import Workspace from './Workspace';
import AuthPage from './AuthPage';
import { api, ApiError } from './api';
import type { Admin } from './api';

type Setup = {setupRequired:boolean; portfolioDemo:boolean};
// One reset per full page load. A shared promise also handles React StrictMode safely.
let initialReset: Promise<unknown> | undefined;
function prepareDemo() {
  if (!initialReset) {
    sessionStorage.removeItem('mediflow-checkout');
    sessionStorage.removeItem('mediflow-cart');sessionStorage.removeItem('mediflow-held');
    initialReset=api('/demo/reset','POST').catch(error=>{initialReset=undefined;throw error;});
  }
  return initialReset;
}
export default function App() {
  const client=useQueryClient(), location=useLocation(), navigate=useNavigate();
  const [logoutError,setLogoutError]=useState('');
  const session=useQuery({queryKey:['session'], queryFn:async()=>{
    try {
      const mode=await api<Setup>('/auth/setup');
      const admin=await api<Admin>('/auth/me');
      if(mode.portfolioDemo)await prepareDemo();
      return admin;
    } catch(e){if(e instanceof ApiError&&e.status===401){initialReset=undefined;return null;}throw e;}
  }, retry:false,refetchInterval:30000});
  const setup=useQuery({queryKey:['auth-setup'],queryFn:()=>api<Setup>('/auth/setup'),retry:false,refetchInterval:30000});
  useEffect(()=>{const expired=()=>{void client.invalidateQueries({queryKey:['session']});};window.addEventListener('mediflow-session-expired',expired);return()=>window.removeEventListener('mediflow-session-expired',expired);},[client]);
  const authenticated=async(admin:Admin)=>{
    await client.cancelQueries({queryKey:['session']});
    if(setup.data?.portfolioDemo)await prepareDemo();
    client.removeQueries({queryKey:['workspace']});client.setQueryData(['session'],admin);
    client.removeQueries({queryKey:['pos-returns']});client.removeQueries({queryKey:['pos-report']});
    client.setQueryData(['auth-setup'],{setupRequired:false,portfolioDemo:setup.data?.portfolioDemo??false});
    setLogoutError('');navigate('/',{replace:true});
  };
  const logout=async()=>{setLogoutError('');try{
    await api('/auth/logout','POST');await client.cancelQueries({queryKey:['session']});await client.cancelQueries({queryKey:['workspace']});
    client.removeQueries({queryKey:['workspace']});client.setQueryData(['session'],null);initialReset=undefined;
    client.removeQueries({queryKey:['pos-returns']});client.removeQueries({queryKey:['pos-report']});
    sessionStorage.removeItem('mediflow-checkout');
    sessionStorage.removeItem('mediflow-cart');sessionStorage.removeItem('mediflow-held');navigate('/login',{replace:true});
  }catch(e){setLogoutError(e instanceof Error?e.message:'Logout failed. Please retry.');}};
  if(session.isPending||setup.isPending)return <main className="auth-loading"><div className="spinner"/><h2>Opening your pharmacy…</h2></main>;
  if(session.isError||setup.isError)return <main className="auth-loading"><h2>Connect your Java backend</h2><p>{session.error?.message||setup.error?.message}</p><button className="primary" onClick={()=>{void session.refetch();void setup.refetch();}}>Try again</button></main>;
  if(session.data){if(location.pathname==='/login'||location.pathname==='/signup')return <Navigate to="/" replace/>;return <Workspace user={session.data} onLogout={logout} logoutError={logoutError} demo={setup.data?.portfolioDemo??false}/>;}
  if(!['/login','/signup'].includes(location.pathname)||(setup.data?.portfolioDemo&&location.pathname==='/signup'))return <Navigate to="/login" replace/>;
  return <AuthPage key={location.pathname} signup={location.pathname==='/signup'} setupRequired={setup.data?.setupRequired??false} demo={setup.data?.portfolioDemo??false} onAuthenticated={authenticated}/>;
}
