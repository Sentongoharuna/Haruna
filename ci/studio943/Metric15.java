import com.sentongoharuna.pulse.*;
import java.io.File;
class Metric15 {
 public static void main(String[] args){
 Recipe943 r=new Recipe943();
 Layer943 a=r.getLayers().get(0);
 a.setOn(false);
 for(int i=0;i<args.length;i+=2) r.getFinish().set(args[i],Integer.parseInt(args[i+1]));
 System.out.print(Render943.INSTANCE.graph(new File("."),r,1.,null,null,false,-1,false,"bt709","tv",()->false));
 }
}
