import java.nio.file.*;
import java.io.IOException;

public class FixEmojis {
    public static void main(String[] args) throws IOException {
        String regex = "[⚡📊📋⚠🌤☀▶■●👤↻🔍📥✓✗⏳]";
        Files.walk(Paths.get("src/main/java"))
             .filter(Files::isRegularFile)
             .filter(p -> p.toString().endsWith(".java"))
             .forEach(p -> {
                 try {
                     String content = new String(Files.readAllBytes(p));
                     String updated = content.replaceAll(regex, "");
                     // clean up any double spaces that might be left perfectly
                     updated = updated.replace("  ", " ").replace("\" ", "\"").replace(" \"", "\"");
                     Files.write(p, updated.getBytes());
                 } catch (Exception e) {
                     e.printStackTrace();
                 }
             });
        System.out.println("Emojis scrubbed!");
    }
}
