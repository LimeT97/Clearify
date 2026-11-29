package tuke.sk.clearify.backend.knowledge;

public interface UploadInterpreter {
    String interpret(String extractedText,String previousInterpretation,String clarification);
}
