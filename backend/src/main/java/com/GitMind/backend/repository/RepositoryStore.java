package com.GitMind.backend.repository;
import com.GitMind.backend.auth.IdentityService.Identity;
import com.GitMind.backend.common.ApiException;
import com.GitMind.backend.github.GitHubClient.Repository;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.OffsetDateTime;
import java.util.*;
@org.springframework.stereotype.Repository
public class RepositoryStore {
    public record Connected(UUID id,long githubId,String fullName,String name,String description,String language,String defaultBranch,boolean privateRepository,OffsetDateTime connectedAt,OffsetDateTime indexedAt,String indexCommit) {}
    private final JdbcTemplate db;
    public RepositoryStore(JdbcTemplate db){this.db=db;}
    private static final org.springframework.jdbc.core.RowMapper<Connected> MAPPER=(r,i)->new Connected(r.getObject("id",UUID.class),r.getLong("github_id"),r.getString("full_name"),r.getString("name"),r.getString("description"),r.getString("language"),r.getString("default_branch"),r.getBoolean("private_repository"),r.getObject("connected_at",OffsetDateTime.class),r.getObject("indexed_at",OffsetDateTime.class),r.getString("index_commit"));
    public List<Connected> list(Identity user){return db.query("SELECT * FROM connected_repositories WHERE user_id=? ORDER BY connected_at DESC LIMIT 500",MAPPER,user.id());}
    public Connected require(Identity user,UUID id){return db.query("SELECT * FROM connected_repositories WHERE user_id=? AND id=?",MAPPER,user.id(),id).stream().findFirst().orElseThrow(ApiException::missing);}
    public Connected connect(Identity user,Repository repo){
        return db.query("""
            INSERT INTO connected_repositories(id,user_id,github_id,full_name,name,description,language,default_branch,private_repository)
            VALUES(?,?,?,?,?,?,?,?,?) ON CONFLICT(user_id,github_id) DO UPDATE SET full_name=excluded.full_name,name=excluded.name,description=excluded.description,language=excluded.language,default_branch=excluded.default_branch,private_repository=excluded.private_repository RETURNING *
            """,MAPPER,UUID.randomUUID(),user.id(),repo.id(),repo.fullName(),repo.name(),repo.description(),repo.language(),repo.defaultBranch(),repo.privateRepository()).getFirst();
    }
    public void disconnect(Identity user,UUID id){if(db.update("DELETE FROM connected_repositories WHERE user_id=? AND id=?",user.id(),id)==0)throw ApiException.missing();}
    public void audit(Identity user,String action,String detail){db.update("INSERT INTO audit_events(id,user_id,action,detail) VALUES(?,?,?,?)",UUID.randomUUID(),user.id(),action,detail);}
    public List<Map<String,Object>> audit(Identity user){return db.queryForList("SELECT id,action,detail,created_at FROM audit_events WHERE user_id=? ORDER BY created_at DESC LIMIT 100",user.id());}
}
