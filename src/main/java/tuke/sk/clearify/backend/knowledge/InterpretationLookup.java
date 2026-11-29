package tuke.sk.clearify.backend.knowledge;

import java.util.UUID;

public interface InterpretationLookup {
    record Interpretation(UUID id,UUID sourceId,UUID revisionId,long sourceVersion,String text,UUID preparedBy,UUID supersedes){
        @Override public String toString(){return "Interpretation[private text withheld]";}
    }
    Interpretation interpretation(UUID id);
}
