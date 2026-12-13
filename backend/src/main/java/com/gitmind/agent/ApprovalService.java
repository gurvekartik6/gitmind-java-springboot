package com.gitmind.agent;
import com.gitmind.auth.IdentityService.Identity;
import com.gitmind.common.ApiException;
import com.gitmind.github.GitHubClient;
import com.gitmind.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.*;
@Service
public class ApprovalService {
    private final JdbcTemplate db;private final RepositoryService repositories;private final RepositoryStore store;private final GitHubClient github;private final ObjectMapper json;private final TransactionTemplate tx;private final boolean writesEnabled;
    public ApprovalService(JdbcTemplate db,RepositoryService repositories,RepositoryStore store,GitHubClient github,ObjectMapper json,TransactionTemplate tx,@Value("${app.github.writes-enabled:false}") boolean writesEnabled){this.db=db;this.repositories=repositories;this.store=store;this.github=github;this.json=json;this.tx=tx;this.writesEnabled=writesEnabled;}
    public boolean enabled(){return writesEnabled;}
    public List<Map<String,Object>> list(Identity user){return db.queryForList("SELECT a.id,a.repository_id,a.operation,a.payload::text AS payload,a.status,a.result::text AS result,a.created_at,a.resolved_at,r.full_name FROM approvals a JOIN connected_repositories r ON r.id=a.repository_id WHERE a.user_id=? ORDER BY a.created_at DESC LIMIT 100",user.id());}
    public Map<String,Object> propose(Identity user,UUID repositoryId,String operation,Map<String,Object> payload){
        if(repositoryId==null)throw ApiException.bad("Repository is required.");var access=repositories.access(user,repositoryId);if(payload==null||operation==null)throw ApiException.bad("Operation and payload required.");
        // Explicit allowlist: arbitrary shell commands, file writes and raw HTTP tools are never executed.
        Map<String,Object> safe=switch(operation){
            case "CREATE_ISSUE"->Map.of("title",field(payload,"title",256),"body",optional(payload,"body",16000));
            case "CREATE_BRANCH"->Map.of("branch",branch(field(payload,"branch",180)),"sha",github.branchCommit(user.token(),access.remote(),branch(field(payload,"base",180))));
            case "CREATE_PULL_REQUEST"->Map.of("title",field(payload,"title",256),"body",optional(payload,"body",16000),"head",branch(field(payload,"head",180)),"base",branch(field(payload,"base",180)));
            default->throw ApiException.bad("Unsupported operation.");};
        UUID id=UUID.randomUUID();tx.executeWithoutResult(s->{db.update("INSERT INTO approvals(id,user_id,repository_id,operation,payload,status) VALUES(?,?,?,?,CAST(? AS jsonb),'PENDING')",id,user.id(),repositoryId,operation,encode(safe));store.audit(user,"PROPOSE_"+operation,access.remote().fullName());});return Map.of("id",id,"status","PENDING","payload",safe);
    }
    public Map<String,Object> decide(Identity user,UUID id,String decision){
        if(!Set.of("APPROVE","REJECT").contains(decision==null?"":decision))throw ApiException.bad("Invalid decision.");
        var row=db.queryForList("SELECT id,repository_id,operation,payload::text AS payload,status FROM approvals WHERE id=? AND user_id=?",id,user.id()).stream().findFirst().orElseThrow(ApiException::missing);
        if(!"PENDING".equals(row.get("status")))throw new ApiException(HttpStatus.CONFLICT,"Proposal is no longer pending.");
        if("REJECT".equals(decision)){tx.executeWithoutResult(s->{if(db.update("UPDATE approvals SET status='REJECTED',resolved_at=now() WHERE id=? AND user_id=? AND status='PENDING'",id,user.id())!=1)throw new ApiException(HttpStatus.CONFLICT,"Proposal already processed.");store.audit(user,"REJECT",id.toString());});return Map.of("status","REJECTED");}
        if(!writesEnabled)throw new ApiException(HttpStatus.FORBIDDEN,"GitHub writes are disabled in configuration.");
        if(user.scopes().stream().noneMatch(s->s.equals("repo")||s.equals("public_repo")))throw new ApiException(HttpStatus.FORBIDDEN,"GitHub write permission is missing. Configure public_repo for public repositories or repo for private repositories, then sign out and authorize GitHub again. Check granted scopes in Settings.");
        var access=repositories.access(user,(UUID)row.get("repository_id"));if(access.remote().privateRepository()&&!user.scopes().contains("repo"))throw new ApiException(HttpStatus.FORBIDDEN,"Private repository write scope required.");
        Map<String,Object> payload=decode((String)row.get("payload"));String operation=(String)row.get("operation");
        if(db.update("UPDATE approvals SET status='EXECUTING' WHERE id=? AND user_id=? AND status='PENDING'",id,user.id())!=1)throw new ApiException(HttpStatus.CONFLICT,"Proposal already processed.");
        // Never automatically retry a write: a network failure can occur after GitHub applied it.
        try{var result=github.write(user.token(),access.remote(),operation,payload);if(result==null)throw new ApiException(HttpStatus.BAD_GATEWAY,"GitHub returned no operation result.");var safe=Map.of("url",result.path("html_url").asText(""),"ref",result.path("ref").asText(""),"number",result.path("number").asInt());tx.executeWithoutResult(s->{db.update("UPDATE approvals SET status='APPROVED',result=CAST(? AS jsonb),resolved_at=now() WHERE id=? AND user_id=?",encode(safe),id,user.id());store.audit(user,"EXECUTE_"+operation,access.remote().fullName());});return Map.of("status","APPROVED","result",safe);}
        catch(Exception e){db.update("UPDATE approvals SET status='FAILED',result=CAST(? AS jsonb),resolved_at=now() WHERE id=? AND user_id=? AND status='EXECUTING'",encode(Map.of("message","Operation outcome may be uncertain. Check GitHub before creating a new proposal.")),id,user.id());store.audit(user,"WRITE_FAILED",id.toString());if(e instanceof ApiException api)throw api;throw new ApiException(HttpStatus.BAD_GATEWAY,"Operation outcome uncertain. Check GitHub.");}
    }
    private String field(Map<String,Object> m,String key,int max){Object v=m.get(key);if(!(v instanceof String s)||s.isBlank()||s.length()>max)throw ApiException.bad("Invalid "+key+".");return s.trim();}
    private String optional(Map<String,Object> m,String key,int max){Object v=m.get(key);if(v==null)return "";if(!(v instanceof String s)||s.length()>max)throw ApiException.bad("Invalid "+key+".");return s;}
    private String branch(String b){if(!b.matches("[A-Za-z0-9][A-Za-z0-9._/-]{0,179}")||b.contains("..")||b.contains("//")||b.endsWith("/")||b.endsWith(".")||Arrays.stream(b.split("/")).anyMatch(x->x.startsWith(".")||x.endsWith(".lock")))throw ApiException.bad("Invalid branch name.");return b;}
    private String encode(Object v){try{return json.writeValueAsString(v);}catch(Exception e){throw new IllegalStateException("Cannot encode operation.");}}
    private Map<String,Object> decode(String v){try{return json.readValue(v,new TypeReference<Map<String,Object>>(){});}catch(Exception e){throw new IllegalStateException("Cannot decode operation.");}}
}
