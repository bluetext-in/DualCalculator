package `in`.bluetext.dualcalculator.games

import `in`.bluetext.dualcalculator.games.FlappySkyView.*
import `in`.bluetext.dualcalculator.games.core.LevelRegistry
import kotlin.math.*
import kotlin.random.Random

internal fun FlappySkyView.flappycanvasview_update(view: FlappyCanvasView,dt: Float)=with(view) {
    if (width<=0 || height<=0 || state==GameState.GAME_OVER) return@with
    timeSeconds+=dt
    val impact=juice.update(dt)
    if (impact==0f) return@with
    boostTimer=(boostTimer-dt).coerceAtLeast(0f)
    slowTimer=(slowTimer-dt).coerceAtLeast(0f)
    nearMissCooldown=(nearMissCooldown-dt).coerceAtLeast(0f)
    flapSquash=(flapSquash-dt*3.4f).coerceAtLeast(0f)
    blinkTimer+=dt
    val step=if (slowTimer>0f) impact*.52f else impact
    val playH=1920f-groundHeight

    var ci=0
    while (ci<clouds.size) {
        val cloud=clouds[ci++]
        cloud.x-=cloud.speed*impact
        if (cloud.x+cloud.radius*2.6f<0f) {
            cloud.x=1080f+cloud.radius*1.8f+Random.nextFloat()*60f
            cloud.y=playH*(.1f+Random.nextFloat()*.44f)
        }
    }
    if (state==GameState.READY) {
        wingPhase+=step*7f
        birdY=playH*.45f+sin(timeSeconds*3.5f)*(birdRadius*.45f)
        previousBirdY=birdY
        groundOffset=(groundOffset+pipeSpeed*.4f*impact)%48f
        return@with
    }
    if (state!=GameState.PLAYING) return@with

    wingPhase+=step*15f
    groundOffset=(groundOffset+pipeSpeed*step)%48f
    worldScroll+=pipeSpeed*step
    val tier=minOf(2,score/5)
    if (tier!=speedTier) {
        speedTier=tier
        gameContext?.audio?.playSfx("level",tier)
        juice.flash(0xffffdf9f.toInt(), .10f)
    }
    val zone=((currentLevelId-1+score/8)%FlappyWorlds.ALL.size)+1
    if (zone!=activeWorldId) {
        activeWorldId=zone
        FlappyWorlds.applyTheme(this,FlappyWorlds.forLevel(zone))
        appliedWorldId=zone
        gameContext?.audio?.playSfx("level")
    }
    pipeSpeed=(basePipeSpeed*(1f+speedTier*.12f)*(if (boostTimer>0) 1.13f else 1f)).coerceAtMost(720f)

    birdVelocity+=gravity*step
    birdY+=birdVelocity*step
    if (birdY-birdRadius<0f) { birdY=birdRadius;birdVelocity=0f }
    if (pipes.size==0 || 1080f-pipes[pipes.lastIndex].x>=pipeSpacing) spawnPipe(1080f+pipeWidth*.25f)

    var index=pipes.lastIndex
    while (index>=0) {
        val pipe=pipes[index]
        pipe.x-=pipeSpeed*step
        if (pipe.moveAmp>0f) {
            val low=playH*.10f
            val high=max(low+10f,playH-pipe.gapHeight-playH*.10f)
            pipe.gapTop=(pipe.baseGapTop+sin(timeSeconds*1.9f+pipe.movePhase)*pipe.moveAmp).coerceIn(low,high)
        }
        val center=pipe.gapTop+pipe.gapHeight*.5f
        if (pipe.bonusType>0 && abs(birdX-pipe.x-pipeWidth*.5f)<birdRadius+24f &&
            abs(birdY-center)<birdRadius+26f) {
            collect(pipe.bonusType,birdX,center)
            pipe.bonusType=0
        }
        val crossing=birdX+birdRadius>pipe.x && birdX-birdRadius<pipe.x+pipeWidth
        val distance=abs(birdY-center)
        if (crossing && nearMissCooldown==0f && distance<pipe.gapHeight*.5f+birdRadius+9f &&
            distance>pipe.gapHeight*.5f+birdRadius-13f) {
            nearMissCooldown=.75f;slowTimer=.20f
            gameContext?.audio?.playSfx("combo",score)
            gameContext?.juice?.popup("CLOSE!",birdX,birdY-birdRadius,0xffffd573.toInt())
        }
        if (!pipe.scored && pipe.x+pipeWidth<birdX-birdRadius*.2f) {
            pipe.scored=true;score++;runScore++
            bestScore=maxOf(bestScore,score)
            gameContext?.audio?.playSfx("coin",score)
            gameContext?.haptics?.light()
            juice.popup("+1",birdX,birdY-birdRadius*1.4f,0xffffd555.toInt())
            juice.burst(birdX,birdY,0xffffd555.toInt(),5)
            if (score>=(LevelRegistry.getLevel(gameKey,currentLevelId)?.target ?: Int.MAX_VALUE)) {
                triggerGameOver(true)
                return@with
            }
        }
        if (collidesWithPipe(pipe)) {
            if (shieldCharges>0) {
                shieldCharges--
                pipe.x=birdX+birdRadius+3f
                pipe.previousX=pipe.x
                birdVelocity=flapImpulse*.58f
                juice.flash(0xff80e6ff.toInt(), .18f)
                juice.shake(3f,.11f)
                gameContext?.audio?.playSfx("glass")
                gameContext?.haptics?.medium()
            } else {
                triggerGameOver()
                return@with
            }
        }
        if (pipe.x+pipeWidth < -24f) pipes.removeAt(index)
        index--
    }
    if (birdY+birdRadius>=playH) {
        if (shieldCharges>0) {
            shieldCharges--;birdY=playH-birdRadius-4f;birdVelocity=flapImpulse*.55f
            juice.flash(0xff80e6ff.toInt(),.18f)
        } else {
            birdY=playH-birdRadius
            triggerGameOver()
        }
    }
}
