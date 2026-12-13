package com.GitMind.backend.repository;
import com.GitMind.backend.auth.IdentityService.Identity;
import com.GitMind.backend.common.ApiException;
import com.GitMind.backend.github.GitHubClient;
import com.GitMind.backend.github.GitHubClient.Repository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.UUID;
@Service
public class RepositoryService {
    public record Access(RepositoryStore.Connected connected,Repository remote) {}
    private final RepositoryStore store;private final GitHubClient github;private final TransactionTemplate tx;
    public RepositoryService(RepositoryStore store,GitHubClient github,TransactionTemplate tx){this.store=store;this.github=github;this.tx=tx;}
    public Access access(Identity user,UUID id){var local=store.require(user,id);var remote=github.byId(user.token(),local.githubId());if(remote.id()!=local.githubId())throw ApiException.missing();return new Access(local,remote);}
    public RepositoryStore.Connected connect(Identity user,long id){
        if(id<=0)throw ApiException.bad("Invalid GitHub repository ID.");var remote=github.byId(user.token(),id);
        if(remote.id()!=id||remote.defaultBranch().isBlank())throw ApiException.missing();
        // Public metadata alone does not confer write authority; all writes recheck provider permissions.
        return tx.execute(s->{var connected=store.connect(user,remote);store.audit(user,"CONNECT",remote.fullName());return connected;});
    }
    public void disconnect(Identity user,UUID id){tx.executeWithoutResult(s->{var repo=store.require(user,id);store.disconnect(user,id);store.audit(user,"DISCONNECT",repo.fullName());});}
}
