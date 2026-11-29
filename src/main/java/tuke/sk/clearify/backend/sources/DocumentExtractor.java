package tuke.sk.clearify.backend.sources;

public interface DocumentExtractor {
    record Extraction(String text,String mediaType,String limitation) {
        public static Extraction limited(String code){return new Extraction(null,null,code);}
        public boolean usable(){return limitation==null && text!=null && !text.isBlank();}
        @Override public String toString(){return "Extraction[content withheld]";}
    }
    Extraction extract(byte[] original,String filename);
}
