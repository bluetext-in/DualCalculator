package `in`.bluetext.dualcalculator.games

internal class Pipe(
    var x: Float = 0f, var gapTop: Float = 0f, var gapHeight: Float = 0f,
    var scored: Boolean = false, var baseGapTop: Float = 0f,
    var moveAmp: Float = 0f, var movePhase: Float = 0f,
    var previousX: Float = 0f, var previousGap: Float = 0f,
    var renderX: Float = 0f, var renderGap: Float = 0f,
    var bonusType: Int = 0
)

internal class Cloud(
    var x: Float = 0f, var y: Float = 0f, var radius: Float = 0f, var speed: Float = 0f
)
