package tuke.sk.clearify.chat;
import java.util.List;
public interface KnowledgeLookup {
 enum Stage { DATABASE, PROVIDED_SOURCES, WEB }
 Stage stage();
 List<SourceEvidence> find(ChatRequest request);
 record SourceEvidence(String id,String text,String url,String publishedAt,String verifiedAt,String reviewerId,String reviewerName) {}
}
