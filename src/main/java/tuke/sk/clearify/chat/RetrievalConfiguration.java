package tuke.sk.clearify.chat;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
@Configuration
class RetrievalConfiguration {
 // Explicitly disabled adapters: no database, scraping or source access is claimed.
 private KnowledgeLookup unavailable(KnowledgeLookup.Stage stage){return new KnowledgeLookup(){
  public Stage stage(){return stage;}
  public List<SourceEvidence> find(ChatRequest request){return List.of();}
 };}
 @Bean KnowledgeLookup databaseLookup(){return unavailable(KnowledgeLookup.Stage.DATABASE);}
 @Bean KnowledgeLookup providedSourcesLookup(){return unavailable(KnowledgeLookup.Stage.PROVIDED_SOURCES);}
 @Bean KnowledgeLookup webLookup(){return unavailable(KnowledgeLookup.Stage.WEB);}
}
