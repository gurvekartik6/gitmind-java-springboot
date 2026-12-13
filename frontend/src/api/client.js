const base = (import.meta.env.VITE_API_URL || (import.meta.env.DEV ? '' : 'http://localhost:8080')).replace(/\/$/, '');
// Start directly at Spring Security's OAuth authorization endpoint.
export const loginUrl = base + '/oauth2/authorization/github';
// Authentication is an HttpOnly session cookie; never store OAuth tokens in browser storage.
export async function request(path, {method='GET',body,signal}={}) {
  const headers = {Accept:'application/json'};
  if (!['GET','HEAD'].includes(method)) {
    const csrf = await request('/api/auth/csrf');
    headers[csrf.headerName]=csrf.token;
  }
  if(body!==undefined) headers['Content-Type']='application/json';
  const timeout=AbortSignal.timeout(120000);
  const response=await fetch(base+path,{method,headers,body:body===undefined?undefined:JSON.stringify(body),credentials:'include',cache:'no-store',signal:signal?AbortSignal.any([signal,timeout]):timeout});
  const type=response.headers.get('content-type')||'';
  const data=type.includes('json')?await response.json():null;
  if(response.ok && response.status!==204 && !type.includes('json')) throw new Error('Expected GitMind API JSON. Check the backend URL and running application.');
  if(!response.ok){if(response.status===401 && path!=='/api/auth/me') window.dispatchEvent(new Event('gitmind:unauthorized'));const error=new Error(data?.detail||(response.status===404?`GitMind endpoint not found: ${path}. Check the running backend and API URL.`:`Request failed (${response.status})`));error.status=response.status;throw error;}
  return data;
}
export const auth={me:signal=>request('/api/auth/me',{signal}),logout:()=>request('/api/auth/logout',{method:'POST'})};
