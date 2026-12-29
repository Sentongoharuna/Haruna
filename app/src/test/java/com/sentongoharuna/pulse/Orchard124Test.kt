package com.sentongoharuna.pulse

import org.junit.Test
import java.io.File

class Orchard124Test {
    @Test fun campaign(){
        val pack=File("src/main/assets/fruit124.bin").readBytes()
        val trials=File("src/test/resources/fruit-trials124.bin").readBytes()
        for(index in 0 until 10000){
            val game=Orchard124(index+1,pack.copyOfRange(index*116,index*116+116))
            val base=index*32
            repeat(trials[base].toInt()){step->
                if(!game.won)check(game.play(trials[base+1+2*step].toInt(),trials[base+2+2*step].toInt())){"Level ${index+1}, swap $step"}
            }
            check(game.won){"Level ${index+1} goals ${game.goals()}"}
        }
    }
}
