package com.gitmind.agent;

import com.gitmind.ai.CodePolicy;
import com.gitmind.auth.IdentityService.Identity;
import com.gitmind.common.ApiException;
import com.gitmind.repository.RepositoryService;
import org.springframework.stereotype.Service;
import java.util.UUID;

/** Authorizes repository access before invoking the credential-free planning graph. */
@Service
public class AgentService {
    private final RepositoryService repositories;
    private final AgentWorkflow workflow;

    public AgentService(RepositoryService repositories, AgentWorkflow workflow) {
        this.repositories = repositories;
        this.workflow = workflow;
    }

    public Object plan(Identity user, UUID id, String goal, boolean consent) {
        if (id == null || !consent || goal == null || goal.isBlank() || goal.length() > 2000 || !CodePolicy.safe(goal))
            throw ApiException.bad("Provide a valid goal and confirm AI processing.");
        var repository = repositories.access(user, id).remote();
        // The graph cannot execute writes. ApprovalService independently validates and executes approved proposals.
        return workflow.run(repository.fullName(), repository.defaultBranch(), goal);
    }
}
