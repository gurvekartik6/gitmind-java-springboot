const base = (import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/$/, '');
export const loginUrl = base + '/api/auth/login';
export async function request(path, options = {}) {
  const method = options.method || 'GET';
  const headers = { Accept: 'application/json', ...options.headers };
  if (!['GET','HEAD','OPTIONS'].includes(method)) {
    const csrf = await request('/api/auth/csrf');
    if (!csrf?.headerName || !csrf?.token) throw new Error('CSRF token unavailable.');
    headers[csrf.headerName] = csrf.token;
  }
  if (options.body) headers['Content-Type'] = 'application/json';
  const response = await fetch(base + path, { ...options, headers, credentials: 'include', signal: options.signal || AbortSignal.timeout(15000) });
  const type = response.headers.get('content-type') || '';
  const data = type.includes('json') ? await response.json() : null;
  if (!response.ok) {
    const error = new Error(data?.detail || data?.message || 'Request failed (' + response.status + ')');
    error.status = response.status; throw error;
  }
  return data;
}
export const auth = { me: () => request('/api/auth/me'), logout: () => request('/api/auth/logout', {method:'POST'}), health: () => request('/api/v1/health') };
