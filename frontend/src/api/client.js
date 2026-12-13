const base = (import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/$/, '');
export const loginUrl = base + '/api/auth/login';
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
  const data=(response.headers.get('content-type')||'').includes('json')?await response.json():null;
  if(!response.ok){const error=new Error(data?.detail||`Request failed (${response.status})`);error.status=response.status;throw error;}
  return data;
}
export const auth={me:()=>request('/api/auth/me'),logout:()=>request('/api/auth/logout',{method:'POST'})};
