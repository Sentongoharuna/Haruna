import com.sentongoharuna.pulse.*;
import java.io.File;
class Probe15 {
 public static void main(String[] args){
 Recipe943 r=new Recipe943();
 Layer943 a=r.getLayers().get(0);
 a.set("Look",15);a.set("Shape",1);a.set("Exposure",35);a.set("Animate",1);a.set("End",30);
 Refine943.INSTANCE.trace(a, java.util.List.of(new kotlin.Pair<>(300,300),new kotlin.Pair<>(750,230),new kotlin.Pair<>(700,680),new kotlin.Pair<>(350,720)));a.set("mix.350",60);r.getFinish().set("Grain size",3);
 a.pin(0,40,45);a.pin(1000,60,55);
 for(String s:new String[]{"Noise","Halo","Bloom","Sharp","Grain"})r.getFinish().set(s,10);
 System.out.print(Render943.INSTANCE.graph(new File("."),r,1.,null,null,false,-1,false,"smpte170m","pc",()->false));
 }
}
