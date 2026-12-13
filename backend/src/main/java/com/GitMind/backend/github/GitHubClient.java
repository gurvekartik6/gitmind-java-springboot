package com.GitMind.backend.github;
import com.GitMind.backend.common.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;
import java.util.*;
import java.util.function.Supplier;
@Component
public class GitHubClient {
    private final RestClient client;
    public GitHubClient(RestClient.Builder builder,@Value("${app.github.api-version:2022-11-28}") String version){
        client=builder.clone().baseUrl("https://api.github.com").defaultHeader("Accept","application/vnd.github+json").defaultHeader("X-GitHub-Api-Version",version).defaultHeader("User-Agent","GitMind").build();
    }
    public record Repository(long id,String name,String fullName,String description,String language,String defaultBranch,boolean privateRepository,boolean archived,int stars,int forks,String updatedAt) {}
    public record Page(List<Repository> repositories,int page,int size,int itemCount,boolean hasNext,boolean hasPrevious) {}
    public Repository repository(JsonNode n){return new Repository(n.path("id").asLong(),n.path("name").asText(),n.path("full_name").asText(),n.path("description").asText(""),n.path("language").asText(""),n.path("default_branch").asText(),n.path("private").asBoolean(),n.path("archived").asBoolean(),n.path("stargazers_count").asInt(),n.path("forks_count").asInt(),n.path("updated_at").asText());}
    public JsonNode profile(String token){return get(token,"/user");}
    public Page repositories(String token,int page,int size){
        if(page<1||page>10000||size<1||size>50)throw ApiException.bad("Invalid pagination.");
        return call(()->{
            var response=client.get().uri(u->u.path("/user/repos").queryParam("sort","updated").queryParam("direction","desc").queryParam("page",page).queryParam("per_page",size).build()).headers(h->h.setBearerAuth(token)).retrieve().toEntity(JsonNode.class);
            if(response.getBody()==null||!response.getBody().isArray())throw upstream();
            List<Repository> items=new ArrayList<>();response.getBody().forEach(n->items.add(repository(n)));
            boolean next=response.getHeaders().getOrEmpty("Link").stream().anyMatch(v->v.contains("rel=\"next\""));
            return new Page(items,page,size,items.size(),next,page>1);
        });
    }
    public Repository byId(String token,long id){return repository(get(token,"/repositories/{id}",id));}
    private String[] ownerRepo(Repository r){String[] s=r.fullName().split("/",-1);if(s.length!=2||s[0].isBlank()||s[1].isBlank())throw upstream();return s;}
    public JsonNode tree(String token,Repository r,String ref){var s=ownerRepo(r);return get(token,"/repos/{owner}/{repo}/git/trees/{ref}?recursive=1",s[0],s[1],ref);}
    public JsonNode commits(String token,Repository r,int page){if(page<1||page>10000)throw ApiException.bad("Invalid page.");var s=ownerRepo(r);return get(token,"/repos/{owner}/{repo}/commits?per_page=20&page={page}",s[0],s[1],page);}
    public JsonNode branches(String token,Repository r,int page){if(page<1||page>10000)throw ApiException.bad("Invalid page.");var s=ownerRepo(r);return get(token,"/repos/{owner}/{repo}/branches?per_page=50&page={page}",s[0],s[1],page);}
    public record SourceFile(String path,String content,String sha) {}
    public SourceFile file(String token,Repository r,String path,String ref,int maxBytes){
        if(path==null||path.isBlank()||path.length()>1024||path.startsWith("/")||Arrays.stream(path.split("/",-1)).anyMatch(p->p.isEmpty()||p.equals(".")||p.equals("..")))throw ApiException.bad("Invalid file path.");
        var s=ownerRepo(r);
        JsonNode n=call(()->client.get().uri(u->{var b=u.pathSegment("repos",s[0],s[1],"contents");for(String part:path.split("/"))b.pathSegment(part);return b.queryParam("ref",ref).build();}).headers(h->h.setBearerAuth(token)).retrieve().body(JsonNode.class));
        if(n==null||!"file".equals(n.path("type").asText())||!"base64".equals(n.path("encoding").asText())||n.path("size").asLong()>maxBytes)throw ApiException.bad("Only supported text files within the size limit can be opened.");
        try{byte[] bytes=Base64.getMimeDecoder().decode(n.path("content").asText());if(bytes.length>maxBytes)throw ApiException.bad("File too large.");String text=java.nio.charset.StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)).toString();if(text.indexOf(0)>=0)throw ApiException.bad("Binary files are not supported.");return new SourceFile(path,text,n.path("sha").asText());}catch(java.nio.charset.CharacterCodingException|IllegalArgumentException e){throw ApiException.bad("File is not valid UTF-8 text.");}
    }
    public String branchCommit(String token,Repository r,String branch){var s=ownerRepo(r);return get(token,"/repos/{owner}/{repo}/commits/{ref}",s[0],s[1],branch).path("sha").asText();}
    public JsonNode write(String token,Repository r,String operation,Map<String,Object> payload){var s=ownerRepo(r);return switch(operation){
        case "CREATE_ISSUE"->post(token,"/repos/{owner}/{repo}/issues",payload,s[0],s[1]);
        case "CREATE_BRANCH"->post(token,"/repos/{owner}/{repo}/git/refs",Map.of("ref","refs/heads/"+payload.get("branch"),"sha",payload.get("sha")),s[0],s[1]);
        case "CREATE_PULL_REQUEST"->post(token,"/repos/{owner}/{repo}/pulls",payload,s[0],s[1]);
        default->throw ApiException.bad("Unsupported operation.");};}
    private JsonNode get(String token,String path,Object... args){return call(()->{var n=client.get().uri(path,args).headers(h->h.setBearerAuth(token)).retrieve().body(JsonNode.class);if(n==null)throw upstream();return n;});}
    private JsonNode post(String token,String path,Object payload,Object... args){return call(()->client.post().uri(path,args).headers(h->h.setBearerAuth(token)).contentType(MediaType.APPLICATION_JSON).body(payload).retrieve().body(JsonNode.class));}
    private ApiException upstream(){return new ApiException(HttpStatus.BAD_GATEWAY,"Invalid GitHub response.");}
    private <T>T call(Supplier<T> fn){try{return fn.get();}catch(RestClientResponseException e){int code=e.getStatusCode().value();var h=e.getResponseHeaders();if(code==429||(code==403&&h!=null&&("0".equals(h.getFirst("X-RateLimit-Remaining"))||h.getFirst("Retry-After")!=null)))throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,"GitHub rate limit reached. Retry later.");throw switch(code){case 401->new ApiException(HttpStatus.UNAUTHORIZED,"GitHub token rejected. Reconnect your account.");case 403->new ApiException(HttpStatus.FORBIDDEN,"GitHub permission denied.");case 404->ApiException.missing();case 422->ApiException.bad("GitHub rejected the operation. Check the supplied values.");default->upstream();};}catch(ResourceAccessException e){throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"GitHub is temporarily unreachable.");}catch(RestClientException e){throw upstream();}}
}
