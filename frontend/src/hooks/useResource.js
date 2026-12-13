import {useEffect,useState} from 'react';
// Ignore stale responses when navigation or a pagination change supersedes a request.
export function useResource(load){
  const [key,setKey]=useState(0),[state,setState]=useState({loading:true,data:null,error:null});
  useEffect(()=>{let active=true;const controller=new AbortController();setState({loading:true,data:null,error:null});Promise.resolve().then(()=>load(controller.signal)).then(data=>{if(active)setState({loading:false,data,error:null})}).catch(error=>{if(active)setState({loading:false,data:null,error})});return()=>{active=false;controller.abort()};},[load,key]);
  return {...state,refresh:()=>setKey(k=>k+1)};
}
