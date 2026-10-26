import java.io.BufferedReader;
import java.io.InputStreamReader;
import org.mindrot.jbcrypt.BCrypt;

/** 初始化工具：从标准输入读取密码，避免密码出现在命令行参数中。 */
public class PasswordHash {
    public static void main(String[] args) throws Exception {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        String password = reader.readLine();
        System.out.println(BCrypt.hashpw(password, BCrypt.gensalt(10)));
    }
}
