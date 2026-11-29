package tuke.sk.clearify.chat;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class KnowledgePipelineTests {
 private static KnowledgeLookup lookup(KnowledgeLookup.Stage stage,List<String> calls,String text){return new KnowledgeLookup(){
  public Stage stage(){return stage;}public List<SourceEvidence> find(ChatRequest request){calls.add(stage.name());
   return text==null?List.of():List.of(new SourceEvidence(stage.name(),text,"https://example.invalid",null,null,null,null));}
 };}
 private final ChatRequest request=new ChatRequest(List.of(new ChatRequest.Message("user","Otázka")),null);
 @Test void databaseComesFirstAndStopsFallbackWhenItAnswers(){
  var calls=new ArrayList<String>();var pipeline=new KnowledgePipeline(List.of(lookup(KnowledgeLookup.Stage.WEB,calls,"web"),lookup(KnowledgeLookup.Stage.DATABASE,calls,"database"),lookup(KnowledgeLookup.Stage.PROVIDED_SOURCES,calls,"document")));
  assertEquals("database",pipeline.find(request).getFirst().text());assertEquals(List.of("DATABASE"),calls);
 }
 @Test void missingDatabaseFallsBackToProvidedSources(){
  var calls=new ArrayList<String>();var pipeline=new KnowledgePipeline(List.of(lookup(KnowledgeLookup.Stage.WEB,calls,"web"),lookup(KnowledgeLookup.Stage.PROVIDED_SOURCES,calls,"document"),lookup(KnowledgeLookup.Stage.DATABASE,calls,null)));
  assertEquals("document",pipeline.find(request).getFirst().text());assertEquals(List.of("DATABASE","PROVIDED_SOURCES"),calls);
 }
 @Test void emptyDocumentsFallBackToWeb(){
  var calls=new ArrayList<String>();var pipeline=new KnowledgePipeline(List.of(lookup(KnowledgeLookup.Stage.WEB,calls,"web"),lookup(KnowledgeLookup.Stage.PROVIDED_SOURCES,calls," "),lookup(KnowledgeLookup.Stage.DATABASE,calls,null)));
  assertEquals("web",pipeline.find(request).getFirst().text());assertEquals(List.of("DATABASE","PROVIDED_SOURCES","WEB"),calls);
 }
 @Test void noEvidenceDoesNotFabricateAnAnswer(){
  assertTrue(new KnowledgePipeline(List.of()).find(request).isEmpty());
 }
}
