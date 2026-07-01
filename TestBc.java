import org.mindrot.jbcrypt.BCrypt;

public class TestBc {
    public static void main(String[] args) {
        String pw = "admin123";
        String hash = BCrypt.hashpw(pw, BCrypt.gensalt(10));
        System.out.println("HASH=" + hash);
    }
}
