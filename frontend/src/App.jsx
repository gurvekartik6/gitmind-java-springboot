import {useState,useEffect,useCallback,useRef} from 'react';
import {auth} from './api/client';
import {useResource} from './hooks/useResource';
import Status from './components/Status';
import Shell from './components/Shell';
import Landing from './pages/Landing';
import Dashboard from './pages/Dashboard';
import Repositories from './pages/Repositories';
import Explorer from './pages/Explorer';
import Assistant from './pages/Assistant';
import Agent from './pages/Agent';
import Approvals from './pages/Approvals';
import Audit from './pages/Audit';
import Settings from './pages/Settings';

const pages=['dashboard','repositories','explorer','search','chat','agent','approvals','audit','settings'];
const route=()=>{const p=location.hash.slice(2);return pages.includes(p)?p:'dashboard'};

export default function App(){
  const session=useResource(auth.me);
  const [page,setPage]=useState(route);
  const [signedInBefore,setSignedInBefore]=useState(()=>sessionStorage.getItem('gitmind.signedIn')==='1');
  const [logoutBusy,setLogoutBusy]=useState(false);
  const refreshRef=useRef(session.refresh);
  refreshRef.current=session.refresh;

  useEffect(()=>{
    const change=()=>setPage(route());
    // A provider API can return 401 even when our local session still exists.
    // Check once without unmounting the workspace; only refresh the auth gate if it has expired.
    let checking=false;
    let active=true;
    const unauthorized=async()=>{
      if(checking)return;
      checking=true;
      try{await auth.me();}
      catch(error){if(active&&error.status===401)refreshRef.current();}
      finally{checking=false;}
    };
    window.addEventListener('hashchange',change);
    window.addEventListener('gitmind:unauthorized',unauthorized);
    return ()=>{
      active=false;
      window.removeEventListener('hashchange',change);
      window.removeEventListener('gitmind:unauthorized',unauthorized);
    };
  },[]);
  useEffect(()=>{
    if(session.data){
      sessionStorage.setItem('gitmind.signedIn','1');
      setSignedInBefore(true);
    }
  },[session.data,session.error]);

  const navigate=useCallback(p=>{location.hash='/'+p;setPage(p)},[]);
  async function logout(){
    setLogoutBusy(true);
    try{
      await auth.logout();
      sessionStorage.removeItem('gitmind.signedIn');
      setSignedInBefore(false);
      location.hash='';
      session.refresh();
    }finally{setLogoutBusy(false)}
  }

  if(logoutBusy||session.loading)return <Status loading/>;
  if(!session.data){
    // Only a confirmed 401 means the user is signed out. Network/5xx failures get a retry screen.
    if(session.error?.status!==401)return <div className="landing"><main className="panel"><h2>Unable to verify your session</h2><p className="error" role="alert">{session.error?.message||'Backend unavailable.'}</p><button onClick={session.refresh}>Retry session</button></main></div>;
    return <Landing error={signedInBefore||pages.includes(location.hash.slice(2))?session.error.message:null} retry={session.refresh}/>;
  }
  const user=session.data;
  const views={dashboard:<Dashboard user={user} navigate={navigate}/>,repositories:<Repositories/>,explorer:<Explorer/>,search:<Assistant key="search" search/>,chat:<Assistant key="chat"/>,agent:<Agent/>,approvals:<Approvals/>,audit:<Audit/>,settings:<Settings user={user}/>};
  return <Shell page={page} navigate={navigate} user={user} logout={logout}>{views[page]}</Shell>;
}
