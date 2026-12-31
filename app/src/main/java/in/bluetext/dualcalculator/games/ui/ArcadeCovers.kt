package `in`.bluetext.dualcalculator.games.ui

import `in`.bluetext.dualcalculator.GameEngine
import `in`.bluetext.dualcalculator.GameEngine.*

internal fun CoverBrush.arcadeMotif(e: GameEngine) {
    when (e) {
        FLAPPY -> {
            for (i in 0..3) line(-132f,12f*i-18,-48f,12f*i-18,2f+i,0x70ffffff)
            face(99f,66f,43f,88f,mint);face(99f,29f,57f,20f,mint)
            orb(-10f,0f,48f,gold);orb(11f,-14f,22f,white);dot(19f,-16f,9f,dark)
            poly(pink,18f,0f,65f,13f,21f,25f);orb(-49f,8f,25f,white)
        }
        RUNNER -> {
            poly(dark,-35f,-78f,35f,-78f,153f,110f,-153f,110f)
            for (sign in -1..1 step 2) {
                line(sign*34f,-78f,sign*147f,100f,5f,pink)
                line(sign*10f,-78f,sign*53f,100f,2f,ice)
            }
            face(34f,-30f,34f,26f,pink);halo(-28f,24f,66f,mint);orb(-28f,24f,38f,mint)
            arc(-28f,24f,29f,28f,145f,5f,white)
        }
        PIANO -> {
            c.rotate(13f)
            for (i in -2..2) face(i*39f,0f,36f,131f,if (i==0) ice else white,5f)
            for (i in intArrayOf(-2,-1,1)) face(39f*i+19,-29f,21f,83f,dark,4f)
            halo(15f,28f,48f,pink);orb(15f,28f,15f,pink)
        }
        PONG -> {
            c.rotate(-15f)
            for (s in -1..1 step 2) {
                val color=if (s>0) pink else ice
                halo(s*84f,-s*12f,67f,color);face(s*84f,-s*12f,15f,96f,color)
            }
            line(-70f,25f,35f,-19f,4f,ice);orb(36f,-20f,17f,white)
        }
        BUBBLE -> for (i in 0..5) {
            val x=i%3*57f-62+i/3*20
            val y=i/3*57f-28
            val color=intArrayOf(mint,blue,pink,gold,ice,pink)[i]
            orb(x,y,28f,color);arc(x,y,25f,180f,90f,2f,white)
        }
        SHOOTER -> {
            val mask=intArrayOf(68,40,124,214,511,341,68)
            for (y in mask.indices) for (x in 0..8) if (mask[y] and (1 shl x) != 0) {
                face(x*18f-72,y*18f-55,17f,16f,if (y<4) mint else ice,3f)
            }
            line(-74f,52f,-74f,78f,5f,pink);line(74f,52f,74f,78f,5f,pink)
        }
        TOWER -> {
            for (i in 0..4) {
                val x=if (i==4) 35f else i*4f-15
                val y=60f-i*31
                face(x,y,141f-i*12,23f,intArrayOf(blue,ice,mint,gold,pink)[i],5f)
            }
        }
        CAT, WHACKMOLE -> {
            val cat=e==CAT
            val fur=if (cat) gold else 0xffad6549.toInt()
            if (cat) for (s in -1..1 step 2) {
                poly(fur,8f*s,-44f,60f*s,-79f,54f*s,-8f)
                poly(pink,24f*s,-43f,53f*s,-66f,48f*s,-22f)
            } else face(0f,44f,163f,38f,dark,19f)
            orb(0f,0f,61f,fur)
            for (s in -1..1 step 2) {
                dot(24f*s,-8f,8f,dark);dot(24f*s-2,-11f,3f,white)
                if (cat) for (i in 0..2) line(27f*s,15f,80f*s,1f+14*i,2.7f,white)
            }
            orb(0f,19f,19f,white);dot(0f,11f,8f,if (cat) pink else dark)
            if (!cat) {
                c.rotate(29f);line(63f,-55f,65f,29f,13f,gold);face(63f,-57f,61f,34f,pink)
            }
        }
        BREAKER -> {
            for (i in 0..11) if (i!=9) face(i%4*49f-74,i/4*25f-66,45f,20f,intArrayOf(pink,gold,mint)[i/4],5f)
            line(29f,55f,-23f,8f,4f,white);orb(-23f,8f,12f,ice);face(33f,66f,95f,14f,ice)
        }
        SKYHOP -> {
            orb(60f,-26f,43f,0xff938aa6.toInt());dot(46f,-30f,11f,0x6007102a);dot(72f,-13f,7f,0x6007102a)
            halo(-51f,42f,57f,pink)
            poly(pink,-51f,15f,-86f,74f,-16f,32f)
            poly(white,-83f,24f,-3f,-58f,-12f,48f,-36f,18f)
            poly(blue,-40f,9f,-12f,-35f,-24f,19f)
        }
        REFLEX -> {
            c.rotate(-16f);arc(-76f,0f,82f,-63f,126f,10f,gold)
            line(-39f,-72f,-76f,0f,3f,white);line(-39f,72f,-76f,0f,3f,white)
            line(-76f,0f,93f,0f,4f,white);poly(ice,79f,-15f,115f,0f,79f,15f)
        }
        SNAKE -> {
            for (i in 0..5) orb(-82f+i*26,38f,15f,mint)
            for (i in 0..2) orb(48f,12f-i*26,15f,mint)
            for (i in 0..3) orb(22f-i*26,-40f,15f,mint)
            orb(-58f,-40f,21f,mint);dot(-65f,-46f,4f,dark);orb(-106f,-39f,13f,pink)
        }
        SWAT -> {
            c.rotate(14f)
            for (i in -1..1 step 2) {
                orb(i*44f,-15f,32f,ice);orb(i*31f,30f,22f,mint)
            }
            face(0f,8f,37f,83f,dark,17f)
            orb(0f,-28f,23f,gold)
            dot(-9f,-34f,6f,dark);dot(9f,-34f,6f,dark)
        }
        else -> error("Arcade cover: $e")
    }
}
