package `in`.bluetext.dualcalculator.games.ui

import `in`.bluetext.dualcalculator.GameEngine.*

internal fun CoverBrush.boardMotif(e: `in`.bluetext.dualcalculator.GameEngine) {
    c.rotate(-10f)
    when (e) {
        TTT -> {
            halo(-48f,0f,80f,ice); halo(48f,0f,80f,pink)
            for (i in -1..1 step 2) {
                line(-83f,33f*i,-17f,-33f*i,17f,ice)
                line(-83f,33f*i,-17f,-33f*i,5f,white)
            }
            arc(49f,0f,36f,0f,360f,17f,pink)
            arc(49f,0f,36f,0f,360f,5f,white)
        }
        CHECKERS -> {
            for (i in 0..2) orb(-43f,31f-i*18,40f,if (i==2) gold else pink)
            orb(43f,16f,38f,dark)
            poly(gold,16f,-14f,5f,-54f,30f,-37f,44f,-68f,59f,-37f,84f,-54f,71f,-14f)
            line(21f,-6f,66f,-6f,6f,gold)
        }
        CONNECT4 -> {
            face(0f,0f,170f,131f,blue)
            for (i in 0..11) orb(i%4*40f-60,i/4*40f-40,16f,when (i) {
                0,1,3 -> dark; 2,4,7 -> pink; else -> gold
            })
            line(-60f,40f,60f,40f,4f,white)
        }
        GOMOKU -> {
            for (j in -2..2) {
                line(-110f,j*30f,110f,j*30f,2f,0x75ffcb84)
                line(j*40f,-80f,j*40f,80f,2f,0x75ffcb84)
            }
            for (i in -2..2) orb(40f*i,0f,19f,white)
            orb(-40f,30f,18f,dark); orb(40f,-30f,18f,dark)
            dot(0f,0f,6f,pink)
        }
        REVERSI -> {
            face(0f,0f,148f,148f,0xff117360.toInt(),18f)
            for (x in -1..1 step 2) for (y in -1..1 step 2) orb(33f*x,33f*y,30f,if (x==y) dark else white)
        }
        DOTSBOXES -> {
            face(-34f,34f,64f,64f,blue)
            face(34f,-34f,64f,64f,pink)
            for (i in -1..1) {
                line(-68f,68f*i,68f,68f*i,6f,ice)
                line(68f*i,-68f,68f*i,68f,6f,gold)
            }
            for (i in -1..1) for (j in -1..1) orb(i*68f,j*68f,9f,white)
        }
        else -> error("Board cover: $e")
    }
}

internal fun CoverBrush.puzzleMotif(e: `in`.bluetext.dualcalculator.GameEngine) {
    c.rotate(-8f)
    when (e) {
        MERGE2048 -> {
            face(-60f,-30f,66f,66f,ice);mark("2",-60f,-30f,39f,dark)
            face(54f,-20f,72f,72f,mint);mark("4",54f,-20f,40f,dark)
            face(0f,28f,135f,77f,gold);mark("2048",0f,28f,45f,dark)
        }
        WATERSORT -> for (i in -1..1) {
            val x=56f*i
            face(x,0f,42f,133f,0x6679e4ff,18f)
            for (j in 0..2) face(x,45f-31*j,32f,30f,intArrayOf(blue,pink,gold)[(i+j+1)%3],5f)
            line(x-13,-51f,x-13,27f,3f,white);line(x-20,-66f,x+20,-66f,6f,white)
        }
        WOODBLOCK, FALLING -> {
            for (i in intArrayOf(1,2,3,6,9,10,11,12,13,14,17,18,19)) {
                val x=i%5*38f-76;val y=i/5*38f-57
                face(x,y,35f,35f,if (e==WOODBLOCK) gold else if (i<8) pink else if (i<14) ice else mint,5f)
                if (e==WOODBLOCK) for (j in -1..1) line(x-11,y+j*6,x+11,y+j*6+2,1.5f,0x65482814)
            }
        }
        SUDOKU, LIGHTSOUT -> for (i in 0..8) {
            val x=i%3*50f-50;val y=i/3*50f-50
            if (e==SUDOKU) {
                face(x,y,46f,46f,if (i==4) gold else white)
                mark("528794361"[i].toString(),x,y,31f,dark)
            } else {
                val on = i%2==1 || i==4
                if (on) halo(x,y,44f,ice)
                face(x,y,43f,43f,if (on) ice else dark)
                if (on) face(x,y,16f,16f,white,4f)
            }
        }
        MINESWEEPER -> {
            for (i in 0..3) { c.rotate(45f);line(-64f,0f,64f,0f,11f,white) }
            orb(0f,0f,49f,dark);orb(19f,13f,14f,pink);halo(19f,13f,43f,pink)
        }
        MEMORY -> for (i in -1..1) {
            face(54f*i,i*i*13f,63f,95f,if (i==0) blue else white)
            if (i==0) mark("?",0f,0f,53f,white) else orb(54f*i,13f,18f,pink)
        }
        else -> error("Puzzle cover: $e")
    }
}

internal fun CoverBrush.loungeMotif(e: `in`.bluetext.dualcalculator.GameEngine) {
    when (e) {
        BLACKJACK -> {
            c.rotate(-17f);face(-25f,-3f,83f,126f,white);mark("A",-25f,-3f,55f,dark)
            c.rotate(33f);face(28f,-8f,83f,126f,white);mark("K",28f,-8f,55f,pink)
            for (j in 0..2) orb(72f,42f-j*9,24f,if (j==1) white else gold)
        }
        HANGMAN -> {
            line(-72f,-67f,16f,-67f,10f,gold);line(-67f,-67f,-67f,66f,10f,gold)
            line(10f,-65f,10f,-45f,4f,white);arc(10f,-22f,22f,0f,360f,7f,white)
            line(10f,0f,10f,42f,6f,white);line(-21f,9f,41f,9f,6f,white)
            mark("?",68f,12f,63f,mint)
        }
        TRIVIA -> {
            halo(0f,0f,96f,accent);arc(0f,0f,65f,130f,284f,9f,accent)
            mark("?",0f,-4f,105f,white)
        }
        WORDGUESS, SCRAMBLE -> {
            val word=if (e==WORDGUESS) "GUESS" else "MIX"
            for (i in word.indices) {
                c.save();c.translate(46f*(i-word.length/2),if (e==SCRAMBLE) (i%2)*40f-20 else 0f)
                c.rotate(if (e==SCRAMBLE) 17f-i*14 else -5f)
                face(0f,0f,44f,56f,if (i%2==0) accent else gold)
                mark(word[i].toString(),0f,0f,32f,dark)
                c.restore()
            }
        }
        else -> error("Word cover: $e")
    }
}
