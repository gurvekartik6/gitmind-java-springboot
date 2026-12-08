import {useCallback,useEffect,useState} from 'react';
export function useResource(load) {
 const [state,setState] = useState({loading:true,data:null,error:null});
 const refresh = useCallback(async () => {
  setState(s=>({...s,loading:true,error:null}));
  try { const data=await load(); setState({loading:false,data,error:null}); }
  catch(error){setState({loading:false,data:null,error});}
 },[load]);
 useEffect(()=>{refresh();},[refresh]);
 return {...state,refresh};
}
