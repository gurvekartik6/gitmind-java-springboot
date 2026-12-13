import {request} from './client';
const root='/api/v1', repo=id=>`${root}/repositories/${encodeURIComponent(id)}`;
const q=values=>new URLSearchParams(Object.entries(values).filter(([,v])=>v!==undefined&&v!==''));
const post=(path,body)=>request(path,{method:'POST',body});
export const api={
  health:()=>request(root+'/health'),profile:()=>request(root+'/github/profile'),settings:()=>request(root+'/settings'),
  available:(page,size,signal)=>request(root+'/github/repositories?'+q({page,size}),{signal}),
  repositories:()=>request(root+'/repositories'),connect:repositoryId=>post(root+'/repositories',{repositoryId}),disconnect:id=>request(repo(id),{method:'DELETE'}),
  detail:id=>request(repo(id)),tree:(id,ref)=>request(repo(id)+'/tree?'+q({ref})),file:(id,path,ref)=>request(repo(id)+'/file?'+q({path,ref})),
  commits:(id,page)=>request(repo(id)+'/commits?'+q({page})),branches:(id,page)=>request(repo(id)+'/branches?'+q({page})),
  index:id=>post(repo(id)+'/index',{consent:true}),indexStatus:id=>request(repo(id)+'/index'),summary:id=>post(repo(id)+'/summary',{consent:true}),
  search:(id,query)=>post(repo(id)+'/search',{query,consent:true}),chat:(id,message)=>post(repo(id)+'/chat',{message,consent:true}),history:id=>request(repo(id)+'/chat'),
  plan:(repositoryId,goal)=>post(root+'/agent/plan',{repositoryId,goal,consent:true}),propose:(repositoryId,operation,payload)=>post(root+'/approvals',{repositoryId,operation,payload}),
  approvals:()=>request(root+'/approvals'),decide:(id,decision)=>post(root+'/approvals/'+encodeURIComponent(id),{decision}),audit:()=>request(root+'/audit')
};
