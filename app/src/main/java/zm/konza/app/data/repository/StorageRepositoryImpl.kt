package zm.konza.app.data.repository

import android.content.Context
import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import zm.konza.app.core.util.ImageCompressor
import zm.konza.app.data.local.FirebaseConfigHelper
import zm.konza.app.domain.repository.StorageRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StorageRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val storage: FirebaseStorage,
    private val configHelper: FirebaseConfigHelper
) : StorageRepository {

    override suspend fun uploadCompressedImage(uri: Uri, storagePath: String): Result<String> = runCatching {
        // Compress on-device first even in demo mode to validate decode & keep payloads small
        val jpegBytes = ImageCompressor.compressUriToJpeg(context, uri)
        if (!configHelper.isLiveFirebaseConfigured) {
            return@runCatching uri.toString()
        }
        val ref = storage.reference.child(storagePath)
        val metadata = StorageMetadata.Builder()
            .setContentType("image/jpeg")
            .build()
        ref.putBytes(jpegBytes, metadata).await()
        ref.downloadUrl.await().toString()
    }
}
