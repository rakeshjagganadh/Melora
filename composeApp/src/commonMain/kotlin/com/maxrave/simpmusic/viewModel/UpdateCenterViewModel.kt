package com.maxrave.simpmusic.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maxrave.common.AppIdentity
import com.maxrave.common.Config
import com.maxrave.data.update.platformUpdateInstaller
import com.maxrave.domain.data.model.update.CompatibleUpdate
import com.maxrave.domain.data.model.update.UpdateVariant
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.repository.UpdateRepository
import com.maxrave.domain.update.UpdateInstallPolicy
import com.maxrave.domain.update.ManifestFetchOutcome
import com.maxrave.domain.update.UpdateCenterReducer
import com.maxrave.domain.update.UpdateEligibility
import com.maxrave.domain.update.UpdateCenterState
import com.maxrave.domain.update.UpdateCenterStatus
import com.maxrave.domain.update.UpdateFailures
import com.maxrave.domain.update.UpdateFailureKind
import com.maxrave.domain.utils.Resource
import com.maxrave.simpmusic.BuildKonfig
import com.maxrave.simpmusic.utils.VersionManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Drives one Update Centre entry. All verification stays in the repository/coordinator. */
class UpdateCenterViewModel(
    private val updateRepository: UpdateRepository,
    private val dataStoreManager: DataStoreManager,
    private val appIdentity: AppIdentity,
) : ViewModel() {
    private val installer = platformUpdateInstaller()

    /** The variant this binary was compiled as. Selection trusts this, never a persisted marker. */
    private val compiledVariant =
        if (BuildKonfig.isFullBuild) UpdateVariant.FULL else UpdateVariant.FOSS

    /** Authoritative: compiled variant and package identity, never a restored preference. */
    private val isEligible =
        UpdateEligibility.isEligible(compiledVariant, appIdentity.applicationId, Config.MELORA_APPLICATION_ID)

    private val _state =
        MutableStateFlow(
            UpdateCenterState(
                currentVersion = VersionManager.getVersionName(),
                currentVersionCode = BuildKonfig.versionCode,
            ),
        )
    val state: StateFlow<UpdateCenterState> = _state

    private var downloadJob: Job? = null

    /** From the existing MeloraTrust path only; never a second pin. */
    private var trustedFingerprints: List<String> = emptyList()

    fun check() {
        if (!isEligible) {
            _state.update {
                UpdateCenterReducer.checked(it, null, null, null, blocked = true, error = null)
            }
            return
        }
        if (_state.value.status in setOf(UpdateCenterStatus.CHECKING, UpdateCenterStatus.DOWNLOADING, UpdateCenterStatus.VERIFYING)) return
        viewModelScope.launch {
            _state.update { UpdateCenterReducer.checkStarted(it) }
            when (val outcome = updateRepository.getUpdateManifest().first()) {
                is ManifestFetchOutcome.Failure ->
                    _state.update {
                        UpdateCenterReducer.failed(it, outcome.kind.name, outcome.kind)
                    }

                is ManifestFetchOutcome.Success -> {
                    val trust = updateRepository.getTrustedSigningFingerprints(VersionManager.getVersionName()).first()
                    trustedFingerprints = (trust as? Resource.Success)?.data.orEmpty()
                    val current = _state.value.currentVersionCode
                    val data = outcome.manifest
                    val selected =
                        updateRepository.selectCompatibleUpdate(
                            manifest = data,
                            currentVersionCode = current,
                            currentVersionName = _state.value.currentVersion,
                            variant = compiledVariant,
                            supportedAbis = installer.supportedAbis(),
                        )
                    if (selected == null) {
                        val newer = data.releases.any { it.versionCode > current }
                        // Eligibility already came from the compiled variant above; this only
                        // distinguishes "newer exists but this distribution may not self-update".
                        val blocked = newer && compiledVariant != UpdateVariant.FULL
                        _state.update {
                            UpdateCenterReducer.checked(it, null, null, null, blocked = blocked, error = null)
                        }
                        return@launch
                    }
                    val notesUrl =
                        selected.release.releaseNotes["en"]
                            ?: selected.release.releaseNotes.values.firstOrNull()
                    val notes =
                        if (notesUrl == null) {
                            null
                        } else {
                            val result = updateRepository.getReleaseNotes(notesUrl).first()
                            (result as? Resource.Success)?.data
                        }
                    _state.update {
                        UpdateCenterReducer.checked(it, selected.release, selected.artifact, notes, blocked = false, error = null)
                    }
                }
            }
        }
    }

    fun download() {
        if (!isEligible) {
            _state.update {
                UpdateCenterReducer.failed(it, "updates are unavailable for this distribution", UpdateFailureKind.UNSUPPORTED_VARIANT)
            }
            return
        }
        val snapshot = _state.value
        val release = snapshot.latest ?: return
        val artifact = snapshot.artifact ?: return
        downloadJob?.cancel()
        downloadJob =
            viewModelScope.launch {
                _state.update { UpdateCenterReducer.downloadStarted(it) }
                val result =
                    updateRepository.downloadAndVerify(
                        update = CompatibleUpdate(release, artifact),
                        currentVersionCode = snapshot.currentVersionCode,
                        expectedVersion = VersionManager.getVersionName(),
                        compiledVariant = compiledVariant,
                        onProgress = { progress -> _state.update { UpdateCenterReducer.progress(it, progress) } },
                        onVerifying = { _state.update { UpdateCenterReducer.verifying(it) } },
                    )
                if (result.isSuccess) {
                    _state.update { UpdateCenterReducer.ready(it, result.getOrThrow()) }
                } else {
                    val failure = result.exceptionOrNull()
                    _state.update {
                        UpdateCenterReducer.failed(it, failure?.message ?: "download failed", UpdateFailures.of(failure))
                    }
                }
            }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _state.update { UpdateCenterReducer.cancelled(it) }
    }

    fun install() {
        if (!isEligible) {
            _state.update {
                UpdateCenterReducer.failed(it, "updates are unavailable for this distribution", UpdateFailureKind.UNSUPPORTED_VARIANT)
            }
            return
        }
        val verified = _state.value.verified ?: return
        if (!installer.isSupported) {
            _state.update {
                UpdateCenterReducer.failed(it, "installation unavailable", UpdateFailureKind.INSTALLER_LAUNCH)
            }
            return
        }
        if (!installer.canInstall()) {
            _state.update {
                UpdateCenterReducer.failed(it, "install permission required", UpdateFailureKind.INSTALLER_PERMISSION)
            }
            return
        }
        viewModelScope.launch {
            val result = installer.install(verified, compiledVariant.value, trustedFingerprints)
            if (result.isFailure) {
                _state.update {
                    UpdateCenterReducer.failed(
                        it,
                        result.exceptionOrNull()?.message ?: "installer unavailable",
                        UpdateFailures.of(result.exceptionOrNull()).takeUnless { it == UpdateFailureKind.UNKNOWN }
                            ?: UpdateFailureKind.INSTALLER_LAUNCH,
                    )
                }
            }
        }
        // No success state here: the system installer has its own confirmation screen.
    }

    fun openInstallSettings() {
        if (installer.isSupported) installer.openInstallSettings()
    }

    /**
     * Success requires ALL of: this process launched the installer for the target, the installed
     * package is MELORA, its version is at least the target, its certificate is trusted, and the
     * compiled distribution is the Full target. A higher versionCode alone is not success.
     */
    fun onResume() {
        viewModelScope.launch {
            if (trustedFingerprints.isEmpty()) {
                val trust = updateRepository.getTrustedSigningFingerprints(VersionManager.getVersionName()).first()
                trustedFingerprints = (trust as? Resource.Success)?.data.orEmpty()
            }
            val identity = installer.installedIdentity() ?: return@launch
            val verified = _state.value.verified
            val target = verified?.release?.versionCode ?: -1
            val confirmed =
                verified != null &&
                    UpdateInstallPolicy.isInstallationConfirmed(
                        launchedForTarget = installer.wasInstallerLaunchedFor(target),
                        installedPackageId = identity.packageId,
                        installedVersionCode = identity.versionCode,
                        installedCertificates = identity.signingCertificates,
                        targetVersionCode = target,
                        trustedFingerprints = trustedFingerprints,
                        storedVariant = if (isEligible) "full" else "foss",
                        expectedPackageId = Config.MELORA_APPLICATION_ID,
                    )
            _state.update {
                UpdateCenterReducer.resumed(
                    state = it,
                    installedVersionCode = identity.versionCode,
                    restored = installer.findVerifiedUpdate(it.currentVersionCode),
                    installConfirmed = confirmed,
                )
            }
        }
    }

}
