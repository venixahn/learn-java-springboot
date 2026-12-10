// Exercise 7: a program that stays alive for a while, so the JDK's monitoring
// tools can look at it from another terminal:
//   java -Xmx64m -cp out Ex7JvmTools &
//   jps -l
//   jcmd <pid> VM.flags
//   jcmd <pid> GC.heap_info
import java.time.Duration;

public class Ex7JvmTools {
    public static void main(String[] args) throws InterruptedException {
        long pid = ProcessHandle.current().pid();
        System.out.println("pid " + pid + ": running for 20 seconds");
        Thread.sleep(Duration.ofSeconds(20));
        System.out.println("pid " + pid + ": done");
    }
}
