package `in`.bluetext.dualcalculator.games

internal class TrackRow(index: Int, val gaps: BooleanArray) {
    var index = index
    var blockLane = -1
    var hasSweeper = false
    var sweeperPhase = 0f
    var sweeperSpeed = 1.6f
    var gemLane = -1
    var gemCollected = false
    var boostLane = -1
    var boostUsed = false
    var shieldLane = -1
    var shieldCollected = false

    fun reset(rowIndex: Int) {
        index = rowIndex
        gaps.fill(false)
        blockLane = -1
        hasSweeper = false
        sweeperPhase = 0f
        sweeperSpeed = 1.6f
        gemLane = -1
        gemCollected = false
        boostLane = -1
        boostUsed = false
        shieldLane = -1
        shieldCollected = false
    }
}

internal class Particle {
    var active = false
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var life = 0f
    var maxLife = 1f
    var size = 0f
    var color = 0
}
