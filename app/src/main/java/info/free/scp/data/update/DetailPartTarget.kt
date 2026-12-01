package info.free.scp.data.update

import java.io.File

/** The caller holds the part import lock. Write and checkpoint the candidate before removing the live files. */
internal fun withDetailPartTarget(
    live: File,
    ready: Boolean,
    createTemp: () -> File,
    write: (File) -> Unit
) {
    if (ready && live.exists()) {
        write(live)
        return
    }

    val candidate = createTemp()
    try {
        write(candidate)
        requireNonEmpty(candidate)
        deleteSidecars(candidate)
        // If interrupted, the next install sees an absent main file and clears any remaining
        // sidecars before publishing. Room must never open a new file next to the old WAL.
        deleteFile(live)
        deleteSidecars(live)
        moveFile(candidate, live)
    } finally {
        deleteSidecars(candidate)
        deleteFile(candidate)
    }
}
