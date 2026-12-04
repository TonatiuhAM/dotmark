package dev.tonatiuham.dotmark.data

import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption

/**
 * The only file-system seam of the app (spec 02 section 4, ARCH-01): every read, write, move, delete and
 * listing of the user's files goes through here, so tests can inject a failure at each step.
 */
interface FileOps {
    fun read(path: Path): ByteArray

    fun exists(path: Path): Boolean

    /** Creates [path] (it must not exist), writes every byte of [bytes] and forces them to storage. */
    fun writeNew(path: Path, bytes: ByteArray)

    /** Replaces [target] with [source] in one atomic move; [source] no longer exists afterwards. */
    fun replace(source: Path, target: Path)

    /** Returns true when [path] existed and was deleted. A symbolic link is deleted, never followed. */
    fun deleteIfExists(path: Path): Boolean

    /** File names of the direct entries of [directory], sorted. */
    fun list(directory: Path): List<String>
}

/** [FileOps] over `java.nio.file.Files` and `FileChannel`. */
class NioFileOps : FileOps {
    override fun read(path: Path): ByteArray = Files.readAllBytes(path)

    override fun exists(path: Path): Boolean = Files.exists(path)

    override fun writeNew(path: Path, bytes: ByteArray) {
        FileChannel.open(path, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE).use { channel ->
            val buffer = ByteBuffer.wrap(bytes)
            while (buffer.hasRemaining()) {
                channel.write(buffer)
            }
            channel.force(true)
        }
    }

    override fun replace(source: Path, target: Path) {
        Files.move(source, target, StandardCopyOption.ATOMIC_MOVE)
    }

    override fun deleteIfExists(path: Path): Boolean = Files.deleteIfExists(path)

    override fun list(directory: Path): List<String> =
        Files.newDirectoryStream(directory).use { stream ->
            stream.map { it.fileName.toString() }.sorted()
        }
}
