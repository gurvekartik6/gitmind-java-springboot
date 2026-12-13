package com.gitmind.ai;
import com.gitmind.auth.IdentityService.Identity;
import com.gitmind.common.ApiException;
import com.gitmind.github.GitHubClient;
import com.gitmind.repository.*;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.DependsOn;
import org.springframework.dao.DataAccessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.*;
import java.util.concurrent.*;
@Service
@DependsOn("flywayInitializer")
public class IndexService {
    private static final Logger log = LoggerFactory.getLogger(IndexService.class);
    private record Chunk(String path,int start,int end,String content){}
    private final JdbcTemplate db;private final RepositoryStore store;private final RepositoryService repositories;private final GitHubClient github;private final GeminiClient gemini;private final TransactionTemplate tx;
    private final int maxFiles,maxBytes,maxChunks;
    // Bounded queue for a single-node deployment. OAuth credentials stay in memory, never in the job table.
    private final ThreadPoolExecutor worker=new ThreadPoolExecutor(1,1,0,TimeUnit.SECONDS,new ArrayBlockingQueue<>(4),new ThreadPoolExecutor.AbortPolicy());
    public IndexService(JdbcTemplate db,RepositoryStore store,RepositoryService repositories,GitHubClient github,GeminiClient gemini,TransactionTemplate tx,@Value("${app.index.max-files:40}") int maxFiles,@Value("${app.index.max-file-bytes:64000}") int maxBytes,@Value("${app.index.max-chunks:160}") int maxChunks){this.db=db;this.store=store;this.repositories=repositories;this.github=github;this.gemini=gemini;this.tx=tx;this.maxFiles=Math.max(1,Math.min(100,maxFiles));this.maxBytes=Math.max(1024,Math.min(128000,maxBytes));this.maxChunks=Math.max(1,Math.min(500,maxChunks));}
    /** Recover jobs only after Flyway has completed the required schema migrations. */
    @PostConstruct
    void recover() {
        try {
            int recovered = db.update("UPDATE index_jobs SET status='FAILED',message='Interrupted by backend restart',finished_at=now() WHERE status IN ('QUEUED','RUNNING')");
            log.info("GitMind index storage ready; recovered {} interrupted jobs", recovered);
        } catch (DataAccessException e) {
            throw new IllegalStateException("GitMind index schema is unavailable. Check the configured PostgreSQL database, schema and Flyway migration V2 before restarting.", e);
        }
    }
    @PreDestroy void shutdown(){worker.shutdownNow();}
    public Map<String,Object> start(Identity user,UUID id,boolean consent){
        if(!consent)throw ApiException.bad("Confirm external AI processing before indexing.");gemini.requireEnabled();repositories.access(user,id);
        UUID job=UUID.randomUUID();
        int inserted=db.update("INSERT INTO index_jobs(id,repository_id,status,message) VALUES(?,?,'QUEUED','Waiting for worker') ON CONFLICT DO NOTHING",job,id);
        if(inserted==0)throw new ApiException(HttpStatus.CONFLICT,"An indexing operation is already running.");
        try{worker.execute(()->run(user,id,job));}catch(RejectedExecutionException e){finish(job,"FAILED","Index queue is full. Retry later.");throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"Index queue is full.");}
        return Map.of("jobId",job,"status","QUEUED");
    }
    public Map<String,Object> status(Identity user,UUID id){repositories.access(user,id);return db.queryForList("SELECT id,status,message,files_processed,chunks_processed,created_at,finished_at FROM index_jobs WHERE repository_id=? ORDER BY created_at DESC LIMIT 1",id).stream().findFirst().orElse(Map.of("status","NOT_STARTED"));}
    private void finish(UUID job,String status,String message){db.update("UPDATE index_jobs SET status=?,message=?,finished_at=now() WHERE id=?",status,message,job);}
    private void run(Identity user,UUID id,UUID job){try{
        db.update("UPDATE index_jobs SET status='RUNNING',message='Reading repository' WHERE id=?",job);
        var remote=repositories.access(user,id).remote();String commit=github.branchCommit(user.token(),remote,remote.defaultBranch());if(!commit.matches("[0-9a-fA-F]{40,64}"))throw ApiException.bad("Unable to resolve branch commit.");
        var tree=github.tree(user.token(),remote,commit);List<Chunk> chunks=new ArrayList<>();int files=0;
        for(var node:tree.path("tree")){
            if(Thread.currentThread().isInterrupted())throw new InterruptedException();if(files>=maxFiles||chunks.size()>=maxChunks)break;
            String path=node.path("path").asText();if(!"blob".equals(node.path("type").asText())||!CodePolicy.eligible(path,node.path("size").asLong(),maxBytes))continue;
            files++;String text;try{text=github.file(user.token(),remote,path,commit,maxBytes).content();}catch(ApiException e){if(e.status()==HttpStatus.BAD_REQUEST||e.status()==HttpStatus.NOT_FOUND)continue;throw e;}
            if(!CodePolicy.safe(text))continue;
            String[] lines=text.split("\\R",-1);for(int start=0;start<lines.length&&chunks.size()<maxChunks;start+=65){int end=Math.min(start+80,lines.length);String part=String.join("\n",Arrays.copyOfRange(lines,start,end));if(part.length()>12000)part=part.substring(0,12000);if(!part.isBlank())chunks.add(new Chunk(path,start+1,end,part));if(end==lines.length)break;}
            db.update("UPDATE index_jobs SET files_processed=?,message='Reading eligible source files' WHERE id=?",files,job);
        }
        if(chunks.isEmpty())throw ApiException.bad("No eligible source code found. Existing index was preserved.");
        List<String> vectors=new ArrayList<>();for(int i=0;i<chunks.size();i+=12){if(Thread.currentThread().isInterrupted())throw new InterruptedException();var batch=chunks.subList(i,Math.min(i+12,chunks.size()));vectors.addAll(gemini.embed(batch.stream().map(c->c.path()+"\n"+c.content()).toList(),false));db.update("UPDATE index_jobs SET chunks_processed=?,message='Generating embeddings' WHERE id=?",vectors.size(),job);}
        repositories.access(user,id); // Recheck live authorization before publishing the index.
        tx.executeWithoutResult(s->{store.require(user,id);db.update("DELETE FROM code_chunks WHERE repository_id=?",id);for(int i=0;i<chunks.size();i++){Chunk c=chunks.get(i);db.update("INSERT INTO code_chunks(id,repository_id,path,start_line,end_line,content,embedding) VALUES(?,?,?,?,?,?,CAST(? AS vector))",UUID.randomUUID(),id,c.path(),c.start(),c.end(),c.content(),vectors.get(i));}db.update("UPDATE connected_repositories SET indexed_at=now(),index_commit=?,embedding_model=? WHERE id=?",commit,gemini.embeddingModel(),id);store.audit(user,"INDEX",remote.fullName());finish(job,"COMPLETED",tree.path("truncated").asBoolean()?"Partial index: GitHub tree was truncated.":"Bounded source index ready.");});
        }catch(InterruptedException e){Thread.currentThread().interrupt();finish(job,"FAILED","Index interrupted.");}catch(ApiException e){finish(job,"FAILED",e.getMessage());}catch(Exception e){finish(job,"FAILED","Index failed. Existing index was preserved.");}}
}
