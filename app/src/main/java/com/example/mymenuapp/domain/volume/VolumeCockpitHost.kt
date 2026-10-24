package com.example.mymenuapp.domain.volume

import kotlinx.coroutines.flow.Flow

/** LÆSNING. Implementeres af ProgramBuilderViewModel; `programId` null = ingen faktisk-volumen. */
interface VolumeCockpitHost {
    val programInputs: Flow<ProgramVolumeInputs>
    val programId: Long? get() = null
}
