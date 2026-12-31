package `in`.bluetext.dualcalculator.games

internal object SudokuGenerator {
    fun removeClues(board: Array<IntArray>, target: Int, order: List<Int>) {
        var removed = 0
        for (index in order) {
            val r = index / 9
            val c = index % 9
            val saved = board[r][c]
            board[r][c] = 0
            if (count(board) != 1) board[r][c] = saved else if (++removed == target) break
        }
    }

    fun count(board: Array<IntArray>): Int {
        var row = -1
        var col = -1
        var options = 0
        var smallest = 10
        for (r in 0..8) for (c in 0..8) {
            if (board[r][c] != 0) continue
            var mask = 0x3fe
            for (i in 0..8) {
                mask = mask and (1 shl board[r][i]).inv() and (1 shl board[i][c]).inv()
                mask = mask and (1 shl board[r / 3 * 3 + i / 3][c / 3 * 3 + i % 3]).inv()
            }
            if (mask == 0) return 0
            if (mask.countOneBits() < smallest) {
                smallest = mask.countOneBits()
                row = r
                col = c
                options = mask
            }
        }
        if (row < 0) return 1
        var solutions = 0
        while (options != 0 && solutions < 2) {
            board[row][col] = options.countTrailingZeroBits()
            options = options and (options - 1)
            solutions += count(board)
        }
        board[row][col] = 0
        return minOf(2, solutions)
    }
}
