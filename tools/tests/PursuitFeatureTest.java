import dev.warmind.hytale.feature.Features;
import java.nio.file.Files;

public class PursuitFeatureTest {
    public static void main(String[] args) throws Exception {
        var dir=Files.createTempDirectory("warmind-switches");
        try {
            Features.open(dir);
            if(!Features.enabled("pursuit") || Features.enabled("pursuitboost")) throw new AssertionError();
            if(!Features.set("pursuit",false) || !Features.set("pursuitboost",true)) throw new AssertionError();
            Features.open(dir);
            if(Features.enabled("pursuit") || !Features.enabled("pursuitboost")) throw new AssertionError();
            Features.open(null);
            if(!Features.enabled("pursuit") || Features.enabled("pursuitboost")) throw new AssertionError();
        } finally {
            Files.deleteIfExists(dir.resolve("features.properties"));
            Files.deleteIfExists(dir);
        }
    }
}
