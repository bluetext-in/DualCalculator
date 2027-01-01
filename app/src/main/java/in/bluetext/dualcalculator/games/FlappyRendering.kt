package `in`.bluetext.dualcalculator.games

import android.graphics.*
import `in`.bluetext.dualcalculator.games.FlappySkyView.*
import `in`.bluetext.dualcalculator.games.core.*
import kotlin.math.*

internal fun FlappySkyView.flappycanvasview_drawCloud(view: FlappyCanvasView,c: Canvas,cloud: Cloud) {
    val r=cloud.radius
    val p=view.paints
    p.cloudShadePaint.color=0x247182a1
    c.drawOval(cloud.x-r,cloud.y-r*.12f,cloud.x+r*3f,cloud.y+r*.92f,p.cloudShadePaint)
    c.drawCircle(cloud.x,cloud.y,r,p.cloudPaint)
    c.drawCircle(cloud.x+r*.9f,cloud.y-r*.25f,r*1.1f,p.cloudPaint)
    c.drawCircle(cloud.x+r*1.85f,cloud.y,r*.85f,p.cloudPaint)
    c.drawOval(cloud.x-r*.2f,cloud.y-r*.68f,cloud.x+r*1.45f,cloud.y-r*.2f,p.cloudGlintPaint)
}

internal fun FlappySkyView.flappycanvasview_drawPipe(view: FlappyCanvasView,c: Canvas,pipe: Pipe,playH: Float) {
    val x=pipe.renderX
    val gap=pipe.renderGap
    val w=view.pipeWidth
    val over=w*.12f
    val cap=(w*.3f).coerceIn(22f,38f)
    val paint=view.paints
    val shader=paint.pipePaint.shader
    view.paints.pipMatrix.setTranslate(x,0f)
    shader?.setLocalMatrix(paint.pipMatrix)
    if (gap>0f) {
        val end=max(0f,gap-cap)
        c.drawRect(x,0f,x+w,end,paint.pipePaint)
        c.drawRect(x+w*.14f,0f,x+w*.23f,end,paint.pipeLightPaint)
        c.drawRect(x+w*.8f,0f,x+w,end,paint.pipeDarkPaint)
        c.drawRect(x,0f,x+w,end,paint.pipeBorderPaint)
        view.tempRect.set(x-over,end,x+w+over,gap)
        c.drawRoundRect(view.tempRect,10f,10f,paint.pipePaint)
        c.drawRoundRect(view.tempRect,10f,10f,paint.pipeBorderPaint)
        paint.pipeRimPaint.color=0xccffffff.toInt()
        c.drawLine(x-over+4,end+2,x+w+over-4,end+2,paint.pipeRimPaint)
    }
    val bottom=gap+pipe.gapHeight
    if (bottom<playH) {
        val capEnd=min(playH,bottom+cap)
        c.drawRect(x,capEnd,x+w,playH,paint.pipePaint)
        c.drawRect(x+w*.14f,capEnd,x+w*.23f,playH,paint.pipeLightPaint)
        c.drawRect(x+w*.8f,capEnd,x+w,playH,paint.pipeDarkPaint)
        c.drawRect(x,capEnd,x+w,playH,paint.pipeBorderPaint)
        view.tempRect.set(x-over,bottom,x+w+over,capEnd)
        c.drawRoundRect(view.tempRect,10f,10f,paint.pipePaint)
        c.drawRoundRect(view.tempRect,10f,10f,paint.pipeBorderPaint)
        paint.pipeRimPaint.color=0xaaffffff.toInt()
        c.drawLine(x-over+4,bottom+2,x+w+over-4,bottom+2,paint.pipeRimPaint)
        view.tempRect.set(x+w*.29f,capEnd+18,x+w*.31f,capEnd+66)
        c.drawRoundRect(view.tempRect,2f,2f,paint.pipeWearPaint)
    }
    shader?.setLocalMatrix(null)
    if (pipe.bonusType>0) drawPowerOrb(c,x+w*.5f,gap+pipe.gapHeight*.5f,pipe.bonusType,paint)
}

private fun drawPowerOrb(c: Canvas,x: Float,y: Float,type: Int,p: FlappyPaints) {
    val color=when(type) { 1->0xff69e5ff.toInt(); 2->0xffffdc73.toInt(); else->0xffcb8cff.toInt() }
    p.powerPaint.style=Paint.Style.FILL
    p.setPowerGlow(type, x, y)
    c.drawCircle(x,y,25f,p.powerPaint)
    p.powerPaint.shader=null
    p.powerPaint.color=color
    p.powerPaint.style=Paint.Style.STROKE
    p.powerPaint.strokeWidth=2.8f
    when(type) {
        1 -> {
            c.drawCircle(x,y,31f,p.powerPaint)
            c.drawOval(x-9,y-11,x+9,y+10,p.powerPaint)
            c.drawLine(x,y-7,x,y+4,p.powerPaint)
        }
        2 -> {
            c.drawLine(x+2,y-13,x-7,y+1,p.powerPaint);c.drawLine(x-7,y+1,x+1,y,p.powerPaint)
            c.drawLine(x+1,y,x-3,y+13,p.powerPaint)
        }
        else -> { c.drawArc(x-12,y-12,x+12,y+12,-80f,275f,false,p.powerPaint);c.drawCircle(x,y,3f,p.powerPaint) }
    }
    p.powerPaint.style=Paint.Style.FILL
}

