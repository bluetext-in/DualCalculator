package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import `in`.bluetext.dualcalculator.games.FlappySkyView.*
import `in`.bluetext.dualcalculator.games.core.*
import kotlin.math.min

internal fun FlappySkyView.flappycanvasview_flap(view: FlappyCanvasView) = with(view) {
    if (state!=GameState.PLAYING) return@with
    birdVelocity=flapImpulse
    flapSquash=1f
    recoveryInputs++
    juice.burst(birdX-birdRadius,birdY,0xffdaefff.toInt(),4)
    gameContext?.audio?.playSfx("jump")
    gameContext?.haptics?.light()
}

internal fun FlappySkyView.flappycanvasview_triggerGameOver(view: FlappyCanvasView,cleared: Boolean=false)=with(view) {
    if (state==GameState.GAME_OVER || scoreReported) return@with
    state=GameState.GAME_OVER
    scoreReported=true
    val improved=score>bestScore
    if (improved) bestScore=score
    val level=LevelRegistry.getLevel(gameKey,currentLevelId)
    val stars=level?.starsForScore(score) ?: 0
    gameContext?.juice?.shake(11f,.3f)
    gameContext?.juice?.hitStop(55)
    gameContext?.juice?.burst(birdX,birdY,0xfffacc15.toInt(),if (cleared) 24 else 14)
    gameContext?.audio?.playSfx(if (cleared) "clear" else "hit")
    if (cleared) gameContext?.haptics?.success() else gameContext?.haptics?.heavy()
    val progress=gameContext?.progression as? ProgressionService
    val reward=progress?.recordResultWithReward(gameKey,score,ScoreType.POINTS,currentLevelId,
        stars,cleared,cleared,gameContext?.round)
        ?: RewardCalculator.calculate(ScoreType.POINTS,score,stars,cleared,cleared,improved)
    if (cleared) juice.spawn(birdX,birdY,0xffffdc73.toInt(),36,ParticleKind.CONFETTI)
    val medal=FlappyWorlds.medalForScore(score)
    onEndCallback?.invoke(EndSummary(
        title=if (cleared) "STAGE CLEAR" else medal?.let { "$it MEDAL" } ?: "RUN OVER",
        scoreLabel="Score",score=score,bestScore=bestScore,isNewBest=improved && score>0,
        stars=reward.stars,coinsEarned=reward.coins,xpEarned=reward.xp,
        hasNextLevel=cleared && currentLevelId<5))
}

internal fun FlappySkyView.flappycanvasview_drawOverlayCard(
    view: FlappyCanvasView,c: Canvas,w: Float,h: Float,title: String,subtitle: String,cta: String
)=with(view) {
    val p=paints
    c.drawRect(0f,0f,w,h,p.overlayBgPaint)
    val cardW=minOf(w*.82f,560f);val cardH=minOf(h*.33f,300f)
    val l=(w-cardW)/2;val t=(h-cardH)/2
    tempRect.set(l,t,l+cardW,t+cardH)
    c.drawRoundRect(tempRect,36f,36f,p.cardBgPaint)
    p.titlePaint.textSize=54f;p.subtitlePaint.textSize=33f;p.ctaPaint.textSize=39f
    c.drawText(title,w*.5f,t+cardH*.34f,p.titlePaint)
    c.drawText(subtitle,w*.5f,t+cardH*.56f,p.subtitlePaint)
    c.drawText(cta,w*.5f,t+cardH*.8f,p.ctaPaint)
}
