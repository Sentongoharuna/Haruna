// Feed decoded 320x320 luma frames on stdin after building Camera 92 V299.07.
// Evaluate the app's compiled blend function. No frames are written to disk.
import com.sentongoharuna.pulse.Media92;
import java.io.IOException;
import java.util.Random;

public final class Shadow92 {
    static final int WIDTH = 320, N = WIDTH * WIDTH;
    static final Random rng = new Random(92);
    static final class Error {
        long samples;
        double raw, blended;
        void accumulate(int target, int noisy, int filtered) {
            samples++;
            raw += (target-noisy)*(target-noisy);
            blended += (target-filtered)*(target-filtered);
        }
        void result(String name) {
            if (samples==0) throw new AssertionError("No samples");
            System.out.printf(java.util.Locale.ROOT,"%s | %d | %.3f | %.3f%n",
                name,samples,Math.sqrt(raw/samples),Math.sqrt(blended/samples));
            if (raw <= blended) throw new AssertionError("No noise improvement");
        }
    }
    static int[] current = new int[N], history = new int[N];
    static int code(byte pixel) { return 16 + Math.max(0, (pixel&255)-16)*2/5; }

    public static void main(String[] args) throws IOException {
        Error still = new Error(), motion = new Error();
        byte[] frame = System.in.readNBytes(N);
        int frames=0;
        long changed=0;
        while (frame.length==N) {
            // Repeat each sample at 30 fps for 10 ticks, then simulate a moving scene.
            // Sensor noise and exposure are synthetic. This isolates the temporal stage.
            for (int tick=0;tick<20;tick++) {
                int shift=Math.max(0,tick-9)*3;
                for(int p=0;p<N;p++) {
                    int source=(p/WIDTH)*WIDTH+(p%WIDTH+shift)%WIDTH;
                    int truth=code(frame[source]);
                    int noisy=Math.max(0,Math.min(255,truth+(int)Math.round(rng.nextGaussian()*4)));
                    int old=history[p];
                    int filtered=tick==0 ? noisy : Media92.INSTANCE.blend(noisy,old);
                    if(tick>0 && Math.abs(noisy-old)>10) {
                        changed++;
                        if (filtered!=noisy) throw new AssertionError("Motion threshold");
                    }
                    if(tick>0)(tick<10?still:motion).accumulate(truth,noisy,filtered);
                    current[p]=filtered;
                }
                int[] tmp=current;current=history;history=tmp;
            }
            frames++;
            frame=System.in.readNBytes(N);
        }
        if (frames!=24 || frame.length!=0 || changed==0) throw new AssertionError("Check fixture");
        System.out.println("scene | samples | raw RMS error | filtered RMS error");
        System.out.println("---|---:|---:|---:");
        still.result("still");motion.result("shift");
        System.out.println("\nSamples above the ten-level threshold passed through unchanged: "+changed);
    }
}
