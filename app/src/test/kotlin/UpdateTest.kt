package io.github.anshi1014.miuicalc

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateTest {
    @Test fun order() {
        for ((a, b) in listOf("2.1.2" to "2.1.1", "v2.1.10" to "2.1.9", "3.0" to "2.9.9", "3.0.0" to "3.0.0-beta1", "3.0.0-beta2" to "3.0.0-beta1", "3.0.0-beta10" to "3.0.0-beta9", "3.0.0-beta1" to "2.1.1", "2.1.1.1" to "2.1.1")) { assertTrue("$a > $b", Updates.newer(a, b)); assertFalse("$b > $a", Updates.newer(b, a)) }
        for ((a, b) in listOf("2.1.1" to "v2.1.1", "3.0" to "3.0.0", "latest" to "2.1.1", "" to "2.1.1", "3.x" to "2.1.1", "3.0.0-beta1" to "3.0.0-beta1")) assertFalse("$a = $b", Updates.newer(a, b))
    }
}
