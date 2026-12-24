import com.sentongoharuna.pulse.*;
import java.io.File;
import java.nio.file.Files;

// Generate exactly the same filter chains as Studio, including any tables.
class Precision {
    public static void main(String[] args) throws Exception {
        for (String name : new String[]{"clean", "grade", "png", "master", "eco", "detail"}) {
            Recipe943 recipe = new Recipe943();
            boolean png = name.equals("png");
            boolean loop = name.equals("eco") || name.equals("detail");
            if (!name.equals("clean")) {
                Layer943 layer = recipe.getLayers().get(0);
                layer.set("Look",20);
                layer.set("Second stock",28);
                layer.set("Stock blend",40);
                recipe.getFinish().set("Silver retention",20);
            }
            recipe.setEco965(name.equals("eco"));
            recipe.setReview(new Review964(png ? 5 : loop ? 4 : 0,0.,0.,true,50));
            File dir = new File(args[0],name);
            if (!dir.mkdirs()) throw new IllegalStateException("Need a fresh test directory");
            String graph = Render943.INSTANCE.graph(dir,recipe,30.,png ? 0 : null,null,false,-1,false,
                "bt709","pc",loop || png ? Render943.Delivery.Share : name.equals("master") ? Render943.Delivery.Print : Render943.Delivery.Archive,()->false);
            Files.writeString(new File(dir,"graph").toPath(), graph);
        }
    }
}
