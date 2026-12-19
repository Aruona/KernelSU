package com.lite.photoview.data.repository

import com.lite.photoview.data.model.Module
import com.lite.photoview.data.model.ModuleUpdateInfo

interface ModuleRepository {
    suspend fun getModules(): Result<List<Module>>
    suspend fun checkUpdate(module: Module): Result<ModuleUpdateInfo>
}
