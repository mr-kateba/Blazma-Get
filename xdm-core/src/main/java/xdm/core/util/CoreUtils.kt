package xdm.core.util

import java.net.URLDecoder
import java.security.SecureRandom

object CoreUtils {
    private val rnd: SecureRandom = SecureRandom()
    fun uniqueId(): Long {
        synchronized(rnd) {
            return rnd.nextLong()
        }
    }

}
