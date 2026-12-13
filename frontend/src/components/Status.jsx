import {loginUrl} from '../api/client';
export default function Status({loading,error,retry,empty,children}){
 if(loading)return <div className="state" role="status"><span className="spinner"/> Loading data…</div>;
 if(error)return <div className="state error" role="alert"><strong>Unable to complete request</strong><p>{error.message}</p>{retry&&<button onClick={retry}>Retry</button>}{error.status===401&&<a className="button" href={loginUrl}>Reconnect GitHub</a>}</div>;
 if(empty)return <div className="state">No items to display yet.</div>;
 return children;
}
