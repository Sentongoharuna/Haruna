import com.sentongoharuna.pulse.Light93;
import java.util.Random;

/** Applies known horizontal translations to a random 64 by 36 luma grid, without simulating a camera. */
public final class Walking93 {
    public static void main(String[] args){
        var rng=new Random(9007);
        var scene=rng.ints(64*36,25,211).toArray();
        var frame=new int[scene.length];
        for (int span:new int[]{1,2,3,4}){
            var light=new Light93();
            double sum=0, remaining=0;
            int prior=0;
            double previousError=0;
            for(int i=0;i<=120;i++){
                int shift=(int)Math.round(span*Math.sin(Math.PI*i/3));
                for(int j=0;j<frame.length;j++)frame[j]=scene[j/64*64+Math.floorMod(j%64-shift,64)];
                var sample=light.step(frame.clone(),true,false);
                double crop=sample.getX()*64;
                if(Math.abs(crop)>3)throw new AssertionError();
                double residual=shift-crop;
                if(i>0){
                    sum+=Math.abs(shift-prior);
                    remaining+=Math.abs(residual-previousError);
                }
                previousError=residual;
                prior=shift;
            }
            System.out.printf(java.util.Locale.ROOT,"%d | %.2f | %.2f%n",span,sum/120,remaining/120);
        }
    }
}
