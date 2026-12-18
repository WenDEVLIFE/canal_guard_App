package com.wendev.canalguard.di

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.wendev.canalguard.features.records.AssignmentCacheStore
import com.wendev.canalguard.features.records.LocalPhotoStore
import com.wendev.canalguard.features.records.LocalRecordStore
import com.wendev.canalguard.firebase.FirebaseConfig
import com.wendev.canalguard.inference.DetectorInference
import com.wendev.canalguard.inference.LiteRTModelLoader
import com.wendev.canalguard.inference.ModelLifecycle
import com.wendev.canalguard.repository.AndroidNetworkStatusRepository
import com.wendev.canalguard.repository.AssignmentRepository
import com.wendev.canalguard.repository.NetworkStatusRepository
import com.wendev.canalguard.repository.RecordRepository
import com.wendev.canalguard.repository.SettingsRepository
import com.wendev.canalguard.security.MlKitScanSubjectGuard
import com.wendev.canalguard.security.ScanSubjectGuard
import com.wendev.canalguard.ui.theme.ThemePreferences
import com.wendev.canalguard.worker.AppUiMessenger

/**
 * App composition root. Builds the dependency graph once per Activity or worker and
 * constructs the low-level stores only inside the repository layer.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val configured: Boolean = FirebaseConfig.initialize(appContext)
    val messenger = AppUiMessenger()
    val scanSubjectGuard: ScanSubjectGuard = MlKitScanSubjectGuard(appContext)
    val modelLifecycle = ModelLifecycle(LiteRTModelLoader(appContext))
    val detectorInference = DetectorInference(modelLifecycle)
    val settingsRepository: SettingsRepository
    val networkStatusRepository: NetworkStatusRepository = AndroidNetworkStatusRepository(appContext)
    val assignmentRepository: AssignmentRepository?
    val recordRepository: RecordRepository

    init {
        val themePreferences = ThemePreferences(appContext)
        val assignmentCacheStore = AssignmentCacheStore(appContext)
        val localRecordStore = LocalRecordStore(appContext)
        val localPhotoStore = LocalPhotoStore(appContext)

        settingsRepository = SettingsRepository(themePreferences)
        if (configured) {
            val auth = FirebaseAuth.getInstance()
            val firestore = FirebaseFirestore.getInstance()
            val assignments = AssignmentRepository(auth, firestore, assignmentCacheStore)
            assignmentRepository = assignments
            recordRepository = RecordRepository(
                localRecordStore = localRecordStore,
                localPhotoStore = localPhotoStore,
                assignmentRepository = assignments,
                auth = auth,
                firestore = firestore,
            )
        } else {
            assignmentRepository = null
            recordRepository = RecordRepository(
                localRecordStore = localRecordStore,
                localPhotoStore = localPhotoStore,
                assignmentRepository = null,
                auth = null,
                firestore = null,
            )
        }
    }
}
