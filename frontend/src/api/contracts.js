// Proposed contracts for P02 onward. Not implemented by the current backend.
import { request } from './client';
const root = '/api/v1';
const repo = id => root + '/repositories/' + encodeURIComponent(id);
export const api = {
 repositories: () => request(root + '/repositories'),
 available: () => request(root + '/github/repositories'),
 connect: repositoryId => request(root + '/repositories', {method:'POST',body:JSON.stringify({repositoryId})}),
 disconnect: id => request(repo(id),{method:'DELETE'}),
 tree: id => request(repo(id) + '/tree'),
 file: (id,path) => request(repo(id) + '/file?path=' + encodeURIComponent(path)),
 commits: id => request(repo(id) + '/commits'),
 index: id => request(repo(id) + '/index',{method:'POST'}),
 summary: id => request(repo(id) + '/summary'),
 chat: (id,message) => request(repo(id) + '/chat',{method:'POST',body:JSON.stringify({message})}),
 search: (id,query) => request(repo(id) + '/search?q=' + encodeURIComponent(query)),
 approvals: () => request(root + '/approvals'),
 decide: (id,decision) => request(root + '/approvals/' + encodeURIComponent(id),{method:'POST',body:JSON.stringify({decision})}),
 audit: () => request(root + '/audit'),
 githubProfile: () =>
     request(root + '/github/profile'),
};
