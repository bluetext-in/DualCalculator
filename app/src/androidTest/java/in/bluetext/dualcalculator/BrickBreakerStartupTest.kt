package `in`.bluetext.dualcalculator

import android.content.Intent
import androidx.test.platform.app.InstrumentationRegistry
import `in`.bluetext.dualcalculator.games.BrickBreakerSpecView
import org.junit.Assert.assertTrue
import org.junit.Test

class BrickBreakerStartupTest {
    @Test fun firstLevelBuildsAfterControlsExist() {
        val inst = InstrumentationRegistry.getInstrumentation()
        val activity = inst.startActivitySync(
            Intent(inst.targetContext, GamesActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        try {
            inst.runOnMainSync {
                val view = BrickBreakerSpecView(activity, isSoundOn = { false })
                activity.setContentView(view)
                assertTrue(view.bricks.isNotEmpty())
                assertTrue(view.widePaddleBtn.isEnabled)
            }
            inst.waitForIdleSync()
        } finally {
            inst.runOnMainSync { activity.finish() }
        }
    }
}
