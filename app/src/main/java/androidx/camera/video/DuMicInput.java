package androidx.camera.video;

import android.annotation.SuppressLint;
import android.content.Context;
import android.media.AudioDeviceInfo;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.os.Build;
import androidx.camera.video.internal.audio.AudioSettings;
import androidx.camera.video.internal.audio.AudioStream;
import java.nio.ByteBuffer;
import java.util.concurrent.Executor;

/**
 * Version-bound bridge for the pinned CameraX 1.7.0 stream factory. Use the stock stream for
 * the system route. When an operator selects a device, feed PCM to the SAME Recorder AAC encoder.
 * Keep this small adapter isolated so a CameraX upgrade can replace it independently.
 */
@SuppressLint({"RestrictedApi", "MissingPermission"})
public final class DuMicInput {
    private DuMicInput() {}
    public interface Timing {
        void read(int rate,int frames,long firstNs,int jumps);
    }
    public static final class Route {
        public volatile String label = "System input";
    }
    public static Route attach(Recorder.Builder recorder, Context context, int id, Timing observer) {
        Route route = new Route();
        if (id < 0) return route;
        Context app=context.getApplicationContext();
        route.label="Input pending";
        recorder.setAudioStreamFactory((settings,unused) -> new TimedStream36(new Source(app, settings, id, route), settings, observer));
        return route;
    }

    private static final class Source implements AudioStream {
        private final AudioRecord input;
        private final int rate, bytesPerFrame, wanted;
        private final Route route;
        private long frames;
        private boolean released;
        private AudioStreamCallback callback;
        private Executor executor;
        Source(Context app, AudioSettings conf, int id, Route result) {
            rate=conf.getCaptureSampleRate();
            bytesPerFrame=conf.getBytesPerFrame();
            wanted=id;
            route=result;
            int mask=conf.getChannelCount()==2 ? AudioFormat.CHANNEL_IN_STEREO : AudioFormat.CHANNEL_IN_MONO;
            int format=conf.getAudioFormat();
            AudioFormat pcm=new AudioFormat.Builder().setEncoding(format).setSampleRate(rate).setChannelMask(mask).build();
            int min=AudioRecord.getMinBufferSize(rate,mask,format);
            if (min<=0) throw new IllegalStateException("Audio format unavailable");
            AudioRecord.Builder b=new AudioRecord.Builder().setAudioSource(conf.getAudioSource()).setAudioFormat(pcm)
                    .setBufferSizeInBytes(Math.max(min*2,bytesPerFrame*rate/5));
            if(Build.VERSION.SDK_INT>=31) b.setContext(app);
            input=b.build();
            try {
                boolean requested=false;
                for(AudioDeviceInfo device:app.getSystemService(AudioManager.class).getDevices(AudioManager.GET_DEVICES_INPUTS)){
                    if(device.getId()==id) { requested=input.setPreferredDevice(device); break; }
                }
                if(!requested)route.label="Selected input unavailable · system route";
            } catch(RuntimeException ex){input.release();throw ex;}
        }
        @Override public void setCallback(AudioStreamCallback cb,Executor ex){callback=cb;executor=ex;}
        @Override public void start() {
            if (input.getRecordingState()==AudioRecord.RECORDSTATE_RECORDING) return;
            input.startRecording();
            frames=0;
            AudioStreamCallback cb=callback;
            if(cb!=null && executor!=null)executor.execute(()->cb.onSilenceStateChanged(false));
        }
        @Override public PacketInfo read(ByteBuffer target) {
            int pos=target.position();
            int request=Math.min(target.remaining()/bytesPerFrame,rate/50)*bytesPerFrame;
            int size=input.read(target.slice(),request,AudioRecord.READ_BLOCKING);
            if(size<0)throw new IllegalStateException("Audio input lost");
            target.limit(pos+size);
            if(frames==0 || (frames%rate)<size/bytesPerFrame){
                AudioDeviceInfo actual=input.getRoutedDevice();
                if(actual!=null)route.label=(actual.getId()==wanted?"Selected · ":"Rerouted · ")+actual.getProductName()+" #"+actual.getId();
                if(Build.VERSION.SDK_INT>=29 && callback!=null && executor!=null) {
                    android.media.AudioRecordingConfiguration cfg=input.getActiveRecordingConfiguration();
                    AudioStreamCallback cb=callback;
                    if(cfg!=null) executor.execute(()->cb.onSilenceStateChanged(cfg.isClientSilenced()));
                }
            }
            // The clock receives the start of the actual read, even after a buffer overrun.
            long stamp=System.nanoTime()-(size/bytesPerFrame)*1000000000L/rate;
            frames+=size/bytesPerFrame;
            return PacketInfo.of(size,stamp);
        }
        @Override public void stop(){if(!released && input.getRecordingState()==AudioRecord.RECORDSTATE_RECORDING)input.stop();}
        @Override public void release(){if(!released){try{stop();}finally{released=true;input.release();}}}
    }
}
