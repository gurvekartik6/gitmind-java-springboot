package com.gitmind.ai;
import com.gitmind.common.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
@Component
public class GeminiClient {
    private static final Logger log=LoggerFactory.getLogger(GeminiClient.class);
    private final RestClient client;private final String key,chatModel,embeddingModel;private final boolean enabled;
    public GeminiClient(RestClient.Builder builder,@Value("${app.ai.api-key:}") String key,@Value("${app.ai.chat-model:gemini-3.5-flash-lite}") String chatModel,@Value("${app.ai.embedding-model:gemini-embedding-001}") String embeddingModel,@Value("${app.ai.enabled:false}") boolean enabled){
        this.client=builder.clone().baseUrl("https://generativelanguage.googleapis.com/v1beta").build();this.key=key.strip();this.chatModel=chatModel;this.embeddingModel=embeddingModel;this.enabled=enabled;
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
        requireEnabled();var result=post("/models/{model}:generateContent",chatModel,Map.of("systemInstruction",Map.of("parts",List.of(Map.of("text",system))),"contents",List.of(Map.of("role","user","parts",List.of(Map.of("text",input)))),"generationConfig",Map.of("temperature",0.2,"maxOutputTokens",4096)));
        StringBuilder answer=new StringBuilder();for(JsonNode part:result.path("candidates").path(0).path("content").path("parts"))if(!part.path("thought").asBoolean()&&part.has("text"))answer.append(part.path("text").asText());if(answer.toString().isBlank()){
            String reason=result.path("candidates").path(0).path("finishReason").asText("");
            if("MAX_TOKENS".equals(reason))throw new ApiException(HttpStatus.BAD_GATEWAY,"Gemini exhausted its output token budget before returning text.");
            if(result.path("promptFeedback").hasNonNull("blockReason")||Set.of("SAFETY","RECITATION","PROHIBITED_CONTENT","BLOCKLIST","SPII").contains(reason))throw new ApiException(HttpStatus.BAD_GATEWAY,"Gemini blocked the response. Try a different question or eligible source.");
            throw new ApiException(HttpStatus.BAD_GATEWAY,"Gemini returned no usable text. Try again or check the configured model.");
        }
        return answer.toString();
    }
    private JsonNode post(String path,String model,Object data){
        try {
            var response=client.post().uri(path,model).header("x-goog-api-key",key)
                    .contentType(MediaType.APPLICATION_JSON).body(data).retrieve().body(JsonNode.class);
            if(response==null)throw invalid();
            return response;
        } catch(RestClientResponseException e){
            int status=e.getStatusCode().value();
            // Never log the response body, API key, headers, or repository source.
            log.warn("Gemini request failed: HTTP {}, model={}, operation={}",status,model,path);
            throw switch(status){
                case 400 -> new ApiException(HttpStatus.BAD_GATEWAY,"Gemini HTTP 400: invalid request or API key. Check the configured model and key in Google AI Studio.");
                case 401,403 -> new ApiException(HttpStatus.BAD_GATEWAY,"Gemini HTTP "+status+": authentication or access denied. Check API key validity, restrictions and project model access.");
                case 404 -> new ApiException(HttpStatus.BAD_GATEWAY,"Gemini HTTP 404: model "+model+" is unavailable for this endpoint or project. Choose a supported model.");
                case 429 -> new ApiException(HttpStatus.TOO_MANY_REQUESTS,"Gemini HTTP 429: rate limit or quota exceeded. Check your project quota and retry later.");
                case 500,502,503,504 -> new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"Gemini HTTP "+status+": provider unavailable. Try again later.");
                default -> new ApiException(HttpStatus.BAD_GATEWAY,"Gemini returned HTTP "+status+". Check provider configuration.");
            };
        } catch(RestClientException e){
            log.warn("Gemini transport failed: model={}, operation={}, error={}",model,path,e.getClass().getSimpleName());
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"Gemini connection failed or timed out. Check network connectivity and retry.");
        }
    }
    private ApiException invalid(){return new ApiException(HttpStatus.BAD_GATEWAY,"Gemini returned an unexpected response format. Check the model and embedding dimensions.");}
}
