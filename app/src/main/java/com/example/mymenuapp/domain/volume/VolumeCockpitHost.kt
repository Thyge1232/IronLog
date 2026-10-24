package com.example.mymenuapp.domain.volume

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** LÆSNING. Implementeres af ProgramBuilderViewModel; `programId` null = ingen faktisk-volumen. */
interface VolumeCockpitHost {
    val programInputs: Flow<ProgramVolumeInputs>
    val programId: Flow<Long?> get() = flowOf(null)
}