internal fun FlappySkyView.flappycanvasview_drawBird(view: FlappyCanvasView,c: Canvas) {
    val y=view.renderBirdY
    val radius=view.birdRadius
    val p=view.paints
    val velocity=view.birdVelocity
    val tilt=if (view.state==GameState.READY) cos(view.timeSeconds*3.5f)*8f else (velocity/22f).coerceIn(-28f,65f)
    val kick=(1f-view.flapSquash).coerceIn(0f,1f)
    c.save()
    c.translate(view.birdX,y)
    c.rotate(tilt)
    val sx=1f+.13f*kick
    val sy=1f-.11f*kick
    c.scale(sx,sy)
    val blink=view.timeSeconds%3.8f<.13f && view.timeSeconds%3.8f>.035f
    c.drawOval(-radius*1.1f,-radius*.75f,radius*1.45f,radius*.96f,p.birdShadowPaint)
    val angle=view.wingPhase
    c.rotate(18f+sin(angle)*26f,-radius*.37f,radius*.20f)
    view.tempRect.set(-radius*1.04f,-radius*.20f,radius*.18f,radius*.70f)
    c.drawOval(view.tempRect,p.birdWingPaint)
    c.drawOval(view.tempRect,p.birdOutlinePaint)
    c.rotate(-18f-sin(angle)*26f,-radius*.37f,radius*.20f)
    view.tempRect.set(-radius*1.15f,-radius*.92f,radius*1.15f,radius*.92f)
    c.drawOval(view.tempRect,p.birdBodyPaint)
    view.tempRect.set(-radius*.7f,0f,radius*.75f,radius*.78f)
    c.drawOval(view.tempRect,p.birdBellyPaint)
    view.tempRect.set(-radius*1.15f,-radius*.92f,radius*1.15f,radius*.92f)
    c.drawOval(view.tempRect,p.birdOutlinePaint)
    view.tempRect.set(-radius*.62f,-radius*.65f,radius*.03f,-radius*.38f)
    c.drawOval(view.tempRect,p.birdSpecularPaint)
    view.tempRect.set(radius*.72f,-radius*.12f,radius*1.48f,radius*.36f)
    c.drawRoundRect(view.tempRect,6f,6f,p.birdBeakPaint)
    c.drawRoundRect(view.tempRect,6f,6f,p.birdOutlinePaint)
    if (blink) {
        p.featherPaint.strokeWidth=max(3f,radius*.14f)
        c.drawLine(radius*.20f,-radius*.30f,radius*.72f,-radius*.30f,p.featherPaint)
    } else {
        c.drawCircle(radius*.45f,-radius*.30f,radius*.28f,p.eyeWhitePaint)
        c.drawCircle(radius*.54f,-radius*.30f,radius*.12f,p.eyePupilPaint)
    }
    c.drawOval(-radius*1.45f,radius*.84f,-radius*.93f,radius*1.12f,p.birdWingPaint)
    c.restore()
}

internal fun FlappyCanvasView.flappycanvasview_drawFlightStatus(c: Canvas,p: Paint) {
    p.textSize=27f;p.textAlign=Paint.Align.LEFT;p.typeface=Typeface.DEFAULT_BOLD
    p.color=0xefffffff.toInt()
    c.drawText("ZONE",40f,117f,p)
    val zoneName=when(activeWorldId) { 1->"DAY";2->"SUNSET";3->"NIGHT";4->"STORM";else->"SPACE" }
    c.drawText(zoneName,132f,117f,p)
    p.textAlign=Paint.Align.RIGHT
    p.color=when(speedTier) { 0->0xffbeebff.toInt();1->0xffffdd85.toInt();else->0xffff9fbc.toInt() }
    c.drawText(when(speedTier) {0->"CRUISE";1->"TURBO";else->"OVERDRIVE"},1040f,117f,p)
    if (shieldCharges>0 || boostTimer>0f || slowTimer>0f) {
        p.textAlign=Paint.Align.CENTER;p.textSize=24f;p.color=0xffffe29b.toInt()
        val label=when {shieldCharges>0->"SHIELD";boostTimer>0f->"BOOST";else->"SLOW TIME"}
        c.drawRoundRect(425f,137f,655f,190f,25f,25f,p.apply{color=0x99111728.toInt()})
        p.color=0xffffe29b.toInt()
        c.drawText(label,540f,173f,p)
        if (shieldCharges > 0) {
            paints.digits.draw(c, shieldCharges, 605f, 173f, p)
        }
    }
    p.textAlign=Paint.Align.CENTER
}
