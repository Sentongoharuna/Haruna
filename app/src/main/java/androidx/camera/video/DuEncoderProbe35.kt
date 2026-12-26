@file:Suppress("RestrictedApi")
package androidx.camera.video

import androidx.camera.video.internal.encoder.*
import java.util.concurrent.Executor

/** Pinned to CameraX 1.7. Package access is needed for the factory hooks.
 * Keep the stock encoder, executors, buffer lifetime and timestamp handling. */
internal object DuEncoderProbe35 {
    fun install(builder:Recorder.Builder,observe:(Boolean,Long)->Unit){
        fun factory(video:Boolean)=EncoderFactory{executor,config,retries->
            val original=Recorder.DEFAULT_ENCODER_FACTORY.createEncoder(executor,config,retries)
            object:Encoder by original{
                override fun start()=original.start()
                override fun stop()=original.stop()
                override fun pause()=original.pause()
                override fun setEncoderCallback(callback:EncoderCallback,executor:Executor){
                    original.setEncoderCallback(object:EncoderCallback by callback{
                        override fun onEncodePaused()=callback.onEncodePaused()
                        override fun onEncodedData(encodedData:EncodedData){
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
