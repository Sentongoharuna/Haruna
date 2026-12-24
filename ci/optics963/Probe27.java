import com.sentongoharuna.pulse.*;
import java.io.*;
import java.nio.file.*;
class Probe27{
 public static void main(String[] args)throws Exception {
  for(int i=0;i<20;i++){
    Recipe943 recipe=new Recipe943();
    Layer943 f=recipe.getFinish();
    if(i<8){
      f.set("Emulsion",42);f.set("Gauge",i%4);f.set("Still grain",i/4);
    } else if(i==8) f.set("Vignette",55);
    else if(i==9) f.set("Defocus",50);
    else if(i==10)f.set("Halation",90);
    else if(i>=12){f.set("Colour target",(i-12)%5);f.set("Delivery fps",i-11);}
    File dir=new File(args[0],"Probe"+i);dir.mkdirs();
    String graph=Render943.INSTANCE.graph(dir,recipe,1.0,null,null,false,-1,false,"bt709","tv",i<12?Render943.Delivery.Archive:Render943.Delivery.Print,()->false);
    Files.writeString(new File(dir,"graph").toPath(),graph);
  }
 }
}
