package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import `in`.bluetext.dualcalculator.games.ChattyCatView.*

internal fun ChattyCatView.petcanvasview_drawFishMiniGame(view: PetCanvasView, canvas: Canvas) =
    drawFishingArt(view, canvas)

internal fun ChattyCatView.petcanvasview_drawParticles(view: PetCanvasView, canvas: Canvas) =
    drawPetParticles(view, canvas)
