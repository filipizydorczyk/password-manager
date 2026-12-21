package pl.filipizydorczyk.passwordmanager

import fi.iki.elonen.NanoHTTPD
import java.util.concurrent.atomic.AtomicBoolean

/** Serves [password] once at `/share`, then refuses further requests. */
class ShareServer(
    private val password: String,
    private val onDelivered: () -> Unit
) : NanoHTTPD(0) {
    private val delivered = AtomicBoolean(false)

    val port: Int get() = listeningPort

    override fun serve(session: IHTTPSession): Response {
        if (session.uri != SHARE_PATH || !delivered.compareAndSet(false, true)) {
            return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not found")
        }
        onDelivered()
        return newFixedLengthResponse(Response.Status.OK, "text/plain; charset=utf-8", password)
    }

    companion object {
        const val SHARE_PATH = "/share"
    }
}
