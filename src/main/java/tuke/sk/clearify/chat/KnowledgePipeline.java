package tuke.sk.clearify.chat;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
@Service
public class KnowledgePipeline {
 private final List<KnowledgeLookup> lookups;
 public KnowledgePipeline(List<KnowledgeLookup> lookups){this.lookups=lookups.stream().sorted(Comparator.comparing(KnowledgeLookup::stage)).toList();}
 public List<KnowledgeLookup.SourceEvidence> find(ChatRequest request){
  for(var lookup:lookups){var results=lookup.find(request).stream().filter(item->item.text()!=null&&!item.text().isBlank()).toList();
   if(!results.isEmpty())return results;}
  return List.of();
 }
}
