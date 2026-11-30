package tuke.sk.clearify.backend.knowledge;

import java.util.*;
import tuke.sk.clearify.backend.sources.SourceService.Material;

/** Replaceable generation boundary. Index and quote identify exact supporting material. */
public interface KnowledgeGenerator {
    record Support(int source,String quote){}
    record Passage(String text,List<Support> evidence){}
    record Draft(String kind,String title,Passage body,List<Passage> steps,List<Passage> checklist){}
    List<Draft> generate(String procedureName,List<Material> sources,String correction);
}
