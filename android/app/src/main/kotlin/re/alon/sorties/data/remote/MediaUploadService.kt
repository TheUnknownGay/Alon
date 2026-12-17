package re.alon.sorties.data.remote

import android.net.Uri
import com.google.firebase.FirebaseApp
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.tasks.await
import java.io.File

data class UploadedMediaResult(
    val downloadUrl: String,
    val storagePath: String,
    val sizeBytes: Long
)

object MediaUploadService {
    suspend fun uploadConversationMedia(
        conversationId: String,
        senderId: String,
        messageId: String,
        localFile: File,
        mimeType: String
    ): Result<UploadedMediaResult> {
        val ext = resolveExtension(localFile, mimeType)
        return uploadLocalFile(
            storagePath = "conversations/$conversationId/$senderId/${messageId}.$ext",
            localFile = localFile,
            mimeType = mimeType
        )
    }

    suspend fun uploadPostMedia(
        userId: String,
        postId: String,
        mediaIndex: Int,
        localFile: File,
        mimeType: String
    ): Result<UploadedMediaResult> {
        val ext = resolveExtension(localFile, mimeType)
        return uploadLocalFile(
            storagePath = "posts/$userId/$postId/${postId}_$mediaIndex.$ext",
            localFile = localFile,
            mimeType = mimeType
        )
    }

    suspend fun uploadStoryMedia(
        userId: String,
        storyId: String,
        localFile: File,
        mimeType: String
    ): Result<UploadedMediaResult> {
        val ext = resolveExtension(localFile, mimeType)
        return uploadLocalFile(
            storagePath = "stories/$userId/$storyId/${storyId}.$ext",
            localFile = localFile,
            mimeType = mimeType
        )
    }

    private fun resolveExtension(localFile: File, mimeType: String): String =
        localFile.extension.ifBlank {
            when {
                mimeType.startsWith("audio/") -> "m4a"
                mimeType.startsWith("video/") -> "mp4"
                else -> "jpg"
            }
        }

    private suspend fun uploadLocalFile(
        storagePath: String,
        localFile: File,
        mimeType: String
    ): Result<UploadedMediaResult> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        require(localFile.exists() && localFile.length() > 0L) { "Fichier média local introuvable." }
        require(localFile.length() <= 25L * 1024L * 1024L) { "Fichier trop volumineux (25 Mo max)." }

        val storage = FirebaseStorage.getInstance(FirebaseApp.getInstance())
        val ref = storage.reference.child(storagePath)
        val metadata = StorageMetadata.Builder()
            .setContentType(mimeType)
            .build()

        ref.putFile(Uri.fromFile(localFile), metadata).await()
        val url = ref.downloadUrl.await().toString()

        UploadedMediaResult(
            downloadUrl = url,
            storagePath = storagePath,
            sizeBytes = localFile.length()
        )
    }
}
