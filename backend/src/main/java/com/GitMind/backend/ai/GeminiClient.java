package com.GitMind.backend.ai;
import com.GitMind.backend.common.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;
import java.util.*;
@Component
public class GeminiClient {
    private final RestClient client;private final String key,chatModel,embeddingModel;private final boolean enabled;
    public GeminiClient(RestClient.Builder builder,@Value("${app.ai.api-key:}") String key,@Value("${app.ai.chat-model:gemini-2.5-flash}") String chatModel,@Value("${app.ai.embedding-model:gemini-embedding-001}") String embeddingModel,@Value("${app.ai.enabled:false}") boolean enabled){
        this.client=builder.clone().baseUrl("https://generativelanguage.googleapis.com/v1beta").build();this.key=key;this.chatModel=chatModel;this.embeddingModel=embeddingModel;this.enabled=enabled;
        if(!chatModel.matches("[a-zA-Z0-9._-]+")||!embeddingModel.matches("[a-zA-Z0-9._-]+"))throw new IllegalArgumentException("Invalid AI model name");
    }
    public boolean available(){return enabled&&!key.isBlank();}
    public void requireEnabled(){if(!available())throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"AI integration is disabled or missing its API key.");}
    public String embeddingModel(){return embeddingModel;}
    public List<String> embed(List<String> texts,boolean query){
        requireEnabled();List<Map<String,Object>> requests=new ArrayList<>();
        for(String text:texts)requests.add(Map.of("model","models/"+embeddingModel,"content",Map.of("parts",List.of(Map.of("text",text))),"taskType",query?"RETRIEVAL_QUERY":"RETRIEVAL_DOCUMENT","outputDimensionality",768));
        var response=post("/models/{model}:batchEmbedContents",embeddingModel,Map.of("requests",requests));
        var embeddings=response.path("embeddings");if(!embeddings.isArray()||embeddings.size()!=texts.size())throw invalid();
        List<String> vectors=new ArrayList<>();for(JsonNode embedding:embeddings){var values=embedding.path("values");if(values.size()!=768)throw invalid();StringJoiner vector=new StringJoiner(",","[","]");for(JsonNode n:values){double v=n.asDouble(Double.NaN);if(!Double.isFinite(v))throw invalid();vector.add(Double.toString(v));}vectors.add(vector.toString());}return vectors;
    }
    public String generate(String system,String input){
        requireEnabled();var result=post("/models/{model}:generateContent",chatModel,Map.of("systemInstruction",Map.of("parts",List.of(Map.of("text",system))),"contents",List.of(Map.of("role","user","parts",List.of(Map.of("text",input)))),"generationConfig",Map.of("temperature",0.2,"maxOutputTokens",2048)));
        StringBuilder answer=new StringBuilder();for(JsonNode part:result.path("candidates").path(0).path("content").path("parts"))if(!part.path("thought").asBoolean()&&part.has("text"))answer.append(part.path("text").asText());if(answer.isEmpty())throw invalid();return answer.toString();
    }
    private JsonNode post(String path,String model,Object data){try{var response=client.post().uri(path,model).header("x-goog-api-key",key).contentType(MediaType.APPLICATION_JSON).body(data).retrieve().body(JsonNode.class);if(response==null)throw invalid();return response;}catch(RestClientResponseException e){if(e.getStatusCode().value()==429)throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,"AI quota exceeded. Try later.");throw invalid();}catch(RestClientException e){throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"AI provider is unavailable.");}}
    private ApiException invalid(){return new ApiException(HttpStatus.BAD_GATEWAY,"AI provider returned an unsuccessful response. Check model and API key configuration.");}
}
