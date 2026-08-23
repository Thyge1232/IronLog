package com.example.mymenuapp.domain.volume

import kotlinx.coroutines.flow.Flow

/** LÆSNING. Implementerings-neutral — ét medlem. Første implementering:
 *  ProgramBuilderViewModel (builder-kontekst). Fremtidig INSPECT: DB-læser,
 *  additiv — uden editor-host renderes chips skrivebeskyttet og rækker uden dybde-link. */
interface VolumeCockpitHost {
    val programInputs: Flow<ProgramVolumeInputs>
}
