package com.example.ironlog.domain.volume

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

// Read-only host implemented by ProgramBuilderViewModel; a null `programId` means no actual volume.
interface VolumeCockpitHost {
    val programInputs: Flow<ProgramVolumeInputs>
    val programId: Flow<Long?> get() = flowOf(null)
}
