package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Touch993Test{
    @Test fun zoomEndpointsAndDirection(){
        for(mode in 0..2)for((a,b) in listOf(.5f to 8f,8f to .5f)){
            assertEquals(a,Touch993.zoom(a,b,-.3f,mode),.00001f)
            assertEquals(b,Touch993.zoom(a,b,1.2f,mode),.00001f)
            val values=(0..100).map{Touch993.zoom(a,b,it/100f,mode)}
            assertTrue(values.zipWithNext().all{(x,y)->(y-x)*(b-a)>=0})
        }
    }
    @Test fun rotationSeam(){
        assertEquals(2f,Touch993.diff(1f,359f),.01f)
        assertEquals(-2f,Touch993.diff(359f,1f),.01f)
        assertEquals(0f,Touch993.degrees(0f,-1f),.01f)
    }
    @Test fun boundPanelsOnFold(){
        assertEquals(0,Touch993.place(220,480,1f))
        assertEquals(275,Touch993.place(850,300,.5f))
        assertEquals(550,Touch993.place(850,300,2f))
    }
    @Test fun clampGestures(){
        assertEquals(-95,Touch993.axis(0,-1f,-95..100,false))
        assertEquals(300,Touch993.axis(250,1f,-300..300,false))
        assertEquals(15,Touch993.axis(0,.5f,-100..100,true))
    }
}
