@file:Suppress("RestrictedApi")
package androidx.camera.video

import androidx.camera.video.internal.encoder.*
import java.util.concurrent.*
import androidx.camera.video.internal.audio.AudioStreamImpl

/** Pinned to CameraX 1.7. Package access is needed for the factory hooks.
 * Keep the stock codecs and their buffer ownership. */
internal object DuEncoderProbe35 {
    // CameraX serialises each codec internally. Keep video work and slow
    // file IO off the mic codec queue, including the final drain at Stop.
    private val sound=ThreadPoolExecutor(1,1,12L,TimeUnit.SECONDS,LinkedBlockingQueue(),
        ThreadFactory { task -> Thread({
            runCatching { android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_AUDIO) }
            task.run()
        },"DU sound encoder") }).apply{allowCoreThreadTimeOut(true)}
    // Do not share CameraX's application-wide IO pool with file inspection,
    // rendering or camera startup. Recorder still serialises callbacks in order.
    private val capture=ThreadPoolExecutor(3,3,12L,TimeUnit.SECONDS,LinkedBlockingQueue(),
        ThreadFactory { task -> Thread({
            runCatching{android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_MORE_FAVORABLE)}
            task.run()
        },"DU capture") }).apply{allowCoreThreadTimeOut(true)}
    private val timer=Executors.newSingleThreadScheduledExecutor{Thread(it,"DU drain deadline")}
    fun install(builder:Recorder.Builder,observe:(Boolean,Long)->Unit,timing:DuMicInput.Timing){
        builder.setExecutor(capture)
        builder.setAudioStreamFactory { settings,context ->
            TimedStream36(AudioStreamImpl(settings,context),settings,timing)
        }
        fun factory(video:Boolean)=EncoderFactory{executor,config,retries->
            val original=Recorder.DEFAULT_ENCODER_FACTORY.createEncoder(if(video)executor else sound,config,retries)
            val drain=if(video)null else timing as? AudioDrain98
            object:Encoder by original{
                override fun start()=original.start()
                override fun stop(expectedStopTimeUs:Long){
                    val token=drain?.request(expectedStopTimeUs){original.stop(expectedStopTimeUs)}
                    if(token==null)original.stop(expectedStopTimeUs)
                    else timer.schedule({drain.release(token)},2200,TimeUnit.MILLISECONDS)
                }
                override fun release(){drain?.reset();original.release()}
                override fun stop()=original.stop()
                override fun pause(){drain?.pause();original.pause()}
                override fun pause(expectedPauseTimeUs:Long){drain?.pause();original.pause(expectedPauseTimeUs)}
                override fun setEncoderCallback(callback:EncoderCallback,executor:Executor){
                    original.setEncoderCallback(object:EncoderCallback by callback{
                        override fun onEncodePaused()=callback.onEncodePaused()
                        override fun onEncodedData(encodedData:EncodedData){
                            if(drain!=null && !drain.allow(encodedData.presentationTimeUs)){
                                encodedData.close()
                                return
                            }
                            if(encodedData.size()>0)observe(video,encodedData.presentationTimeUs)
                            callback.onEncodedData(encodedData)
                        }
                    },executor)
                }
            }
        }
        builder.setVideoEncoderFactory(factory(true))
        builder.setAudioEncoderFactory(factory(false))
    }
}
