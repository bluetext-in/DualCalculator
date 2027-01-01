package `in`.bluetext.dualcalculator.games

import android.media.ToneGenerator
import `in`.bluetext.dualcalculator.games.FlappySkyView.*
import `in`.bluetext.dualcalculator.games.core.LevelRegistry
import `in`.bluetext.dualcalculator.games.core.ProgressionService
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

internal fun FlappySkyView.playTone(tone: Int, durationMs: Int) {
    if (!isSoundOn()) return
    try { toneGenerator?.startTone(tone,durationMs) }
    catch (_: Exception) { android.util.Log.w("Flappy","Tone unavailable") }
}

internal fun FlappySkyView.flappycanvasview_initClouds(view: FlappyCanvasView,w: Int,h: Int)=with(view) {
    clouds.clear()
    val playable=h-groundHeight
    for (i in 0 until 5) {
        val cloud=clouds.acquire()
        cloud.x=w*i/5f+Random.nextFloat()*80f
        cloud.y=playable*(.12f+Random.nextFloat()*.42f)
        cloud.radius=min(w,h)*(.045f+Random.nextFloat()*.035f)
        cloud.speed=24f+Random.nextFloat()*28f
    }
}

internal fun FlappySkyView.flappycanvasview_resetWorld(view: FlappyCanvasView)=with(view) {
    birdY=(1920f-groundHeight)*.45f
    previousBirdY=birdY
    birdVelocity=0f
    for (i in 0 until pipes.size) pipes[i].scored=false
    pipes.clear()
    for (i in 0 until clouds.size) clouds[i].x=-clouds[i].radius*3f-i*140f
    score=0;runScore=0;speedTier=0;activeWorldId=currentLevelId
    activePower=0;shieldCharges=0;boostTimer=0f;slowTimer=0f;nearMissCooldown=0f
    powerupsCollected=0;recoveryInputs=0;scoreReported=false
    wingPhase=0f;previousWingPhase=0f;worldScroll=0f;groundOffset=0f;timeSeconds=0f
    basePipeSpeed=410f*(LevelRegistry.getLevel(gameKey,currentLevelId)?.params?.get("speed") ?: 1f)
    pipeSpeed=basePipeSpeed
    fixedClock.reset()
    juice.clear()
}

internal fun FlappySkyView.flappycanvasview_startGame(view: FlappyCanvasView)=with(view) {
    if (state==GameState.PLAYING) return@with
    if (clouds.size == 0) initClouds(1080, 1920)
    gameContext?.round?.reset()
    resetWorld()
    FlappyWorlds.applyTheme(this,FlappyWorlds.forLevel(activeWorldId))
    appliedWorldId=activeWorldId
    val skin = (gameContext?.progression as? ProgressionService)?.selectedSkin("bird") ?: "default"
    paints.applySkin(skin)
    state=GameState.PLAYING
    birdVelocity=flapImpulse
    spawnPipe(1080f+pipeWidth*.5f)
    gameContext?.audio?.playSfx("jump")
    gameContext?.haptics?.light()
    startLoop()
}

internal fun FlappySkyView.flappycanvasview_spawnPipe(view: FlappyCanvasView,startX: Float)=with(view) {
    val playH=max(120f,1920f-groundHeight)
    val level=LevelRegistry.getLevel(gameKey,currentLevelId)
    val gapHeight=(playH*.27f*(level?.params?.get("gapScale") ?: 1f))
        .coerceIn(birdRadius*5.2f,playH*.42f)
    val low=playH*.14f
    val high=max(low+10f,playH-gapHeight-playH*.14f)
    val pipe=pipes.acquire()
    pipe.x=startX;pipe.gapTop=low+Random.nextFloat()*(high-low)
    pipe.gapHeight=gapHeight;pipe.scored=false;pipe.baseGapTop=pipe.gapTop
    pipe.moveAmp=if (currentLevelId>=3) (currentLevelId-2)*34f else 0f
    pipe.movePhase=Random.nextFloat()*6.28f
    pipe.previousX=pipe.x;pipe.previousGap=pipe.gapTop
    pipe.renderX=pipe.x;pipe.renderGap=pipe.gapTop
    pipe.bonusType=if ((score+1)%3==0) powerupsCollected%3+1 else 0
}

internal fun FlappySkyView.flappycanvasview_startLoop(view: FlappyCanvasView)=with(view) {
    if (isRunning) return@with
    isRunning=true
    lastFrameNanos=0L
    fixedClock.reset()
    postOnAnimation(frameRunnable)
}

internal fun FlappySkyView.flappycanvasview_stopLoop(view: FlappyCanvasView)=with(view) {
    isRunning=false;fixedClock.reset();removeCallbacks(frameRunnable)
}

internal fun FlappySkyView.flappycanvasview_collect(view: FlappyCanvasView,type: Int,x: Float,y: Float)=with(view) {
    activePower=type;powerupsCollected++;score+=2;runScore+=2
    when(type) {
        1 -> shieldCharges=(shieldCharges+1).coerceAtMost(2)
        2 -> boostTimer=5f
        else -> slowTimer=5f
    }
    juice.burst(x,y,0xffffde79.toInt(),15)
    gameContext?.audio?.playSfx("reward")
    gameContext?.haptics?.success()
}

internal fun FlappySkyView.flappycanvasview_collidesWithPipe(view: FlappyCanvasView,pipe: Pipe): Boolean=with(view) {
    val pad=birdRadius*.18f
    birdX+birdRadius-pad>pipe.x && birdX-birdRadius+pad<pipe.x+pipeWidth &&
        (birdY-birdRadius+pad<pipe.gapTop || birdY+birdRadius-pad>pipe.gapTop+pipe.gapHeight)
}
