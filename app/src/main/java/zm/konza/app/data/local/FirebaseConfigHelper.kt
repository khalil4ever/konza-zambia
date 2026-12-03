package zm.konza.app.data.local

import com.google.firebase.FirebaseApp
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Detects whether the app is configured with a real production Firebase project
 * or the bundled `konza-zambia-demo` template.
 *
 * When a real `google-services.json` is dropped into `app/`, live Firebase Phone Auth,
 * Firestore real-time listeners, and Storage uploads automatically activate.
 */
@Singleton
class FirebaseConfigHelper @Inject constructor() {
    val isLiveFirebaseConfigured: Boolean by lazy {
        runCatching {
            val projectId = FirebaseApp.getInstance().options.projectId
            !projectId.isNullOrBlank() && projectId != "konza-zambia-demo"
        }.getOrDefault(false)
    }
}
