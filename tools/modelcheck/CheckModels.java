import net.minecraft.client.renderer.block.model.BlockModel;
import java.nio.file.*; import java.util.stream.*;
public class CheckModels {
  public static void main(String[] a) throws Exception {
    int ok=0, bad=0;
    try (Stream<Path> s = Files.walk(Path.of(a[0]))) {
      for (Path p : s.filter(x -> x.toString().endsWith(".json")).toList()) {
        try (var r = Files.newBufferedReader(p)) { BlockModel.fromStream(r); ok++; }
        catch (Throwable t) { bad++; if (bad==1) t.printStackTrace(System.out); else System.out.println("BAD " + p + " : " + t); }
      }
    }
    System.out.println("ok=" + ok + " bad=" + bad);
  }
}
